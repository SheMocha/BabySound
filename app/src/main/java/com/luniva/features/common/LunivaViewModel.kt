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
    val recommendedSounds: List<SoundItem> = emptyList(),
    val recentSounds: List<SoundItem> = emptyList(),
    val favoriteSounds: List<SoundItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val quickPlaySound: SoundItem? = null,
    val hasLastPlayedHistory: Boolean = false,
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
        val quickPlay = lastPlayed ?: catalog.getDefaultQuickPlaySound()
        val recents = prefs.recentSoundIds
            .mapNotNull { catalog.getById(it) }
            .filter { it.isPlayableNow }
        val favorites = all.filter { prefs.favoriteSoundIds.contains(it.id) }
        val activeSound = catalog.getById(playback.currentSoundId)

        LunivaUiState(
            allSounds = all,
            recommendedSounds = catalog.getRecommendedPlayable(),
            recentSounds = recents,
            favoriteSounds = favorites,
            favoriteIds = prefs.favoriteSoundIds,
            quickPlaySound = quickPlay,
            hasLastPlayedHistory = lastPlayed != null,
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
            recommendedSounds = catalog.getRecommendedPlayable(),
            quickPlaySound = catalog.getDefaultQuickPlaySound()
        )
    )

    init {
        audioController.warmUpConnection()
    }

    fun getSoundById(soundId: String?): SoundItem? = catalog.getById(soundId)

    fun soundsForCategory(category: SoundCategory?): List<SoundItem> =
        catalog.getByCategory(category)

    fun playSound(sound: SoundItem) {
        if (!sound.isPlayableNow) return
        audioController.playSound(sound)
    }

    fun quickPlay() {
        val state = uiState.value
        val target = state.activeSound ?: state.quickPlaySound ?: return
        if (state.activeSound?.id == target.id && state.playback.isPlaying) {
            audioController.pause()
        } else {
            audioController.playSound(target)
        }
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
        val fallback = uiState.value.activeSound ?: uiState.value.quickPlaySound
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
