package com.luniva.features.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luniva.LunivaAppContainer
import com.luniva.audio.player.LunivaAudioController
import com.luniva.audio.service.LunivaPlaybackStateHolder
import com.luniva.audio.service.PlaybackUiState
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.data.preferences.UserPreferencesData
import com.luniva.data.repositories.SoundCatalogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LunivaUiState(
    val allSounds: List<SoundItem> = emptyList(),
    val favoriteSounds: List<SoundItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val quickPlaySound: SoundItem? = null,
    val activeSound: SoundItem? = null,
    val playback: PlaybackUiState = PlaybackUiState(),
    val defaultVolume: Float = 0.70f,
    val timerFadeOutEnabled: Boolean = true
)

class LunivaViewModel(
    private val catalog: SoundCatalogRepository,
    private val preferences: LunivaPreferences,
    private val audioController: LunivaAudioController
) : ViewModel() {

    val uiState: StateFlow<LunivaUiState> = combine(
        preferences.preferencesFlow,
        LunivaPlaybackStateHolder.state
    ) { prefs: UserPreferencesData, playback: PlaybackUiState ->
        val all = catalog.allSounds
        val lastPlayed = catalog.getById(prefs.lastPlayedSoundId)?.takeIf { it.isPlayableNow }
        val quickPlay = lastPlayed ?: catalog.getDefaultSound()
        val favorites = all.filter { prefs.favoriteSoundIds.contains(it.id) }
        val activeSound = catalog.getById(playback.currentSoundId)

        LunivaUiState(
            allSounds = all,
            favoriteSounds = favorites,
            favoriteIds = prefs.favoriteSoundIds,
            quickPlaySound = quickPlay,
            activeSound = activeSound,
            playback = playback,
            defaultVolume = prefs.defaultVolume,
            timerFadeOutEnabled = prefs.timerFadeOutEnabled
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
    }

    fun getSoundById(soundId: String?): SoundItem? = catalog.getById(soundId)

    fun getDefaultSound(): SoundItem = catalog.getDefaultSound()

    fun getNextSound(currentSoundId: String?): SoundItem = catalog.getNextSound(currentSoundId)

    fun getPreviousSound(currentSoundId: String?): SoundItem = catalog.getPreviousSound(currentSoundId)

    fun getFirstSoundInCategory(category: SoundCategory): SoundItem? =
        catalog.getFirstInCategory(category)

    fun playSound(sound: SoundItem) {
        if (!sound.isPlayableNow) return
        audioController.playSound(sound)
    }

    fun startHomeQuickPlay(): SoundItem {
        val state = uiState.value
        val target = state.activeSound ?: state.quickPlaySound ?: catalog.getDefaultSound()
        if (!state.playback.isPlaying || state.activeSound?.id != target.id) {
            audioController.playSound(target)
        }
        return target
    }

    fun togglePlayPauseFor(sound: SoundItem) {
        if (!sound.isPlayableNow) return
        val current = uiState.value.playback
        if (current.currentSoundId == sound.id && current.hasActiveSession) {
            audioController.togglePlayPause(sound)
        } else {
            audioController.playSound(sound)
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

    companion object {
        fun factory(container: LunivaAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LunivaViewModel(
                        catalog = container.catalogRepository,
                        preferences = container.preferences,
                        audioController = container.audioController
                    ) as T
                }
            }
    }
}
