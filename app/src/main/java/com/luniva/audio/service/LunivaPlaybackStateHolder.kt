package com.luniva.audio.service

import com.luniva.audio.mixer.MixerSnapshot
import com.luniva.audio.mixer.MixerTrackState
import com.luniva.audio.mixer.MultiTrackAudioMixer
import com.luniva.audio.timer.SleepTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackUiState(
    val mixerTracks: List<MixerTrackState> = emptyList(),
    val selectedSoundId: String? = null,
    val masterVolume: Float = MultiTrackAudioMixer.DEFAULT_MASTER_VOLUME,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveSession: Boolean = false,
    val timerState: SleepTimerState = SleepTimerState(),
    val errorMessage: String? = null,
    val activeMixId: String? = null,
    val activeMixName: String? = null,
    val activeMixIsPreset: Boolean = false,
    val activeMixPresetSourceId: String? = null,
    val isMixModified: Boolean = false,
    val sessionElapsedMs: Long = 0L
) {
    /** Currently spotlighted track ID (shown in large illustration and Mini-Player primary label). */
    val currentSoundId: String?
        get() = selectedSoundId ?: mixerTracks.firstOrNull { it.isEnabled }?.soundId ?: mixerTracks.firstOrNull()?.soundId

    /** Alias for Master Volume preserved for settings compatibility. */
    val userVolume: Float
        get() = masterVolume

    /** Count of enabled tracks in the current mixer configuration. */
    val activeTrackCount: Int
        get() = mixerTracks.count { it.isEnabled }

    /** Count of tracks currently producing live audio. */
    val playingTrackCount: Int
        get() = mixerTracks.count { it.isEnabled && it.isActuallyPlaying }

    /** IDs of all enabled tracks in the mix. */
    val enabledTrackIds: Set<String>
        get() = mixerTracks.asSequence().filter { it.isEnabled }.map { it.soundId }.toSet()

    fun isTrackEnabled(soundId: String): Boolean =
        mixerTracks.any { it.soundId == soundId && it.isEnabled }

    fun isTrackPlaying(soundId: String): Boolean =
        isPlaying && mixerTracks.any { it.soundId == soundId && it.isEnabled }

    fun withMixerSnapshot(snapshot: MixerSnapshot): PlaybackUiState = copy(
        mixerTracks = snapshot.tracks,
        selectedSoundId = snapshot.selectedSoundId,
        masterVolume = snapshot.masterVolume,
        isPlaying = snapshot.isPlaying,
        isBuffering = false,
        hasActiveSession = snapshot.hasActiveSession,
        errorMessage = snapshot.errorMessage,
        activeMixId = snapshot.activeMixId,
        activeMixName = snapshot.activeMixName,
        activeMixIsPreset = snapshot.activeMixIsPreset,
        activeMixPresetSourceId = snapshot.activeMixPresetSourceId,
        isMixModified = snapshot.isMixModified
    )
}

/**
 * Process-scoped state holder updated by LunivaPlaybackService so any UI screen or recreated
 * Activity immediately observes live multi-track mixer and sleep timer state.
 */
object LunivaPlaybackStateHolder {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    fun update(transform: (PlaybackUiState) -> PlaybackUiState) {
        _state.update(transform)
    }
}
