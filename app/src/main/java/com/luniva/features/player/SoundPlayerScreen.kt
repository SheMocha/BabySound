package com.luniva.features.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.illustrations.SoundArtworkCanvas

/**
 * Main Sound Player — The centerpiece of Luniva.
 * Supports device rotation gracefully while preserving per-sound animated vibrant colors,
 * large central illustration, top Timer control, category shortcuts, Previous/Play-Pause/Next,
 * and live Volume control (no progress bar for continuously looping sounds).
 */
@Composable
fun SoundPlayerScreen(
    sound: SoundItem,
    uiState: LunivaUiState,
    onBack: () -> Unit,
    onOpenTimer: () -> Unit,
    onSelectCategory: (SoundCategory) -> Unit,
    onPreviousSound: () -> Unit,
    onNextSound: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isThisSoundActive = uiState.playback.currentSoundId == sound.id && uiState.playback.hasActiveSession
    val isThisSoundPlaying = isThisSoundActive && uiState.playback.isPlaying
    val isFavorite = uiState.favoriteIds.contains(sound.id)
    val timerState = uiState.playback.timerState

    val animatedTopBg by animateColorAsState(
        targetValue = sound.backgroundColor,
        animationSpec = tween(durationMillis = 420),
        label = "player_bg_top"
    )
    val animatedBottomBg by animateColorAsState(
        targetValue = sound.secondaryColor,
        animationSpec = tween(durationMillis = 420),
        label = "player_bg_bottom"
    )

    val breathing = rememberInfiniteTransition(label = "player_orb_halo")
    val haloScale by breathing.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isThisSoundPlaying) 1.09f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(animatedTopBg, animatedBottomBg)
                )
            )
            .testTag("sound_player_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewportHeight = maxHeight

        // Soft decorative storybook circles behind player
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.90f, size.height * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.08f, size.height * 0.88f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP BAR: Back — Sleep Timer Pill — Favorite Star
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = LunivaCreamWhite
                        )
                    }
                }

                // Timer Control at the Top
                Surface(
                    onClick = onOpenTimer,
                    shape = RoundedCornerShape(22.dp),
                    color = if (timerState.isActive) LunivaWarmYellow else Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("player_timer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = stringResource(id = R.string.cd_timer),
                            tint = if (timerState.isActive) animatedBottomBg else LunivaCreamWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (timerState.isActive) {
                                timerState.formattedRemaining()
                            } else {
                                stringResource(id = R.string.player_timer)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (timerState.isActive) animatedBottomBg else LunivaCreamWhite
                        )
                    }
                }

                // Favorite Star Toggle
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_favorite_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = stringResource(
                                id = if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
                            ),
                            tint = if (isFavorite) LunivaWarmYellow else LunivaCreamWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // 2. SOUND CATEGORY SHORTCUTS
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(SoundCategory.entries, key = { it.id }) { category ->
                    val selected = sound.category == category
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) LunivaCreamWhite else Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.testTag("player_cat_${category.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = if (selected) animatedBottomBg else LunivaCreamWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(id = category.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) animatedBottomBg else LunivaCreamWhite
                            )
                        }
                    }
                }
            }

            // 3. LARGE CENTRAL SOUND ILLUSTRATION + SOUND NAME
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(240.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .size(198.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = sound.illustrationType,
                            transitionSpec = {
                                (fadeIn(tween(260)) + scaleIn(initialScale = 0.88f, animationSpec = tween(260)))
                                    .togetherWith(fadeOut(tween(180)))
                            },
                            label = "sound_illustration_transition"
                        ) { artType ->
                            SoundArtworkCanvas(
                                type = artType,
                                animate = isThisSoundPlaying,
                                modifier = Modifier
                                    .size(172.dp)
                                    .testTag("player_illustration_${sound.id}")
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(id = sound.titleRes),
                        style = MaterialTheme.typography.displaySmall,
                        color = LunivaCreamWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("player_sound_title")
                    )
                    Text(
                        text = stringResource(id = sound.category.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = LunivaCreamWhite.copy(alpha = 0.85f)
                    )
                }
            }

            // 4. PREVIOUS — LARGE PLAY / PAUSE — NEXT CONTROLS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPreviousSound,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("player_previous_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(id = R.string.cd_previous),
                            tint = LunivaCreamWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(24.dp))

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = LunivaCreamWhite,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(88.dp)
                        .testTag("player_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isThisSoundPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                id = if (isThisSoundPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = animatedBottomBg,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(24.dp))

                Surface(
                    onClick = onNextSound,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("player_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(id = R.string.cd_next),
                            tint = LunivaCreamWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // 5. COMPACT VOLUME CONTROL
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = { onVolumeChange((uiState.playback.userVolume - 0.1f).coerceAtLeast(0f)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                            contentDescription = stringResource(id = R.string.cd_volume_low),
                            tint = LunivaCreamWhite
                        )
                    }

                    Slider(
                        value = uiState.playback.userVolume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = LunivaCreamWhite,
                            activeTrackColor = LunivaCreamWhite,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_volume_slider")
                    )

                    IconButton(
                        onClick = { onVolumeChange((uiState.playback.userVolume + 0.1f).coerceAtMost(1f)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(id = R.string.cd_volume_high),
                            tint = LunivaCreamWhite
                        )
                    }
                }
            }
        }
    }
}
