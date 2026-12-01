package com.luniva.features.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundItem
import com.luniva.features.illustrations.SoundArtworkCanvas

/**
 * Illustrated colorful tile for Sound Library and Favorites grids.
 * Displays each sound's distinctive background color, original vector illustration,
 * sound title, and a favorite star toggle button.
 */
@Composable
fun SoundGridTile(
    sound: SoundItem,
    isCurrentSound: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onTileClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLocked: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .testTag("sound_tile_${sound.id}")
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onTileClick),
        shape = RoundedCornerShape(26.dp),
        color = sound.backgroundColor,
        border = BorderStroke(
            width = if (isCurrentSound) 3.dp else 1.5.dp,
            color = if (isCurrentSound) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.25f)
        ),
        shadowElevation = if (isCurrentSound) 8.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            sound.backgroundColor,
                            sound.secondaryColor
                        )
                    )
                )
        ) {
            // Playing badge OR Premium lock indicator top-left
            if (isLocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LunivaNightBlueDeep.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, LunivaWarmYellow.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .testTag("premium_lock_${sound.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(id = R.string.cd_premium_locked),
                            tint = LunivaWarmYellow,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.premium_badge_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaWarmYellow
                        )
                    }
                }
            } else if (isCurrentSound && isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(LunivaWarmYellow)
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(id = R.string.player_now_playing),
                        tint = LunivaNightBlueDeep,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Favorite star toggle top-right (minimum 48.dp touch target)
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_star_${sound.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = stringResource(
                        id = if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
                    ),
                    tint = if (isFavorite) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.85f),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Centered illustration & sound name
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    SoundArtworkCanvas(
                        type = sound.illustrationType,
                        animate = isCurrentSound && isPlaying,
                        modifier = Modifier.size(68.dp)
                    )
                }

                Spacer(modifier = Modifier.size(10.dp))

                Text(
                    text = stringResource(id = sound.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = LunivaCreamWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact Bottom Mini-Player displayed on non-player screens while audio is active.
 *
 * STRICT DESIGN REQUIREMENT:
 * Contains ONLY small sound illustration, current sound name, Play/Pause button,
 * and close/stop button. NEVER displays a progress bar, seek bar, timeline,
 * elapsed time, total duration, or playback position indicator.
 */
@Composable
fun LunivaMiniPlayer(
    sound: SoundItem,
    isPlaying: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    activeTrackCount: Int = 1,
    activeMixLabel: String? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_player_bar")
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onOpenPlayer),
            shape = RoundedCornerShape(24.dp),
            color = sound.secondaryColor,
            border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                sound.backgroundColor,
                                sound.secondaryColor
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Small sound illustration badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .testTag("mini_player_icon"),
                    contentAlignment = Alignment.Center
                ) {
                    SoundArtworkCanvas(
                        type = sound.illustrationType,
                        animate = false,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Current mix or sound name + multi-track count badge ONLY (strictly NO progress bar or timeline)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = activeMixLabel?.takeIf { it.isNotBlank() } ?: stringResource(id = sound.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = LunivaCreamWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("mini_player_title")
                    )

                    if (activeTrackCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LunivaWarmYellow,
                            modifier = Modifier.testTag("mini_player_mix_count")
                        ) {
                            Text(
                                text = "+${activeTrackCount - 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LunivaNightBlueDeep,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Play / Pause button
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_play_pause")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LunivaCreamWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = sound.secondaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Close / Stop button
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_stop")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_stop),
                        tint = LunivaCreamWhite.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
