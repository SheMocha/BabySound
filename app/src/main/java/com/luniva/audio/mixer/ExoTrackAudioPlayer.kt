package com.luniva.audio.mixer

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/**
 * Media3 ExoPlayer implementation of a single independent track inside [MultiTrackAudioMixer].
 *
 * CRITICAL: `handleAudioFocus` is explicitly `false` and `handleAudioBecomingNoisy` is `false`
 * on every individual track player so multiple active tracks NEVER steal Android AudioFocus from
 * each other. AudioFocus and noisy-headphone handling are coordinated centrally in
 * [AndroidAudioFocusCoordinator] and `LunivaPlaybackService`.
 */
class ExoTrackAudioPlayer(
    context: Context,
    looper: Looper,
    override val soundId: String,
    override val assetUri: String
) : TrackAudioPlayer {

    private var _appliedVolume: Float = 0.70f
    private var _isReleased: Boolean = false
    private var _playRequested: Boolean = false
    private var prepared: Boolean = false

    @OptIn(UnstableApi::class)
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setLooper(looper)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            /* handleAudioFocus = */ false
        )
        .setHandleAudioBecomingNoisy(false)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(
                MediaItem.Builder()
                    .setMediaId(soundId)
                    .setUri(Uri.parse(assetUri))
                    .build()
            )
        }

    override val isPlaying: Boolean
        get() = !_isReleased && (_playRequested || exoPlayer.isPlaying)

    override val appliedVolume: Float
        get() = _appliedVolume

    override val isReleased: Boolean
        get() = _isReleased

    override fun prepareAndPlay(volume: Float) {
        if (_isReleased) return
        _appliedVolume = volume.coerceIn(0f, 1f)
        _playRequested = true
        exoPlayer.volume = _appliedVolume
        if (!prepared) {
            exoPlayer.prepare()
            prepared = true
        }
        exoPlayer.playWhenReady = true
        exoPlayer.play()
    }

    override fun pause() {
        if (_isReleased) return
        _playRequested = false
        exoPlayer.playWhenReady = false
        exoPlayer.pause()
    }

    override fun setVolume(volume: Float) {
        if (_isReleased) return
        _appliedVolume = volume.coerceIn(0f, 1f)
        exoPlayer.volume = _appliedVolume
    }

    override fun release() {
        if (_isReleased) return
        _isReleased = true
        _playRequested = false
        exoPlayer.playWhenReady = false
        exoPlayer.stop()
        exoPlayer.release()
    }
}

/**
 * Centralized Android AudioManager focus coordinator for the entire multi-track mixer.
 */
class AndroidAudioFocusCoordinator(context: Context) : AudioFocusCoordinator {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var activeListener: AudioFocusEventListener? = null
    private var focusRequest: AudioFocusRequest? = null

    private val changeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> activeListener?.onFocusGained()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> activeListener?.onFocusLostTransient()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> activeListener?.onFocusLostCanDuck()
            AudioManager.AUDIOFOCUS_LOSS -> activeListener?.onFocusLostPermanent()
        }
    }

    override fun requestFocus(listener: AudioFocusEventListener): Boolean {
        activeListener = listener
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = PlatformAudioAttributes.Builder()
                .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(changeListener)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                changeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    override fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(changeListener)
        }
        activeListener = null
    }
}
