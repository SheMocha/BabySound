package com.luniva.audio.service

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.luniva.audio.mixer.MixerSnapshot
import com.luniva.audio.mixer.MultiTrackAudioMixer

/**
 * Media3 [SimpleBasePlayer] adapter that represents the COMPLETE multi-sound mix to Android's
 * [androidx.media3.session.MediaSession] and [androidx.media3.session.MediaSessionService].
 *
 * Lock-screen and notification Play / Pause / Stop buttons control ALL active tracks together,
 * while foreground service promotion keeps the full mix playing reliably with the screen locked.
 */
@OptIn(UnstableApi::class)
class MixerSessionPlayer(
    looper: Looper,
    private val mixer: MultiTrackAudioMixer,
    private val resolveTitle: (MixerSnapshot) -> String,
    private val resolveSubtitle: (MixerSnapshot) -> String,
    private val onStopSessionRequested: () -> Unit
) : SimpleBasePlayer(looper) {

    fun notifyMixerStateChanged() {
        invalidateState()
    }

    override fun getState(): State {
        val snap = mixer.snapshot.value
        val hasTracks = snap.tracks.isNotEmpty()
        val playbackState = if (hasTracks && (snap.isPlaying || snap.activeTrackCount > 0)) {
            Player.STATE_READY
        } else {
            Player.STATE_IDLE
        }

        val title = resolveTitle(snap)
        val subtitle = resolveSubtitle(snap)

        val playlist = if (hasTracks) {
            listOf(
                MediaItemData.Builder("luniva_mix_session")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setSubtitle(subtitle)
                            .setArtist("Luniva")
                            .build()
                    )
                    .build()
            )
        } else {
            emptyList()
        }

        val commands = Player.Commands.Builder()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_STOP)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_GET_METADATA)
            .build()

        val stateBuilder = State.Builder()
            .setAvailableCommands(commands)
            .setPlayWhenReady(snap.isPlaying, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackState)
            .setPlaylist(playlist)

        if (playlist.isNotEmpty()) {
            stateBuilder.setCurrentMediaItemIndex(0)
        } else {
            stateBuilder.setCurrentMediaItemIndex(C.INDEX_UNSET)
        }

        return stateBuilder.build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) {
            mixer.playAll()
        } else {
            mixer.pauseAll()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        onStopSessionRequested()
        return Futures.immediateVoidFuture()
    }
}
