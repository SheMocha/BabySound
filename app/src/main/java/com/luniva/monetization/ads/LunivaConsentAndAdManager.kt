package com.luniva.monetization.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.luniva.monetization.config.MonetizationConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class ConsentAndAdsUiState(
    val isConsentFlowComplete: Boolean = false,
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val isMobileAdsInitialized: Boolean = false
)

/**
 * Coordinates Google User Messaging Platform (UMP) consent gathering and Google Mobile Ads SDK
 * initialization + strictly frequency-capped interstitials.
 *
 * - Requests UMP consent before initializing ads where legally required (EEA/UK/regulated regions).
 * - Respects non-personalized ad selections handled via UMP/TCF signals.
 * - Uses general-audience content rating (G) suitable for a family/parent baby sleep application.
 * - NEVER shows audio ads or interrupts active sleep audio or timer countdowns.
 */
class LunivaConsentAndAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val mobileAdsInitialized = AtomicBoolean(false)

    private val _state = MutableStateFlow(ConsentAndAdsUiState())
    val state: StateFlow<ConsentAndAdsUiState> = _state.asStateFlow()

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var isLoadingInterstitial: Boolean = false

    private var safeNavigationCount: Int = 0
    private var interstitialImpressionsThisSession: Int = 0
    private var lastInterstitialEpochMs: Long = 0L

    fun gatherConsentAndInitialize(activity: Activity, isPremium: Boolean) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "UMP consent form warning: ${formError.errorCode} ${formError.message}")
                    }
                    syncConsentStateAndMaybeInitAds(consentInfo, isPremium)
                }
            },
            { requestError ->
                Log.w(TAG, "UMP consent info update warning: ${requestError.errorCode} ${requestError.message}")
                syncConsentStateAndMaybeInitAds(consentInfo, isPremium)
            }
        )

        // If prior consent was already obtained in an earlier session, allow immediate ad init
        if (consentInfo.canRequestAds()) {
            syncConsentStateAndMaybeInitAds(consentInfo, isPremium)
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Log.w(TAG, "UMP privacy options form warning: ${formError.errorCode} ${formError.message}")
            }
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            _state.update {
                it.copy(
                    canRequestAds = consentInfo.canRequestAds(),
                    isPrivacyOptionsRequired = consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                )
            }
            onDismissed()
        }
    }

    private fun syncConsentStateAndMaybeInitAds(
        consentInfo: ConsentInformation,
        isPremium: Boolean
    ) {
        val canRequest = consentInfo.canRequestAds()
        val privacyRequired = consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        _state.update {
            it.copy(
                isConsentFlowComplete = true,
                canRequestAds = canRequest,
                isPrivacyOptionsRequired = privacyRequired
            )
        }

        if (canRequest && !isPremium) {
            initializeMobileAdsIfNeeded()
        }
    }

    private fun initializeMobileAdsIfNeeded() {
        if (!mobileAdsInitialized.compareAndSet(false, true)) return

        val requestConfig = RequestConfiguration.Builder()
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .build()
        MobileAds.setRequestConfiguration(requestConfig)

        MobileAds.initialize(appContext) {
            _state.update { it.copy(isMobileAdsInitialized = true) }
            preloadInterstitialIfEligible(isPremium = false)
        }
    }

    fun onEntitlementChanged(isPremium: Boolean) {
        if (isPremium) {
            // Immediately release any cached ad when user becomes Premium
            interstitialAd = null
        } else if (_state.value.canRequestAds) {
            initializeMobileAdsIfNeeded()
            preloadInterstitialIfEligible(isPremium = false)
        }
    }

    private fun preloadInterstitialIfEligible(isPremium: Boolean) {
        if (isPremium || !_state.value.canRequestAds || !_state.value.isMobileAdsInitialized) return
        if (interstitialAd != null || isLoadingInterstitial) return

        isLoadingInterstitial = true
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            MonetizationConfig.interstitialAdUnitId(),
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoadingInterstitial = false
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoadingInterstitial = false
                    interstitialAd = null
                    Log.d(TAG, "Interstitial ad failed to load: ${loadAdError.message}")
                }
            }
        )
    }

    /**
     * Records a non-player navigation transition and shows an interstitial ONLY if EVERY
     * bedtime-safety guard and frequency limit in [AdPlacementPolicy] passes.
     */
    fun recordSafeNavigationAndMaybeShowInterstitial(
        activity: Activity?,
        isPremium: Boolean,
        isAudioPlaying: Boolean,
        isTimerActive: Boolean
    ) {
        safeNavigationCount += 1

        val now = System.currentTimeMillis()
        val allowed = AdPlacementPolicy.canShowInterstitialAd(
            isPremium = isPremium,
            isAudioPlaying = isAudioPlaying,
            isTimerActive = isTimerActive,
            canRequestAds = _state.value.canRequestAds && _state.value.isMobileAdsInitialized,
            isNaturalNavigationBoundary = true,
            navigationCountSinceStart = safeNavigationCount,
            impressionsThisSession = interstitialImpressionsThisSession,
            lastImpressionEpochMs = lastInterstitialEpochMs,
            nowEpochMs = now
        )
        if (!allowed || activity == null) return

        val readyAd = interstitialAd
        if (readyAd == null) {
            preloadInterstitialIfEligible(isPremium = isPremium)
            return
        }

        interstitialAd = null
        readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                interstitialImpressionsThisSession += 1
                lastInterstitialEpochMs = System.currentTimeMillis()
            }

            override fun onAdDismissedFullScreenContent() {
                preloadInterstitialIfEligible(isPremium = isPremium)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadInterstitialIfEligible(isPremium = isPremium)
            }
        }
        readyAd.show(activity)
    }

    companion object {
        private const val TAG = "LunivaConsentAndAdMgr"
    }
}
