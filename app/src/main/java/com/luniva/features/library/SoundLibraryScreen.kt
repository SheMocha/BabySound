package com.luniva.features.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.SoundGridTile
import com.luniva.monetization.ads.LunivaAdBanner

@Composable
fun SoundLibraryScreen(
    uiState: LunivaUiState,
    initialCategoryId: String?,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onSoundSelected: (SoundItem) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryId by rememberSaveable { mutableStateOf(initialCategoryId) }

    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null) {
            selectedCategoryId = initialCategoryId
        }
    }

    val selectedCategory = SoundCategory.fromId(selectedCategoryId)
    val sounds = if (selectedCategory == null) {
        uiState.allSounds
    } else {
        uiState.allSounds.filter { it.category == selectedCategory }
    }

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
            // Simple Friendly Top Bar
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
                        .testTag("library_back_button")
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
                    text = stringResource(id = R.string.library_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = LunivaCreamWhite
                )
            }

            // 4 Category Filter Pills + All
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CategoryPill(
                        label = stringResource(id = R.string.cat_all),
                        selected = selectedCategory == null,
                        accentColor = LunivaWarmYellow,
                        selectedTextColor = LunivaNightBlueDeep,
                        onClick = { selectedCategoryId = null },
                        tag = "filter_all"
                    )
                }
                items(SoundCategory.entries, key = { it.id }) { category ->
                    CategoryPill(
                        label = stringResource(id = category.labelRes),
                        selected = selectedCategory == category,
                        accentColor = category.accentColor,
                        selectedTextColor = LunivaCreamWhite,
                        onClick = { selectedCategoryId = category.id },
                        tag = "filter_${category.id}"
                    )
                }
            }

            // Illustrated Sound Selection Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("sound_library_grid"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = if (hasMiniPlayer) 104.dp else 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(sounds, key = { it.id }) { sound ->
                    val isInActiveMix = uiState.playback.isTrackEnabled(sound.id) && uiState.playback.hasActiveSession
                    SoundGridTile(
                        sound = sound,
                        isCurrentSound = isInActiveMix,
                        isPlaying = uiState.playback.isTrackPlaying(sound.id),
                        isFavorite = uiState.favoriteIds.contains(sound.id),
                        isLocked = sound.isLockedFor(uiState.isPremium),
                        onTileClick = { onSoundSelected(sound) },
                        onFavoriteClick = { onFavoriteToggle(sound.id) }
                    )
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

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accentColor else LunivaSurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) LunivaCreamWhite.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedTextColor else LunivaCreamWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}
