package com.luniva.features.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.core.theme.ShortcutFavoritesColor
import com.luniva.core.theme.ShortcutSettingsColor
import com.luniva.core.theme.ShortcutSoundsColor
import com.luniva.core.theme.ShortcutTimerColor
import com.luniva.features.common.LunivaUiState

@Composable
fun HomeScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBigPlayClick: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeOrDefaultSound = uiState.activeSound ?: uiState.quickPlaySound
    val isPlaying = uiState.playback.isPlaying
    val timerState = uiState.playback.timerState

    val transition = rememberInfiniteTransition(label = "home_play_glow")
    val haloScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.14f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LunivaNightBlue),
        contentAlignment = Alignment.TopCenter
    ) {
        // Full-bleed storybook illustrated nighttime sky with moon, clouds, stars & hills
        Image(
            painter = painterResource(id = R.drawable.img_illustrated_home_sky_1796081659958),
            contentDescription = stringResource(id = R.string.cd_home_sky),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrim at top and bottom so text & shortcuts stay effortlessly crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LunivaNightBlueDeep.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            LunivaNightBlueDeep.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .statusBarsPadding()
                .then(if (!hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp, bottom = if (hasMiniPlayer) 92.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Luniva Brand Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = LunivaCreamWhite
                )
                Text(
                    text = stringResource(id = R.string.brand_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LunivaSoftCloud
                )
            }

            // Open illustrated moon & stars sky showcase + Large Play Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(modifier = Modifier.height(72.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(134.dp)
                ) {
                    // Warm golden halo
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(LunivaWarmYellow.copy(alpha = 0.24f))
                    )

                    Surface(
                        onClick = onBigPlayClick,
                        shape = CircleShape,
                        color = LunivaWarmYellow,
                        shadowElevation = 14.dp,
                        border = BorderStroke(3.dp, LunivaCreamWhite.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .size(100.dp)
                            .testTag("home_play_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = LunivaNightBlueDeep,
                                modifier = Modifier.size(52.dp)
                            )
                        }
                    }
                }

                // Active / Ready Sound pill directly below Play button
                if (activeOrDefaultSound != null) {
                    Surface(
                        onClick = onBigPlayClick,
                        shape = RoundedCornerShape(20.dp),
                        color = LunivaNightBlueDeep.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("home_quick_sound_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(activeOrDefaultSound.backgroundColor)
                            )
                            Text(
                                text = stringResource(id = activeOrDefaultSound.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaCreamWhite
                            )
                            Text(
                                text = "·",
                                color = LunivaSoftCloud
                            )
                            Text(
                                text = stringResource(
                                    id = if (isPlaying) R.string.home_now_playing else R.string.home_tap_to_play
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = LunivaWarmYellow
                            )
                        }
                    }
                }
            }

            // 4 Friendly Colorful Shortcut Buttons (Sounds, Favorites, Timer, Settings)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeShortcutButton(
                        label = stringResource(id = R.string.nav_sounds),
                        icon = Icons.Rounded.GraphicEq,
                        containerColor = ShortcutSoundsColor,
                        onClick = onOpenSounds,
                        testTag = "home_shortcut_sounds",
                        modifier = Modifier.weight(1f)
                    )
                    HomeShortcutButton(
                        label = stringResource(id = R.string.nav_favorites),
                        icon = Icons.Rounded.Star,
                        containerColor = ShortcutFavoritesColor,
                        onClick = onOpenFavorites,
                        testTag = "home_shortcut_favorites",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeShortcutButton(
                        label = if (timerState.isActive) {
                            timerState.formattedRemaining()
                        } else {
                            stringResource(id = R.string.nav_timer)
                        },
                        icon = Icons.Rounded.Timer,
                        containerColor = ShortcutTimerColor,
                        onClick = onOpenTimer,
                        testTag = "home_shortcut_timer",
                        modifier = Modifier.weight(1f)
                    )
                    HomeShortcutButton(
                        label = stringResource(id = R.string.nav_settings),
                        icon = Icons.Rounded.Settings,
                        containerColor = ShortcutSettingsColor,
                        onClick = onOpenSettings,
                        testTag = "home_shortcut_settings",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = containerColor.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LunivaCreamWhite,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = LunivaCreamWhite,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
