package com.luniva.data.repositories

import android.content.Context
import com.example.R
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundIconKey
import com.luniva.data.models.SoundItem

/**
 * Provides the full 21-sound Luniva catalog across 5 categories and verifies each local
 * audio asset against Android's AssetManager so missing files are never presented as playable.
 */
class SoundCatalogRepository(context: Context) {

    private val availableAssetFiles: Set<String> = runCatching {
        context.assets.list("sounds")?.toSet().orEmpty()
    }.getOrDefault(emptySet())

    val allSounds: List<SoundItem> = rawCatalog().map { item ->
        val exists = item.assetFileName != null && availableAssetFiles.contains(item.assetFileName)
        item.copy(isAssetAvailable = exists)
    }

    fun getById(id: String?): SoundItem? = allSounds.firstOrNull { it.id == id }

    fun getByCategory(category: SoundCategory?): List<SoundItem> {
        return if (category == null) allSounds else allSounds.filter { it.category == category }
    }

    fun getRecommendedPlayable(): List<SoundItem> =
        allSounds.filter { it.isRecommended && it.isPlayableNow }

    fun getDefaultQuickPlaySound(): SoundItem =
        allSounds.firstOrNull { it.id == "gentle_rain" && it.isPlayableNow }
            ?: allSounds.first { it.isPlayableNow }

    private fun rawCatalog(): List<SoundItem> = listOf(
        // WHITE NOISE
        SoundItem(
            id = "white_noise",
            titleRes = R.string.sound_white_noise,
            category = SoundCategory.WHITE_NOISE,
            iconKey = SoundIconKey.WHITE_NOISE,
            assetFileName = "white_noise.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "pink_noise",
            titleRes = R.string.sound_pink_noise,
            category = SoundCategory.WHITE_NOISE,
            iconKey = SoundIconKey.PINK_NOISE,
            assetFileName = "pink_noise.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "brown_noise",
            titleRes = R.string.sound_brown_noise,
            category = SoundCategory.WHITE_NOISE,
            iconKey = SoundIconKey.BROWN_NOISE,
            assetFileName = "brown_noise.wav",
            isPremium = false
        ),

        // BABY SOUNDS
        SoundItem(
            id = "womb_sounds",
            titleRes = R.string.sound_womb,
            category = SoundCategory.BABY_SOUNDS,
            iconKey = SoundIconKey.WOMB,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "heartbeat",
            titleRes = R.string.sound_heartbeat,
            category = SoundCategory.BABY_SOUNDS,
            iconKey = SoundIconKey.HEARTBEAT,
            assetFileName = "heartbeat.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "gentle_shushing",
            titleRes = R.string.sound_shushing,
            category = SoundCategory.BABY_SOUNDS,
            iconKey = SoundIconKey.SHUSHING,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "soft_breathing",
            titleRes = R.string.sound_breathing,
            category = SoundCategory.BABY_SOUNDS,
            iconKey = SoundIconKey.BREATHING,
            assetFileName = null,
            isPremium = true
        ),

        // NATURE
        SoundItem(
            id = "gentle_rain",
            titleRes = R.string.sound_gentle_rain,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.GENTLE_RAIN,
            assetFileName = "gentle_rain.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "heavy_rain",
            titleRes = R.string.sound_heavy_rain,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.HEAVY_RAIN,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "ocean_waves",
            titleRes = R.string.sound_ocean_waves,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.OCEAN_WAVES,
            assetFileName = "ocean_waves.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "forest_ambience",
            titleRes = R.string.sound_forest,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.FOREST,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "flowing_water",
            titleRes = R.string.sound_flowing_water,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.FLOWING_WATER,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "gentle_wind",
            titleRes = R.string.sound_gentle_wind,
            category = SoundCategory.NATURE,
            iconKey = SoundIconKey.GENTLE_WIND,
            assetFileName = null,
            isPremium = true
        ),

        // HOUSEHOLD
        SoundItem(
            id = "electric_fan",
            titleRes = R.string.sound_electric_fan,
            category = SoundCategory.HOUSEHOLD,
            iconKey = SoundIconKey.ELECTRIC_FAN,
            assetFileName = "electric_fan.wav",
            isPremium = false
        ),
        SoundItem(
            id = "hair_dryer",
            titleRes = R.string.sound_hair_dryer,
            category = SoundCategory.HOUSEHOLD,
            iconKey = SoundIconKey.HAIR_DRYER,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "vacuum_cleaner",
            titleRes = R.string.sound_vacuum,
            category = SoundCategory.HOUSEHOLD,
            iconKey = SoundIconKey.VACUUM,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "air_conditioner",
            titleRes = R.string.sound_air_conditioner,
            category = SoundCategory.HOUSEHOLD,
            iconKey = SoundIconKey.AIR_CONDITIONER,
            assetFileName = null,
            isPremium = true
        ),

        // LULLABIES
        SoundItem(
            id = "gentle_piano",
            titleRes = R.string.sound_gentle_piano,
            category = SoundCategory.LULLABIES,
            iconKey = SoundIconKey.GENTLE_PIANO,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "music_box",
            titleRes = R.string.sound_music_box,
            category = SoundCategory.LULLABIES,
            iconKey = SoundIconKey.MUSIC_BOX,
            assetFileName = null,
            isPremium = true
        ),
        SoundItem(
            id = "soft_lullaby",
            titleRes = R.string.sound_soft_lullaby,
            category = SoundCategory.LULLABIES,
            iconKey = SoundIconKey.SOFT_LULLABY,
            assetFileName = "soft_lullaby.wav",
            isPremium = false,
            isRecommended = true
        ),
        SoundItem(
            id = "dreamy_ambient",
            titleRes = R.string.sound_dreamy_ambient,
            category = SoundCategory.LULLABIES,
            iconKey = SoundIconKey.DREAMY_AMBIENT,
            assetFileName = null,
            isPremium = true
        )
    )
}
