package com.luniva.monetization.ads

import com.luniva.monetization.config.MonetizationConfig

/**
 * Pure, strictly enforced advertisement placement and frequency policy for Luniva.
 *
 * Guarantees:
 * - Premium users NEVER see ads.
 * - Ads NEVER appear during active audio playback.
 * - Ads NEVER appear while a sleep timer countdown is running.
 * - Ads NEVER appear on the Main Sound Player or inside the Bottom Mini-Player.
 * - Ads NEVER appear before UMP consent permits ad requests.
 * - Interstitial ads strictly respect cooldown, navigation threshold, and session caps.
 */
object AdPlacementPolicy {

    fun canShowBannerAd(
        isPremium: Boolean,
        isAudioPlaying: Boolean,
        isTimerActive: Boolean,
        canRequestAds: Boolean,
        isPlayerOrMiniPlayer: Boolean
    ): Boolean {
        if (isPremium) return false
        if (isPlayerOrMiniPlayer) return false
        if (isAudioPlaying) return false
        if (isTimerActive) return false
        if (!canRequestAds) return false
        return true
    }

    fun canShowInterstitialAd(
        isPremium: Boolean,
        isAudioPlaying: Boolean,
        isTimerActive: Boolean,
        canRequestAds: Boolean,
        isNaturalNavigationBoundary: Boolean,
        navigationCountSinceStart: Int,
        impressionsThisSession: Int,
        lastImpressionEpochMs: Long,
        nowEpochMs: Long,
        minCooldownMs: Long = MonetizationConfig.INTERSTITIAL_MIN_COOLDOWN_MS,
        minNavigations: Int = MonetizationConfig.INTERSTITIAL_MIN_NAVIGATIONS,
        maxPerSession: Int = MonetizationConfig.INTERSTITIAL_MAX_PER_SESSION
    ): Boolean {
        if (isPremium) return false
        if (isAudioPlaying) return false
        if (isTimerActive) return false
        if (!canRequestAds) return false
        if (!isNaturalNavigationBoundary) return false
        if (navigationCountSinceStart < minNavigations) return false
        if (impressionsThisSession >= maxPerSession) return false
        if (lastImpressionEpochMs > 0L && (nowEpochMs - lastImpressionEpochMs) < minCooldownMs) {
            return false
        }
        return true
    }
}
