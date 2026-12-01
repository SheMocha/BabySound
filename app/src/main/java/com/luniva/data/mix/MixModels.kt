package com.luniva.data.mix

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.luniva.audio.mixer.MultiTrackAudioMixer
import java.util.Locale

/**
 * Stable sound ID + exact individual volume (0f..1f) pair stored inside presets and custom mixes.
 * Never stores localized display names or binary audio data.
 */
data class MixTrackVolume(
    val soundId: String,
    val volume: Float
)

enum class PresetIllustrationType {
    DEEP_SLEEP,
    COZY_NIGHT,
    MOTHERS_WOMB,
    RAINY_EVENING,
    SOFT_COMFORT,
    NATURE_DREAM
}

/**
 * Built-in ready-made mix preset using localization string resource IDs for title & description.
 */
data class PresetMix(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val illustrationType: PresetIllustrationType,
    val primaryColor: Color,
    val secondaryColor: Color,
    val tracks: List<MixTrackVolume>,
    val recommendedTimerMinutes: Int? = null
)

/**
 * User-created custom mix persisted locally in Room SQLite.
 * User-defined [name] is preserved verbatim regardless of app language changes.
 */
data class CustomMix(
    val id: String,
    val name: String,
    val createdAtEpochMs: Long,
    val lastModifiedAtEpochMs: Long,
    val tracks: List<MixTrackVolume>,
    val timerDurationMinutes: Int? = null,
    val presetSourceId: String? = null
)

/**
 * Pure serializer/parser for storing [MixTrackVolume] lists inside Room without external JSON deps.
 * Format: "soundId=0.70;soundId2=0.35"
 */
object MixTrackSerializer {

    fun serialize(
        tracks: List<MixTrackVolume>,
        maxTracks: Int = MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS
    ): String {
        return tracks
            .filter { it.soundId.isNotBlank() }
            .distinctBy { it.soundId }
            .take(maxTracks)
            .joinToString(";") { entry ->
                val clamped = String.format(Locale.US, "%.3f", entry.volume.coerceIn(0f, 1f))
                "${entry.soundId.trim()}=$clamped"
            }
    }

    fun parse(
        raw: String,
        maxTracks: Int = MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS
    ): List<MixTrackVolume> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";")
            .mapNotNull { token ->
                val parts = token.split("=")
                if (parts.isEmpty() || parts[0].isBlank()) return@mapNotNull null
                val id = parts[0].trim()
                val vol = parts.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 1f)
                    ?: MultiTrackAudioMixer.DEFAULT_TRACK_VOLUME
                MixTrackVolume(soundId = id, volume = vol)
            }
            .distinctBy { it.soundId }
            .take(maxTracks)
    }
}
