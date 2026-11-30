package com.luniva.features.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.audio.timer.SleepTimerState
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaBadgeFreeBg
import com.luniva.core.theme.LunivaBadgeFreeText
import com.luniva.core.theme.LunivaBadgePremiumBg
import com.luniva.core.theme.LunivaBadgePremiumText
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSecondaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceElevated
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextMuted
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.data.models.SoundItem

@Composable
fun SoundCard(
    sound: SoundItem,
    isCurrentSound: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActivePlaying = isCurrentSound && isPlaying
    val borderColor by animateColorAsState(
        targetValue = if (isCurrentSound) LunivaPrimaryAccent.copy(alpha = 0.65f) else LunivaOutline,
        label = "sound_card_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isCurrentSound) LunivaSurfaceSecondary else LunivaSurface,
        label = "sound_card_bg"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sound_card_${sound.id}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (isCurrentSound) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sound category icon tile
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                sound.category.accentColor.copy(alpha = if (sound.isPlayableNow) 0.22f else 0.10f),
                                LunivaSurfaceElevated.copy(alpha = 0.9f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sound.iconKey.icon,
                    contentDescription = null,
                    tint = if (sound.isPlayableNow) sound.category.accentColor else LunivaTextMuted,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = sound.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (sound.isPlayableNow) LunivaTextPrimary else LunivaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(id = sound.category.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaTextMuted
                    )

                    SoundStatusBadge(
                        isPremium = sound.isPremium,
                        isPlayableNow = sound.isPlayableNow,
                        isPlaying = isActivePlaying
                    )
                }
            }

            // Favorite action (minimum 48.dp touch target)
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_btn_${sound.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(
                        id = if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
                    ),
                    tint = if (isFavorite) LunivaPrimaryAccent else LunivaTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Real Play/Pause action OR honest Coming Soon indicator (never a fake play button)
            if (sound.isPlayableNow) {
                Surface(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("play_btn_${sound.id}"),
                    shape = CircleShape,
                    color = if (isActivePlaying) LunivaPrimaryAccent else LunivaSurfaceElevated
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActivePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                id = if (isActivePlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = if (isActivePlaying) LunivaBackground else LunivaTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(LunivaBackground.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (sound.isPremium) Icons.Rounded.Lock else Icons.Rounded.HourglassEmpty,
                        contentDescription = stringResource(id = R.string.badge_asset_pending),
                        tint = LunivaTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SoundStatusBadge(
    isPremium: Boolean,
    isPlayableNow: Boolean,
    isPlaying: Boolean
) {
    val (bg, fg, label) = when {
        isPlaying -> Triple(
            LunivaPrimaryAccent.copy(alpha = 0.22f),
            LunivaPrimaryAccent,
            stringResource(id = R.string.badge_playing)
        )
        !isPlayableNow -> Triple(
            LunivaBadgePremiumBg,
            LunivaBadgePremiumText,
            if (isPremium) {
                "${stringResource(id = R.string.badge_premium)} · ${stringResource(id = R.string.badge_asset_pending)}"
            } else {
                stringResource(id = R.string.badge_asset_pending)
            }
        )
        isPremium -> Triple(
            LunivaBadgePremiumBg,
            LunivaBadgePremiumText,
            stringResource(id = R.string.badge_premium)
        )
        else -> Triple(
            LunivaBadgeFreeBg,
            LunivaBadgeFreeText,
            stringResource(id = R.string.badge_free)
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LunivaMiniPlayer(
    sound: SoundItem,
    isPlaying: Boolean,
    timerState: SleepTimerState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("mini_player_bar")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPlayer),
        shape = RoundedCornerShape(20.dp),
        color = LunivaSurfaceSecondary,
        border = BorderStroke(1.dp, LunivaPrimaryAccent.copy(alpha = 0.35f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_player_moonlight_1796079300516),
                    contentDescription = stringResource(id = R.string.cd_player_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(LunivaBackground.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sound.iconKey.icon,
                        contentDescription = null,
                        tint = LunivaTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(id = sound.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = LunivaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPlaying) {
                        GentlePulseDot()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(
                            id = if (isPlaying) R.string.player_now_playing else R.string.player_paused
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaTextSecondary
                    )
                    if (timerState.isActive) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = LunivaPrimaryAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = timerState.formattedRemaining(),
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaPrimaryAccent
                        )
                    }
                }
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mini_player_toggle")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(LunivaPrimaryAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                        ),
                        tint = LunivaBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mini_player_stop")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.cd_stop),
                    tint = LunivaTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun GentlePulseDot() {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(LunivaSecondaryAccent.copy(alpha = alpha))
    )
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = LunivaTextPrimary
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = LunivaPrimaryAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
