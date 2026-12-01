package com.luniva.features.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.luniva.audio.timer.SleepTimerState
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.mix.PresetMix
import com.luniva.data.models.SoundItem
import com.luniva.features.illustrations.SoundArtworkCanvas
import com.luniva.features.mixstudio.PresetArtworkCanvas

private val MiniCardTopColor = Color(0xFF14151B)
private val MiniCardBottomColor = Color(0xFF070709)
private val MiniCardBorderColor = Color(0x26FFFFFF)
private val MiniPrimaryTextColor = Color(0xFFFFFFFF)
private val MiniSubtitleTextColor = Color(0xFFE6E8F0)
private val MiniSecondaryTextColor = Color(0xFF9A9DAA)
private val MiniRailBackgroundColor = Color(0xFF33353F)
private val MiniStopwatchStrokeColor = Color(0xFFE2E4EC)

/**
 * Redesigned persistent in-app Bottom Mini-Player modeled after a large black Android
 * media player card with rounded corners, soft shadow, rounded square artwork,
 * Luniva header + sound/mix title + "Tap to open", functional Play/Pause & Stop controls
 * (strictly omitting decorative/nonfunctional Cast buttons), 15 / 30 / 60 min stopwatch
 * timer shortcuts, and an honest non-seeking playback progress bar.
 */
