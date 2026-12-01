package com.luniva.audio.timer

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val totalDurationMs: Long = 0L,
    val remainingMs: Long = 0L,
    val fadeOutEnabled: Boolean = true,
    val isFadingOut: Boolean = false
) {
    val totalDurationMinutes: Int
        get() = if (totalDurationMs > 0L) (totalDurationMs / 60_000L).toInt() else 0

    val elapsedMs: Long
        get() = if (isActive && totalDurationMs > 0L) {
            (totalDurationMs - remainingMs).coerceIn(0L, totalDurationMs)
        } else 0L

    val progress: Float
        get() = if (totalDurationMs > 0L) {
            (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val elapsedProgress: Float
        get() = if (isActive && totalDurationMs > 0L) {
            (elapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    fun formattedRemaining(): String {
        val totalSeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}

/**
 * Service-scoped sleep timer backed by monotonic elapsedRealtime so countdowns remain accurate
 * when the screen is off or the Activity is destroyed.
 */
class SleepTimerController(
    private val scope: CoroutineScope,
    private val onFadeMultiplierChanged: (Float) -> Unit,
    private val onTimerCompleted: () -> Unit
) {
    companion object {
        const val FADE_WINDOW_MS = 30_000L
        private const val TICK_INTERVAL_MS = 500L
    }

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var endElapsedRealtimeMs: Long = 0L

    fun start(durationMinutes: Int, fadeOutEnabled: Boolean) {
        val safeMinutes = durationMinutes.coerceIn(1, 480)
        val durationMs = safeMinutes * 60_000L
        timerJob?.cancel()
        onFadeMultiplierChanged(1f)

        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + durationMs
        _state.value = SleepTimerState(
            isActive = true,
            totalDurationMs = durationMs,
            remainingMs = durationMs,
            fadeOutEnabled = fadeOutEnabled,
            isFadingOut = false
        )

        timerJob = scope.launch {
            while (isActive) {
                val remaining = (endElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                val fadeEnabled = _state.value.fadeOutEnabled

                if (remaining <= 0L) {
                    onFadeMultiplierChanged(0f)
                    _state.value = SleepTimerState(fadeOutEnabled = fadeEnabled)
                    onTimerCompleted()
                    onFadeMultiplierChanged(1f)
                    break
                }

                val isFading = fadeEnabled && remaining <= FADE_WINDOW_MS
                if (isFading) {
                    val effectiveWindow = minOf(FADE_WINDOW_MS, durationMs)
                    val multiplier = (remaining.toFloat() / effectiveWindow.toFloat()).coerceIn(0.05f, 1f)
                    onFadeMultiplierChanged(multiplier)
                } else {
                    onFadeMultiplierChanged(1f)
                }

                _state.value = _state.value.copy(
                    isActive = true,
                    remainingMs = remaining,
                    isFadingOut = isFading
                )
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    fun setFadeOutEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(fadeOutEnabled = enabled)
        if (!enabled) {
            onFadeMultiplierChanged(1f)
            _state.value = _state.value.copy(isFadingOut = false)
        }
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        onFadeMultiplierChanged(1f)
        _state.value = SleepTimerState(fadeOutEnabled = _state.value.fadeOutEnabled)
    }
}
