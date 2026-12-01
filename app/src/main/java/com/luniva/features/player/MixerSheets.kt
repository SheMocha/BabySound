package com.luniva.features.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.features.common.MixerTrackUiModel
import com.luniva.features.illustrations.SoundArtworkCanvas
import kotlin.math.roundToInt

/**
 * Bottom sheet allowing the user to add another sound to the simultaneous mixer
 * (or replace a specific slot's sound) without interrupting active playback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundPickerSheet(
    title: String,
    allSounds: List<SoundItem>,
    existingTrackIds: Set<String>,
    isPremium: Boolean,
    canAddMoreTracks: Boolean,
    isReplaceMode: Boolean,
    onSelectSound: (SoundItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf<SoundCategory?>(null) }

    val filteredSounds = remember(allSounds, selectedCategory) {
        if (selectedCategory == null) allSounds else allSounds.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LunivaNightBlue,
        contentColor = LunivaCreamWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .testTag("mixer_sound_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = LunivaCreamWhite
                )
                if (!isReplaceMode && !canAddMoreTracks) {
                    Text(
                        text = stringResource(id = R.string.mixer_max_tracks_reached),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaWarmYellow
                    )
                }
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    PickerCategoryChip(
                        label = stringResource(id = R.string.cat_all),
                        selected = selectedCategory == null,
                        accent = LunivaWarmYellow,
                        selectedText = LunivaNightBlueDeep,
                        onClick = { selectedCategory = null }
                    )
                }
                items(SoundCategory.entries, key = { it.id }) { cat ->
                    PickerCategoryChip(
                        label = stringResource(id = cat.labelRes),
                        selected = selectedCategory == cat,
                        accent = cat.accentColor,
                        selectedText = LunivaCreamWhite,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            // Illustrated Sound Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 420.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredSounds, key = { it.id }) { sound ->
                    val alreadyInMix = existingTrackIds.contains(sound.id)
                    val isLocked = sound.isLockedFor(isPremium)
                    val enabled = isReplaceMode || alreadyInMix || canAddMoreTracks || isLocked

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = sound.backgroundColor,
                        border = BorderStroke(
                            width = if (alreadyInMix) 2.5.dp else 1.dp,
                            color = if (alreadyInMix) LunivaWarmYellow else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled) {
                                onSelectSound(sound)
                                onDismiss()
                            }
                            .testTag("picker_sound_${sound.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(sound.backgroundColor, sound.secondaryColor)
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            if (isLocked) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = LunivaNightBlueDeep.copy(alpha = 0.85f),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = stringResource(id = R.string.cd_premium_locked),
                                            tint = LunivaWarmYellow,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = stringResource(id = R.string.premium_badge_short),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LunivaWarmYellow
                                        )
                                    }
                                }
                            } else if (alreadyInMix) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = stringResource(id = R.string.mixer_track_already_in_mix),
                                    tint = LunivaWarmYellow,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SoundArtworkCanvas(
                                        type = sound.illustrationType,
                                        animate = false,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(id = sound.titleRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LunivaCreamWhite,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerCategoryChip(
    label: String,
    selected: Boolean,
    accent: Color,
    selectedText: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent else LunivaSurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) LunivaCreamWhite.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.15f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedText else LunivaCreamWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/**
 * Per-track settings sheet allowing parents to independently enable/disable, fine-tune volume,
 * swap the sound in this slot, or remove the track without affecting other active tracks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSettingsSheet(
    track: MixerTrackUiModel,
    onToggleEnabled: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onReplaceRequested: () -> Unit,
    onRemoveTrack: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val volumePercent = (track.volume * 100f).roundToInt()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LunivaNightBlue,
        contentColor = LunivaCreamWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .testTag("mixer_track_settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header with Sound Artwork + Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(track.sound.backgroundColor, track.sound.secondaryColor)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    SoundArtworkCanvas(
                        type = track.sound.illustrationType,
                        animate = track.isActuallyPlaying,
                        modifier = Modifier.size(46.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = track.sound.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LunivaCreamWhite
                    )
                    Text(
                        text = stringResource(id = R.string.mixer_track_settings_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaSoftCloud
                    )
                }
            }

            // Enable / Disable Toggle
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LunivaSurfaceCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.mixer_track_enabled),
                        style = MaterialTheme.typography.titleMedium,
                        color = LunivaCreamWhite
                    )
                    Switch(
                        checked = track.isEnabled,
                        onCheckedChange = { onToggleEnabled() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LunivaNightBlueDeep,
                            checkedTrackColor = LunivaWarmYellow
                        ),
                        modifier = Modifier.testTag("track_settings_enabled_switch")
                    )
                }
            }

            // Track Volume Slider
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LunivaSurfaceCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.mixer_track_volume),
                            style = MaterialTheme.typography.titleMedium,
                            color = LunivaCreamWhite
                        )
                        Text(
                            text = "$volumePercent%",
                            style = MaterialTheme.typography.titleMedium,
                            color = LunivaWarmYellow
                        )
                    }
                    Slider(
                        value = track.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = LunivaWarmYellow,
                            activeTrackColor = LunivaWarmYellow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_settings_volume_slider")
                    )
                }
            }

            // Replace Sound & Remove Track actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onReplaceRequested()
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunivaWarmYellow,
                        contentColor = LunivaNightBlueDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("track_settings_replace_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.mixer_track_replace),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        onRemoveTrack()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, Color(0xFFFF7A7A)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF9B9B)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("track_settings_remove_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.mixer_track_remove),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
