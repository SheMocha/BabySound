package com.luniva.features.mixstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.mix.CustomMix
import com.luniva.data.mix.PresetMix
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.illustrations.SoundArtworkCanvas
import com.luniva.monetization.ads.LunivaAdBanner
import kotlin.math.roundToInt

/**
 * Mix Studio screen with two clean, visually distinct tabs:
 * 1. Ready Mixes — Built-in storybook bedtime presets with original illustrations & one-tap Play.
 * 2. My Mixes — User-created custom mixes persisted in Room SQLite with Play, Edit, Rename, Duplicate, Delete.
 */
@Composable
fun MixStudioScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayPreset: (PresetMix) -> Unit,
    onPlayCustomMix: (CustomMix) -> Unit,
    onEditCustomMix: (CustomMix) -> Unit,
    onStartEmptyMix: () -> Unit,
    onSaveCurrentMixAsNew: (name: String, timerMinutes: Int?) -> Unit,
    onSaveChangesToCustomMix: (existingId: String, name: String, timerMinutes: Int?) -> Unit,
    onRenameCustomMix: (id: String, newName: String) -> Unit,
    onDuplicateCustomMix: (id: String, copyName: String) -> Unit,
    onDeleteCustomMix: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateChooser by remember { mutableStateOf(false) }
    var showSaveCurrentDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomMix?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomMix?>(null) }

    val soundLookup = remember(uiState.allSounds) {
        uiState.allSounds.associateBy { it.id }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LunivaNightBlue, LunivaNightBlueDeep)
                )
            )
            .testTag("mix_studio_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .then(if (!hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
        ) {
            // Top Bar: Back + Mix Studio Title + "+ New Mix" CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = LunivaSurfaceCard,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mix_studio_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(id = R.string.cd_back),
                                tint = LunivaCreamWhite
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(id = R.string.mix_studio_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = LunivaCreamWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(id = R.string.mix_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = LunivaSoftCloud,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = { showCreateChooser = true },
                    shape = RoundedCornerShape(20.dp),
                    color = LunivaWarmYellow,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("mix_studio_create_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = LunivaNightBlueDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.mix_studio_new_mix),
                            style = MaterialTheme.typography.labelLarge,
                            color = LunivaNightBlueDeep
                        )
                    }
                }
            }

            // 2-Tab Pill Switcher: Ready Mixes | My Mixes
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = LunivaSurfaceCard,
                border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MixStudioTabPill(
                        label = stringResource(id = R.string.mix_studio_tab_ready),
                        count = uiState.presetMixes.size,
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        testTag = "mix_studio_tab_ready",
                        modifier = Modifier.weight(1f)
                    )
                    MixStudioTabPill(
                        label = stringResource(id = R.string.mix_studio_tab_my_mixes),
                        count = uiState.customMixes.size,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        testTag = "mix_studio_tab_my_mixes",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Content Area
            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("ready_mixes_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = if (hasMiniPlayer) 248.dp else 18.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(uiState.presetMixes, key = { it.id }) { preset ->
                        val isActivePreset = uiState.playback.activeMixIsPreset &&
                            uiState.playback.activeMixId == preset.id &&
                            uiState.playback.hasActiveSession
                        ReadyMixCard(
                            preset = preset,
                            soundLookup = soundLookup,
                            isPlaying = isActivePreset && uiState.playback.isPlaying,
                            isActive = isActivePreset,
                            onPlay = { onPlayPreset(preset) }
                        )
                    }
                }
            } else {
                if (uiState.customMixes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = if (hasMiniPlayer) 236.dp else 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyMyMixesCard(
                            onCreateClick = { showCreateChooser = true }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("my_mixes_list"),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 6.dp,
                            bottom = if (hasMiniPlayer) 248.dp else 18.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(uiState.customMixes, key = { it.id }) { mix ->
                            val isActiveCustom = !uiState.playback.activeMixIsPreset &&
                                uiState.playback.activeMixId == mix.id &&
                                uiState.playback.hasActiveSession
                            val copyTitle = stringResource(id = R.string.mix_studio_copy_suffix, mix.name)
                            CustomMixCard(
                                mix = mix,
                                soundLookup = soundLookup,
                                isPlaying = isActiveCustom && uiState.playback.isPlaying,
                                isActive = isActiveCustom,
                                onPlay = { onPlayCustomMix(mix) },
                                onEdit = { onEditCustomMix(mix) },
                                onRenameRequest = { renameTarget = mix },
                                onDuplicate = { onDuplicateCustomMix(mix.id, copyTitle) },
                                onDeleteRequest = { deleteTarget = mix }
                            )
                        }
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

    if (showCreateChooser) {
        CreateNewMixChooserSheet(
            hasCurrentTracks = uiState.mixerTracks.isNotEmpty(),
            onStartEmptyMix = onStartEmptyMix,
            onSaveCurrentMix = { showSaveCurrentDialog = true },
            onDismiss = { showCreateChooser = false }
        )
    }

    if (showSaveCurrentDialog && uiState.mixerTracks.isNotEmpty()) {
        val suggestedName = uiState.activePreset?.let { stringResource(id = it.titleRes) }
            ?: uiState.activeCustomMix?.name
            ?: ""
        SaveOrEditMixDialog(
            currentTracks = uiState.mixerTracks,
            editingCustomMix = uiState.activeCustomMix,
            isFromPreset = uiState.playback.activeMixIsPreset,
            initialSuggestedName = suggestedName,
            initialTimerMinutes = (uiState.playback.timerState.totalDurationMs / 60_000L).toInt().takeIf { it > 0 },
            onSaveAsNew = { name, timer ->
                onSaveCurrentMixAsNew(name, timer)
                selectedTab = 1
            },
            onSaveChanges = { existingId, name, timer ->
                onSaveChangesToCustomMix(existingId, name, timer)
                selectedTab = 1
            },
            onDismiss = { showSaveCurrentDialog = false }
        )
    }

    val mixToRename = renameTarget
    if (mixToRename != null) {
        RenameMixDialog(
            mix = mixToRename,
            onConfirmRename = { newName -> onRenameCustomMix(mixToRename.id, newName) },
            onDismiss = { renameTarget = null }
        )
    }

    val mixToDelete = deleteTarget
    if (mixToDelete != null) {
        DeleteMixConfirmationDialog(
            mix = mixToDelete,
            onConfirmDelete = { onDeleteCustomMix(mixToDelete.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun MixStudioTabPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) LunivaWarmYellow else Color.Transparent,
        modifier = modifier
            .height(46.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) LunivaNightBlueDeep else LunivaCreamWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = if (selected) LunivaNightBlueDeep.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) LunivaNightBlueDeep else LunivaSoftCloud,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyMixCard(
    preset: PresetMix,
    soundLookup: Map<String, SoundItem>,
    isPlaying: Boolean,
    isActive: Boolean,
    onPlay: () -> Unit
) {
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(26.dp),
        color = preset.primaryColor,
        border = BorderStroke(
            width = if (isActive) 2.5.dp else 1.2.dp,
            color = if (isActive) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.28f)
        ),
        shadowElevation = if (isActive) 8.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preset_card_${preset.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(preset.primaryColor, preset.secondaryColor)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    PresetArtworkCanvas(
                        type = preset.illustrationType,
                        modifier = Modifier.size(62.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = LunivaWarmYellow,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(id = R.string.mix_studio_ready_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunivaWarmYellow
                                )
                            }
                        }

                        preset.recommendedTimerMinutes?.let { mins ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = LunivaCreamWhite,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.mix_studio_timer_rec, mins),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LunivaCreamWhite
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(id = preset.titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        color = LunivaCreamWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = stringResource(id = preset.descriptionRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaCreamWhite.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Included Sound Tracks + Individual Volumes
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                preset.tracks.forEach { track ->
                    val sound = soundLookup[track.soundId]
                    val pct = (track.volume * 100f).roundToInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = if (sound != null) {
                                "${stringResource(id = sound.titleRes)} · $pct%"
                            } else {
                                "${track.soundId} · $pct%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaCreamWhite,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Play CTA Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.mix_studio_sound_count, preset.tracks.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = LunivaCreamWhite.copy(alpha = 0.85f)
                )

                Surface(
                    onClick = onPlay,
                    shape = RoundedCornerShape(18.dp),
                    color = if (isPlaying) LunivaWarmYellow else LunivaCreamWhite,
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("preset_play_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isPlaying) LunivaNightBlueDeep else preset.secondaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(
                                id = if (isPlaying) R.string.mix_studio_playing else R.string.mix_studio_play
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isPlaying) LunivaNightBlueDeep else preset.secondaryColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomMixCard(
    mix: CustomMix,
    soundLookup: Map<String, SoundItem>,
    isPlaying: Boolean,
    isActive: Boolean,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onRenameRequest: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val primarySound = mix.tracks.firstOrNull()?.let { soundLookup[it.soundId] }
    val accentColor = primarySound?.backgroundColor ?: LunivaSurfaceSoft

    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(26.dp),
        color = LunivaSurfaceCard,
        border = BorderStroke(
            width = if (isActive) 2.5.dp else 1.2.dp,
            color = if (isActive) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.24f)
        ),
        shadowElevation = if (isActive) 8.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_mix_card_${mix.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            LunivaSurfaceCard,
                            accentColor.copy(alpha = 0.34f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual custom mix badge using primary sound artwork
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(accentColor.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (primarySound != null) {
                        SoundArtworkCanvas(
                            type = primarySound.illustrationType,
                            animate = isPlaying,
                            modifier = Modifier.size(50.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = LunivaCreamWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LunivaWarmYellow.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = stringResource(id = R.string.mix_studio_custom_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = LunivaWarmYellow,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.mix_studio_sound_count, mix.tracks.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaSoftCloud
                        )
                        mix.timerDurationMinutes?.let { mins ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = LunivaCreamWhite,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.mix_studio_timer_rec, mins),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LunivaCreamWhite
                                    )
                                }
                            }
                        }
                    }

                    // Verbatim user-entered custom mix name
                    Text(
                        text = mix.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = LunivaCreamWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("my_mix_name_${mix.id}")
                    )
                }

                // More Options Menu (Rename, Duplicate, Delete)
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("my_mix_more_${mix.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(id = R.string.cd_mix_more),
                            tint = LunivaCreamWhite
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = LunivaNightBlue
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(id = R.string.mix_studio_rename),
                                    color = LunivaCreamWhite
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DriveFileRenameOutline,
                                    contentDescription = null,
                                    tint = LunivaWarmYellow
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRenameRequest()
                            },
                            modifier = Modifier.testTag("my_mix_rename_${mix.id}")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(id = R.string.mix_studio_duplicate),
                                    color = LunivaCreamWhite
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = LunivaSoftCloud
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            },
                            modifier = Modifier.testTag("my_mix_duplicate_${mix.id}")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(id = R.string.mix_studio_delete),
                                    color = Color(0xFFFF8A98)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8A98)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            },
                            modifier = Modifier.testTag("my_mix_delete_${mix.id}")
                        )
                    }
                }
            }

            // Track + Volume Preview Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mix.tracks.forEach { track ->
                    val sound = soundLookup[track.soundId]
                    val pct = (track.volume * 100f).roundToInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = (sound?.backgroundColor ?: LunivaSurfaceSoft).copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = if (sound != null) {
                                "${stringResource(id = sound.titleRes)} · $pct%"
                            } else {
                                "${track.soundId} · $pct%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LunivaCreamWhite,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Bottom Action Buttons: Edit + Play
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("my_mix_edit_${mix.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = LunivaCreamWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.mix_studio_edit),
                            style = MaterialTheme.typography.labelLarge,
                            color = LunivaCreamWhite
                        )
                    }
                }

                Surface(
                    onClick = onPlay,
                    shape = RoundedCornerShape(18.dp),
                    color = LunivaWarmYellow,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(44.dp)
                        .testTag("my_mix_play_${mix.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = LunivaNightBlueDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                id = if (isPlaying) R.string.mix_studio_playing else R.string.mix_studio_play
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = LunivaNightBlueDeep
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMyMixesCard(
    onCreateClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = LunivaSurfaceCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_mixes_empty_state")
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmptyMyMixesIllustration(modifier = Modifier.size(128.dp))

            Text(
                text = stringResource(id = R.string.mix_studio_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = LunivaCreamWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(id = R.string.mix_studio_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = LunivaSoftCloud,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateClick,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunivaWarmYellow,
                    contentColor = LunivaNightBlueDeep
                ),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("mix_studio_empty_cta")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.mix_studio_empty_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
