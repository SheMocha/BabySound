package com.luniva.features.common

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luniva.LunivaAppContainer
import com.luniva.audio.player.LunivaAudioController
import com.luniva.audio.service.LunivaPlaybackStateHolder
import com.luniva.audio.service.PlaybackUiState
import com.luniva.core.utils.AppLanguage
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.data.preferences.UserPreferencesData
import com.luniva.data.repositories.SoundCatalogRepository
import com.luniva.monetization.ads.ConsentAndAdsUiState
import com.luniva.monetization.ads.LunivaConsentAndAdManager
import com.luniva.monetization.billing.BillingUiState
import com.luniva.monetization.billing.LunivaBillingManager
import com.luniva.monetization.billing.StoreProductUiModel
import com.luniva.monetization.entitlement.PremiumEntitlementManager
import com.luniva.monetization.entitlement.PremiumEntitlementState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LunivaUiState(
    val allSounds: List<SoundItem> = emptyList(),
    val recentSounds: List<SoundItem> = emptyList(),
    val favoriteSounds: List<SoundItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val quickPlaySound: SoundItem? = null,
    val activeSound: SoundItem? = null,
    val playback: PlaybackUiState = PlaybackUiState(),
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultTimerMinutes: Int = 30,
    val defaultVolume: Float = 0.70f,
    val timerFadeOutEnabled: Boolean = true,
    val entitlement: PremiumEntitlementState = PremiumEntitlementState(),
    val billing: BillingUiState = BillingUiState(),
    val ads: ConsentAndAdsUiState = ConsentAndAdsUiState()
) {
    val isPremium: Boolean
        get() = entitlement.isPremium
}

