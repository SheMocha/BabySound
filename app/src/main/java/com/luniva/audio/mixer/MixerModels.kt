package com.luniva.audio.mixer

/**
 * State of a single track inside Luniva's multi-sound mixer.
 */
data class MixerTrackState(
    val soundId: String,
    val assetUri: String,
    val volume: Float = 0.70f,
    val isEnabled: Boolean = true,
    val isActuallyPlaying: Boolean = false
)

/**
 * Input specification used when atomically loading a Preset Mix or Custom Mix into [MultiTrackAudioMixer].
 */
data class MixerTrackLoadSpec(
    val soundId: String,
    val assetUri: String,
    val volume: Float
)

/**
 * Immutable snapshot of the complete multi-track mixer state.
 */
data class MixerSnapshot(
    val tracks: List<MixerTrackState> = emptyList(),
    val selectedSoundId: String? = null,
    val masterVolume: Float = 0.80f,
    val fadeMultiplier: Float = 1.0f,
    val duckMultiplier: Float = 1.0f,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null,
    val activeMixId: String? = null,
    val activeMixName: String? = null,
    val activeMixIsPreset: Boolean = false,
    val activeMixPresetSourceId: String? = null,
    val isMixModified: Boolean = false
) {
    val activeTracks: List<MixerTrackState>
        get() = tracks.filter { it.isEnabled }

    val activeTrackCount: Int
        get() = tracks.count { it.isEnabled }

    val playingTrackCount: Int
        get() = tracks.count { it.isEnabled && it.isActuallyPlaying }

    val hasActiveSession: Boolean
        get() = tracks.isNotEmpty() && (isPlaying || tracks.any { it.isEnabled })

    fun effectiveVolumeFor(track: MixerTrackState): Float {
        if (!track.isEnabled) return 0f
        return (track.volume * masterVolume * fadeMultiplier * duckMultiplier).coerceIn(0f, 1f)
    }
}

/**
 * Abstraction for a single looping audio track player (backed by Media3 ExoPlayer in production
 * and by deterministic fake players in JVM unit tests).
 */
interface TrackAudioPlayer {
    val soundId: String
    val assetUri: String
    val isPlaying: Boolean
    val appliedVolume: Float
    val isReleased: Boolean

    fun prepareAndPlay(volume: Float)
    fun pause()
    fun setVolume(volume: Float)
    fun release()
}

/**
 * Centralized audio focus coordinator so multiple simultaneous track players NEVER compete
 * with each other for Android AudioFocus.
 */
interface AudioFocusCoordinator {
    fun requestFocus(listener: AudioFocusEventListener): Boolean
    fun abandonFocus()
}

interface AudioFocusEventListener {
    fun onFocusGained()
    fun onFocusLostTransient()
    fun onFocusLostCanDuck()
    fun onFocusLostPermanent()
}

/**
 * Persisted track configuration entry restored on app launch without auto-starting audio.
 */
data class PersistedMixerTrack(
    val soundId: String,
    val volume: Float,
    val isEnabled: Boolean
)

/**
 * Pure serializer/parser for persisting multi-track mixer configurations in DataStore.
 * Format: "soundId:volume:enabled|soundId2:volume2:enabled2"
 */
object MixerConfigSerializer {

    fun serialize(tracks: List<PersistedMixerTrack>, maxTracks: Int = MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS): String {
        return tracks
            .distinctBy { it.soundId }
            .take(maxTracks)
            .joinToString("|") { track ->
                val clampedVol = String.format(java.util.Locale.US, "%.2f", track.volume.coerceIn(0f, 1f))
                val enabledFlag = if (track.isEnabled) "1" else "0"
                "${track.soundId}:$clampedVol:$enabledFlag"
            }
    }

    fun parse(raw: String, maxTracks: Int = MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS): List<PersistedMixerTrack> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.isEmpty() || parts[0].isBlank()) return@mapNotNull null
                val id = parts[0].trim()
                val volume = parts.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.70f
                val enabled = parts.getOrNull(2)?.let { it == "1" || it.equals("true", ignoreCase = true) } ?: true
                PersistedMixerTrack(soundId = id, volume = volume, isEnabled = enabled)
            }
            .distinctBy { it.soundId }
            .take(maxTracks)
    }
}
