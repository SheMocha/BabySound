package com.luniva.audio.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.luniva.audio.service.LunivaPlaybackService
import com.luniva.audio.service.LunivaPlaybackStateHolder
import com.luniva.audio.service.LunivaSessionCommands
import com.luniva.data.models.SoundItem
import com.luniva.data.repositories.SoundCatalogRepository

/**
 * Application-scoped MediaController bridge to LunivaPlaybackService.
 * Populates ExoPlayer with the full local catalog playlist while maintaining
 * REPEAT_MODE_ONE so the selected sound loops continuously, yet lock-screen and
 * notification Previous/Next controls switch sounds seamlessly.
 */
class LunivaAudioController(
    private val appContext: Context,
    private val catalogRepository: SoundCatalogRepository
) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val pendingActions = ArrayDeque<(MediaController) -> Unit>()

    private fun ensureConnected(action: (MediaController) -> Unit) {
        val current = mediaController
        if (current != null && current.isConnected) {
            action(current)
            return
        }

        pendingActions.addLast(action)

        if (controllerFuture == null) {
            val token = SessionToken(
                appContext,
                ComponentName(appContext, LunivaPlaybackService::class.java)
            )
            val future = MediaController.Builder(appContext, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { controller ->
                            mediaController = controller
                            while (pendingActions.isNotEmpty()) {
                                val next = pendingActions.removeFirst()
                                next(controller)
                            }
                        }
                        .onFailure {
                            controllerFuture = null
                            pendingActions.clear()
                        }
                },
                ContextCompat.getMainExecutor(appContext)
            )
        }
    }

    fun warmUpConnection() {
        ensureConnected { /* Establish MediaSession connection early */ }
    }

    private fun buildMediaItems(sounds: List<SoundItem>): List<MediaItem> {
        val localizedContext = com.luniva.core.utils.LocaleHelper.createLocalizedContext(
            appContext,
            com.luniva.core.utils.LocaleHelper.getSavedLanguageSync(appContext)
        )
        return sounds.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(Uri.parse(item.assetUriString))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(localizedContext.getString(item.titleRes))
                        .setArtist(localizedContext.getString(com.example.R.string.app_name))
                        .setSubtitle(localizedContext.getString(item.category.labelRes))
                        .build()
                )
                .build()
        }
    }

    fun playSound(sound: SoundItem) {
        if (!sound.isPlayableNow) return
        val playableCatalog = catalogRepository.allSounds.filter { it.isPlayableNow }
        val targetIndex = playableCatalog.indexOfFirst { it.id == sound.id }.coerceAtLeast(0)
        val mediaItems = buildMediaItems(playableCatalog)

        ensureConnected { controller ->
            val currentId = controller.currentMediaItem?.mediaId
            if (currentId == sound.id && controller.playbackState != Player.STATE_IDLE) {
                if (!controller.isPlaying) {
                    controller.play()
                }
            } else if (controller.mediaItemCount == mediaItems.size && controller.playbackState != Player.STATE_IDLE) {
                controller.seekToDefaultPosition(targetIndex)
                controller.repeatMode = Player.REPEAT_MODE_ONE
                controller.prepare()
                controller.play()
            } else {
                controller.setMediaItems(mediaItems, targetIndex, 0L)
                controller.repeatMode = Player.REPEAT_MODE_ONE
                controller.prepare()
                controller.play()
            }
        }
    }

    fun togglePlayPause(fallbackSound: SoundItem? = null) {
        val currentState = LunivaPlaybackStateHolder.state.value
        if (!currentState.hasActiveSession && fallbackSound != null && fallbackSound.isPlayableNow) {
            playSound(fallbackSound)
            return
        }

        ensureConnected { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else if (controller.mediaItemCount > 0) {
                controller.play()
            } else if (fallbackSound != null && fallbackSound.isPlayableNow) {
                playSound(fallbackSound)
            }
        }
    }

    fun pause() {
        ensureConnected { it.pause() }
    }

    fun stop() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_STOP_SESSION, Bundle.EMPTY)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        LunivaPlaybackStateHolder.update { it.copy(userVolume = clamped) }
        val args = Bundle().apply {
            putFloat(LunivaSessionCommands.EXTRA_VOLUME, clamped)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_VOLUME, args)
        }
    }

    fun startTimer(durationMinutes: Int, fadeOutEnabled: Boolean) {
        val args = Bundle().apply {
            putInt(LunivaSessionCommands.EXTRA_DURATION_MINUTES, durationMinutes)
            putBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, fadeOutEnabled)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_START_TIMER, args)
        }
    }

    fun cancelTimer() {
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_CANCEL_TIMER, Bundle.EMPTY)
        }
    }

    fun setFadeOutEnabled(enabled: Boolean) {
        val args = Bundle().apply {
            putBoolean(LunivaSessionCommands.EXTRA_FADE_OUT_ENABLED, enabled)
        }
        ensureConnected { controller ->
            controller.sendCustomCommand(LunivaSessionCommands.CMD_SET_FADE_OUT, args)
        }
    }
}
