package com.luniva.data.repositories

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.R
import com.luniva.core.theme.SoundBgAmber
import com.luniva.core.theme.SoundBgAquaGreen
import com.luniva.core.theme.SoundBgCoralRose
import com.luniva.core.theme.SoundBgForestGreen
import com.luniva.core.theme.SoundBgIndigo
import com.luniva.core.theme.SoundBgLavender
import com.luniva.core.theme.SoundBgLullabyIndigo
import com.luniva.core.theme.SoundBgMagenta
import com.luniva.core.theme.SoundBgMeadowGreen
import com.luniva.core.theme.SoundBgMintTeal
import com.luniva.core.theme.SoundBgOceanBlue
import com.luniva.core.theme.SoundBgOrange
import com.luniva.core.theme.SoundBgPeriwinkle
import com.luniva.core.theme.SoundBgPianoBlue
import com.luniva.core.theme.SoundBgPurple
import com.luniva.core.theme.SoundBgRainTurquoise
import com.luniva.core.theme.SoundBgRosePink
import com.luniva.core.theme.SoundBgRoyalViolet
import com.luniva.core.theme.SoundBgSkyBlue
import com.luniva.core.theme.SoundBgSoftBlue
import com.luniva.core.theme.SoundBgTeal
import com.luniva.core.theme.SoundBgTurquoise
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundIllustrationType
import com.luniva.data.models.SoundItem

/**
 * Provides all 22 illustrated Luniva sleep sounds across 4 categories (Household, Baby Sounds,
 * Nature, Sleep Music) and verifies every bundled local .wav file against AssetManager.
 */
class SoundCatalogRepository(context: Context) {

    private val availableAssetFiles: Set<String> = runCatching {
        context.assets.list("sounds")?.toSet().orEmpty()
    }.getOrDefault(emptySet())

    val allSounds: List<SoundItem> = rawCatalog().map { item ->
        item.copy(isAssetAvailable = availableAssetFiles.contains(item.assetFileName))
    }

    fun getById(id: String?): SoundItem? = allSounds.firstOrNull { it.id == id }

    fun getByCategory(category: SoundCategory?): List<SoundItem> {
        return if (category == null) allSounds else allSounds.filter { it.category == category }
    }

    fun getDefaultSound(): SoundItem =
        allSounds.firstOrNull { it.id == "rain" && it.isPlayableNow && !it.isPremium }
            ?: allSounds.firstOrNull { it.isPlayableNow && !it.isPremium }
            ?: allSounds.first()

    fun getNextSound(currentId: String?, hasPremium: Boolean = true): SoundItem {
        val accessible = allSounds.filter { it.isPlayableNow && !it.isLockedFor(hasPremium) }
            .ifEmpty { allSounds }
        val index = accessible.indexOfFirst { it.id == currentId }
        return if (index == -1) accessible.first() else accessible[(index + 1) % accessible.size]
    }

    fun getPreviousSound(currentId: String?, hasPremium: Boolean = true): SoundItem {
        val accessible = allSounds.filter { it.isPlayableNow && !it.isLockedFor(hasPremium) }
            .ifEmpty { allSounds }
        val index = accessible.indexOfFirst { it.id == currentId }
        return if (index == -1) accessible.last() else accessible[(index - 1 + accessible.size) % accessible.size]
    }

    fun getFirstInCategory(category: SoundCategory, hasPremium: Boolean = true): SoundItem? =
        allSounds.firstOrNull { it.category == category && it.isPlayableNow && !it.isLockedFor(hasPremium) }
            ?: allSounds.firstOrNull { it.category == category && it.isPlayableNow }
            ?: allSounds.firstOrNull { it.category == category }

