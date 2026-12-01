package com.luniva.data.models

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Park
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.luniva.core.theme.SoundBgForestGreen
import com.luniva.core.theme.SoundBgOrange
import com.luniva.core.theme.SoundBgRosePink
import com.luniva.core.theme.SoundBgRoyalViolet

enum class SoundCategory(
    val id: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val accentColor: Color
) {
    HOUSEHOLD(
        id = "household",
        labelRes = R.string.cat_household,
        icon = Icons.Rounded.Home,
        accentColor = SoundBgOrange
    ),
    BABY_SOUNDS(
        id = "baby_sounds",
        labelRes = R.string.cat_baby_sounds,
        icon = Icons.Rounded.ChildCare,
        accentColor = SoundBgRosePink
    ),
    NATURE(
        id = "nature",
        labelRes = R.string.cat_nature,
        icon = Icons.Rounded.Park,
        accentColor = SoundBgForestGreen
    ),
    SLEEP_MUSIC(
        id = "sleep_music",
        labelRes = R.string.cat_sleep_music,
        icon = Icons.Rounded.MusicNote,
        accentColor = SoundBgRoyalViolet
    );

    companion object {
        fun fromId(id: String?): SoundCategory? = entries.firstOrNull { it.id == id }
    }
}

enum class SoundIllustrationType {
    HAIR_DRYER,
    WASHING_MACHINE,
    VACUUM_CLEANER,
    ELECTRIC_FAN,
    SHOWER,
    AIR_CONDITIONER,
    CAR_ENGINE,
    TRAIN,
    HEARTBEAT,
    WOMB_SOUND,
    GENTLE_SHUSHING,
    SOFT_BREATHING,
    WHITE_NOISE,
    RAIN,
    OCEAN_WAVES,
    FLOWING_WATER,
    FOREST,
    WIND,
    BIRDS,
    MUSIC_BOX,
    GENTLE_PIANO,
    LULLABY
}

data class SoundItem(
    val id: String,
    @StringRes val titleRes: Int,
    val category: SoundCategory,
    val illustrationType: SoundIllustrationType,
    val backgroundColor: Color,
    val secondaryColor: Color,
    val assetFileName: String,
    val isAssetAvailable: Boolean = false,
    val isPremium: Boolean = false
) {
    val isPlayableNow: Boolean
        get() = assetFileName.isNotBlank() && isAssetAvailable

    fun isLockedFor(hasPremium: Boolean): Boolean = isPremium && !hasPremium

    val assetUriString: String
        get() = "asset:///sounds/$assetFileName"
}
