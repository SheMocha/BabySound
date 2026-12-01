package com.luniva.audio.service

import android.os.Bundle
import androidx.media3.session.SessionCommand

object LunivaSessionCommands {
    // Sleep Timer
    const val ACTION_START_TIMER = "com.luniva.audio.ACTION_START_TIMER"
    const val ACTION_CANCEL_TIMER = "com.luniva.audio.ACTION_CANCEL_TIMER"
    const val ACTION_SET_FADE_OUT = "com.luniva.audio.ACTION_SET_FADE_OUT"

    // Multi-Track Mixer Controls
    const val ACTION_ADD_OR_ACTIVATE_TRACK = "com.luniva.audio.ACTION_ADD_OR_ACTIVATE_TRACK"
    const val ACTION_TOGGLE_TRACK_ENABLED = "com.luniva.audio.ACTION_TOGGLE_TRACK_ENABLED"
    const val ACTION_SET_TRACK_ENABLED = "com.luniva.audio.ACTION_SET_TRACK_ENABLED"
    const val ACTION_REMOVE_TRACK = "com.luniva.audio.ACTION_REMOVE_TRACK"
    const val ACTION_REPLACE_TRACK = "com.luniva.audio.ACTION_REPLACE_TRACK"
    const val ACTION_SELECT_TRACK = "com.luniva.audio.ACTION_SELECT_TRACK"
    const val ACTION_SET_TRACK_VOLUME = "com.luniva.audio.ACTION_SET_TRACK_VOLUME"
    const val ACTION_SET_MASTER_VOLUME = "com.luniva.audio.ACTION_SET_MASTER_VOLUME"
    const val ACTION_PLAY_ALL = "com.luniva.audio.ACTION_PLAY_ALL"
    const val ACTION_PAUSE_ALL = "com.luniva.audio.ACTION_PAUSE_ALL"
    const val ACTION_STOP_SESSION = "com.luniva.audio.ACTION_STOP_SESSION"
    const val ACTION_LOAD_MIX = "com.luniva.audio.ACTION_LOAD_MIX"
    const val ACTION_UPDATE_ACTIVE_MIX_META = "com.luniva.audio.ACTION_UPDATE_ACTIVE_MIX_META"

    // Extras
    const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
    const val EXTRA_FADE_OUT_ENABLED = "extra_fade_out_enabled"
    const val EXTRA_SOUND_ID = "extra_sound_id"
    const val EXTRA_NEW_SOUND_ID = "extra_new_sound_id"
    const val EXTRA_ASSET_URI = "extra_asset_uri"
    const val EXTRA_VOLUME = "extra_volume"
    const val EXTRA_ENABLED = "extra_enabled"
    const val EXTRA_SELECT_TRACK = "extra_select_track"
    const val EXTRA_START_IMMEDIATELY = "extra_start_immediately"
    const val EXTRA_MIX_TRACKS_SERIALIZED = "extra_mix_tracks_serialized"
    const val EXTRA_MIX_ID = "extra_mix_id"
    const val EXTRA_MIX_NAME = "extra_mix_name"
    const val EXTRA_MIX_IS_PRESET = "extra_mix_is_preset"
    const val EXTRA_MIX_PRESET_SOURCE_ID = "extra_mix_preset_source_id"

    // Pre-built SessionCommands
    val CMD_START_TIMER = SessionCommand(ACTION_START_TIMER, Bundle.EMPTY)
    val CMD_CANCEL_TIMER = SessionCommand(ACTION_CANCEL_TIMER, Bundle.EMPTY)
    val CMD_SET_FADE_OUT = SessionCommand(ACTION_SET_FADE_OUT, Bundle.EMPTY)

    val CMD_ADD_OR_ACTIVATE_TRACK = SessionCommand(ACTION_ADD_OR_ACTIVATE_TRACK, Bundle.EMPTY)
    val CMD_TOGGLE_TRACK_ENABLED = SessionCommand(ACTION_TOGGLE_TRACK_ENABLED, Bundle.EMPTY)
    val CMD_SET_TRACK_ENABLED = SessionCommand(ACTION_SET_TRACK_ENABLED, Bundle.EMPTY)
    val CMD_REMOVE_TRACK = SessionCommand(ACTION_REMOVE_TRACK, Bundle.EMPTY)
    val CMD_REPLACE_TRACK = SessionCommand(ACTION_REPLACE_TRACK, Bundle.EMPTY)
    val CMD_SELECT_TRACK = SessionCommand(ACTION_SELECT_TRACK, Bundle.EMPTY)
    val CMD_SET_TRACK_VOLUME = SessionCommand(ACTION_SET_TRACK_VOLUME, Bundle.EMPTY)
    val CMD_SET_MASTER_VOLUME = SessionCommand(ACTION_SET_MASTER_VOLUME, Bundle.EMPTY)
    val CMD_PLAY_ALL = SessionCommand(ACTION_PLAY_ALL, Bundle.EMPTY)
    val CMD_PAUSE_ALL = SessionCommand(ACTION_PAUSE_ALL, Bundle.EMPTY)
    val CMD_STOP_SESSION = SessionCommand(ACTION_STOP_SESSION, Bundle.EMPTY)
    val CMD_LOAD_MIX = SessionCommand(ACTION_LOAD_MIX, Bundle.EMPTY)
    val CMD_UPDATE_ACTIVE_MIX_META = SessionCommand(ACTION_UPDATE_ACTIVE_MIX_META, Bundle.EMPTY)

    val ALL_CUSTOM_COMMANDS: List<SessionCommand> = listOf(
        CMD_START_TIMER,
        CMD_CANCEL_TIMER,
        CMD_SET_FADE_OUT,
        CMD_ADD_OR_ACTIVATE_TRACK,
        CMD_TOGGLE_TRACK_ENABLED,
        CMD_SET_TRACK_ENABLED,
        CMD_REMOVE_TRACK,
        CMD_REPLACE_TRACK,
        CMD_SELECT_TRACK,
        CMD_SET_TRACK_VOLUME,
        CMD_SET_MASTER_VOLUME,
        CMD_PLAY_ALL,
        CMD_PAUSE_ALL,
        CMD_STOP_SESSION,
        CMD_LOAD_MIX,
        CMD_UPDATE_ACTIVE_MIX_META
    )
}
