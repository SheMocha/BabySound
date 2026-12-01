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
    fun miniPlayerComponentContainsNoSeekingSliderFakeCastOrAds() {
        val miniPlayerFile = File("src/main/java/com/luniva/features/common/LunivaMiniPlayer.kt")
        assertTrue("LunivaMiniPlayer.kt must exist", miniPlayerFile.exists())
        val content = miniPlayerFile.readText()
        assertTrue("Mini-player must NOT use interactive Slider (no fake seeking)", !content.contains("Slider("))
        assertTrue("Mini-player must NOT render a fake Cast icon", !content.contains("Icons.Rounded.Cast") && !content.contains("Icons.Outlined.Cast") && !content.contains("Icons.Filled.Cast"))
        assertTrue("Mini-player must NOT contain AdBanner", !content.contains("LunivaAdBanner"))
        assertTrue("Mini-player must NOT contain AdView", !content.contains("AdView"))
        assertTrue("Mini-player must render 15/30/60 timer shortcuts", content.contains("StopwatchTimerShortcutButton"))
        assertTrue("Mini-player must render honest non-seeking progress bar", content.contains("MiniPlayerProgressRow"))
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

    // ==================== Mix Studio & Custom Mix Verification (Tests A–J) ====================

    private class InMemoryCustomMixDao : com.luniva.data.database.CustomMixDao {
        private val table = linkedMapOf<String, com.luniva.data.database.CustomMixEntity>()
        private val flow = kotlinx.coroutines.flow.MutableStateFlow<List<com.luniva.data.database.CustomMixEntity>>(emptyList())

        private fun publish() {
            flow.value = table.values.sortedByDescending { it.lastModifiedAtEpochMs }
        }

        override fun observeAll(): kotlinx.coroutines.flow.Flow<List<com.luniva.data.database.CustomMixEntity>> = flow

        override suspend fun getById(id: String): com.luniva.data.database.CustomMixEntity? = table[id]

        override suspend fun upsert(entity: com.luniva.data.database.CustomMixEntity) {
            table[entity.id] = entity
            publish()
        }

        override suspend fun deleteById(id: String) {
            table.remove(id)
            publish()
        }

        fun snapshotRows(): List<com.luniva.data.database.CustomMixEntity> = table.values.toList()
    }

    @Test
    fun mixStudioTestA_allSixReadyMixesUseVerifiedAudioFilesAndLoadAtomicallyWithExactVolumes() {
        val presets = com.luniva.data.mix.PresetMixCatalog.allPresets
        assertEquals(6, presets.size)

        // Verify EVERY track across all 6 presets maps to an actual existing .wav file in assets/sounds/
        val soundsDir = File("src/main/assets/sounds")
        presets.forEach { preset ->
            assertTrue("Preset ${preset.id} must have >= 2 tracks", preset.tracks.size >= 2)
            preset.tracks.forEach { track ->
                val wav = File(soundsDir, "${track.soundId}.wav")
                assertTrue("Preset ${preset.id} references missing file ${track.soundId}.wav", wav.exists())
                assertTrue("Preset ${preset.id} volume must be in 0..1", track.volume in 0f..1f)
            }
        }

        // Load "Deep Sleep" preset into MultiTrackAudioMixer and verify exact simultaneous playback & volumes
        val (mixer, _, focus) = createTestMixer()
        mixer.setMasterVolume(1.0f)
        val deepSleep = com.luniva.data.mix.PresetMixCatalog.getById("preset_deep_sleep")!!
        mixer.loadMix(
            tracks = deepSleep.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = deepSleep.id,
            mixName = null,
            isPreset = true,
            presetSourceId = deepSleep.id,
            startImmediately = true
        )

        val snap = mixer.snapshot.value
        val players = mixer.activePlayersForTesting()
        assertTrue(snap.isPlaying)
        assertTrue(snap.activeMixIsPreset)
        assertEquals("preset_deep_sleep", snap.activeMixId)
        assertFalse(snap.isMixModified)
        assertEquals(3, players.size)
        assertEquals(1, focus.requestCount)
        assertEquals(0.55f, players["white_noise"]!!.appliedVolume, 0.001f)
        assertEquals(0.30f, players["rain"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, players["heartbeat"]!!.appliedVolume, 0.001f)
        assertTrue(players.values.all { it.isPlaying })
    }

    @Test
    fun mixStudioTestB_adjustingOneTrackAfterLoadingPresetLeavesOtherTracksUnchanged() {
        val (mixer, _, _) = createTestMixer()
        mixer.setMasterVolume(1.0f)
        val cozyNight = com.luniva.data.mix.PresetMixCatalog.getById("preset_cozy_night")!!

        mixer.loadMix(
            tracks = cozyNight.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = cozyNight.id,
            mixName = null,
            isPreset = true,
            presetSourceId = cozyNight.id,
            startImmediately = true
        )

        // Adjust ONLY rain volume from 45% to 82%
        mixer.setTrackVolume("rain", 0.82f)

        val players = mixer.activePlayersForTesting()
        assertEquals(0.82f, players["rain"]!!.appliedVolume, 0.001f)
        assertEquals(0.20f, players["wind"]!!.appliedVolume, 0.001f)
        assertEquals(0.20f, players["forest"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, players["heartbeat"]!!.appliedVolume, 0.001f)
    }

    @Test
    fun mixStudioTestCAndD_createFiveSoundCustomMixPersistsAcrossRestartRoundTrip() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryCustomMixDao()
        var clockMs = 1_700_000_000_000L
        val repo1 = com.luniva.data.mix.CustomMixRepository(
            dao = dao,
            clock = { clockMs },
            idGenerator = { "mix_kayra_1" }
        )

        // Test C: Create a 5-sound custom mix ("Kayra Sleep")
        val fiveTracks = listOf(
            com.luniva.data.mix.MixTrackVolume("hair_dryer", 0.70f),
            com.luniva.data.mix.MixTrackVolume("washing_machine", 0.35f),
            com.luniva.data.mix.MixTrackVolume("shower", 0.45f),
            com.luniva.data.mix.MixTrackVolume("forest", 0.25f),
            com.luniva.data.mix.MixTrackVolume("heartbeat", 0.15f)
        )
        val created = repo1.createMix(
            name = "Kayra Sleep",
            tracks = fiveTracks,
            timerDurationMinutes = 45
        )

        assertEquals("mix_kayra_1", created.id)
        assertEquals("Kayra Sleep", created.name)
        assertEquals(5, created.tracks.size)
        assertEquals(45, created.timerDurationMinutes)

        // Test D: Simulate full app restart by recreating a fresh repository over persisted Room entity rows
        val persistedRows = dao.snapshotRows()
        assertEquals(1, persistedRows.size)
        val freshDao = InMemoryCustomMixDao()
        persistedRows.forEach { freshDao.upsert(it) }
        val repoAfterRestart = com.luniva.data.mix.CustomMixRepository(dao = freshDao)

        val restored = repoAfterRestart.getMixById("mix_kayra_1")
        assertTrue("Saved mix must exist after restart", restored != null)
        assertEquals("Kayra Sleep", restored!!.name)
        assertEquals(45, restored.timerDurationMinutes)
        assertEquals(5, restored.tracks.size)
        assertEquals(0.70f, restored.tracks[0].volume, 0.001f)
        assertEquals("hair_dryer", restored.tracks[0].soundId)
        assertEquals(0.35f, restored.tracks[1].volume, 0.001f)
        assertEquals("washing_machine", restored.tracks[1].soundId)
        assertEquals(0.45f, restored.tracks[2].volume, 0.001f)
        assertEquals("shower", restored.tracks[2].soundId)
        assertEquals(0.25f, restored.tracks[3].volume, 0.001f)
        assertEquals("forest", restored.tracks[3].soundId)
        assertEquals(0.15f, restored.tracks[4].volume, 0.001f)
        assertEquals("heartbeat", restored.tracks[4].soundId)
    }

    @Test
    fun mixStudioTestE_replayingSavedCustomMixRestoresExactFiveTracksAndVolumes() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryCustomMixDao()
        val repo = com.luniva.data.mix.CustomMixRepository(dao = dao, idGenerator = { "mix_replay_5" })
        val saved = repo.createMix(
            name = "Bedtime Blend",
            tracks = listOf(
                com.luniva.data.mix.MixTrackVolume("hair_dryer", 0.70f),
                com.luniva.data.mix.MixTrackVolume("washing_machine", 0.35f),
                com.luniva.data.mix.MixTrackVolume("shower", 0.45f),
                com.luniva.data.mix.MixTrackVolume("forest", 0.25f),
                com.luniva.data.mix.MixTrackVolume("heartbeat", 0.15f)
            )
        )

        val (mixer, _, _) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        mixer.loadMix(
            tracks = saved.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = saved.id,
            mixName = saved.name,
            isPreset = false,
            presetSourceId = saved.presetSourceId,
            startImmediately = true
        )

        val snap = mixer.snapshot.value
        val players = mixer.activePlayersForTesting()
        assertTrue(snap.isPlaying)
        assertFalse(snap.activeMixIsPreset)
        assertEquals("Bedtime Blend", snap.activeMixName)
        assertEquals(5, players.size)
        assertTrue(players.values.all { it.isPlaying })
        assertEquals(0.70f, players["hair_dryer"]!!.appliedVolume, 0.001f)
        assertEquals(0.35f, players["washing_machine"]!!.appliedVolume, 0.001f)
        assertEquals(0.45f, players["shower"]!!.appliedVolume, 0.001f)
        assertEquals(0.25f, players["forest"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, players["heartbeat"]!!.appliedVolume, 0.001f)
    }

    @Test
    fun mixStudioTestF_editSavedMixUpdatesInPlaceWhileSaveAsNewCreatesIndependentMix() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryCustomMixDao()
        var now = 1_700_000_000_000L
        var seq = 0
        val repo = com.luniva.data.mix.CustomMixRepository(
            dao = dao,
            clock = { now },
            idGenerator = { "mix_${++seq}" }
        )

        val original = repo.createMix(
            name = "Night Calm",
            tracks = listOf(
                com.luniva.data.mix.MixTrackVolume("rain", 0.50f),
                com.luniva.data.mix.MixTrackVolume("wind", 0.25f)
            ),
            timerDurationMinutes = 30
        )

        // 1. Save Changes -> updates existing mix ID in place & refreshes lastModifiedAt
        now += 60_000L
        val updated = repo.updateMix(
            existingId = original.id,
            name = "Night Calm v2",
            tracks = listOf(
                com.luniva.data.mix.MixTrackVolume("rain", 0.65f),
                com.luniva.data.mix.MixTrackVolume("heartbeat", 0.20f),
                com.luniva.data.mix.MixTrackVolume("forest", 0.30f)
            ),
            timerDurationMinutes = 60
        )!!

        assertEquals(original.id, updated.id)
        assertEquals(original.createdAtEpochMs, updated.createdAtEpochMs)
        assertTrue(updated.lastModifiedAtEpochMs > original.lastModifiedAtEpochMs)
        assertEquals("Night Calm v2", updated.name)
        assertEquals(3, updated.tracks.size)
        assertEquals(60, updated.timerDurationMinutes)

        // 2. Save as New Mix -> creates separate UUID record, leaving updated original untouched
        now += 60_000L
        val savedAsNew = repo.createMix(
            name = "Night Calm Deep",
            tracks = listOf(com.luniva.data.mix.MixTrackVolume("white_noise", 0.80f)),
            timerDurationMinutes = 90
        )

        assertTrue(savedAsNew.id != updated.id)
        assertEquals(2, dao.snapshotRows().size)
        assertEquals("Night Calm v2", repo.getMixById(updated.id)!!.name)
        assertEquals("Night Calm Deep", repo.getMixById(savedAsNew.id)!!.name)
    }

    @Test
    fun mixStudioTestG_duplicateAndRenameLeavesOriginalMixUnchanged() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryCustomMixDao()
        var seq = 0
        val repo = com.luniva.data.mix.CustomMixRepository(
            dao = dao,
            idGenerator = { "mix_${++seq}" }
        )

        val original = repo.createMix(
            name = "Kayra Sleep",
            tracks = listOf(
                com.luniva.data.mix.MixTrackVolume("rain", 0.45f),
                com.luniva.data.mix.MixTrackVolume("heartbeat", 0.25f)
            ),
            timerDurationMinutes = 30
        )

        val duplicate = repo.duplicateMix(original.id, "Kayra Sleep (Copy)")!!
        assertTrue(duplicate.id != original.id)
        assertEquals("Kayra Sleep (Copy)", duplicate.name)
        assertEquals(original.tracks, duplicate.tracks)

        val renamedDuplicate = repo.renameMix(duplicate.id, "Kayra Nap")!!
        assertEquals("Kayra Nap", renamedDuplicate.name)

        // Original remains 100% untouched
        val reloadedOriginal = repo.getMixById(original.id)!!
        assertEquals("Kayra Sleep", reloadedOriginal.name)
        assertEquals(original.tracks, reloadedOriginal.tracks)
        assertEquals(2, dao.snapshotRows().size)
    }

    @Test
    fun mixStudioTestH_deleteSpecificCustomMixLeavesOtherMixesIntact() = kotlinx.coroutines.runBlocking {
        val dao = InMemoryCustomMixDao()
        var seq = 0
        val repo = com.luniva.data.mix.CustomMixRepository(
            dao = dao,
            idGenerator = { "mix_${++seq}" }
        )

        val mixA = repo.createMix("Mix A", listOf(com.luniva.data.mix.MixTrackVolume("rain", 0.5f)))
        val mixB = repo.createMix("Mix B", listOf(com.luniva.data.mix.MixTrackVolume("forest", 0.4f)))
        val mixC = repo.createMix("Mix C", listOf(com.luniva.data.mix.MixTrackVolume("wind", 0.3f)))

        repo.deleteMix(mixB.id)

        assertEquals(2, dao.snapshotRows().size)
        assertTrue(repo.getMixById(mixB.id) == null)
        assertEquals("Mix A", repo.getMixById(mixA.id)!!.name)
        assertEquals("Mix C", repo.getMixById(mixC.id)!!.name)
    }

    @Test
    fun mixStudioTestI_modifyingReadyMixMarksModifiedWithoutAlteringBuiltInPreset() = kotlinx.coroutines.runBlocking {
        val (mixer, _, _) = createTestMixer()
        val presetBefore = com.luniva.data.mix.PresetMixCatalog.getById("preset_mothers_womb")!!
        val originalVolumesSnapshot = presetBefore.tracks.map { it.copy() }

        mixer.loadMix(
            tracks = presetBefore.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = presetBefore.id,
            mixName = null,
            isPreset = true,
            presetSourceId = presetBefore.id,
            startImmediately = true
        )
        assertFalse(mixer.snapshot.value.isMixModified)

        // Modify volume and add another sound -> marks mix modified, NEVER alters PresetMixCatalog
        mixer.setTrackVolume("womb_sound", 0.85f)
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.30f)

        assertTrue(mixer.snapshot.value.isMixModified)
        assertTrue(mixer.snapshot.value.activeMixIsPreset)
        assertEquals(originalVolumesSnapshot, com.luniva.data.mix.PresetMixCatalog.getById("preset_mothers_womb")!!.tracks)

        // Save customized preset as a new CustomMix recording presetSourceId
        val dao = InMemoryCustomMixDao()
        val repo = com.luniva.data.mix.CustomMixRepository(dao = dao, idGenerator = { "mix_from_womb" })
        val savedCustom = repo.createMix(
            name = "My Womb Blend",
            tracks = mixer.snapshot.value.tracks.map { com.luniva.data.mix.MixTrackVolume(it.soundId, it.volume) },
            presetSourceId = presetBefore.id
        )
        assertEquals("preset_mothers_womb", savedCustom.presetSourceId)
        assertEquals(4, savedCustom.tracks.size)
        assertEquals(originalVolumesSnapshot, com.luniva.data.mix.PresetMixCatalog.getById("preset_mothers_womb")!!.tracks)
    }

    @Test
    fun mixStudioTestJ_switchingBetweenPresetsReleasesAllPreviousPlayersWithZeroDuplicates() {
        val (mixer, createdPlayers, _) = createTestMixer()
        mixer.setMasterVolume(1.0f)

        // Load Preset 1: Deep Sleep (white_noise, rain, heartbeat)
        val preset1 = com.luniva.data.mix.PresetMixCatalog.getById("preset_deep_sleep")!!
        mixer.loadMix(
            tracks = preset1.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = preset1.id,
            mixName = null,
            isPreset = true,
            presetSourceId = preset1.id,
            startImmediately = true
        )

        val preset1Players = createdPlayers.toList()
        assertEquals(3, preset1Players.size)
        assertTrue(preset1Players.all { it.isPlaying && !it.isReleased })

        // Switch immediately to Preset 2: Nature Dream (ocean_waves, forest, birds, wind)
        val preset2 = com.luniva.data.mix.PresetMixCatalog.getById("preset_nature_dream")!!
        mixer.loadMix(
            tracks = preset2.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = preset2.id,
            mixName = null,
            isPreset = true,
            presetSourceId = preset2.id,
            startImmediately = true
        )

        // EVERY single player from Preset 1 MUST be stopped & released!
        assertTrue("All Preset 1 players must be released", preset1Players.all { it.isReleased && !it.isPlaying })

        // ONLY Preset 2's 4 tracks exist and are playing with exact volumes & zero duplicates!
        val activeNow = mixer.activePlayersForTesting()
        assertEquals(4, activeNow.size)
        assertEquals(setOf("ocean_waves", "forest", "birds", "wind"), activeNow.keys)
        assertTrue(activeNow.values.all { it.isPlaying && !it.isReleased })
        assertEquals(0.40f, activeNow["ocean_waves"]!!.appliedVolume, 0.001f)
        assertEquals(0.30f, activeNow["forest"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, activeNow["birds"]!!.appliedVolume, 0.001f)
        assertEquals(0.15f, activeNow["wind"]!!.appliedVolume, 0.001f)
        assertEquals("preset_nature_dream", mixer.snapshot.value.activeMixId)
        assertFalse(mixer.snapshot.value.isMixModified)
    }

    // ==================== Bottom Mini-Player Redesign Verification (Tests 1–10) ====================

    @Test
    fun miniPlayerTest1_singleSoundResolvesSingleSoundDisplayModeAndPlaysCleanly() {
        val (mixer, _, _) = createTestMixer()
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.70f)

        val snap = mixer.snapshot.value
        assertEquals(1, snap.activeTrackCount)
        assertTrue(snap.isPlaying)
        assertEquals(
            com.luniva.features.common.MiniPlayerDisplayMode.SINGLE_SOUND,
            com.luniva.features.common.MiniPlayerStateMapper.resolveDisplayMode(
                activeTrackCount = snap.activeTrackCount,
                hasPresetMatch = false,
                customMixName = snap.activeMixName
            )
        )
    }

    @Test
    fun miniPlayerTest2_multipleSimultaneousAdHocSoundsNeverMasqueradeAsSingleSound() {
        val (mixer, _, _) = createTestMixer()
        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.35f)
        mixer.addOrActivateTrack("heartbeat", "asset:///sounds/heartbeat.wav", initialVolume = 0.20f)

        val snap = mixer.snapshot.value
        assertEquals(3, snap.activeTrackCount)
        assertEquals(
            com.luniva.features.common.MiniPlayerDisplayMode.AD_HOC_CUSTOM_MIX,
            com.luniva.features.common.MiniPlayerStateMapper.resolveDisplayMode(
                activeTrackCount = snap.activeTrackCount,
                hasPresetMatch = false,
                customMixName = null
            )
        )
    }

    @Test
    fun miniPlayerTest3_savedCustomMixResolvesSavedCustomMixDisplayMode() {
        val (mixer, _, _) = createTestMixer()
        mixer.loadMix(
            tracks = listOf(
                com.luniva.audio.mixer.MixerTrackLoadSpec("rain", "asset:///sounds/rain.wav", 0.50f),
                com.luniva.audio.mixer.MixerTrackLoadSpec("heartbeat", "asset:///sounds/heartbeat.wav", 0.25f)
            ),
            mixId = "mix_kayra",
            mixName = "Kayra Sleep",
            isPreset = false,
            presetSourceId = null,
            startImmediately = true
        )

        val snap = mixer.snapshot.value
        assertEquals("Kayra Sleep", snap.activeMixName)
        assertEquals(
            com.luniva.features.common.MiniPlayerDisplayMode.SAVED_CUSTOM_MIX,
            com.luniva.features.common.MiniPlayerStateMapper.resolveDisplayMode(
                activeTrackCount = snap.activeTrackCount,
                hasPresetMatch = false,
                customMixName = snap.activeMixName
            )
        )
    }

    @Test
    fun miniPlayerTest4_readyMadePresetResolvesPresetMixDisplayMode() {
        val (mixer, _, _) = createTestMixer()
        val preset = com.luniva.data.mix.PresetMixCatalog.getById("preset_deep_sleep")!!
        mixer.loadMix(
            tracks = preset.tracks.map {
                com.luniva.audio.mixer.MixerTrackLoadSpec(it.soundId, "asset:///sounds/${it.soundId}.wav", it.volume)
            },
            mixId = preset.id,
            mixName = null,
            isPreset = true,
            presetSourceId = preset.id,
            startImmediately = true
        )

        val snap = mixer.snapshot.value
        assertTrue(snap.activeMixIsPreset)
        assertEquals(
            com.luniva.features.common.MiniPlayerDisplayMode.PRESET_MIX,
            com.luniva.features.common.MiniPlayerStateMapper.resolveDisplayMode(
                activeTrackCount = snap.activeTrackCount,
                hasPresetMatch = com.luniva.data.mix.PresetMixCatalog.getById(snap.activeMixId) != null,
                customMixName = snap.activeMixName
            )
        )
    }

    @Test
    fun miniPlayerTest5_timerShortcutsHighlightAndFollowToggleOrReplaceRule() {
        assertEquals(listOf(15, 30, 60), com.luniva.features.common.MiniPlayerStateMapper.TIMER_SHORTCUT_MINUTES)

        // No timer active -> nothing highlighted
        assertEquals(
            null,
            com.luniva.features.common.MiniPlayerStateMapper.resolveHighlightedTimerShortcut(SleepTimerState())
        )

        // 15, 30, 60 active -> exact matching shortcut highlighted
        listOf(15, 30, 60).forEach { minutes ->
            val state = SleepTimerState(
                isActive = true,
                totalDurationMs = minutes * 60_000L,
                remainingMs = minutes * 60_000L - 10_000L
            )
            assertEquals(minutes, state.totalDurationMinutes)
            assertEquals(
                minutes,
                com.luniva.features.common.MiniPlayerStateMapper.resolveHighlightedTimerShortcut(state)
            )
        }

        // Custom non-shortcut duration (45 min) -> none of 15/30/60 falsely highlighted
        val custom45 = SleepTimerState(isActive = true, totalDurationMs = 45 * 60_000L, remainingMs = 44 * 60_000L)
        assertEquals(45, custom45.totalDurationMinutes)
        assertEquals(
            null,
            com.luniva.features.common.MiniPlayerStateMapper.resolveHighlightedTimerShortcut(custom45)
        )

        // Verify finite timer progress model values (elapsed + remaining + exact non-seeking fraction)
        val timer30At25Pct = SleepTimerState(
            isActive = true,
            totalDurationMs = 30 * 60_000L, // 30:00
            remainingMs = 22 * 60_000L + 30_000L // 22:30 remaining -> 07:30 elapsed (25%)
        )
        val progress = com.luniva.features.common.MiniPlayerStateMapper.resolveProgress(
            sessionElapsedMs = 0L,
            timerState = timer30At25Pct
        )
        assertTrue(progress.hasFiniteDuration)
        assertFalse(progress.isSeekable)
        assertEquals("07:30", progress.leftElapsedLabel)
        assertEquals("-22:30", progress.rightLabel)
        assertEquals(0.25f, progress.progressFraction!!, 0.001f)
    }

    @Test
    fun miniPlayerTest6_timerExpirationStopsAllActiveTracksAndResetsSessionClock() {
        var nowMs = 10_000L
        val sessionClock = com.luniva.audio.timer.PlaybackSessionClock(elapsedRealtimeProvider = { nowMs })
        val (mixer, createdPlayers, focus) = createTestMixer()

        mixer.addOrActivateTrack("hair_dryer", "asset:///sounds/hair_dryer.wav", initialVolume = 0.70f)
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.40f)
        sessionClock.onPlayingChanged(true)

        nowMs += 900_000L // 15 minutes elapsed
        assertEquals(900_000L, sessionClock.currentElapsedMs())

        // Timer expires: stops all simultaneous tracks and resets session clock
        mixer.stopAllAndReleasePlayers(clearTracks = false)
        sessionClock.reset()

        assertFalse(mixer.snapshot.value.isPlaying)
        assertTrue(mixer.activePlayersForTesting().isEmpty())
        assertTrue(createdPlayers.all { it.isReleased })
        assertEquals(1, focus.abandonCount)
        assertEquals(0L, sessionClock.currentElapsedMs())
        assertFalse(sessionClock.isRunning)
    }

    @Test
    fun miniPlayerTest7And8_pauseAndResumeAccumulateOnlyPlayingTimeAcrossNavigationWithoutDrift() {
        var nowMs = 1_000L
        val clock = com.luniva.audio.timer.PlaybackSessionClock(elapsedRealtimeProvider = { nowMs })
        val (mixer, _, _) = createTestMixer()

        // Play 2 tracks for 45 seconds (navigating between screens does not disturb mixer or clock)
        mixer.addOrActivateTrack("rain", "asset:///sounds/rain.wav", initialVolume = 0.50f)
        mixer.addOrActivateTrack("forest", "asset:///sounds/forest.wav", initialVolume = 0.30f)
        clock.onPlayingChanged(true)

        nowMs += 45_000L
        assertEquals(45_000L, clock.currentElapsedMs())
        assertEquals(2, mixer.activePlayersForTesting().size)

        // Pause for 5 full minutes -> elapsed time MUST freeze at 45s
        mixer.pauseAll()
        clock.onPlayingChanged(false)
        nowMs += 300_000L
        assertFalse(mixer.snapshot.value.isPlaying)
        assertEquals(45_000L, clock.currentElapsedMs())

        // Resume for 30 more seconds -> total elapsed = 75s (01:15), zero drift
        mixer.playAll()
        clock.onPlayingChanged(true)
        nowMs += 30_000L
        assertTrue(mixer.snapshot.value.isPlaying)
        assertEquals(75_000L, clock.currentElapsedMs())
        assertEquals("01:15", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(clock.currentElapsedMs()))
    }

    @Test
    fun miniPlayerTest9_timeFormatterFormatsSecondsMinutesAndHoursCleanly() {
        assertEquals("00:00", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(0L))
        assertEquals("00:00", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(-5000L))
        assertEquals("00:09", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(9_000L))
        assertEquals("04:35", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(275_000L))
        assertEquals("59:59", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(3_599_000L))
        assertEquals("1:00:00", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(3_600_000L))
        assertEquals("1:05:09", com.luniva.audio.timer.PlaybackTimeFormatter.formatDuration(3_909_000L))
    }

    @Test
    fun miniPlayerTest10_infiniteLoopingModeShowsRealElapsedAndInfinityWithZeroFakeTotalDuration() {
        val progress = com.luniva.features.common.MiniPlayerStateMapper.resolveProgress(
            sessionElapsedMs = 275_000L, // 04:35 real elapsed time
            timerState = SleepTimerState(isActive = false)
        )

        assertFalse("Infinite loop must NEVER pretend to have a finite total duration", progress.hasFiniteDuration)
        assertFalse("Progress bar must NEVER be seekable", progress.isSeekable)
        assertEquals("04:35", progress.leftElapsedLabel)
        assertEquals("∞", progress.rightLabel)
        assertEquals("Infinite loop must have null finite progress fraction", null, progress.progressFraction)
    }
}
