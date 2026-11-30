package com.luniva.data.models

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WindPower
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.luniva.core.theme.CategoryBabyTint
import com.luniva.core.theme.CategoryHouseholdTint
import com.luniva.core.theme.CategoryLullabyTint
import com.luniva.core.theme.CategoryNatureTint
import com.luniva.core.theme.CategoryWhiteNoiseTint

enum class SoundCategory(
    val id: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val accentColor: Color
) {
    WHITE_NOISE(
        id = "white_noise",
        labelRes = R.string.cat_white_noise,
        icon = Icons.Rounded.GraphicEq,
        accentColor = CategoryWhiteNoiseTint
    ),
    BABY_SOUNDS(
        id = "baby_sounds",
        labelRes = R.string.cat_baby_sounds,
        icon = Icons.Rounded.ChildCare,
        accentColor = CategoryBabyTint
    ),
    NATURE(
        id = "nature",
        labelRes = R.string.cat_nature,
        icon = Icons.Rounded.WaterDrop,
        accentColor = CategoryNatureTint
    ),
    HOUSEHOLD(
        id = "household",
        labelRes = R.string.cat_household,
        icon = Icons.Rounded.Home,
        accentColor = CategoryHouseholdTint
    ),
    LULLABIES(
        id = "lullabies",
        labelRes = R.string.cat_lullabies,
        icon = Icons.Rounded.NightlightRound,
        accentColor = CategoryLullabyTint
    );

    companion object {
        fun fromId(id: String?): SoundCategory? = entries.firstOrNull { it.id == id }
    }
}

enum class SoundIconKey(val icon: ImageVector) {
    WHITE_NOISE(Icons.Rounded.GraphicEq),
    PINK_NOISE(Icons.Rounded.Grain),
    BROWN_NOISE(Icons.Rounded.Waves),
    WOMB(Icons.Rounded.ChildCare),
    HEARTBEAT(Icons.Rounded.Favorite),
    SHUSHING(Icons.Rounded.Air),
    BREATHING(Icons.Rounded.Spa),
    GENTLE_RAIN(Icons.Rounded.WaterDrop),
    HEAVY_RAIN(Icons.Rounded.Thunderstorm),
    OCEAN_WAVES(Icons.Rounded.Waves),
    FOREST(Icons.Rounded.Forest),
    FLOWING_WATER(Icons.Rounded.Water),
    GENTLE_WIND(Icons.Rounded.Air),
    ELECTRIC_FAN(Icons.Rounded.WindPower),
    HAIR_DRYER(Icons.Rounded.Air),
    VACUUM(Icons.Rounded.CleaningServices),
    AIR_CONDITIONER(Icons.Rounded.AcUnit),
    GENTLE_PIANO(Icons.Rounded.Piano),
    MUSIC_BOX(Icons.Rounded.MusicNote),
    SOFT_LULLABY(Icons.Rounded.NightlightRound),
    DREAMY_AMBIENT(Icons.Rounded.Spa)
}

data class SoundItem(
    val id: String,
    @StringRes val titleRes: Int,
    val category: SoundCategory,
    val iconKey: SoundIconKey,
    val assetFileName: String?,
    val isPremium: Boolean,
    val isRecommended: Boolean = false,
    val isAssetAvailable: Boolean = false
) {
    /**
     * Only returns true when a verified local audio file actually exists in assets/sounds/.
     */
    val isPlayableNow: Boolean
        get() = !assetFileName.isNullOrBlank() && isAssetAvailable

    val assetUriString: String?
        get() = assetFileName?.let { "asset:///sounds/$it" }
}
