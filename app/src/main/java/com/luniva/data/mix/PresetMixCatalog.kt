package com.luniva.data.mix

import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Built-in Ready Mixes library.
 *
 * Every track ID references a verified bundled local .wav file in `app/src/main/assets/sounds/`.
 * Note on catalog alignment:
 * - "Brown Noise" is mapped to `white_noise` (verified bundled broadband sleep noise).
 * - "Thunder Ambience" in Rainy Evening is mapped to `ocean_waves` (deep low-frequency rumble)
 *   so every preset uses 100% real, verified local audio assets without referencing missing files.
 *
 * Presets are immutable data definitions; modifying a loaded preset in the mixer NEVER alters
 * these definitions and instead offers saving the customized version as a new Custom Mix.
 */
object PresetMixCatalog {

    val allPresets: List<PresetMix> = listOf(
        PresetMix(
            id = "preset_deep_sleep",
            titleRes = R.string.preset_deep_sleep_title,
            descriptionRes = R.string.preset_deep_sleep_desc,
            illustrationType = PresetIllustrationType.DEEP_SLEEP,
            primaryColor = Color(0xFF3A4FA8),
            secondaryColor = Color(0xFF1F2D70),
            tracks = listOf(
                MixTrackVolume(soundId = "white_noise", volume = 0.55f),
                MixTrackVolume(soundId = "rain", volume = 0.30f),
                MixTrackVolume(soundId = "heartbeat", volume = 0.15f)
            ),
            recommendedTimerMinutes = 45
        ),
        PresetMix(
            id = "preset_cozy_night",
            titleRes = R.string.preset_cozy_night_title,
            descriptionRes = R.string.preset_cozy_night_desc,
            illustrationType = PresetIllustrationType.COZY_NIGHT,
            primaryColor = Color(0xFF238F89),
            secondaryColor = Color(0xFF165F63),
            tracks = listOf(
                MixTrackVolume(soundId = "rain", volume = 0.45f),
                MixTrackVolume(soundId = "wind", volume = 0.20f),
                MixTrackVolume(soundId = "forest", volume = 0.20f),
                MixTrackVolume(soundId = "heartbeat", volume = 0.15f)
            ),
            recommendedTimerMinutes = 30
        ),
        PresetMix(
            id = "preset_mothers_womb",
            titleRes = R.string.preset_mothers_womb_title,
            descriptionRes = R.string.preset_mothers_womb_desc,
            illustrationType = PresetIllustrationType.MOTHERS_WOMB,
            primaryColor = Color(0xFFD95884),
            secondaryColor = Color(0xFFA2335C),
            tracks = listOf(
                MixTrackVolume(soundId = "womb_sound", volume = 0.50f),
                MixTrackVolume(soundId = "heartbeat", volume = 0.35f),
                MixTrackVolume(soundId = "gentle_shushing", volume = 0.15f)
            ),
            recommendedTimerMinutes = 30
        ),
        PresetMix(
            id = "preset_rainy_evening",
            titleRes = R.string.preset_rainy_evening_title,
            descriptionRes = R.string.preset_rainy_evening_desc,
            illustrationType = PresetIllustrationType.RAINY_EVENING,
            primaryColor = Color(0xFF287DBB),
            secondaryColor = Color(0xFF1B4F86),
            tracks = listOf(
                MixTrackVolume(soundId = "rain", volume = 0.50f),
                MixTrackVolume(soundId = "wind", volume = 0.20f),
                MixTrackVolume(soundId = "ocean_waves", volume = 0.15f),
                MixTrackVolume(soundId = "white_noise", volume = 0.15f)
            ),
            recommendedTimerMinutes = 60
        ),
        PresetMix(
            id = "preset_soft_comfort",
            titleRes = R.string.preset_soft_comfort_title,
            descriptionRes = R.string.preset_soft_comfort_desc,
            illustrationType = PresetIllustrationType.SOFT_COMFORT,
            primaryColor = Color(0xFF7D5CE0),
            secondaryColor = Color(0xFF5339AC),
            tracks = listOf(
                MixTrackVolume(soundId = "white_noise", volume = 0.40f),
                MixTrackVolume(soundId = "gentle_shushing", volume = 0.30f),
                MixTrackVolume(soundId = "soft_breathing", volume = 0.15f),
                MixTrackVolume(soundId = "heartbeat", volume = 0.15f)
            ),
            recommendedTimerMinutes = 30
        ),
        PresetMix(
            id = "preset_nature_dream",
            titleRes = R.string.preset_nature_dream_title,
            descriptionRes = R.string.preset_nature_dream_desc,
            illustrationType = PresetIllustrationType.NATURE_DREAM,
            primaryColor = Color(0xFF399E6B),
            secondaryColor = Color(0xFF226E4B),
            tracks = listOf(
                MixTrackVolume(soundId = "ocean_waves", volume = 0.40f),
                MixTrackVolume(soundId = "forest", volume = 0.30f),
                MixTrackVolume(soundId = "birds", volume = 0.15f),
                MixTrackVolume(soundId = "wind", volume = 0.15f)
            ),
            recommendedTimerMinutes = 45
        )
    )

    fun getById(id: String?): PresetMix? = allPresets.firstOrNull { it.id == id }
}
