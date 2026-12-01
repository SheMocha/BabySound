package com.luniva

import com.luniva.audio.timer.SleepTimerState
import com.luniva.core.utils.AppLanguage
import com.luniva.core.utils.LocaleHelper
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundIllustrationType
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.monetization.ads.AdPlacementPolicy
import com.luniva.monetization.config.MonetizationConfig
import com.luniva.monetization.entitlement.EntitlementResolver
import com.luniva.monetization.entitlement.EntitlementVerificationSource
import com.luniva.monetization.entitlement.PremiumAccessLevel
import com.luniva.monetization.entitlement.VerifiedPurchaseRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Pure JVM unit verification suite (runs fully offline without Robolectric network downloads).
 * Covers Phase 1 (audio assets, timer, mini-player), Phase 2 (recents, localization, parity),
 * and Phase 3 (entitlement resolution, revocation, offline grace, AdMob safety policy, config).
 */
class LunivaUnitVerificationTest {

    private val expectedSoundFiles = listOf(
        "hair_dryer.wav",
        "washing_machine.wav",
        "vacuum_cleaner.wav",
        "electric_fan.wav",
        "shower.wav",
        "air_conditioner.wav",
        "car_engine.wav",
        "train.wav",
        "heartbeat.wav",
        "womb_sound.wav",
        "gentle_shushing.wav",
        "soft_breathing.wav",
        "white_noise.wav",
        "rain.wav",
        "ocean_waves.wav",
        "flowing_water.wav",
        "forest.wav",
        "wind.wav",
        "birds.wav",
        "music_box.wav",
        "gentle_piano.wav",
        "lullaby.wav"
    )

    @Test
    fun all22LocalWavAssetsExistAndHaveValidRiffWaveHeaders() {
        val soundsDir = File("src/main/assets/sounds")
        assertTrue("Expected assets/sounds directory to exist at ${soundsDir.absolutePath}", soundsDir.isDirectory)

        expectedSoundFiles.forEach { fileName ->
            val wavFile = File(soundsDir, fileName)
            assertTrue("Missing audio asset: $fileName", wavFile.exists())
            assertTrue("Audio asset $fileName must be non-empty", wavFile.length() > 4096L)

            val header = wavFile.inputStream().use { input ->
                val bytes = ByteArray(12)
                assertEquals(12, input.read(bytes))
                String(bytes, 0, 4) + String(bytes, 8, 4)
            }
            assertEquals("Invalid WAV header for $fileName", "RIFFWAVE", header)
        }
    }

    @Test
    fun catalogDefines4CategoriesAnd22UniqueIllustrations() {
        assertEquals(4, SoundCategory.entries.size)
        assertEquals(22, SoundIllustrationType.entries.size)
    }

    @Test
    fun sleepTimerFormatsMinutesAndHoursAccurately() {
        val fifteenMin = SleepTimerState(isActive = true, totalDurationMs = 900_000L, remainingMs = 899_100L)
        assertEquals("15:00", fifteenMin.formattedRemaining())

        val ninetyMin = SleepTimerState(isActive = true, totalDurationMs = 5_400_000L, remainingMs = 5_400_000L)
        assertEquals("1:30:00", ninetyMin.formattedRemaining())

        val inactive = SleepTimerState()
        assertEquals("00:00", inactive.formattedRemaining())
    }

    @Test
    fun recentlyPlayedDeduplicatesPromotesAndCapsAtTenItems() {
        var history = emptyList<String>()
        val ids = (1..12).map { "sound_$it" }
        ids.forEach { id ->
            history = LunivaPreferences.buildUpdatedRecentHistory(history, id)
        }

        assertEquals(LunivaPreferences.MAX_RECENT_SOUNDS, history.size)
        assertEquals("sound_12", history.first())
        assertEquals("sound_3", history.last())

        val replayed = LunivaPreferences.buildUpdatedRecentHistory(history, "sound_7")
        assertEquals(LunivaPreferences.MAX_RECENT_SOUNDS, replayed.size)
        assertEquals("sound_7", replayed.first())
        assertEquals(replayed.size, replayed.distinct().size)

        val unchanged = LunivaPreferences.buildUpdatedRecentHistory(replayed, "   ")
        assertEquals(replayed, unchanged)
    }

