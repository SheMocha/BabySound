package com.luniva.features.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.SoundGridTile
import com.luniva.monetization.ads.LunivaAdBanner

@Composable
fun FavoritesScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onSoundSelected: (SoundItem) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    onExploreSounds: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LunivaNightBlue, LunivaNightBlueDeep)
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .then(if (!hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = LunivaSurfaceCard,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("favorites_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = LunivaCreamWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(id = R.string.favorites_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = LunivaCreamWhite
                )
            }

            if (uiState.favoriteSounds.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = if (hasMiniPlayer) 236.dp else 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = LunivaSurfaceCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorites_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            EmptyFavoritesIllustration(
                                modifier = Modifier.size(124.dp)
                            )

                            Text(
                                text = stringResource(id = R.string.favorites_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = LunivaCreamWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(id = R.string.favorites_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunivaSoftCloud,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onExploreSounds,
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LunivaWarmYellow,
                                    contentColor = LunivaNightBlueDeep
                                ),
                                modifier = Modifier
                                    .height(50.dp)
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
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("favorites_grid"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = if (hasMiniPlayer) 248.dp else 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(uiState.favoriteSounds, key = { it.id }) { sound ->
                        val isInActiveMix = uiState.playback.isTrackEnabled(sound.id) && uiState.playback.hasActiveSession
                        SoundGridTile(
                            sound = sound,
                            isCurrentSound = isInActiveMix,
                            isPlaying = uiState.playback.isTrackPlaying(sound.id),
                            isFavorite = true,
                            isLocked = sound.isLockedFor(uiState.isPremium),
                            onTileClick = { onSoundSelected(sound) },
                            onFavoriteClick = { onFavoriteToggle(sound.id) }
                        )
                    }
                }
            }

            if (!hasMiniPlayer) {
                LunivaAdBanner(
                    isPremium = uiState.isPremium,
                    isAudioPlaying = uiState.playback.isPlaying,
                    isTimerActive = uiState.playback.timerState.isActive,
                    canRequestAds = uiState.ads.canRequestAds,
                    isMobileAdsInitialized = uiState.ads.isMobileAdsInitialized
                )
            }
        }
    }
}

/**
 * Friendly illustrated moon resting on a fluffy cloud surrounded by glowing favorite stars.
 */
@Composable
private fun EmptyFavoritesIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft glowing backdrop circle
        drawCircle(
            color = LunivaSurfaceSoft,
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        // Crescent moon
        val moonCenter = Offset(w * 0.46f, h * 0.44f)
        val moonR = w * 0.24f
        drawCircle(color = LunivaWarmYellow, radius = moonR, center = moonCenter)
        drawCircle(
            color = LunivaSurfaceSoft,
            radius = moonR * 0.80f,
            center = Offset(moonCenter.x + moonR * 0.42f, moonCenter.y - moonR * 0.16f)
        )

        // Fluffy cloud below moon
        val cloudY = h * 0.66f
        drawCircle(color = LunivaCreamWhite, radius = w * 0.14f, center = Offset(w * 0.50f, cloudY - w * 0.05f))
        drawCircle(color = LunivaCreamWhite, radius = w * 0.11f, center = Offset(w * 0.34f, cloudY))
        drawCircle(color = LunivaCreamWhite, radius = w * 0.11f, center = Offset(w * 0.66f, cloudY))
        drawRoundRect(
            color = LunivaCreamWhite,
            topLeft = Offset(w * 0.26f, cloudY - w * 0.04f),
            size = Size(w * 0.48f, w * 0.15f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )

        // Twinkling 4-point favorite stars
        fun drawStar(c: Offset, r: Float, color: Color) {
            val path = Path().apply {
                moveTo(c.x, c.y - r)
                quadraticTo(c.x, c.y, c.x + r, c.y)
                quadraticTo(c.x, c.y, c.x, c.y + r)
                quadraticTo(c.x, c.y, c.x - r, c.y)
                quadraticTo(c.x, c.y, c.x, c.y - r)
                close()
            }
            drawPath(path, color)
        }

        drawStar(Offset(w * 0.72f, h * 0.30f), w * 0.09f, LunivaWarmYellow)
        drawStar(Offset(w * 0.24f, h * 0.32f), w * 0.06f, LunivaCreamWhite)
        drawStar(Offset(w * 0.76f, h * 0.52f), w * 0.05f, LunivaCreamWhite.copy(alpha = 0.85f))
    }
}