class LunivaViewModel(
    private val catalog: SoundCatalogRepository,
    private val preferences: LunivaPreferences,
    private val audioController: LunivaAudioController,
    private val entitlementManager: PremiumEntitlementManager,
    private val billingManager: LunivaBillingManager,
    private val consentAndAdManager: LunivaConsentAndAdManager
) : ViewModel() {

    val uiState: StateFlow<LunivaUiState> = combine(
        preferences.preferencesFlow,
        LunivaPlaybackStateHolder.state,
        entitlementManager.entitlementState,
        billingManager.billingState,
        consentAndAdManager.state
    ) { prefs: UserPreferencesData,
        playback: PlaybackUiState,
        entitlement: PremiumEntitlementState,
        billing: BillingUiState,
        ads: ConsentAndAdsUiState ->

        val all = catalog.allSounds
        val hasPremium = entitlement.isPremium
        val lastPlayed = catalog.getById(prefs.lastPlayedSoundId)
            ?.takeIf { it.isPlayableNow && !it.isLockedFor(hasPremium) }
        val quickPlay = lastPlayed ?: catalog.getDefaultSound()
        val recents = prefs.recentSoundIds
            .mapNotNull { catalog.getById(it) }
            .filter { it.isPlayableNow }
            .take(LunivaPreferences.MAX_RECENT_SOUNDS)
        val favorites = all.filter { prefs.favoriteSoundIds.contains(it.id) }
        val activeSound = catalog.getById(playback.currentSoundId)

        LunivaUiState(
            allSounds = all,
            recentSounds = recents,
            favoriteSounds = favorites,
            favoriteIds = prefs.favoriteSoundIds,
            quickPlaySound = quickPlay,
            activeSound = activeSound,
            playback = playback,
            language = prefs.language,
            defaultTimerMinutes = prefs.defaultTimerMinutes,
            defaultVolume = prefs.defaultVolume,
            timerFadeOutEnabled = prefs.timerFadeOutEnabled,
            entitlement = entitlement,
            billing = billing,
            ads = ads
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LunivaUiState(
            allSounds = catalog.allSounds,
            quickPlaySound = catalog.getDefaultSound()
        )
    )

    init {
        audioController.warmUpConnection()
        viewModelScope.launch {
            entitlementManager.entitlementState
                .map { it.isPremium }
                .distinctUntilChanged()
                .collect { isPremium ->
                    consentAndAdManager.onEntitlementChanged(isPremium)
                }
        }
    }

    fun getSoundById(soundId: String?): SoundItem? = catalog.getById(soundId)

    fun getDefaultSound(): SoundItem = catalog.getDefaultSound()

    fun isSoundLocked(sound: SoundItem): Boolean = sound.isLockedFor(uiState.value.isPremium)

    fun getNextSound(currentSoundId: String?): SoundItem =
        catalog.getNextSound(currentSoundId, hasPremium = uiState.value.isPremium)

    fun getPreviousSound(currentSoundId: String?): SoundItem =
        catalog.getPreviousSound(currentSoundId, hasPremium = uiState.value.isPremium)

    fun getFirstSoundInCategory(category: SoundCategory): SoundItem? =
        catalog.getFirstInCategory(category, hasPremium = uiState.value.isPremium)

    fun playSound(sound: SoundItem) {
        if (!sound.isPlayableNow || isSoundLocked(sound)) return
        audioController.playSound(sound)
        viewModelScope.launch {
            preferences.recordSoundPlayed(sound.id)
        }
    }

    fun startHomeQuickPlay(): SoundItem {
        val state = uiState.value
        val activeUnlocked = state.activeSound?.takeIf { !it.isLockedFor(state.isPremium) }
        val quickUnlocked = state.quickPlaySound?.takeIf { !it.isLockedFor(state.isPremium) }
        val target = activeUnlocked ?: quickUnlocked ?: catalog.getDefaultSound()
        if (!state.playback.isPlaying || state.activeSound?.id != target.id) {
            audioController.playSound(target)
        }
        viewModelScope.launch {
            preferences.recordSoundPlayed(target.id)
        }
        return target
    }

    fun togglePlayPauseFor(sound: SoundItem) {
        if (!sound.isPlayableNow || isSoundLocked(sound)) return
        val current = uiState.value.playback
        if (current.currentSoundId == sound.id && current.hasActiveSession) {
            audioController.togglePlayPause(sound)
        } else {
            playSound(sound)
        }
    }

    fun toggleCurrentPlayPause() {
        val fallback = uiState.value.activeSound ?: uiState.value.quickPlaySound ?: catalog.getDefaultSound()
        audioController.togglePlayPause(fallback)
    }

    fun stopPlayback() {
        audioController.stop()
    }

    fun setLiveVolume(volume: Float) {
        audioController.setVolume(volume)
    }

    fun setDefaultVolume(volume: Float) {
        audioController.setVolume(volume)
        viewModelScope.launch {
            preferences.setDefaultVolume(volume)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(language)
        }
    }

    fun setDefaultTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setDefaultTimerMinutes(minutes)
        }
    }

    fun startTimer(minutes: Int) {
        val fadeEnabled = uiState.value.timerFadeOutEnabled
        audioController.startTimer(minutes, fadeEnabled)
    }

    fun cancelTimer() {
        audioController.cancelTimer()
    }

    fun setTimerFadeOutEnabled(enabled: Boolean) {
        audioController.setFadeOutEnabled(enabled)
        viewModelScope.launch {
            preferences.setTimerFadeOutEnabled(enabled)
        }
    }

    fun toggleFavorite(soundId: String) {
        viewModelScope.launch {
            preferences.toggleFavorite(soundId)
        }
    }

    // ==================== Phase 3: Billing & Ads Actions ====================

    fun launchPurchase(activity: Activity, product: StoreProductUiModel) {
        billingManager.launchPurchaseFlow(activity, product)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
    }

    fun retryLoadProducts() {
        billingManager.refreshProductsAndEntitlements()
    }

    fun clearBillingStatusMessage() {
        billingManager.clearStatusMessage()
    }

    fun showPrivacyOptionsForm(activity: Activity) {
        consentAndAdManager.showPrivacyOptionsForm(activity)
    }

    fun onSafeNavigationBoundary(activity: Activity?) {
        val state = uiState.value
        consentAndAdManager.recordSafeNavigationAndMaybeShowInterstitial(
            activity = activity,
            isPremium = state.isPremium,
            isAudioPlaying = state.playback.isPlaying,
            isTimerActive = state.playback.timerState.isActive
        )
    }

    companion object {
        fun factory(container: LunivaAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LunivaViewModel(
                        catalog = container.catalogRepository,
                        preferences = container.preferences,
                        audioController = container.audioController,
                        entitlementManager = container.entitlementManager,
                        billingManager = container.billingManager,
                        consentAndAdManager = container.consentAndAdManager
                    ) as T
                }
            }
    }
}