    private fun rawCatalog(): List<SoundItem> = listOf(
        // ==================== HOUSEHOLD (8) ====================
        SoundItem(
            id = "hair_dryer",
            titleRes = R.string.sound_hair_dryer,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.HAIR_DRYER,
            backgroundColor = SoundBgOrange,
            secondaryColor = Color(0xFFD66A22),
            assetFileName = "hair_dryer.wav"
        ),
        SoundItem(
            id = "washing_machine",
            titleRes = R.string.sound_washing_machine,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.WASHING_MACHINE,
            backgroundColor = SoundBgTeal,
            secondaryColor = Color(0xFF1F7A94),
            assetFileName = "washing_machine.wav"
        ),
        SoundItem(
            id = "vacuum_cleaner",
            titleRes = R.string.sound_vacuum,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.VACUUM_CLEANER,
            backgroundColor = SoundBgPurple,
            secondaryColor = Color(0xFF6B3EC4),
            assetFileName = "vacuum_cleaner.wav",
            isPremium = true
        ),
        SoundItem(
            id = "electric_fan",
            titleRes = R.string.sound_electric_fan,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.ELECTRIC_FAN,
            backgroundColor = SoundBgSkyBlue,
            secondaryColor = Color(0xFF237AC4),
            assetFileName = "electric_fan.wav"
        ),
        SoundItem(
            id = "shower",
            titleRes = R.string.sound_shower,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.SHOWER,
            backgroundColor = SoundBgTurquoise,
            secondaryColor = Color(0xFF148E84),
            assetFileName = "shower.wav"
        ),
        SoundItem(
            id = "air_conditioner",
            titleRes = R.string.sound_air_conditioner,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.AIR_CONDITIONER,
            backgroundColor = SoundBgPeriwinkle,
            secondaryColor = Color(0xFF3E5DC2),
            assetFileName = "air_conditioner.wav",
            isPremium = true
        ),
        SoundItem(
            id = "car_engine",
            titleRes = R.string.sound_car_engine,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.CAR_ENGINE,
            backgroundColor = SoundBgAmber,
            secondaryColor = Color(0xFFC2791D),
            assetFileName = "car_engine.wav",
            isPremium = true
        ),
        SoundItem(
            id = "train",
            titleRes = R.string.sound_train,
            category = SoundCategory.HOUSEHOLD,
            illustrationType = SoundIllustrationType.TRAIN,
            backgroundColor = SoundBgMagenta,
            secondaryColor = Color(0xFF9F336B),
            assetFileName = "train.wav",
            isPremium = true
        ),

        // ==================== BABY SOUNDS (5) ====================
        SoundItem(
            id = "heartbeat",
            titleRes = R.string.sound_heartbeat,
            category = SoundCategory.BABY_SOUNDS,
            illustrationType = SoundIllustrationType.HEARTBEAT,
            backgroundColor = SoundBgRosePink,
            secondaryColor = Color(0xFFC43B68),
            assetFileName = "heartbeat.wav"
        ),
        SoundItem(
            id = "womb_sound",
            titleRes = R.string.sound_womb,
            category = SoundCategory.BABY_SOUNDS,
            illustrationType = SoundIllustrationType.WOMB_SOUND,
            backgroundColor = SoundBgCoralRose,
            secondaryColor = Color(0xFFB33E57),
            assetFileName = "womb_sound.wav",
            isPremium = true
        ),
        SoundItem(
            id = "gentle_shushing",
            titleRes = R.string.sound_shushing,
            category = SoundCategory.BABY_SOUNDS,
            illustrationType = SoundIllustrationType.GENTLE_SHUSHING,
            backgroundColor = SoundBgLavender,
            secondaryColor = Color(0xFF724BC4),
            assetFileName = "gentle_shushing.wav"
        ),
        SoundItem(
            id = "soft_breathing",
            titleRes = R.string.sound_breathing,
            category = SoundCategory.BABY_SOUNDS,
            illustrationType = SoundIllustrationType.SOFT_BREATHING,
            backgroundColor = SoundBgIndigo,
            secondaryColor = Color(0xFF3F4DB0),
            assetFileName = "soft_breathing.wav",
            isPremium = true
        ),
        SoundItem(
            id = "white_noise",
            titleRes = R.string.sound_white_noise,
            category = SoundCategory.BABY_SOUNDS,
            illustrationType = SoundIllustrationType.WHITE_NOISE,
            backgroundColor = SoundBgSoftBlue,
            secondaryColor = Color(0xFF3E6ED1),
            assetFileName = "white_noise.wav"
        ),

        // ==================== NATURE (6) ====================
        SoundItem(
            id = "rain",
            titleRes = R.string.sound_rain,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.RAIN,
            backgroundColor = SoundBgRainTurquoise,
            secondaryColor = Color(0xFF178491),
            assetFileName = "rain.wav"
        ),
        SoundItem(
            id = "ocean_waves",
            titleRes = R.string.sound_ocean_waves,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.OCEAN_WAVES,
            backgroundColor = SoundBgOceanBlue,
            secondaryColor = Color(0xFF1856A3),
            assetFileName = "ocean_waves.wav"
        ),
        SoundItem(
            id = "flowing_water",
            titleRes = R.string.sound_flowing_water,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.FLOWING_WATER,
            backgroundColor = SoundBgAquaGreen,
            secondaryColor = Color(0xFF1E947A),
            assetFileName = "flowing_water.wav",
            isPremium = true
        ),
        SoundItem(
            id = "forest",
            titleRes = R.string.sound_forest,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.FOREST,
            backgroundColor = SoundBgForestGreen,
            secondaryColor = Color(0xFF2B7D50),
            assetFileName = "forest.wav"
        ),
        SoundItem(
            id = "wind",
            titleRes = R.string.sound_wind,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.WIND,
            backgroundColor = SoundBgMintTeal,
            secondaryColor = Color(0xFF357C78),
            assetFileName = "wind.wav",
            isPremium = true
        ),
        SoundItem(
            id = "birds",
            titleRes = R.string.sound_birds,
            category = SoundCategory.NATURE,
            illustrationType = SoundIllustrationType.BIRDS,
            backgroundColor = SoundBgMeadowGreen,
            secondaryColor = Color(0xFF3E8E4C),
            assetFileName = "birds.wav",
            isPremium = true
        ),

        // ==================== SLEEP MUSIC (3) ====================
        SoundItem(
            id = "music_box",
            titleRes = R.string.sound_music_box,
            category = SoundCategory.SLEEP_MUSIC,
            illustrationType = SoundIllustrationType.MUSIC_BOX,
            backgroundColor = SoundBgRoyalViolet,
            secondaryColor = Color(0xFF5A3DC0),
            assetFileName = "music_box.wav"
        ),
        SoundItem(
            id = "gentle_piano",
            titleRes = R.string.sound_gentle_piano,
            category = SoundCategory.SLEEP_MUSIC,
            illustrationType = SoundIllustrationType.GENTLE_PIANO,
            backgroundColor = SoundBgPianoBlue,
            secondaryColor = Color(0xFF233B94),
            assetFileName = "gentle_piano.wav",
            isPremium = true
        ),
        SoundItem(
            id = "lullaby",
            titleRes = R.string.sound_lullaby,
            category = SoundCategory.SLEEP_MUSIC,
            illustrationType = SoundIllustrationType.LULLABY,
            backgroundColor = SoundBgLullabyIndigo,
            secondaryColor = Color(0xFF322D87),
            assetFileName = "lullaby.wav"
        )
    )
}
