package com.luniva.features.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.SoundCard

@Composable
fun FavoritesScreen(
    uiState: LunivaUiState,
    onSoundClick: (SoundItem) -> Unit,
    onSoundPlayPause: (SoundItem) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    onExploreSounds: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LunivaBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("favorites_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(id = R.string.favorites_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = LunivaTextPrimary
                    )
                    Text(
                        text = stringResource(id = R.string.favorites_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaTextSecondary
                    )
                }
            }

            if (uiState.favoriteSounds.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = LunivaSurface,
                        border = BorderStroke(1.dp, LunivaOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(LunivaSurfaceSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = LunivaPrimaryAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = stringResource(id = R.string.favorites_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = LunivaTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(id = R.string.favorites_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunivaTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onExploreSounds,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LunivaPrimaryAccent,
                                    contentColor = LunivaBackground
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("favorites_explore_button")
                            ) {
                                Text(
                                    text = stringResource(id = R.string.favorites_explore_cta),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            } else {
                items(uiState.favoriteSounds, key = { it.id }) { sound ->
                    SoundCard(
                        sound = sound,
                        isCurrentSound = uiState.playback.currentSoundId == sound.id && uiState.playback.hasActiveSession,
                        isPlaying = uiState.playback.isPlaying,
                        isFavorite = true,
                        onCardClick = { onSoundClick(sound) },
                        onPlayPauseClick = { onSoundPlayPause(sound) },
                        onFavoriteClick = { onFavoriteToggle(sound.id) }
                    )
                }
            }
        }
    }
}
