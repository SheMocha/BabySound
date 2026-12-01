package com.luniva.audio.timer

import android.os.SystemClock

/**
 * Pure, monotonic elapsed-time accumulator for the active playback session.
 *
 * Counts ONLY time spent actively playing (pauses cleanly when audio pauses,
 * resumes accurately without drift when audio resumes, and resets cleanly when
 * the session stops or a brand-new mix is loaded).
 */
class PlaybackSessionClock(
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var accumulatedMs: Long = 0L
    private var runningSinceMs: Long? = null

    val isRunning: Boolean
        get() = runningSinceMs != null

    fun onPlayingChanged(isPlaying: Boolean) {
        val now = elapsedRealtimeProvider()
        if (isPlaying) {
            if (runningSinceMs == null) {
                runningSinceMs = now
            }
        } else {
            val startedAt = runningSinceMs
            if (startedAt != null) {
                accumulatedMs += (now - startedAt).coerceAtLeast(0L)
                runningSinceMs = null
            }
        }
    }

    fun reset(startRunning: Boolean = false) {
        accumulatedMs = 0L
        runningSinceMs = if (startRunning) elapsedRealtimeProvider() else null
    }

    fun currentElapsedMs(): Long {
        val startedAt = runningSinceMs
        val liveDelta = if (startedAt != null) {
            (elapsedRealtimeProvider() - startedAt).coerceAtLeast(0L)
        } else {
            0L
        }
        return (accumulatedMs + liveDelta).coerceAtLeast(0L)
    }
}

/**
 * Shared time formatter for elapsed playback duration and timer display.
 * Formats under 1 hour as MM:SS and 1 hour or more as H:MM:SS.
 */
object PlaybackTimeFormatter {
    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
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
