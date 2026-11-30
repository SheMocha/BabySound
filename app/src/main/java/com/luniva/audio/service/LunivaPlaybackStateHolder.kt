package com.luniva.audio.service

import com.luniva.audio.timer.SleepTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackUiState(
    val currentSoundId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveSession: Boolean = false,
    val userVolume: Float = 0.70f,
    val timerState: SleepTimerState = SleepTimerState(),
    val errorMessage: String? = null
)

/**
 * Process-scoped state holder updated by LunivaPlaybackService so any UI screen or recreated
 * Activity immediately observes live playback and sleep timer state.
 */
object LunivaPlaybackStateHolder {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    fun update(transform: (PlaybackUiState) -> PlaybackUiState) {
        _state.update(transform)
    }
}
