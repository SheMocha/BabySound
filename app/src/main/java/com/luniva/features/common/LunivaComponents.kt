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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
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
