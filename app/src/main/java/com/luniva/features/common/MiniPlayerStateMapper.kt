package com.luniva.features.common

import com.luniva.audio.timer.PlaybackTimeFormatter
import com.luniva.audio.timer.SleepTimerState

/**
 * Presentation mode for the redesigned bottom mini-player.
 * Ensures multi-track mixes NEVER masquerade as a single sound.
 */
enum class MiniPlayerDisplayMode {
    SINGLE_SOUND,
    PRESET_MIX,
    SAVED_CUSTOM_MIX,
    AD_HOC_CUSTOM_MIX
}

/**
 * Pure presentation model for the bottom non-seeking progress bar.
 *
 * Truthfulness rules:
 * - Finite Sleep Timer active:
 *   [hasFiniteDuration] = true, [progressFraction] in 0f..1f,
 *   [leftElapsedLabel] = elapsed timer time (MM:SS or H:MM:SS),
 *   [rightLabel] = "-MM:SS" / "-H:MM:SS" remaining.
 * - Continuous Infinite Loop (no finite timer active):
 *   [hasFiniteDuration] = false, [progressFraction] = null (no fake percentage),
 *   [leftElapsedLabel] = real elapsed playback session time,
 *   [rightLabel] = "∞" (never an invented total duration).
 */
data class MiniPlayerProgressModel(
    val hasFiniteDuration: Boolean,
    val leftElapsedLabel: String,
    val rightLabel: String,
    val progressFraction: Float?,
    val isSeekable: Boolean = false
)

/**
 * Pure stateless mapper converting live playback/mixer/timer state into
 * deterministic mini-player presentation values.
 */
object MiniPlayerStateMapper {

    val TIMER_SHORTCUT_MINUTES: List<Int> = listOf(15, 30, 60)

    const val CONTINUOUS_LOOP_SYMBOL: String = "∞"

    fun resolveDisplayMode(
        activeTrackCount: Int,
        hasPresetMatch: Boolean,
        customMixName: String?
    ): MiniPlayerDisplayMode {
        return when {
            hasPresetMatch -> MiniPlayerDisplayMode.PRESET_MIX
            !customMixName.isNullOrBlank() -> MiniPlayerDisplayMode.SAVED_CUSTOM_MIX
            activeTrackCount > 1 -> MiniPlayerDisplayMode.AD_HOC_CUSTOM_MIX
            else -> MiniPlayerDisplayMode.SINGLE_SOUND
        }
    }

    fun resolveProgress(
        sessionElapsedMs: Long,
        timerState: SleepTimerState
    ): MiniPlayerProgressModel {
        val safeSessionElapsed = sessionElapsedMs.coerceAtLeast(0L)
        return if (timerState.isActive && timerState.totalDurationMs > 0L) {
            MiniPlayerProgressModel(
                hasFiniteDuration = true,
                leftElapsedLabel = PlaybackTimeFormatter.formatDuration(timerState.elapsedMs),
                rightLabel = "-${timerState.formattedRemaining()}",
                progressFraction = timerState.elapsedProgress,
                isSeekable = false
            )
        } else {
            MiniPlayerProgressModel(
                hasFiniteDuration = false,
                leftElapsedLabel = PlaybackTimeFormatter.formatDuration(safeSessionElapsed),
                rightLabel = CONTINUOUS_LOOP_SYMBOL,
                progressFraction = null,
                isSeekable = false
            )
        }
    }

    fun resolveHighlightedTimerShortcut(timerState: SleepTimerState): Int? {
        if (!timerState.isActive) return null
        val minutes = timerState.totalDurationMinutes
        return minutes.takeIf { it in TIMER_SHORTCUT_MINUTES }
    }
}