@Composable
fun LunivaMiniPlayer(
    sound: SoundItem,
    isPlaying: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    activeTracks: List<MixerTrackUiModel> = emptyList(),
    activeTrackCount: Int = 1,
    activePreset: PresetMix? = null,
    activeCustomMixName: String? = null,
    timerState: SleepTimerState = SleepTimerState(),
    sessionElapsedMs: Long = 0L,
    onSelectTimerShortcut: (Int) -> Unit = {}
) {
    val displayMode = MiniPlayerStateMapper.resolveDisplayMode(
        activeTrackCount = activeTrackCount,
        hasPresetMatch = activePreset != null,
        customMixName = activeCustomMixName
    )
    val resolvedTitle = when (displayMode) {
        MiniPlayerDisplayMode.PRESET_MIX -> stringResource(id = activePreset!!.titleRes)
        MiniPlayerDisplayMode.SAVED_CUSTOM_MIX -> activeCustomMixName!!.trim()
        MiniPlayerDisplayMode.AD_HOC_CUSTOM_MIX -> stringResource(id = R.string.mini_player_custom_mix)
        MiniPlayerDisplayMode.SINGLE_SOUND -> stringResource(id = sound.titleRes)
    }
    val progressModel = MiniPlayerStateMapper.resolveProgress(
        sessionElapsedMs = sessionElapsedMs,
        timerState = timerState
    )
    val highlightedMinutes = MiniPlayerStateMapper.resolveHighlightedTimerShortcut(timerState)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            val isCompactWidth = maxWidth < 360.dp
            val artworkSize = if (isCompactWidth) 54.dp else 62.dp
            val stopwatchSize = if (isCompactWidth) 46.dp else 52.dp
            val horizontalPad = if (isCompactWidth) 14.dp else 18.dp

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mini_player_bar"),
                shape = RoundedCornerShape(28.dp),
                color = MiniCardBottomColor,
                border = BorderStroke(1.dp, MiniCardBorderColor),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(MiniCardTopColor, MiniCardBottomColor)
                            )
                        )
                        .padding(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = 14.dp,
                            bottom = 14.dp
                        )
                ) {
                    // TOP SECTION: Rounded square artwork | Luniva + Mix/Sound Title + Tap to open | Play/Pause & Stop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenPlayer)
                                .padding(end = 6.dp)
                                .testTag("mini_player_open_area"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniPlayerArtwork(
                                displayMode = displayMode,
                                primarySound = sound,
                                activeTracks = activeTracks,
                                activeTrackCount = activeTrackCount,
                                activePreset = activePreset,
                                isPlaying = isPlaying,
                                size = artworkSize
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = MiniPrimaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("mini_player_app_title")
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = resolvedTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MiniSubtitleTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .testTag("mini_player_title")
                                    )

                                    if (activeTrackCount > 1) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LunivaWarmYellow,
                                            modifier = Modifier.testTag("mini_player_mix_count")
                                        ) {
                                            Text(
                                                text = "$activeTrackCount",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = LunivaNightBlueDeep,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = stringResource(id = R.string.mini_player_tap_to_open),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MiniSecondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("mini_player_tap_hint")
                                )
                            }
                        }

                        // Right Controls: Real Play/Pause & Close/Stop (NO decorative Cast icon)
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
                                    .background(MiniPrimaryTextColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    tint = MiniCardBottomColor,
                                    modifier = Modifier.size(24.dp)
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
                                tint = MiniSecondaryTextColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // MIDDLE SECTION: 3 Large Outlined Stopwatch Timer Shortcuts (15, 30, 60 min)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniPlayerStateMapper.TIMER_SHORTCUT_MINUTES.forEach { minutes ->
                            val isSelected = highlightedMinutes == minutes
                            StopwatchTimerShortcutButton(
                                minutes = minutes,
                                isSelected = isSelected,
                                size = stopwatchSize,
                                onClick = { onSelectTimerShortcut(minutes) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // BOTTOM SECTION: Honest Non-Seeking Playback Progress Bar
                    MiniPlayerProgressRow(
                        model = progressModel,
                        isPlaying = isPlaying
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerArtwork(
    displayMode: MiniPlayerDisplayMode,
    primarySound: SoundItem,
    activeTracks: List<MixerTrackUiModel>,
    activeTrackCount: Int,
    activePreset: PresetMix?,
    isPlaying: Boolean,
    size: Dp
) {
    val enabledSounds = remember(activeTracks, primarySound) {
        val active = activeTracks.filter { it.isEnabled }.map { it.sound }
        if (active.isNotEmpty()) active else listOf(primarySound)
    }

    val gradientColors = when (displayMode) {
        MiniPlayerDisplayMode.PRESET_MIX -> {
            val preset = activePreset!!
            listOf(preset.primaryColor, preset.secondaryColor)
        }
        MiniPlayerDisplayMode.SAVED_CUSTOM_MIX,
        MiniPlayerDisplayMode.AD_HOC_CUSTOM_MIX -> {
            val first = enabledSounds.first().backgroundColor
            val second = enabledSounds.getOrNull(1)?.backgroundColor ?: enabledSounds.first().secondaryColor
            listOf(first, second)
        }
        MiniPlayerDisplayMode.SINGLE_SOUND -> {
            listOf(primarySound.backgroundColor, primarySound.secondaryColor)
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(colors = gradientColors))
            .testTag("mini_player_icon"),
        contentAlignment = Alignment.Center
    ) {
        when (displayMode) {
            MiniPlayerDisplayMode.PRESET_MIX -> {
                PresetArtworkCanvas(
                    type = activePreset!!.illustrationType,
                    modifier = Modifier.size(size * 0.80f)
                )
            }
            MiniPlayerDisplayMode.SAVED_CUSTOM_MIX,
            MiniPlayerDisplayMode.AD_HOC_CUSTOM_MIX -> {
                if (enabledSounds.size >= 2) {
                    // Composite layered artwork representing the active multi-track blend
                    Box(modifier = Modifier.fillMaxSize()) {
                        SoundArtworkCanvas(
                            type = enabledSounds[0].illustrationType,
                            animate = isPlaying,
                            modifier = Modifier
                                .size(size * 0.62f)
                                .align(Alignment.TopStart)
                                .padding(start = 4.dp, top = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(size * 0.54f)
                                .align(Alignment.BottomEnd)
                                .padding(end = 3.dp, bottom = 3.dp)
                                .clip(CircleShape)
                                .background(MiniCardBottomColor.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            SoundArtworkCanvas(
                                type = enabledSounds[1].illustrationType,
                                animate = isPlaying,
                                modifier = Modifier.size(size * 0.44f)
                            )
                        }
                    }
                } else {
                    SoundArtworkCanvas(
                        type = primarySound.illustrationType,
                        animate = isPlaying,
                        modifier = Modifier.size(size * 0.78f)
                    )
                }
            }
            MiniPlayerDisplayMode.SINGLE_SOUND -> {
                SoundArtworkCanvas(
                    type = primarySound.illustrationType,
                    animate = isPlaying,
                    modifier = Modifier.size(size * 0.78f)
                )
            }
        }
    }
}

/**
 * Outlined stopwatch icon button with centered minute count (15, 30, 60),
 * inspired by the clean white-on-black stopwatch controls in the reference design.
 */
@Composable
private fun StopwatchTimerShortcutButton(
    minutes: Int,
    isSelected: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val contentDesc = stringResource(
        id = if (isSelected) {
            R.string.mini_player_timer_active_cd
        } else {
            R.string.mini_player_timer_shortcut_cd
        },
        minutes
    )
    val strokeColor = if (isSelected) LunivaWarmYellow else MiniStopwatchStrokeColor
    val fillColor = if (isSelected) LunivaWarmYellow.copy(alpha = 0.20f) else Color.Transparent
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, color = LunivaWarmYellow),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("mini_player_timer_$minutes"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val strokePx = w * 0.055f
            val bodyRadius = w * 0.36f
            val bodyCenter = Offset(w * 0.50f, h * 0.57f)

            // Active circular highlight fill
            if (fillColor != Color.Transparent) {
                drawCircle(
                    color = fillColor,
                    radius = bodyRadius,
                    center = bodyCenter
                )
            }

            // Stopwatch outer circular dial
            drawCircle(
                color = strokeColor,
                radius = bodyRadius,
                center = bodyCenter,
                style = Stroke(width = strokePx)
            )

            // Top center stem
            val topEdgeY = bodyCenter.y - bodyRadius
            val crownY = topEdgeY - h * 0.10f
            drawLine(
                color = strokeColor,
                start = Offset(bodyCenter.x, topEdgeY),
                end = Offset(bodyCenter.x, crownY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            // Horizontal crown bar
            val crownHalfWidth = w * 0.13f
            drawLine(
                color = strokeColor,
                start = Offset(bodyCenter.x - crownHalfWidth, crownY),
                end = Offset(bodyCenter.x + crownHalfWidth, crownY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            // Angled top-right pusher button
            drawLine(
                color = strokeColor,
                start = Offset(bodyCenter.x + bodyRadius * 0.68f, bodyCenter.y - bodyRadius * 0.68f),
                end = Offset(bodyCenter.x + bodyRadius * 0.90f, bodyCenter.y - bodyRadius * 0.90f),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Centered minute number inside the stopwatch face
        Text(
            text = minutes.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = if (isSelected) LunivaWarmYellow else MiniPrimaryTextColor,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/**
 * Bottom non-seeking progress bar row.
 * - Finite timer active: elapsed time | solid white progress fill + dot | -remaining time.
 * - Infinite loop mode: real elapsed session time | gentle non-seeking continuous loop rail | ∞.
 */
@Composable
private fun MiniPlayerProgressRow(
    model: MiniPlayerProgressModel,
    isPlaying: Boolean
) {
    val elapsedDesc = stringResource(id = R.string.mini_player_elapsed_cd)
    val rightDesc = stringResource(
        id = if (model.hasFiniteDuration) {
            R.string.mini_player_remaining_cd
        } else {
            R.string.mini_player_continuous_loop_cd
        }
    )

    val infiniteTransition = rememberInfiniteTransition(label = "mini_player_loop_rail")
    val glidePosition by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_player_loop_glide"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = model.leftElapsedLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = MiniSecondaryTextColor,
            modifier = Modifier
                .semantics { contentDescription = "$elapsedDesc ${model.leftElapsedLabel}" }
                .testTag("mini_player_elapsed_time")
        )

        // Read-only Canvas rail — strictly NO seeking / NO Slider
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .testTag("mini_player_progress_bar")
        ) {
            val railHeight = 3.5.dp.toPx()
            val centerY = size.height / 2f
            val railTop = centerY - railHeight / 2f
            val cornerRadius = CornerRadius(railHeight / 2f, railHeight / 2f)

            // Base dark gray track
            drawRoundRect(
                color = MiniRailBackgroundColor,
                topLeft = Offset(0f, railTop),
                size = Size(size.width, railHeight),
                cornerRadius = cornerRadius
            )

            val fraction = model.progressFraction
            if (model.hasFiniteDuration && fraction != null) {
                val clamped = fraction.coerceIn(0f, 1f)
                val activeWidth = (size.width * clamped).coerceAtLeast(0f)

                if (activeWidth > 0f) {
                    drawRoundRect(
                        color = MiniPrimaryTextColor,
                        topLeft = Offset(0f, railTop),
                        size = Size(activeWidth, railHeight),
                        cornerRadius = cornerRadius
                    )
                }

                // Clean white progress indicator dot (read-only visual marker)
                val dotRadius = 4.5.dp.toPx()
                val dotX = activeWidth.coerceIn(dotRadius, (size.width - dotRadius).coerceAtLeast(dotRadius))
                drawCircle(
                    color = MiniPrimaryTextColor,
                    radius = dotRadius,
                    center = Offset(dotX, centerY)
                )
            } else {
                // Continuous infinite looping indicator — clearly distinct from a finite percentage
                val segmentWidth = size.width * 0.24f
                val maxTravel = (size.width - segmentWidth).coerceAtLeast(0f)
                val startX = if (isPlaying) maxTravel * glidePosition else 0f
                val segmentColor = if (isPlaying) {
                    MiniPrimaryTextColor.copy(alpha = 0.85f)
                } else {
                    MiniPrimaryTextColor.copy(alpha = 0.35f)
                }

                drawRoundRect(
                    color = segmentColor,
                    topLeft = Offset(startX, railTop),
                    size = Size(if (isPlaying) segmentWidth else size.width * 0.16f, railHeight),
                    cornerRadius = cornerRadius
                )
            }
        }

        Text(
            text = model.rightLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (model.hasFiniteDuration) FontWeight.Medium else FontWeight.Bold,
                fontSize = if (model.hasFiniteDuration) 11.sp else 15.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MiniSecondaryTextColor,
            modifier = Modifier
                .semantics { contentDescription = "$rightDesc ${model.rightLabel}" }
                .testTag("mini_player_total_or_remaining_time")
        )
    }
}
