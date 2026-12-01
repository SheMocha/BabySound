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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.illustrations.SoundArtworkCanvas

@Composable
fun HomeScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBigPlayClick: () -> Unit,
    onRecentSoundSelected: (SoundItem) -> Unit,
    onOpenSounds: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPremium: () -> Unit = {},
    onOpenMixStudio: () -> Unit = {}
) {
    val activeOrDefaultSound = uiState.activeSound ?: uiState.quickPlaySound
    val activeMixTitle = uiState.activePreset?.let { stringResource(id = it.titleRes) }
        ?: uiState.activeCustomMix?.name
        ?: uiState.playback.activeMixName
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LunivaNightBlue),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewportHeight = maxHeight

        // Full-bleed storybook illustrated nighttime sky with moon, clouds, stars & hills
        Image(
            painter = painterResource(id = R.drawable.img_illustrated_home_sky_1796081659958),
            contentDescription = stringResource(id = R.string.cd_home_sky),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrim at top and bottom so text, recents & shortcuts stay crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LunivaNightBlueDeep.copy(alpha = 0.45f),
                            Color.Transparent,
                            LunivaNightBlueDeep.copy(alpha = 0.25f),
                            LunivaNightBlueDeep.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .widthIn(max = 560.dp)
                .statusBarsPadding()
                .then(if (!hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
                .padding(top = 16.dp, bottom = if (hasMiniPlayer) 96.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Luniva Brand Header + optional subtle Premium pill for Free users
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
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

                if (!uiState.isPremium) {
                    Surface(
                        onClick = onOpenPremium,
                        shape = RoundedCornerShape(18.dp),
                        color = LunivaNightBlueDeep.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, LunivaWarmYellow.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("home_premium_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = stringResource(id = R.string.premium_nav_label),
                                tint = LunivaWarmYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.premium_badge_short),
                                style = MaterialTheme.typography.labelSmall,
                                color = LunivaWarmYellow
                            )
                        }
                    }
                }
            }

            // Open illustrated moon & stars sky showcase + Large Play Button
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.height(if (uiState.recentSounds.isNotEmpty()) 44.dp else 68.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(130.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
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
                            .size(98.dp)
                            .testTag("home_play_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = LunivaNightBlueDeep,
                                modifier = Modifier.size(50.dp)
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
                                text = when {
                                    !activeMixTitle.isNullOrBlank() -> activeMixTitle
                                    uiState.activeTrackCount > 1 -> "${stringResource(id = activeOrDefaultSound.titleRes)} +${uiState.activeTrackCount - 1}"
                                    else -> stringResource(id = activeOrDefaultSound.titleRes)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaCreamWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(text = "·", color = LunivaSoftCloud)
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

            // Bottom area: Recently Played strip + 4 Colorful Shortcuts
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.recentSounds.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_recent_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.home_recently_played),
                            style = MaterialTheme.typography.titleMedium,
                            color = LunivaCreamWhite,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("home_recent_row")
                        ) {
                            items(uiState.recentSounds, key = { it.id }) { sound ->
                                val isCurrentPlaying = uiState.playback.isTrackPlaying(sound.id)
                                RecentSoundPill(
                                    sound = sound,
                                    isPlaying = isCurrentPlaying,
                                    isLocked = sound.isLockedFor(uiState.isPremium),
                                    onClick = { onRecentSoundSelected(sound) }
                                )
                            }
                        }
                    }
                }

                // Featured Mix Studio Shortcut + 4 Friendly Colorful Shortcut Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMixStudioShortcutCard(
                        presetCount = uiState.presetMixes.size,
                        customCount = uiState.customMixes.size,
                        onClick = onOpenMixStudio
                    )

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
}

@Composable
private fun RecentSoundPill(
    sound: SoundItem,
    isPlaying: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = sound.backgroundColor.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (isPlaying) 2.dp else 1.dp,
            color = if (isPlaying) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.4f)
        ),
        shadowElevation = 4.dp,
        modifier = Modifier
            .height(52.dp)
            .testTag("home_recent_${sound.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                SoundArtworkCanvas(
                    type = sound.illustrationType,
                    animate = isPlaying,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(id = sound.titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = LunivaCreamWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(id = R.string.cd_premium_locked),
                    tint = LunivaWarmYellow,
                    modifier = Modifier.size(14.dp)
                )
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
            .height(62.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = containerColor.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LunivaCreamWhite,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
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

@Composable
private fun HomeMixStudioShortcutCard(
    presetCount: Int,
    customCount: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF5D52D6).copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, LunivaWarmYellow.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .testTag("home_shortcut_mix_studio")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF5D52D6),
                            Color(0xFF3378C8)
                        )
                    )
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(LunivaWarmYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = stringResource(id = R.string.cd_mix_studio),
                        tint = LunivaNightBlueDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(id = R.string.nav_mix_studio),
                        style = MaterialTheme.typography.titleMedium,
                        color = LunivaCreamWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(id = R.string.mix_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaSoftCloud,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.18f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = LunivaWarmYellow,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${presetCount + customCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LunivaWarmYellow
                    )
                }
            }
        }
    }
}
