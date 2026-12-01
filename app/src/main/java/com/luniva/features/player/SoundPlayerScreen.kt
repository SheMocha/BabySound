package com.luniva.features.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.luniva.audio.mixer.MultiTrackAudioMixer
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.MixerTrackUiModel
import com.luniva.features.illustrations.SoundArtworkCanvas
import com.luniva.features.mixstudio.SaveOrEditMixDialog
import kotlin.math.roundToInt

/**
 * Main Multi-Sound Mixer & Player Screen.
 *
 * Closely follows the reference Baby Sleep Sounds layout:
 * - Top bar: Back + Favorite Star (left), large Sleep Timer control (center), Master Volume button (right).
 * - Multi-track Mixer Rack: Scrollable row of simultaneous sound cards, each showing its sound icon,
 *   enable/disable toggle, track settings button, and an independent volume slider directly below the icon,
 *   plus an `+ Add Sound` button to layer up to 8 simultaneous sounds.
 * - Large Central Illustration of the currently selected track (selecting a track updates the illustration
 *   and background theme WITHOUT stopping any playing tracks).
 * - Bottom controls: Previous, Large Play / Pause (controls ALL active tracks together), Next,
 *   plus a clean Master Volume control that scales the complete mix without overwriting individual track levels.
 */
@Composable
fun SoundPlayerScreen(
    sound: SoundItem,
    uiState: LunivaUiState,
    onBack: () -> Unit,
    onOpenTimer: () -> Unit,
    onPreviousSound: () -> Unit,
    onNextSound: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectTrack: (String) -> Unit,
    onToggleTrackEnabled: (String) -> Unit,
    onTrackVolumeChange: (String, Float) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onAddSoundToMix: (SoundItem) -> Unit,
    onReplaceTrack: (String, SoundItem) -> Unit,
    modifier: Modifier = Modifier,
    onSaveAsNewMix: (name: String, timerMinutes: Int?) -> Unit = { _, _ -> },
    onSaveChangesToCustomMix: (existingId: String, name: String, timerMinutes: Int?) -> Unit = { _, _, _ -> },
    onOpenMixStudio: () -> Unit = {}
) {
    val isMixPlaying = uiState.playback.isPlaying
    val isFavorite = uiState.favoriteIds.contains(sound.id)
    val timerState = uiState.playback.timerState
    val mixerTracks = uiState.mixerTracks
    val masterVolume = uiState.playback.masterVolume
    val masterPercent = (masterVolume * 100f).roundToInt()

    var showAddSoundSheet by remember { mutableStateOf(false) }
    var replaceTargetSoundId by remember { mutableStateOf<String?>(null) }
    var settingsTargetSoundId by remember { mutableStateOf<String?>(null) }
    var showTopMasterVolumeBar by remember { mutableStateOf(false) }
    var showSaveMixDialog by remember { mutableStateOf(false) }

    val activePreset = uiState.activePreset
    val activeCustomMix = uiState.activeCustomMix
    val activeMixTitle = when {
        activePreset != null -> stringResource(id = activePreset.titleRes)
        activeCustomMix != null -> activeCustomMix.name
        !uiState.playback.activeMixName.isNullOrBlank() -> uiState.playback.activeMixName
        else -> null
    }

    val settingsTrack = remember(settingsTargetSoundId, mixerTracks) {
        mixerTracks.firstOrNull { it.sound.id == settingsTargetSoundId }
    }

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
        targetValue = if (isMixPlaying) 1.08f else 1.0f,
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
        val compactVertical = maxHeight < 700.dp

        // Soft storybook circles behind mixer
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
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP BAR: Back + Favorite Star (left) — Big Timer (center) — Master Volume (right)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                    // Large Center Timer Control (controls the ENTIRE multi-sound mixer)
                    Surface(
                        onClick = onOpenTimer,
                        shape = RoundedCornerShape(24.dp),
                        color = if (timerState.isActive) LunivaWarmYellow else Color.White.copy(alpha = 0.24f),
                        border = BorderStroke(1.2.dp, LunivaCreamWhite.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("player_timer_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                    // Right Master Volume Control Pill
                    Surface(
                        onClick = { showTopMasterVolumeBar = !showTopMasterVolumeBar },
                        shape = RoundedCornerShape(22.dp),
                        color = if (showTopMasterVolumeBar) LunivaWarmYellow else Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("player_master_volume_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(id = R.string.cd_master_volume),
                                tint = if (showTopMasterVolumeBar) animatedBottomBg else LunivaCreamWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$masterPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showTopMasterVolumeBar) animatedBottomBg else LunivaCreamWhite
                            )
                        }
                    }
                }

                // Expandable quick Master Volume bar right under top bar when toggled
                AnimatedVisibility(
                    visible = showTopMasterVolumeBar,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    MasterVolumeCard(
                        masterVolume = masterVolume,
                        onMasterVolumeChange = onMasterVolumeChange,
                        sliderTag = "player_top_master_volume_slider"
                    )
                }
            }

            // 2. MULTI-TRACK MIXER RACK (Each sound with its own independent slider directly below its icon!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = LunivaWarmYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeMixTitle ?: stringResource(id = R.string.mixer_mix_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = LunivaCreamWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("mixer_active_mix_title")
                        )
                        if (activeMixTitle != null && uiState.playback.isMixModified) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LunivaWarmYellow.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.mix_studio_modified_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunivaWarmYellow,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.mixer_active_count, uiState.activeTrackCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunivaWarmYellow,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("mixer_active_count_badge")
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (mixerTracks.isNotEmpty()) {
                            val saveLabelRes = when {
                                activeCustomMix != null -> R.string.mix_dialog_save
                                uiState.playback.activeMixIsPreset && uiState.playback.isMixModified -> R.string.mix_save_as_new_button
                                else -> R.string.mix_save_button
                            }
                            Surface(
                                onClick = { showSaveMixDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                color = LunivaWarmYellow,
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("mixer_save_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeCustomMix != null) Icons.Rounded.Save else Icons.Rounded.BookmarkAdd,
                                        contentDescription = stringResource(id = R.string.cd_mix_save),
                                        tint = LunivaNightBlueDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(id = saveLabelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LunivaNightBlueDeep,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onOpenMixStudio,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mixer_open_studio_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = stringResource(id = R.string.cd_mix_studio),
                                    tint = LunivaCreamWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mixer_tracks_row"),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mixerTracks, key = { it.sound.id }) { track ->
                        MixerTrackCard(
                            track = track,
                            isSelected = track.sound.id == sound.id,
                            onSelect = { onSelectTrack(track.sound.id) },
                            onToggleEnabled = { onToggleTrackEnabled(track.sound.id) },
                            onVolumeChange = { onTrackVolumeChange(track.sound.id, it) },
                            onOpenSettings = { settingsTargetSoundId = track.sound.id }
                        )
                    }

                    // "+ Add Sound" Card directly inside the mixer row
                    item(key = "add_sound_slot") {
                        AddSoundMixerCard(
                            trackCount = mixerTracks.size,
                            maxTracks = MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS,
                            onClick = { showAddSoundSheet = true }
                        )
                    }
                }

                if (mixerTracks.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.mixer_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaCreamWhite.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                }
            }

            // 3. LARGE CENTRAL ILLUSTRATION OF SELECTED TRACK + SOUND NAME
            Column(
                modifier = Modifier.padding(vertical = 4.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val orbSize = if (compactVertical) 164.dp else 198.dp
                val innerOrbSize = if (compactVertical) 140.dp else 168.dp
                val artSize = if (compactVertical) 122.dp else 146.dp

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(orbSize)
                ) {
                    Box(
                        modifier = Modifier
                            .size(orbSize - 6.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .size(innerOrbSize)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = sound.illustrationType,
                            transitionSpec = {
                                (fadeIn(tween(240)) + scaleIn(initialScale = 0.90f, animationSpec = tween(240)))
                                    .togetherWith(fadeOut(tween(160)))
                            },
                            label = "sound_illustration_transition"
                        ) { artType ->
                            SoundArtworkCanvas(
                                type = artType,
                                animate = isMixPlaying && uiState.playback.isTrackEnabled(sound.id),
                                modifier = Modifier
                                    .size(artSize)
                                    .testTag("player_illustration_${sound.id}")
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(id = sound.titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = LunivaCreamWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("player_sound_title")
                    )
                    Text(
                        text = stringResource(id = sound.category.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaCreamWhite.copy(alpha = 0.85f)
                    )
                }
            }

            // 4. BOTTOM CONTROLS: PREVIOUS — LARGE PLAY / PAUSE (ALL TRACKS) — NEXT + MASTER VOLUME
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onPreviousSound,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.24f),
                        border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("player_previous_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(id = R.string.cd_previous),
                                tint = LunivaCreamWhite,
                                modifier = Modifier.size(32.dp)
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
                            .size(82.dp)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMixPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    id = if (isMixPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = animatedBottomBg,
                                modifier = Modifier.size(44.dp)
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
                            .size(58.dp)
                            .testTag("player_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(id = R.string.cd_next),
                                tint = LunivaCreamWhite,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // Always-accessible Master Volume Slider scaling the entire mix
                MasterVolumeCard(
                    masterVolume = masterVolume,
                    onMasterVolumeChange = onMasterVolumeChange,
                    sliderTag = "player_volume_slider"
                )
            }
        }
    }

    // Add Sound Sheet
    if (showAddSoundSheet) {
        SoundPickerSheet(
            title = stringResource(id = R.string.mixer_add_sound_title),
            allSounds = uiState.allSounds,
            existingTrackIds = mixerTracks.map { it.sound.id }.toSet(),
            isPremium = uiState.isPremium,
            canAddMoreTracks = uiState.canAddMoreTracks,
            isReplaceMode = false,
            onSelectSound = { chosen -> onAddSoundToMix(chosen) },
            onDismiss = { showAddSoundSheet = false }
        )
    }

    // Replace Track Sheet
    val replaceId = replaceTargetSoundId
    if (replaceId != null) {
        SoundPickerSheet(
            title = stringResource(id = R.string.mixer_replace_sound_title),
            allSounds = uiState.allSounds,
            existingTrackIds = mixerTracks.map { it.sound.id }.toSet(),
            isPremium = uiState.isPremium,
            canAddMoreTracks = true,
            isReplaceMode = true,
            onSelectSound = { chosen -> onReplaceTrack(replaceId, chosen) },
            onDismiss = { replaceTargetSoundId = null }
        )
    }

    // Individual Track Settings Sheet
    if (settingsTrack != null) {
        TrackSettingsSheet(
            track = settingsTrack,
            onToggleEnabled = { onToggleTrackEnabled(settingsTrack.sound.id) },
            onVolumeChange = { onTrackVolumeChange(settingsTrack.sound.id, it) },
            onReplaceRequested = { replaceTargetSoundId = settingsTrack.sound.id },
            onRemoveTrack = { onRemoveTrack(settingsTrack.sound.id) },
            onDismiss = { settingsTargetSoundId = null }
        )
    }

    // Save / Update Custom Mix Dialog
    if (showSaveMixDialog && mixerTracks.isNotEmpty()) {
        SaveOrEditMixDialog(
            currentTracks = mixerTracks,
            editingCustomMix = activeCustomMix,
            isFromPreset = uiState.playback.activeMixIsPreset,
            initialSuggestedName = activeMixTitle.orEmpty(),
            initialTimerMinutes = (timerState.totalDurationMs / 60_000L).toInt().takeIf { it > 0 }
                ?: activePreset?.recommendedTimerMinutes,
            onSaveAsNew = onSaveAsNewMix,
            onSaveChanges = onSaveChangesToCustomMix,
            onDismiss = { showSaveMixDialog = false }
        )
    }
}

/**
 * Individual Sound Mixer Track Card matching the reference layout:
 * - Active toggle & track settings button at top
 * - Sound icon in center (tap updates spotlight illustration without stopping any track)
 * - Sound name + volume percentage
 * - Individual volume slider directly beneath the sound icon
 */
@Composable
private fun MixerTrackCard(
    track: MixerTrackUiModel,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleEnabled: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenSettings: () -> Unit
) {
    val volumePercent = (track.volume * 100f).roundToInt()
    val cardAlpha = if (track.isEnabled) 1f else 0.62f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (track.isEnabled) {
            Color.Black.copy(alpha = 0.24f)
        } else {
            Color.Black.copy(alpha = 0.14f)
        },
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.2.dp,
            color = when {
                isSelected -> LunivaWarmYellow
                track.isEnabled -> LunivaCreamWhite.copy(alpha = 0.45f)
                else -> Color.White.copy(alpha = 0.20f)
            }
        ),
        modifier = Modifier
            .width(136.dp)
            .testTag("mixer_track_card_${track.sound.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top mini controls: Active Toggle (left) & Track Settings (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = if (track.isEnabled) LunivaWarmYellow else Color.White.copy(alpha = 0.20f),
                    modifier = Modifier.testTag("mixer_track_toggle_${track.sound.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = stringResource(id = R.string.cd_track_toggle),
                            tint = if (track.isEnabled) LunivaNightBlueDeep else LunivaCreamWhite,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(
                                id = if (track.isEnabled) R.string.mixer_active_badge else R.string.mixer_muted_badge
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (track.isEnabled) LunivaNightBlueDeep else LunivaCreamWhite
                        )
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("mixer_track_settings_${track.sound.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(id = R.string.cd_track_settings),
                            tint = LunivaCreamWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Sound Illustration Icon (tap selects spotlight illustration without stopping any track)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSelect)
                    .padding(vertical = 2.dp)
                    .alpha(cardAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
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

                Text(
                    text = stringResource(id = track.sound.titleRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = LunivaCreamWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Individual Track Volume Slider directly below the sound icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$volumePercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (track.isEnabled) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.7f),
                    modifier = Modifier.testTag("mixer_track_vol_label_${track.sound.id}")
                )
            }

            Slider(
                value = track.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = if (track.isEnabled) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.65f),
                    activeTrackColor = if (track.isEnabled) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.5f),
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("mixer_track_slider_${track.sound.id}")
            )
        }
    }
}

@Composable
private fun AddSoundMixerCard(
    trackCount: Int,
    maxTracks: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(114.dp)
            .height(178.dp)
            .testTag("mixer_add_sound_button")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(LunivaWarmYellow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.cd_add_sound),
                    tint = LunivaNightBlueDeep,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(id = R.string.mixer_add_sound),
                style = MaterialTheme.typography.labelLarge,
                color = LunivaCreamWhite,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$trackCount / $maxTracks",
                style = MaterialTheme.typography.labelSmall,
                color = LunivaWarmYellow
            )
        }
    }
}

@Composable
private fun MasterVolumeCard(
    masterVolume: Float,
    onMasterVolumeChange: (Float) -> Unit,
    sliderTag: String
) {
    val masterPercent = (masterVolume * 100f).roundToInt()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.mixer_master_volume),
                    style = MaterialTheme.typography.labelMedium,
                    color = LunivaCreamWhite.copy(alpha = 0.92f)
                )
                Text(
                    text = "$masterPercent%",
                    style = MaterialTheme.typography.labelMedium,
                    color = LunivaWarmYellow
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { onMasterVolumeChange((masterVolume - 0.1f).coerceAtLeast(0f)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = stringResource(id = R.string.cd_volume_low),
                        tint = LunivaCreamWhite
                    )
                }

                Slider(
                    value = masterVolume,
                    onValueChange = onMasterVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LunivaCreamWhite,
                        activeTrackColor = LunivaCreamWhite,
                        inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(sliderTag)
                )

                IconButton(
                    onClick = { onMasterVolumeChange((masterVolume + 0.1f).coerceAtMost(1f)) },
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
