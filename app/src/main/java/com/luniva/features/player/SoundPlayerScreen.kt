package com.luniva.features.player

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSecondaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceElevated
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import kotlin.math.roundToInt

@Composable
fun SoundPlayerScreen(
    sound: SoundItem,
    uiState: LunivaUiState,
    onBack: () -> Unit,
    onBrowsePlayable: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimerSheet by remember { mutableStateOf(false) }

    val isThisSoundActive = uiState.playback.currentSoundId == sound.id && uiState.playback.hasActiveSession
    val isThisSoundPlaying = isThisSoundActive && uiState.playback.isPlaying
    val isFavorite = uiState.favoriteIds.contains(sound.id)
    val timerState = uiState.playback.timerState

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LunivaSurface,
                        LunivaBackground,
                        LunivaBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back),
                        tint = LunivaTextPrimary
                    )
                }

                Text(
                    text = stringResource(id = sound.category.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = LunivaTextSecondary
                )

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(
                            id = if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
                        ),
                        tint = if (isFavorite) LunivaPrimaryAccent else LunivaTextSecondary
                    )
                }
            }

            // Breathing moonlight sanctuary visual
            MoonlightSanctuaryOrb(
                sound = sound,
                isPlaying = isThisSoundPlaying
            )

            // Sound Title & Playback Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(id = sound.titleRes),
                    style = MaterialTheme.typography.displaySmall,
                    color = LunivaTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when {
                        !sound.isPlayableNow -> stringResource(id = R.string.badge_asset_pending)
                        isThisSoundPlaying -> stringResource(id = R.string.player_now_playing)
                        isThisSoundActive -> stringResource(id = R.string.player_paused)
                        else -> stringResource(id = R.string.player_ready)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isThisSoundPlaying) LunivaPrimaryAccent else LunivaTextSecondary
                )

                if (sound.isPlayableNow) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            icon = Icons.Rounded.AllInclusive,
                            label = stringResource(id = R.string.player_loop_seamless)
                        )
                        StatusPill(
                            icon = Icons.Rounded.Bedtime,
                            label = stringResource(id = R.string.player_background_ready)
                        )
                    }
                }
            }

            // If audio file is not bundled yet, display honest non-fake status card
            if (!sound.isPlayableNow) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = LunivaSurface,
                    border = BorderStroke(1.dp, LunivaOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassEmpty,
                            contentDescription = null,
                            tint = LunivaPrimaryAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.player_asset_not_bundled),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onBrowsePlayable,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LunivaPrimaryAccent,
                                contentColor = LunivaBackground
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("player_browse_playable_button")
                        ) {
                            Text(
                                text = stringResource(id = R.string.player_browse_playable),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Active Timer Indicator Banner
                if (timerState.isActive) {
                    Surface(
                        onClick = { showTimerSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        color = LunivaPrimaryAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LunivaPrimaryAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("player_active_timer_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = LunivaPrimaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.player_timer_remaining,
                                    timerState.formattedRemaining()
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaPrimaryAccent
                            )
                        }
                    }
                }

                // Transport Controls Row: Timer — Play/Pause — Stop
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Timer Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { showTimerSheet = true },
                            shape = CircleShape,
                            color = if (timerState.isActive) {
                                LunivaPrimaryAccent.copy(alpha = 0.2f)
                            } else {
                                LunivaSurfaceSecondary
                            },
                            border = BorderStroke(
                                1.dp,
                                if (timerState.isActive) LunivaPrimaryAccent else LunivaOutline
                            ),
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("player_timer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = stringResource(id = R.string.cd_timer),
                                    tint = if (timerState.isActive) LunivaPrimaryAccent else LunivaTextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (timerState.isActive) {
                                timerState.formattedRemaining()
                            } else {
                                stringResource(id = R.string.player_timer)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (timerState.isActive) LunivaPrimaryAccent else LunivaTextSecondary
                        )
                    }

                    // Primary Play / Pause Button
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = LunivaPrimaryAccent,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .size(80.dp)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isThisSoundPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    id = if (isThisSoundPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = LunivaBackground,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    // Stop Button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = onStop,
                            shape = CircleShape,
                            color = LunivaSurfaceSecondary,
                            border = BorderStroke(1.dp, LunivaOutline),
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("player_stop_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(id = R.string.cd_stop),
                                    tint = if (isThisSoundActive) LunivaTextPrimary else LunivaTextSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(id = R.string.cd_stop),
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaTextSecondary
                        )
                    }
                }

                // Live Volume Control Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = LunivaSurface,
                    border = BorderStroke(1.dp, LunivaOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(id = R.string.player_volume),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaTextPrimary
                            )
                            Text(
                                text = "${(uiState.playback.userVolume * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = LunivaPrimaryAccent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                                contentDescription = stringResource(id = R.string.cd_volume_low),
                                tint = LunivaTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Slider(
                                value = uiState.playback.userVolume,
                                onValueChange = onVolumeChange,
                                valueRange = 0.0f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LunivaPrimaryAccent,
                                    activeTrackColor = LunivaPrimaryAccent,
                                    inactiveTrackColor = LunivaSurfaceElevated
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_volume_slider")
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(id = R.string.cd_volume_high),
                                tint = LunivaTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Safe Listening Gentle Tip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LunivaSurface.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, LunivaOutline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = LunivaSecondaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.player_safe_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showTimerSheet) {
        SleepTimerSheet(
            timerState = timerState,
            fadeOutEnabled = uiState.timerFadeOutEnabled,
            onSelectDurationMinutes = onStartTimer,
            onToggleFadeOut = onToggleFadeOut,
            onCancelTimer = onCancelTimer,
            onDismiss = { showTimerSheet = false }
        )
    }
}

@Composable
private fun MoonlightSanctuaryOrb(
    sound: SoundItem,
    isPlaying: Boolean
) {
    val transition = rememberInfiniteTransition(label = "moonlight_breathing")
    val pulseScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = if (isPlaying) 0.34f else 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    Box(
        modifier = Modifier.size(236.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft breathing halo
        Box(
            modifier = Modifier
                .size(220.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            LunivaPrimaryAccent.copy(alpha = haloAlpha),
                            LunivaSecondaryAccent.copy(alpha = haloAlpha * 0.45f),
                            LunivaBackground.copy(alpha = 0f)
                        )
                    )
                )
        )

        Surface(
            shape = CircleShape,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isPlaying) LunivaPrimaryAccent.copy(alpha = 0.7f) else LunivaOutline
            ),
            shadowElevation = 12.dp,
            modifier = Modifier.size(182.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.img_player_moonlight_1796079300516),
                    contentDescription = stringResource(id = R.string.cd_player_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(LunivaBackground.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sound.iconKey.icon,
                        contentDescription = null,
                        tint = LunivaTextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = LunivaSurfaceSecondary.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, LunivaOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LunivaPrimaryAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LunivaTextSecondary
            )
        }
    }
}
