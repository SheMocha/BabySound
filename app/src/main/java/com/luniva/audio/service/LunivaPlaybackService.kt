package com.luniva.audio.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.luniva.audio.timer.SleepTimerController
import com.luniva.data.preferences.LunivaPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dedicated AndroidX Media3 MediaSessionService managing background audio playback,
 * lock screen & notification media controls, audio focus, headphone disconnection,
 * seamless looping, and background sleep timer execution.
 */
class LunivaPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private lateinit var preferences: LunivaPreferences
    private lateinit var sleepTimer: SleepTimerController

    private var userVolume: Float = 0.70f
    private var fadeMultiplier: Float = 1.0f

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        preferences = LunivaPreferences(applicationContext)

        sleepTimer = SleepTimerController(
            scope = serviceScope,
            onFadeMultiplierChanged = { multiplier ->
                fadeMultiplier = multiplier.coerceIn(0f, 1f)
                applyEffectiveVolume()
            },
            onTimerCompleted = {
                exoPlayer?.pause()
                LunivaPlaybackStateHolder.update { state ->
                    state.copy(isPlaying = false)
                }
            }
        )

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = userVolume
            }

        player.addListener(playerListener)
        exoPlayer = player

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionPendingIntent)
            .setCallback(sessionCallback)
            .build()

        serviceScope.launch {
            val savedPrefs = preferences.preferencesFlow.first()
            userVolume = savedPrefs.defaultVolume
            applyEffectiveVolume()
            sleepTimer.setFadeOutEnabled(savedPrefs.timerFadeOutEnabled)
            LunivaPlaybackStateHolder.update {
                it.copy(userVolume = userVolume)
            }
        }

        serviceScope.launch {
            sleepTimer.state.collect { timerState ->
                LunivaPlaybackStateHolder.update { current ->
                    current.copy(timerState = timerState)
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
        // Keep playing in background if actively playing; stop cleanly if paused/idle.
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            sleepTimer.cancel()
            stopSelf()
        }
    }

    override fun onDestroy() {
        sleepTimer.cancel()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        LunivaPlaybackStateHolder.update {
            PlaybackUiState(userVolume = userVolume)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun applyEffectiveVolume() {
        exoPlayer?.volume = (userVolume * fadeMultiplier).coerceIn(0f, 1f)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            LunivaPlaybackStateHolder.update { state ->
                state.copy(
                    isPlaying = isPlaying,
                    hasActiveSession = (exoPlayer?.mediaItemCount ?: 0) > 0,
                    errorMessage = if (isPlaying) null else state.errorMessage
                )
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val isBuffering = playbackState == Player.STATE_BUFFERING
            val hasMedia = (exoPlayer?.mediaItemCount ?: 0) > 0 && playbackState != Player.STATE_IDLE
            LunivaPlaybackStateHolder.update { state ->
                state.copy(
                    isBuffering = isBuffering,
                    hasActiveSession = hasMedia
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val soundId = mediaItem?.mediaId?.takeIf { it.isNotBlank() }
            LunivaPlaybackStateHolder.update { state ->
                state.copy(
                    currentSoundId = soundId,
                    hasActiveSession = soundId != null,
                    errorMessage = null
                )
            }
            if (soundId != null) {
                serviceScope.launch {
                    preferences.recordSoundPlayed(soundId)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            LunivaPlaybackStateHolder.update { state ->
                state.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Audio playback error"
                )
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(LunivaSessionCommands.CMD_START_TIMER)
                .add(LunivaSessionCommands.CMD_CANCEL_TIMER)
                .add(LunivaSessionCommands.CMD_SET_FADE_OUT)
                .add(LunivaSessionCommands.CMD_SET_VOLUME)
                .add(LunivaSessionCommands.CMD_STOP_SESSION)
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                LunivaSessionCommands.ACTION_START_TIMER -> {
                    val minutes = args.getInt(LunivaSessionCommands.EXTRA_DURATION_MINUTES, 30)
                    val fadeOut = args.getBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, true)
                    sleepTimer.start(minutes, fadeOut)
                }

                LunivaSessionCommands.ACTION_CANCEL_TIMER -> {
                    sleepTimer.cancel()
                }

                LunivaSessionCommands.ACTION_SET_FADE_OUT -> {
                    val enabled = args.getBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, true)
                    sleepTimer.setFadeOutEnabled(enabled)
                }

                LunivaSessionCommands.ACTION_SET_VOLUME -> {
                    userVolume = args.getFloat(LunivaSessionCommands.EXTRA_VOLUME, userVolume)
                        .coerceIn(0f, 1f)
                    applyEffectiveVolume()
                    LunivaPlaybackStateHolder.update { it.copy(userVolume = userVolume) }
                }

                LunivaSessionCommands.ACTION_STOP_SESSION -> {
                    sleepTimer.cancel()
                    exoPlayer?.stop()
                    exoPlayer?.clearMediaItems()
                    LunivaPlaybackStateHolder.update { state ->
                        state.copy(
                            currentSoundId = null,
                            isPlaying = false,
                            isBuffering = false,
                            hasActiveSession = false,
                            errorMessage = null
                        )
                    }
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }
}
