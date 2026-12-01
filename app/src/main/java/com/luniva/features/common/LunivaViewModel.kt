package com.luniva.features.common

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luniva.LunivaAppContainer
import com.luniva.audio.mixer.MultiTrackAudioMixer
import com.luniva.audio.player.LunivaAudioController
import com.luniva.audio.service.LunivaPlaybackStateHolder
import com.luniva.audio.service.PlaybackUiState
import com.luniva.core.utils.AppLanguage
import com.luniva.data.mix.CustomMix
import com.luniva.data.mix.CustomMixRepository
import com.luniva.data.mix.MixTrackVolume
import com.luniva.data.mix.PresetMix
import com.luniva.data.mix.PresetMixCatalog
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

/**
 * UI representation of a single track loaded into the multi-sound mixer.
 */
data class MixerTrackUiModel(
    val sound: SoundItem,
    val volume: Float,
    val isEnabled: Boolean,
    val isActuallyPlaying: Boolean
)

data class LunivaUiState(
    val allSounds: List<SoundItem> = emptyList(),
    val recentSounds: List<SoundItem> = emptyList(),
    val favoriteSounds: List<SoundItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val mixerTracks: List<MixerTrackUiModel> = emptyList(),
    val presetMixes: List<PresetMix> = PresetMixCatalog.allPresets,
    val customMixes: List<CustomMix> = emptyList(),
    val quickPlaySound: SoundItem? = null,
    val activeSound: SoundItem? = null,
    val playback: PlaybackUiState = PlaybackUiState(),
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultTimerMinutes: Int = 30,
    val defaultVolume: Float = MultiTrackAudioMixer.DEFAULT_MASTER_VOLUME,
    val timerFadeOutEnabled: Boolean = true,
    val entitlement: PremiumEntitlementState = PremiumEntitlementState(),
    val billing: BillingUiState = BillingUiState(),
    val ads: ConsentAndAdsUiState = ConsentAndAdsUiState()
) {
    val isPremium: Boolean
        get() = entitlement.isPremium

    val activeTrackCount: Int
        get() = mixerTracks.count { it.isEnabled }

    val enabledTrackIds: Set<String>
        get() = mixerTracks.asSequence().filter { it.isEnabled }.map { it.sound.id }.toSet()

    val canAddMoreTracks: Boolean
        get() = mixerTracks.size < MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS

    val activePreset: PresetMix?
        get() = if (playback.activeMixIsPreset) {
            PresetMixCatalog.getById(playback.activeMixId)
        } else {
            null
        }

    val activeCustomMix: CustomMix?
        get() = if (!playback.activeMixIsPreset && playback.activeMixId != null) {
            customMixes.firstOrNull { it.id == playback.activeMixId }
        } else {
            null
        }
}