    @Test
    fun localeHelperResolvesSystemEnglishAndTurkishCorrectly() {
        assertEquals("tr", LocaleHelper.resolveLocale(AppLanguage.SYSTEM, Locale.forLanguageTag("tr-TR")).language)
        assertEquals("en", LocaleHelper.resolveLocale(AppLanguage.SYSTEM, Locale.US).language)
        assertEquals("en", LocaleHelper.resolveLocale(AppLanguage.SYSTEM, Locale.GERMANY).language)
        assertEquals("en", LocaleHelper.resolveLocale(AppLanguage.ENGLISH, Locale.forLanguageTag("tr-TR")).language)
        assertEquals("tr", LocaleHelper.resolveLocale(AppLanguage.TURKISH, Locale.US).language)

        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("tr"))
    }

    @Test
    fun englishAndTurkishStringResourcesHaveExactKeyParity() {
        val enFile = File("src/main/res/values/strings.xml")
        val trFile = File("src/main/res/values-tr/strings.xml")
        assertTrue("English strings.xml must exist", enFile.exists())
        assertTrue("Turkish strings.xml must exist", trFile.exists())

        val keyRegex = Regex("""<string\s+name="([^"]+)"""")
        val enKeys = keyRegex.findAll(enFile.readText()).map { it.groupValues[1] }.toSet()
        val trKeys = keyRegex.findAll(trFile.readText()).map { it.groupValues[1] }.toSet()

        assertTrue("Expected at least 120 localized strings after Phase 3", enKeys.size >= 120)
        assertEquals("Missing keys in Turkish strings.xml", emptySet<String>(), enKeys - trKeys)
        assertEquals("Extra keys in Turkish strings.xml", emptySet<String>(), trKeys - enKeys)
    }

    @Test
    fun entitlementResolverHandlesFreeMonthlyYearlyLifetimePendingAndRevocation() {
        val now = 1_700_000_000_000L

        // 1. Empty Play purchases -> strictly FREE (also covers expired/cancelled/refunded)
        val freeState = EntitlementResolver.resolveFromLivePlayPurchases(emptyList(), now)
        assertEquals(PremiumAccessLevel.FREE, freeState.accessLevel)
        assertFalse(freeState.isPremium)
        assertEquals(EntitlementVerificationSource.FREE_VERIFIED, freeState.source)

        // 2. Pending purchase NEVER unlocks Premium
        val pendingState = EntitlementResolver.resolveFromLivePlayPurchases(
            listOf(
                VerifiedPurchaseRecord(
                    productId = MonetizationConfig.PRODUCT_ID_MONTHLY_SUB,
                    isPurchased = false,
                    isPending = true,
                    isAcknowledged = false,
                    isAutoRenewing = true,
                    purchaseTokenHash = "hash_pending"
                )
            ),
            now
        )
        assertEquals(PremiumAccessLevel.FREE, pendingState.accessLevel)
        assertFalse(pendingState.isPremium)
        assertTrue(pendingState.hasPendingPurchase)
        assertEquals(EntitlementVerificationSource.PENDING_PURCHASE, pendingState.source)

        // 3. Monthly active purchase
        val monthly = VerifiedPurchaseRecord(
            productId = MonetizationConfig.PRODUCT_ID_MONTHLY_SUB,
            isPurchased = true,
            isPending = false,
            isAcknowledged = true,
            isAutoRenewing = true,
            purchaseTokenHash = "hash_m"
        )
        val monthlyState = EntitlementResolver.resolveFromLivePlayPurchases(listOf(monthly), now)
        assertEquals(PremiumAccessLevel.PREMIUM_MONTHLY, monthlyState.accessLevel)
        assertTrue(monthlyState.isPremium)
        assertTrue(monthlyState.isAutoRenewing)

        // 4. Yearly takes precedence over Monthly
        val yearly = VerifiedPurchaseRecord(
            productId = MonetizationConfig.PRODUCT_ID_YEARLY_SUB,
            isPurchased = true,
            isPending = false,
            isAcknowledged = true,
            isAutoRenewing = true,
            purchaseTokenHash = "hash_y"
        )
        val yearlyState = EntitlementResolver.resolveFromLivePlayPurchases(listOf(monthly, yearly), now)
        assertEquals(PremiumAccessLevel.PREMIUM_YEARLY, yearlyState.accessLevel)

        // 5. Lifetime takes precedence over both subscriptions and is non-recurring
        val lifetime = VerifiedPurchaseRecord(
            productId = MonetizationConfig.PRODUCT_ID_LIFETIME,
            isPurchased = true,
            isPending = false,
            isAcknowledged = true,
            isAutoRenewing = false,
            purchaseTokenHash = "hash_l"
        )
        val lifetimeState = EntitlementResolver.resolveFromLivePlayPurchases(listOf(monthly, yearly, lifetime), now)
        assertEquals(PremiumAccessLevel.PREMIUM_LIFETIME, lifetimeState.accessLevel)
        assertFalse(lifetimeState.isAutoRenewing)
    }

    @Test
    fun entitlementOfflineFallbackRespectsGraceWindowAndTokenRequirement() {
        val verifiedAt = 1_700_000_000_000L
        val graceMs = MonetizationConfig.OFFLINE_ENTITLEMENT_GRACE_MS

        // Within 72h grace window -> temporary offline cache allowed for previously Play-verified sub
        val withinGrace = EntitlementResolver.resolveOfflineFallback(
            cachedLevel = PremiumAccessLevel.PREMIUM_MONTHLY,
            cachedTokenHash = "verified_token_hash",
            lastVerifiedEpochMs = verifiedAt,
            cachedAutoRenewing = true,
            nowEpochMs = verifiedAt + (graceMs / 2)
        )
        assertTrue(withinGrace.isPremium)
        assertEquals(EntitlementVerificationSource.OFFLINE_GRACE_CACHE, withinGrace.source)

        // Beyond 72h grace window -> subscription falls back to FREE until Play Billing re-verifies
        val expiredGrace = EntitlementResolver.resolveOfflineFallback(
            cachedLevel = PremiumAccessLevel.PREMIUM_MONTHLY,
            cachedTokenHash = "verified_token_hash",
            lastVerifiedEpochMs = verifiedAt,
            cachedAutoRenewing = true,
            nowEpochMs = verifiedAt + graceMs + 1000L
        )
        assertFalse(expiredGrace.isPremium)
        assertEquals(PremiumAccessLevel.FREE, expiredGrace.accessLevel)

        // Blank token hash is NEVER trusted
        val forgedNoToken = EntitlementResolver.resolveOfflineFallback(
            cachedLevel = PremiumAccessLevel.PREMIUM_LIFETIME,
            cachedTokenHash = "",
            lastVerifiedEpochMs = verifiedAt,
            cachedAutoRenewing = false,
            nowEpochMs = verifiedAt + 1000L
        )
        assertFalse(forgedNoToken.isPremium)
    }

    @Test
    fun adPlacementPolicyStrictlyBlocksAdsForPremiumPlaybackTimerPlayerAndUnconsentedUsers() {
        // Free, silent, no timer, consented, non-player screen -> banner allowed
        assertTrue(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isPlayerOrMiniPlayer = false
            )
        )

        // Premium -> strictly NO banner
        assertFalse(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = true,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isPlayerOrMiniPlayer = false
            )
        )

        // Audio playing -> strictly NO banner
        assertFalse(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = false,
                isAudioPlaying = true,
                isTimerActive = false,
                canRequestAds = true,
                isPlayerOrMiniPlayer = false
            )
        )

        // Timer active -> strictly NO banner
        assertFalse(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = true,
                canRequestAds = true,
                isPlayerOrMiniPlayer = false
            )
        )

        // Player / mini-player -> strictly NO banner
        assertFalse(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isPlayerOrMiniPlayer = true
            )
        )

        // No UMP consent -> strictly NO banner
        assertFalse(
            AdPlacementPolicy.canShowBannerAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = false,
                isPlayerOrMiniPlayer = false
            )
        )
    }

    @Test
    fun interstitialPolicyEnforcesCooldownNavigationThresholdAndSessionCap() {
        val now = 1_700_000_500_000L

        // Under navigation threshold -> blocked
        assertFalse(
            AdPlacementPolicy.canShowInterstitialAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isNaturalNavigationBoundary = true,
                navigationCountSinceStart = 2,
                impressionsThisSession = 0,
                lastImpressionEpochMs = 0L,
                nowEpochMs = now
            )
        )

        // Meets all criteria -> allowed
        assertTrue(
            AdPlacementPolicy.canShowInterstitialAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isNaturalNavigationBoundary = true,
                navigationCountSinceStart = 4,
                impressionsThisSession = 0,
                lastImpressionEpochMs = 0L,
                nowEpochMs = now
            )
        )

        // Within cooldown -> blocked
        assertFalse(
            AdPlacementPolicy.canShowInterstitialAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isNaturalNavigationBoundary = true,
                navigationCountSinceStart = 8,
                impressionsThisSession = 1,
                lastImpressionEpochMs = now - 60_000L,
                nowEpochMs = now
            )
        )

        // Session cap reached -> blocked
        assertFalse(
            AdPlacementPolicy.canShowInterstitialAd(
                isPremium = false,
                isAudioPlaying = false,
                isTimerActive = false,
                canRequestAds = true,
                isNaturalNavigationBoundary = true,
                navigationCountSinceStart = 12,
                impressionsThisSession = MonetizationConfig.INTERSTITIAL_MAX_PER_SESSION,
                lastImpressionEpochMs = now - 600_000L,
                nowEpochMs = now
            )
        )

        // Audio playing -> strictly blocked even if cooldown & navigations met
        assertFalse(
            AdPlacementPolicy.canShowInterstitialAd(
                isPremium = false,
                isAudioPlaying = true,
                isTimerActive = false,
                canRequestAds = true,
                isNaturalNavigationBoundary = true,
                navigationCountSinceStart = 10,
                impressionsThisSession = 0,
                lastImpressionEpochMs = 0L,
                nowEpochMs = now
            )
        )
    }

    @Test
    fun monetizationConfigUsesOfficialGoogleTestAdIdsInDebug() {
        assertEquals("ca-app-pub-3940256099942544/6300978111", MonetizationConfig.bannerAdUnitId())
        assertEquals("ca-app-pub-3940256099942544/1033173712", MonetizationConfig.interstitialAdUnitId())
        assertEquals(2, MonetizationConfig.ALL_SUBSCRIPTION_IDS.size)
        assertEquals(1, MonetizationConfig.ALL_INAPP_IDS.size)
    }

    @Test
    fun designSpecMarkdownDocumentsAllPhase2AndPhase3Sections() {
        val specFile = File("../LUNIVA_DESIGN_SPEC.md")
        assertTrue("LUNIVA_DESIGN_SPEC.md must exist in project root", specFile.exists() && specFile.length() > 1000L)
        val content = specFile.readText()
        assertTrue(content.contains("Favorites"))
        assertTrue(content.contains("Recently Played"))
        assertTrue(content.contains("Localization"))
        assertTrue(content.contains("Google Play Billing Architecture"))
        assertTrue(content.contains("Product ID Configuration"))
        assertTrue(content.contains("Premium Entitlement Logic"))
        assertTrue(content.contains("AdMob Configuration"))
        assertTrue(content.contains("Privacy & Consent Flow"))
        assertTrue(content.contains("Production Release Checklist"))
    }

    @Test
    fun miniPlayerComponentContainsNoProgressSeekBarOrAds() {
        val componentsFile = File("src/main/java/com/luniva/features/common/LunivaComponents.kt")
        assertTrue(componentsFile.exists())
        val content = componentsFile.readText()
        val miniPlayerSource = content.substringAfter("fun LunivaMiniPlayer(")
        assertTrue("Mini-player must not use LinearProgressIndicator", !miniPlayerSource.contains("LinearProgressIndicator"))
        assertTrue("Mini-player must not use CircularProgressIndicator", !miniPlayerSource.contains("CircularProgressIndicator"))
        assertTrue("Mini-player must not use Slider", !miniPlayerSource.contains("Slider("))
        assertTrue("Mini-player must not contain AdBanner", !miniPlayerSource.contains("LunivaAdBanner"))
        assertTrue("Mini-player must not contain AdView", !miniPlayerSource.contains("AdView"))
    }
}
