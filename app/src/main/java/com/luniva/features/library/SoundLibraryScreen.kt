package com.luniva.features.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.SoundCard

@Composable
fun SoundLibraryScreen(
    uiState: LunivaUiState,
    initialCategoryId: String?,
    onSoundClick: (SoundItem) -> Unit,
    onSoundPlayPause: (SoundItem) -> Unit,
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
    val filteredSounds = if (selectedCategory == null) {
        uiState.allSounds
    } else {
        uiState.allSounds.filter { it.category == selectedCategory }
    }
    val hasPendingAssets = filteredSounds.any { !it.isPlayableNow }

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
                .testTag("sound_library_list"),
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
                        text = stringResource(id = R.string.library_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = LunivaTextPrimary
                    )
                    Text(
                        text = stringResource(id = R.string.library_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaTextSecondary
                    )
                }
            }

            // 5-category filter pills + All
            item {
                LazyRow(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        CategoryFilterPill(
                            label = stringResource(id = R.string.cat_all),
                            selected = selectedCategory == null,
                            onClick = { selectedCategoryId = null },
                            tag = "filter_all"
                        )
                    }
                    items(SoundCategory.entries, key = { it.id }) { category ->
                        CategoryFilterPill(
                            label = stringResource(id = category.labelRes),
                            selected = selectedCategory == category,
                            onClick = { selectedCategoryId = category.id },
                            tag = "filter_${category.id}"
                        )
                    }
                }
            }

            // Honest transparency banner for pending audio assets
            if (hasPendingAssets) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LunivaSurfaceSecondary.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, LunivaOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = LunivaPrimaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.library_asset_unavailable_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunivaTextSecondary
                            )
                        }
                    }
                }
            }

            items(filteredSounds, key = { it.id }) { sound ->
                SoundCard(
                    sound = sound,
                    isCurrentSound = uiState.playback.currentSoundId == sound.id && uiState.playback.hasActiveSession,
                    isPlaying = uiState.playback.isPlaying,
                    isFavorite = uiState.favoriteIds.contains(sound.id),
                    onCardClick = { onSoundClick(sound) },
                    onPlayPauseClick = { onSoundPlayPause(sound) },
                    onFavoriteClick = { onFavoriteToggle(sound.id) }
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = LunivaSurface,
            labelColor = LunivaTextSecondary,
            selectedContainerColor = LunivaPrimaryAccent,
            selectedLabelColor = LunivaBackground
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = LunivaOutline,
            selectedBorderColor = LunivaPrimaryAccent
        )
    )
}
