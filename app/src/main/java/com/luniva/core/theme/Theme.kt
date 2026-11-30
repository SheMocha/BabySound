package com.luniva.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LunivaDarkColorScheme = darkColorScheme(
    primary = LunivaPrimaryAccent,
    onPrimary = LunivaBackground,
    primaryContainer = LunivaSurfaceSecondary,
    onPrimaryContainer = LunivaPrimaryAccent,
    secondary = LunivaSecondaryAccent,
    onSecondary = LunivaBackground,
    secondaryContainer = LunivaSurfaceElevated,
    onSecondaryContainer = LunivaTextPrimary,
    tertiary = CategoryNatureTint,
    onTertiary = LunivaBackground,
    background = LunivaBackground,
    onBackground = LunivaTextPrimary,
    surface = LunivaSurface,
    onSurface = LunivaTextPrimary,
    surfaceVariant = LunivaSurfaceSecondary,
    onSurfaceVariant = LunivaTextSecondary,
    surfaceContainerLowest = LunivaBackground,
    surfaceContainerLow = LunivaSurface,
    surfaceContainer = LunivaSurface,
    surfaceContainerHigh = LunivaSurfaceSecondary,
    surfaceContainerHighest = LunivaSurfaceElevated,
    outline = LunivaOutline,
    outlineVariant = LunivaOutlineSoft
)

val LunivaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LunivaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LunivaDarkColorScheme,
        typography = LunivaTypography,
        shapes = LunivaShapes,
        content = content
    )
}
