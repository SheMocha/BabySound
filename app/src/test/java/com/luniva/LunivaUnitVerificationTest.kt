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

    // ==================== Multi-Sound Audio Mixer Verification (Scenarios A–I) ====================

    private class FakeTrackAudioPlayer(
        override val soundId: String,
        override val assetUri: String
    ) : com.luniva.audio.mixer.TrackAudioPlayer {
        override var isPlaying: Boolean = false
            private set
        override var appliedVolume: Float = 0f
            private set
        override var isReleased: Boolean = false
            private set

        var playCalls: Int = 0
        var pauseCalls: Int = 0
        var releaseCalls: Int = 0

        override fun prepareAndPlay(volume: Float) {
            check(!isReleased) { "Cannot play a released player for $soundId" }
            appliedVolume = volume.coerceIn(0f, 1f)
            isPlaying = true
            playCalls++
        }

        override fun pause() {
            isPlaying = false
            pauseCalls++
        }

        override fun setVolume(volume: Float) {
            appliedVolume = volume.coerceIn(0f, 1f)
        }

        override fun release() {
            isPlaying = false
            isReleased = true
            releaseCalls++
        }
    }

    private class FakeAudioFocusCoordinator(
        private val grantFocus: Boolean = true
    ) : com.luniva.audio.mixer.AudioFocusCoordinator {
        var requestCount: Int = 0
        var abandonCount: Int = 0
        var lastListener: com.luniva.audio.mixer.AudioFocusEventListener? = null

        override fun requestFocus(listener: com.luniva.audio.mixer.AudioFocusEventListener): Boolean {
            requestCount++
            lastListener = listener
            return grantFocus
        }

        override fun abandonFocus() {
            abandonCount++
        }
    }

    private fun createTestMixer(): Triple<
        com.luniva.audio.mixer.MultiTrackAudioMixer,
        MutableList<FakeTrackAudioPlayer>,
        FakeAudioFocusCoordinator
        > {
        val createdPlayers = mutableListOf<FakeTrackAudioPlayer>()
        val focus = FakeAudioFocusCoordinator(grantFocus = true)
        val mixer = com.luniva.audio.mixer.MultiTrackAudioMixer(
            playerFactory = { id, uri ->
                FakeTrackAudioPlayer(id, uri).also { createdPlayers.add(it) }
            },
            audioFocusCoordinator = focus
        )
        return Triple(mixer, createdPlayers, focus)
    }

    @Test
    fun mixerTestA_twoSimultaneousSoundsPlayTogetherWithSingleAudioFocus() {
        val (mixer, _, focus) = createTestMixer()

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.35f)

        val snap = mixer.snapshot.value
        val activePlayers = mixer.activePlayersForTesting()

        assertTrue(snap.isPlaying)
        assertEquals(2, snap.activeTrackCount)
        assertEquals(2, activePlayers.size)
        assertTrue(activePlayers["hair_dryer"]!!.isPlaying)
        assertTrue(activePlayers["washing_machine"]!!.isPlaying)
        assertEquals("Audio focus must be requested ONCE centrally", 1, focus.requestCount)
    }

    @Test
    fun mixerTestBAndC_fiveSimultaneousSoundsPlayWithIndependentVolumes() {
        val (mixer, _, focus) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        // Exact 5-sound combination: Hair Dryer 70%, Washing Machine 35%, Shower 45%, Forest 25%, Heartbeat 15%
        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.35f)
        mixer.addOrActivateTrack("shower", "asset:///sounds/shower.wav", initialVolume = 0.45f)
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.25f)
        mixer.addOrActivateTrack("heartbeat", "asset:///sounds/heartbeat.wav", initialVolume = 0.15f)

        val snap = mixer.snapshot.value
        val players = mixer.activePlayersForTesting()

        assertTrue(snap.isPlaying)
        assertEquals(5, snap.activeTrackCount)
        assertEquals(5, snap.playingTrackCount)
        assertEquals(5, players.size)
        assertEquals(1, focus.requestCount)

        assertEquals(0.70f, players["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.35f, players["washing_machine"]!!.appliedVolume, 0.001f)
        assertEquals(0.45f, players["shower"]!!.appliedVolume, 0.001f)
        assertEquals(0.25f, players["forest"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, players["heartbeat"]!!.appliedVolume, 0.001f)
        players.values.forEach { assertTrue("Player ${it.soundId} must be playing", it.isPlaying) }
    }

    @Test
    fun mixerTestD_changingOneTrackVolumeDoesNotAffectOtherFourTracks() {
        val (mixer, _, _) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.35f)
        mixer.addOrActivateTrack("shower", "asset:///sounds/shower.wav", initialVolume = 0.45f)
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.25f)
        mixer.addOrActivateTrack("heartbeat", "asset:///sounds/heartbeat.wav", initialVolume = 0.15f)

        // Change ONLY Hair Dryer volume
        mixer.setTrackVolume("hair_dryer", 0.92f)

        val players = mixer.activePlayersForTesting()
        assertEquals(0.92f, players["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.35f, players["washing_machine"]!!.appliedVolume, 0.001f)
        assertEquals(0.45f, players["shower"]!!.appliedVolume, 0.001f)
        assertEquals(0.25f, players["forest"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, players["heartbeat"]!!.appliedVolume, 0.001f)
    }

    @Test
    fun mixerTestE_disablingOrRemovingOneTrackLeavesOtherFourPlayingUntouched() {
        val (mixer, _, _) = createTestMixer()

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.35f)
        mixer.addOrActivateTrack("shower", "asset:///sounds/shower.wav", initialVolume = 0.45f)
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.25f)
        mixer.addOrActivateTrack("heartbeat", "asset:///sounds/heartbeat.wav", initialVolume = 0.15f)

        val washingPlayerBefore = mixer.activePlayersForTesting()["washing_machine"] as FakeTrackAudioPlayer
        val hairDryerPlayerBefore = mixer.activePlayersForTesting()["hair_dryer"] as FakeTrackAudioPlayer

        // Disable Washing Machine -> ONLY Washing Machine is released; 4 others keep playing
        mixer.setTrackEnabled("washing_machine", false)

        assertTrue(washingPlayerBefore.isReleased)
        assertEquals(4, mixer.snapshot.value.activeTrackCount)
        assertEquals(4, mixer.activePlayersForTesting().size)
        assertTrue(mixer.snapshot.value.isPlaying)
        assertTrue(hairDryerPlayerBefore.isPlaying)
        assertFalse(hairDryerPlayerBefore.isReleased)

        // Remove Shower -> ONLY Shower is released; 3 others keep playing
        val showerPlayerBefore = mixer.activePlayersForTesting()["shower"] as FakeTrackAudioPlayer
        mixer.removeTrack("shower")

        assertTrue(showerPlayerBefore.isReleased)
        assertEquals(3, mixer.snapshot.value.activeTrackCount)
        assertEquals(3, mixer.activePlayersForTesting().size)
        assertTrue(mixer.activePlayersForTesting()["hair_dryer"]!!.isPlaying)
        assertTrue(mixer.activePlayersForTesting()["forest"]!!.isPlaying)
        assertTrue(mixer.activePlayersForTesting()["heartbeat"]!!.isPlaying)
    }

    @Test
    fun mixerTestF_sleepTimerFadeOutScalesAllActiveTracksAndExpiryStopsAllCleanly() {
        val (mixer, createdPlayers, focus) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.80f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.40f)
        mixer.addOrActivateTrack("shower", "asset:///sounds/shower.wav", initialVolume = 0.60f)

        // Gradual fade-out at 50% scales ALL 3 active tracks simultaneously
        mixer.setFadeMultiplier(0.50f)
        val players = mixer.activePlayersForTesting()
        assertEquals(0.40f, players["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.20f, players["washing_machine"]!!.appliedVolume, 0.001f)
        assertEquals(0.30f, players["shower"]!!.appliedVolume, 0.001f)

        // Timer expiration stops and releases ALL players while keeping saved track volumes
        mixer.stopAllAndReleasePlayers(clearTracks = false)

        assertFalse(mixer.snapshot.value.isPlaying)
        assertTrue(mixer.activePlayersForTesting().isEmpty())
        assertTrue(createdPlayers.all { it.isReleased })
        assertEquals(1, focus.abandonCount)
        // Saved tracks & volumes remain intact for next bedtime session
        assertEquals(3, mixer.snapshot.value.tracks.size)
        assertEquals(0.80f, mixer.snapshot.value.tracks.first { it.soundId == "hair_dryer" }.volume, 0.001f)
    }

    @Test
    fun mixerTestH_selectingTrackAndDuplicateAddNeverStopOrDuplicatePlayers() {
        val (mixer, createdPlayers, _) = createTestMixer()

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.25f)
        mixer.addOrActivateTrack("heartbeat", "asset:///sounds/heartbeat.wav", initialVolume = 0.15f)
        assertEquals(3, createdPlayers.size)

        // Selecting another track updates spotlight WITHOUT stopping or recreating players
        mixer.selectTrack("hair_dryer")
        assertEquals("hair_dryer", mixer.snapshot.value.selectedSoundId)
        assertEquals(3, mixer.activePlayersForTesting().size)
        assertTrue(mixer.activePlayersForTesting().values.all { it.isPlaying })

        // Re-adding an already active track must NOT create a duplicate player
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.90f)
        assertEquals(3, mixer.snapshot.value.tracks.size)
        assertEquals(3, createdPlayers.size)
    }

    @Test
    fun mixerTestI_masterVolumeScalesAllTracksWithoutOverwritingIndividualVolumes() {
        val (mixer, _, _) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.80f)
        mixer.addOrActivateTrack("washing_machine", "asset:///sounds/washing_machine.wav", initialVolume = 0.40f)

        // Lower Master Volume to 50%
        mixer.setMasterVolume(0.50f)

        val players = mixer.activePlayersForTesting()
        assertEquals(0.40f, players["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.20f, players["washing_machine"]!!.appliedVolume, 0.001f)

        // Individual saved track volumes MUST remain unchanged!
        val tracks = mixer.snapshot.value.tracks.associateBy { it.soundId }
        assertEquals(0.80f, tracks["hair_dryer"]!!.volume, 0.001f)
        assertEquals(0.40f, tracks["washing_machine"]!!.volume, 0.001f)
    }

    @Test
    fun mixerAudioFocusDuckingTransientAndPermanentLossApplyToAllActiveTracks() {
        val (mixer, _, focus) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.80f)
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.60f)

        // Ducking scales all tracks to 0.25x
        focus.lastListener!!.onFocusLostCanDuck()
        assertEquals(0.20f, mixer.activePlayersForTesting()["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, mixer.activePlayersForTesting()["rain"]!!.appliedVolume, 0.001f)

        // Regaining focus restores full track volumes
        focus.lastListener!!.onFocusGained()
        assertEquals(0.80f, mixer.activePlayersForTesting()["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.60f, mixer.activePlayersForTesting()["rain"]!!.appliedVolume, 0.001f)

        // Transient focus loss pauses all tracks, focus gain resumes all tracks
        focus.lastListener!!.onFocusLostTransient()
        assertFalse(mixer.snapshot.value.isPlaying)
        assertTrue(mixer.activePlayersForTesting().values.none { it.isPlaying })

        focus.lastListener!!.onFocusGained()
        assertTrue(mixer.snapshot.value.isPlaying)
        assertTrue(mixer.activePlayersForTesting().values.all { it.isPlaying })

        // Permanent loss pauses all tracks and does NOT auto-resume on later gain
        focus.lastListener!!.onFocusLostPermanent()
        assertFalse(mixer.snapshot.value.isPlaying)
    }

    @Test
    fun mixerPersistenceSerializerRoundTripsAndRestoresWithoutAutoPlay() {
        val original = listOf(
            com.luniva.audio.mixer.PersistedMixerTrack("hair_dryer", 0.70f, true),
            com.luniva.audio.mixer.PersistedMixerTrack("washing_machine", 0.35f, true),
            com.luniva.audio.mixer.PersistedMixerTrack("shower", 0.45f, false),
            com.luniva.audio.mixer.PersistedMixerTrack("forest", 0.25f, true),
            com.luniva.audio.mixer.PersistedMixerTrack("heartbeat", 0.15f, true)
        )

        val serialized = com.luniva.audio.mixer.MixerConfigSerializer.serialize(original)
        val parsed = com.luniva.audio.mixer.MixerConfigSerializer.parse(serialized)
        assertEquals(original, parsed)

        // Restore into a fresh mixer -> MUST NOT auto-start audio or allocate players yet
        val (freshMixer, createdPlayers, focus) = createTestMixer()
        freshMixer.restoreConfiguration(
            persistedTracks = parsed.map { Triple(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume) },
            enabledIds = parsed.filter { it.isEnabled }.map { it.soundId }.toSet(),
            masterVol = 0.75f,
            selectedId = "forest"
        )

        assertFalse("Fresh launch must NOT auto-start audio", freshMixer.snapshot.value.isPlaying)
        assertEquals(0, createdPlayers.size)
        assertEquals(0, focus.requestCount)
        assertEquals(5, freshMixer.snapshot.value.tracks.size)
        assertEquals(4, freshMixer.snapshot.value.activeTrackCount)
        assertEquals("forest", freshMixer.snapshot.value.selectedSoundId)
        assertEquals(0.75f, freshMixer.snapshot.value.masterVolume, 0.001f)

        // Once user taps Play -> ALL 4 enabled tracks start simultaneously!
        freshMixer.playAll()
        assertTrue(freshMixer.snapshot.value.isPlaying)
        assertEquals(4, freshMixer.activePlayersForTesting().size)
        assertTrue(freshMixer.activePlayersForTesting().values.all { it.isPlaying })
    }
}
