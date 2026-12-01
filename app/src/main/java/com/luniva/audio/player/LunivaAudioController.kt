package com.luniva.audio.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.luniva.audio.mixer.MultiTrackAudioMixer
import com.luniva.audio.service.LunivaPlaybackService
import com.luniva.audio.service.LunivaPlaybackStateHolder
import com.luniva.audio.service.LunivaSessionCommands
import com.luniva.data.models.SoundItem
import com.luniva.data.repositories.SoundCatalogRepository

/**
 * Application-scoped MediaController bridge to [LunivaPlaybackService]'s [MultiTrackAudioMixer].
 *
 * Every mixer mutation (add/activate track, enable/disable track, remove track, replace track,
 * adjust per-track volume, adjust master volume, play/pause/stop full mix, sleep timer) is routed
 * through Media3 SessionCommands so playback always lives in the background foreground-capable service.
 */
class LunivaAudioController(
    private val appContext: Context,
    @Suppress("unused") private val catalogRepository: SoundCatalogRepository
) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val pendingActions = ArrayDeque<(MediaController) -> Unit>()

    private fun ensureConnected(action: (MediaController) -> Unit) {
        val current = mediaController
        if (current != null && current.isConnected) {
            action(current)
            return
        }

        pendingActions.addLast(action)

        if (controllerFuture == null) {
            val token = SessionToken(
                appContext,
                ComponentName(appContext, LunivaPlaybackService::class.java)
            )
            val future = MediaController.Builder(appContext, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { controller ->
                            mediaController = controller
                            while (pendingActions.isNotEmpty()) {
                                val next = pendingActions.removeFirst()
                                next(controller)
                            }
                        }
                        .onFailure {
                            controllerFuture = null
                            pendingActions.clear()
                        }
                },
                ContextCompat.getMainExecutor(appContext)
            )
        }
    }

    fun warmUpConnection() {
        ensureConnected { /* Establish MediaSession connection early */ }
    }

    /**
     * Adds [sound] to the multi-sound mixer (or activates it if already present)
     * WITHOUT stopping any other active tracks.
     */
    fun addOrActivateTrack(
        sound: SoundItem,
        initialVolume: Float = MultiTrackAudioMixer.DEFAULT_TRACK_VOLUME,
        selectTrack: Boolean = true,
        startImmediately: Boolean = true
    ) {
        if (!sound.isPlayableNow) return
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, sound.id)
            putString(LunivaSessionCommands.EXTRA_ASSET_URI, sound.assetUriString)
            putFloat(LunivaSessionCommands.EXTRA_VOLUME, initialVolume.coerceIn(0f, 1f))
            putBoolean(LunivaSessionCommands.EXTRA_SELECT_TRACK, selectTrack)
            putBoolean(LunivaSessionCommands.EXTRA_START_IMMEDIATELY, startImmediately)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_ADD_OR_ACTIVATE_TRACK, args)
        }
    }

    fun toggleTrackEnabled(soundId: String) {
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, soundId)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_TOGGLE_TRACK_ENABLED, args)
        }
    }

    fun setTrackEnabled(soundId: String, enabled: Boolean) {
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, soundId)
            putBoolean(LunivaSessionCommands.EXTRA_ENABLED, enabled)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_TRACK_ENABLED, args)
        }
    }

    fun removeTrack(soundId: String) {
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, soundId)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_REMOVE_TRACK, args)
        }
    }

    fun replaceTrack(oldSoundId: String, newSound: SoundItem) {
        if (!newSound.isPlayableNow) return
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, oldSoundId)
            putString(LunivaSessionCommands.EXTRA_NEW_SOUND_ID, newSound.id)
            putString(LunivaSessionCommands.EXTRA_ASSET_URI, newSound.assetUriString)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_REPLACE_TRACK, args)
        }
    }

    fun selectTrack(soundId: String) {
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, soundId)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SELECT_TRACK, args)
        }
    }

    fun setTrackVolume(soundId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        // Optimistic UI update so sliders feel 60fps responsive while dragging
        LunivaPlaybackStateHolder.update { state ->
            state.copy(
                mixerTracks = state.mixerTracks.map { track ->
                    if (track.soundId == soundId) track.copy(volume = clamped) else track
                }
            )
        }
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_SOUND_ID, soundId)
            putFloat(LunivaSessionCommands.EXTRA_VOLUME, clamped)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_TRACK_VOLUME, args)
        }
    }

    fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        LunivaPlaybackStateHolder.update { it.copy(masterVolume = clamped) }
        val args = Bundle().apply {
            putFloat(LunivaSessionCommands.EXTRA_VOLUME, clamped)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_MASTER_VOLUME, args)
        }
    }

    fun playAll() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_PLAY_ALL, Bundle.EMPTY)
        }
    }

    fun pauseAll() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_PAUSE_ALL, Bundle.EMPTY)
        }
    }

    fun togglePlayPause(fallbackSound: SoundItem? = null) {
        val currentState = LunivaPlaybackStateHolder.state.value
        if (currentState.isPlaying) {
            pauseAll()
        } else if (currentState.mixerTracks.isNotEmpty()) {
            playAll()
        } else if (fallbackSound != null && fallbackSound.isPlayableNow) {
            addOrActivateTrack(fallbackSound, selectTrack = true, startImmediately = true)
        }
    }

    fun stop() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_STOP_SESSION, Bundle.EMPTY)
        }
    }

    /**
     * Atomically replaces all tracks in [LunivaPlaybackService]'s [MultiTrackAudioMixer] with the
     * given mix tracks & exact individual volumes, ensuring ZERO old tracks keep playing.
     */
    fun loadMix(
        tracks: List<com.luniva.data.mix.MixTrackVolume>,
        mixId: String?,
        mixName: String?,
        isPreset: Boolean,
        presetSourceId: String?,
        startImmediately: Boolean = true
    ) {
        val args = Bundle().apply {
            putString(
                LunivaSessionCommands.EXTRA_MIX_TRACKS_SERIALIZED,
                com.luniva.data.mix.MixTrackSerializer.serialize(tracks)
            )
            putString(LunivaSessionCommands.EXTRA_MIX_ID, mixId)
            putString(LunivaSessionCommands.EXTRA_MIX_NAME, mixName)
            putBoolean(LunivaSessionCommands.EXTRA_MIX_IS_PRESET, isPreset)
            putString(LunivaSessionCommands.EXTRA_MIX_PRESET_SOURCE_ID, presetSourceId)
            putBoolean(LunivaSessionCommands.EXTRA_START_IMMEDIATELY, startImmediately)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_LOAD_MIX, args)
        }
    }

    /**
     * Clears the active mixer cleanly so the user can compose a brand new custom mix from scratch.
     */
    fun startEmptyMix() {
        loadMix(
            tracks = emptyList(),
            mixId = null,
            mixName = null,
            isPreset = false,
            presetSourceId = null,
            startImmediately = false
        )
    }

    fun updateActiveMixMetadata(
        mixId: String?,
        mixName: String?,
        isPreset: Boolean,
        presetSourceId: String?
    ) {
        val args = Bundle().apply {
            putString(LunivaSessionCommands.EXTRA_MIX_ID, mixId)
            putString(LunivaSessionCommands.EXTRA_MIX_NAME, mixName)
            putBoolean(LunivaSessionCommands.EXTRA_MIX_IS_PRESET, isPreset)
            putString(LunivaSessionCommands.EXTRA_MIX_PRESET_SOURCE_ID, presetSourceId)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_UPDATE_ACTIVE_MIX_META, args)
        }
    }

    fun startTimer(durationMinutes: Int, fadeOutEnabled: Boolean) {
        val args = Bundle().apply {
            putInt(LunivaSessionCommands.EXTRA_DURATION_MINUTES, durationMinutes)
            putBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, fadeOutEnabled)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_START_TIMER, args)
        }
    }

    fun cancelTimer() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_CANCEL_TIMER, Bundle.EMPTY)
        }
    }

    fun setFadeOutEnabled(enabled: Boolean) {
        val args = Bundle().apply {
            putBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, enabled)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_FADE_OUT, args)
        }
    }
}
