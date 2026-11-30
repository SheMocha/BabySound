package com.luniva.audio.service

import android.os.Bundle
import androidx.media3.session.SessionCommand

object LunivaSessionCommands {
    const val ACTION_START_TIMER = "com.luniva.audio.ACTION_START_TIMER"
    const val ACTION_CANCEL_TIMER = "com.luniva.audio.ACTION_CANCEL_TIMER"
    const val ACTION_SET_FADE_OUT = "com.luniva.audio.ACTION_SET_FADE_OUT"
    const val ACTION_SET_VOLUME = "com.luniva.audio.ACTION_SET_VOLUME"
    const val ACTION_STOP_SESSION = "com.luniva.audio.ACTION_STOP_SESSION"

    const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
    const val EXTRA_FADE_OUT_ENABLED = "extra_fade_out_enabled"
    const val EXTRA_VOLUME = "extra_volume"

    val CMD_START_TIMER = SessionCommand(ACTION_START_TIMER, Bundle.EMPTY)
    val CMD_CANCEL_TIMER = SessionCommand(ACTION_CANCEL_TIMER, Bundle.EMPTY)
    val CMD_SET_FADE_OUT = SessionCommand(ACTION_SET_FADE_OUT, Bundle.EMPTY)
    val CMD_SET_VOLUME = SessionCommand(ACTION_SET_VOLUME, Bundle.EMPTY)
    val CMD_STOP_SESSION = SessionCommand(ACTION_STOP_SESSION, Bundle.EMPTY)
}