class LunivaViewModel(
    private val catalog: SoundCatalogRepository,
    private val preferences: LunivaPreferences,
    private val customMixRepository: CustomMixRepository,
    private val audioController: LunivaAudioController,
    private val entitlementManager: PremiumEntitlementManager,
    private val billingManager: LunivaBillingManager,
    private val consentAndAdManager: LunivaConsentAndAdManager
) : ViewModel() {

    private val preferencesAndMixesFlow = combine(
        preferences.preferencesFlow,
        customMixRepository.customMixes
    ) { prefs: UserPreferencesData, customMixes: List<CustomMix> ->
        prefs to customMixes
    }

    val uiState: StateFlow<LunivaUiState> = combine(
        preferencesAndMixesFlow,
        LunivaPlaybackStateHolder.state,
        entitlementManager.entitlementState,
        billingManager.billingState,
        consentAndAdManager.state
    ) { prefsAndMixes: Pair<UserPreferencesData, List<CustomMix>>,
        playback: PlaybackUiState,
        entitlement: PremiumEntitlementState,
        billing: BillingUiState,
        ads: ConsentAndAdsUiState ->

        val (prefs, customMixes) = prefsAndMixes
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

        val resolvedMixerTracks = if (playback.mixerTracks.isNotEmpty()) {
            playback.mixerTracks.mapNotNull { track ->
                val sound = catalog.getById(track.soundId) ?: return@mapNotNull null
                MixerTrackUiModel(
                    sound = sound,
                    volume = track.volume,
                    isEnabled = track.isEnabled,
                    isActuallyPlaying = track.isActuallyPlaying
                )
            }
        } else if (!playback.hasActiveSession && prefs.persistedMixerTracks.isNotEmpty()) {
            prefs.persistedMixerTracks.mapNotNull { entry ->
                val sound = catalog.getById(entry.soundId) ?: return@mapNotNull null
                MixerTrackUiModel(
                    sound = sound,
                    volume = entry.volume,
                    isEnabled = entry.isEnabled,
                    isActuallyPlaying = false
                )
            }
        } else {
            emptyList()
        }

        val activeSound = catalog.getById(playback.currentSoundId)
            ?: catalog.getById(prefs.selectedSoundId)
            ?: resolvedMixerTracks.firstOrNull { it.isEnabled }?.sound
            ?: resolvedMixerTracks.firstOrNull()?.sound

        LunivaUiState(
            allSounds = all,
            recentSounds = recents,
            favoriteSounds = favorites,
            favoriteIds = prefs.favoriteSoundIds,
            mixerTracks = resolvedMixerTracks,
            presetMixes = PresetMixCatalog.allPresets,
            customMixes = customMixes,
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
            presetMixes = PresetMixCatalog.allPresets,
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

    // ==================== Multi-Sound Mixer Actions ====================

    /**
     * Adds [sound] to the simultaneous mixer (or activates it if already present)
     * WITHOUT stopping any other active tracks.
     */
    fun addOrActivateSound(
        sound: SoundItem,
        selectTrack: Boolean = true,
        startImmediately: Boolean = true
    ) {
        if (!sound.isPlayableNow || isSoundLocked(sound)) return
        audioController.addOrActivateTrack(
            sound = sound,
            selectTrack = selectTrack,
            startImmediately = startImmediately
        )
        viewModelScope.launch {
            preferences.recordSoundPlayed(sound.id)
        }
    }

    fun toggleTrackEnabled(soundId: String) {
        audioController.toggleTrackEnabled(soundId)
    }

    fun setTrackEnabled(soundId: String, enabled: Boolean) {
        audioController.setTrackEnabled(soundId, enabled)
    }

    fun removeTrack(soundId: String) {
        audioController.removeTrack(soundId)
    }

    fun replaceTrack(oldSoundId: String, newSound: SoundItem) {
        if (!newSound.isPlayableNow || isSoundLocked(newSound)) return
        audioController.replaceTrack(oldSoundId, newSound)
        viewModelScope.launch {
            preferences.recordSoundPlayed(newSound.id)
        }
    }

    /**
     * Changes the spotlighted central illustration without stopping or muting any track.
     */
    fun selectTrack(soundId: String) {
        audioController.selectTrack(soundId)
    }

    /**
     * Adjusts ONLY [soundId]'s individual track volume (0..1f).
     */
    fun setTrackVolume(soundId: String, volume: Float) {
        audioController.setTrackVolume(soundId, volume)
    }

    /**
     * Adjusts overall Master Volume scaling ALL active tracks together without
     * overwriting individual track volumes.
     */
    fun setMasterVolume(volume: Float) {
        audioController.setMasterVolume(volume)
    }

    /**
     * Starts Home quick play: if a multi-sound mix already exists, resumes ALL enabled
     * tracks together; otherwise starts the quick-play/default sound.
     */
    fun startHomeQuickPlay(): SoundItem {
        val state = uiState.value
        val existingTracks = state.mixerTracks
        if (existingTracks.isNotEmpty()) {
            val spotlight = state.activeSound
                ?.takeIf { !it.isLockedFor(state.isPremium) }
                ?: existingTracks.firstOrNull { it.isEnabled && !it.sound.isLockedFor(state.isPremium) }?.sound
                ?: existingTracks.first().sound
            if (!state.playback.isPlaying) {
                audioController.playAll()
            }
            return spotlight
        }

        val target = state.quickPlaySound
            ?.takeIf { !it.isLockedFor(state.isPremium) }
            ?: catalog.getDefaultSound()
        addOrActivateSound(target, selectTrack = true, startImmediately = true)
        return target
    }

    /**
     * Main Play / Pause control for the complete multi-sound mix.
     */
    fun toggleMixPlayPause(fallbackSound: SoundItem? = null) {
        val state = uiState.value
        val fallback = fallbackSound
            ?.takeIf { !it.isLockedFor(state.isPremium) }
            ?: state.activeSound?.takeIf { !it.isLockedFor(state.isPremium) }
            ?: state.quickPlaySound?.takeIf { !it.isLockedFor(state.isPremium) }
            ?: catalog.getDefaultSound()
        audioController.togglePlayPause(fallback)
    }

    /**
     * Cycles the spotlight illustration to the previous track in the active mixer
     * WITHOUT stopping any playing tracks. If the mixer has only 0-1 tracks,
     * adds & spotlights the previous unlocked sound in the catalog.
     */
    fun selectPreviousTrack(currentSoundId: String): SoundItem {
        val tracks = uiState.value.mixerTracks
        if (tracks.size > 1) {
            val idx = tracks.indexOfFirst { it.sound.id == currentSoundId }
            val prevTrack = if (idx > 0) tracks[idx - 1] else tracks.last()
            audioController.selectTrack(prevTrack.sound.id)
            return prevTrack.sound
        }
        val prevCatalog = getPreviousSound(currentSoundId)
        addOrActivateSound(prevCatalog, selectTrack = true, startImmediately = true)
        return prevCatalog
    }

    /**
     * Cycles the spotlight illustration to the next track in the active mixer
     * WITHOUT stopping any playing tracks. If the mixer has only 0-1 tracks,
     * adds & spotlights the next unlocked sound in the catalog.
     */
    fun selectNextTrack(currentSoundId: String): SoundItem {
        val tracks = uiState.value.mixerTracks
        if (tracks.size > 1) {
            val idx = tracks.indexOfFirst { it.sound.id == currentSoundId }
            val nextTrack = if (idx >= 0 && idx < tracks.lastIndex) tracks[idx + 1] else tracks.first()
            audioController.selectTrack(nextTrack.sound.id)
            return nextTrack.sound
        }
        val nextCatalog = getNextSound(currentSoundId)
        addOrActivateSound(nextCatalog, selectTrack = true, startImmediately = true)
        return nextCatalog
    }

    fun stopPlayback() {
        audioController.stop()
    }

    fun setDefaultVolume(volume: Float) {
        audioController.setMasterVolume(volume)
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

    /**
     * Consistent timer shortcut rule used by the bottom mini-player's 15 / 30 / 60 min controls:
     * - If the exact same duration is already active, tapping it cancels the timer.
     * - If no timer is active or a different duration is active, starts/replaces the timer
     *   with [minutes] for the entire active single-sound or multi-track mix.
     */
    fun selectOrToggleTimerShortcut(minutes: Int) {
        val currentTimer = uiState.value.playback.timerState
        if (currentTimer.isActive && currentTimer.totalDurationMinutes == minutes) {
            cancelTimer()
        } else {
            startTimer(minutes)
        }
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

    // ==================== Mix Studio & Custom Mix Actions ====================

    /**
     * Loads a built-in Ready Mix atomically into the multi-track audio mixer, stopping and
     * releasing any previously playing tracks so zero old sounds remain active.
     */
    fun playPresetMix(preset: PresetMix, applyRecommendedTimer: Boolean = false): String {
        audioController.loadMix(
            tracks = preset.tracks,
            mixId = preset.id,
            mixName = null,
            isPreset = true,
            presetSourceId = preset.id,
            startImmediately = true
        )
        if (applyRecommendedTimer && preset.recommendedTimerMinutes != null && preset.recommendedTimerMinutes > 0) {
            startTimer(preset.recommendedTimerMinutes)
        }
        val primarySoundId = preset.tracks.firstOrNull()?.soundId ?: catalog.getDefaultSound().id
        viewModelScope.launch {
            preferences.recordSoundPlayed(primarySoundId)
        }
        return primarySoundId
    }

    /**
     * Loads a saved user Custom Mix atomically with its exact tracks and individual volume levels.
     */
    fun playCustomMix(mix: CustomMix, applyConfiguredTimer: Boolean = true): String {
        audioController.loadMix(
            tracks = mix.tracks,
            mixId = mix.id,
            mixName = mix.name,
            isPreset = false,
            presetSourceId = mix.presetSourceId,
            startImmediately = true
        )
        if (applyConfiguredTimer && mix.timerDurationMinutes != null && mix.timerDurationMinutes > 0) {
            startTimer(mix.timerDurationMinutes)
        }
        val primarySoundId = mix.tracks.firstOrNull()?.soundId ?: catalog.getDefaultSound().id
        viewModelScope.launch {
            preferences.recordSoundPlayed(primarySoundId)
        }
        return primarySoundId
    }

    /**
     * Loads a saved Custom Mix into the live mixer screen for interactive editing.
     */
    fun openCustomMixForEdit(mix: CustomMix): String {
        audioController.loadMix(
            tracks = mix.tracks,
            mixId = mix.id,
            mixName = mix.name,
            isPreset = false,
            presetSourceId = mix.presetSourceId,
            startImmediately = true
        )
        return mix.tracks.firstOrNull()?.soundId ?: catalog.getDefaultSound().id
    }

    /**
     * Clears the mixer so the user can build a brand new mix from scratch.
     */
    fun startEmptyCustomMix() {
        audioController.startEmptyMix()
    }

    /**
     * Saves the current mixer tracks & individual volumes as a brand new Custom Mix in Room.
     * Built-in presets are NEVER modified; when saving from a preset, [presetSourceId] is recorded.
     */
    fun saveCurrentMixAsNew(
        name: String,
        timerDurationMinutes: Int?
    ) {
        val state = uiState.value
        val tracksToSave = extractSavableTracks(state.mixerTracks)
        if (tracksToSave.isEmpty()) return

        val sourcePresetId = state.playback.activeMixPresetSourceId
            ?: state.playback.activeMixId.takeIf { state.playback.activeMixIsPreset }

        viewModelScope.launch {
            val saved = customMixRepository.createMix(
                name = name,
                tracks = tracksToSave,
                timerDurationMinutes = timerDurationMinutes,
                presetSourceId = sourcePresetId
            )
            audioController.updateActiveMixMetadata(
                mixId = saved.id,
                mixName = saved.name,
                isPreset = false,
                presetSourceId = saved.presetSourceId
            )
        }
    }

    /**
     * Updates an existing saved Custom Mix in Room in-place without stopping live playback.
     */
    fun saveChangesToActiveCustomMix(
        existingId: String,
        name: String,
        timerDurationMinutes: Int?
    ) {
        val state = uiState.value
        val tracksToSave = extractSavableTracks(state.mixerTracks)
        if (tracksToSave.isEmpty()) return

        viewModelScope.launch {
            val updated = customMixRepository.updateMix(
                existingId = existingId,
                name = name,
                tracks = tracksToSave,
                timerDurationMinutes = timerDurationMinutes
            )
            if (updated != null) {
                audioController.updateActiveMixMetadata(
                    mixId = updated.id,
                    mixName = updated.name,
                    isPreset = false,
                    presetSourceId = updated.presetSourceId
                )
            }
        }
    }

    fun renameCustomMix(id: String, newName: String) {
        viewModelScope.launch {
            val updated = customMixRepository.renameMix(id, newName)
            if (updated != null && uiState.value.playback.activeMixId == id && !uiState.value.playback.activeMixIsPreset) {
                audioController.updateActiveMixMetadata(
                    mixId = updated.id,
                    mixName = updated.name,
                    isPreset = false,
                    presetSourceId = updated.presetSourceId
                )
            }
        }
    }

    fun duplicateCustomMix(id: String, copyName: String) {
        viewModelScope.launch {
            customMixRepository.duplicateMix(id, copyName)
        }
    }

    fun deleteCustomMix(id: String) {
        viewModelScope.launch {
            customMixRepository.deleteMix(id)
            if (uiState.value.playback.activeMixId == id && !uiState.value.playback.activeMixIsPreset) {
                audioController.updateActiveMixMetadata(
                    mixId = null,
                    mixName = null,
                    isPreset = false,
                    presetSourceId = null
                )
            }
        }
    }

    private fun extractSavableTracks(mixerTracks: List<MixerTrackUiModel>): List<MixTrackVolume> {
        val enabled = mixerTracks.filter { it.isEnabled }
        val source = if (enabled.isNotEmpty()) enabled else mixerTracks
        return source.map { MixTrackVolume(soundId = it.sound.id, volume = it.volume) }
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
                        customMixRepository = container.customMixRepository,
                        audioController = container.audioController,
                        entitlementManager = container.entitlementManager,
                        billingManager = container.billingManager,
                        consentAndAdManager = container.consentAndAdManager
                    ) as T
                }
            }
    }
}
