package com.luniva.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LunivaStorybookColorScheme = darkColorScheme(
    primary = LunivaWarmYellow,
    onPrimary = LunivaNightBlueDeep,
    primaryContainer = LunivaSurfaceSoft,
    onPrimaryContainer = LunivaCreamWhite,
    secondary = SoundBgTurquoise,
    onSecondary = LunivaNightBlueDeep,
    secondaryContainer = LunivaSurfaceCard,
    onSecondaryContainer = LunivaCreamWhite,
    tertiary = SoundBgRosePink,
    onTertiary = LunivaCreamWhite,
    background = LunivaNightBlue,
    onBackground = LunivaCreamWhite,
    surface = LunivaSurfaceCard,
    onSurface = LunivaCreamWhite,
    surfaceVariant = LunivaSurfaceSoft,
    onSurfaceVariant = LunivaSoftCloud,
    outline = LunivaMutedCloud.copy(alpha = 0.35f)
)

val LunivaShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun LunivaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LunivaStorybookColorScheme,
        typography = LunivaTypography,
        shapes = LunivaShapes,
        content = content
    )
}
