package com.luniva.monetization.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.luniva.monetization.config.MonetizationConfig

/**
 * Non-intrusive AdMob banner strictly gated by [AdPlacementPolicy].
 *
 * Renders NOTHING when:
 * - User has any active Premium entitlement
 * - Audio playback is active
 * - Sleep timer countdown is running
 * - UMP consent / MobileAds initialization is not yet ready
 * - Screen is Main Sound Player or inside Bottom Mini-Player
 */
@Composable
fun LunivaAdBanner(
    isPremium: Boolean,
    isAudioPlaying: Boolean,
    isTimerActive: Boolean,
    canRequestAds: Boolean,
    isMobileAdsInitialized: Boolean,
    modifier: Modifier = Modifier
) {
    val shouldRender = AdPlacementPolicy.canShowBannerAd(
        isPremium = isPremium,
        isAudioPlaying = isAudioPlaying,
        isTimerActive = isTimerActive,
        canRequestAds = canRequestAds && isMobileAdsInitialized,
        isPlayerOrMiniPlayer = false
    )
    if (!shouldRender) return

    val context = LocalContext.current
    val adView = remember(context) {
        AdView(context.applicationContext).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = MonetizationConfig.bannerAdUnitId()
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("luniva_ad_banner"),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = { adView })
    }
}
