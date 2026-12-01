package com.luniva.audio.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.luniva.audio.mixer.AndroidAudioFocusCoordinator
import com.luniva.audio.mixer.ExoTrackAudioPlayer
import com.luniva.audio.mixer.MixerSnapshot
import com.luniva.audio.mixer.MixerTrackLoadSpec
import com.luniva.audio.mixer.MultiTrackAudioMixer
import com.luniva.audio.timer.PlaybackSessionClock
import com.luniva.audio.timer.SleepTimerController
import com.luniva.core.utils.LocaleHelper
import com.luniva.data.mix.MixTrackSerializer
import com.luniva.data.mix.PresetMixCatalog
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.data.repositories.SoundCatalogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dedicated AndroidX Media3 [MediaSessionService] hosting Luniva's real simultaneous
 * [MultiTrackAudioMixer].
 *
 * Guarantees:
 * - Up to 8 independent looping [ExoTrackAudioPlayer] instances play simultaneously.
 * - Centralized [AndroidAudioFocusCoordinator] prevents track players from stealing focus
 *   from one another while properly handling calls, ducking, and permanent focus loss.
 * - [AudioManager.ACTION_AUDIO_BECOMING_NOISY] pauses all active tracks cleanly when
 *   headphones/Bluetooth disconnect.
 * - Foreground service & lock-screen notification controls manage the complete mix via
 *   [MixerSessionPlayer].
 * - [SleepTimerController] fades out ALL active tracks together and releases all players
 *   upon expiry.
 */
class LunivaPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var preferences: LunivaPreferences
    private lateinit var catalogRepository: SoundCatalogRepository
    private lateinit var sleepTimer: SleepTimerController
    private lateinit var mixer: MultiTrackAudioMixer
    private lateinit var sessionPlayer: MixerSessionPlayer

    private var mediaSession: MediaSession? = null
    private var noisyReceiverRegistered: Boolean = false
    private var isRestoredFromDisk: Boolean = false
    private var isSessionActive: Boolean = false
    private var persistJob: Job? = null
    private val sessionClock = PlaybackSessionClock()
    private var elapsedTickerJob: Job? = null

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                mixer.pauseAll()
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        preferences = LunivaPreferences(applicationContext)
        catalogRepository = SoundCatalogRepository(applicationContext)

        sleepTimer = SleepTimerController(
            scope = serviceScope,
            onFadeMultiplierChanged = { multiplier ->
                mixer.setFadeMultiplier(multiplier)
            },
            onTimerCompleted = {
                isSessionActive = false
                sessionClock.reset(startRunning = false)
                stopElapsedTicker()
                mixer.stopAllAndReleasePlayers(clearTracks = false)
            }
        )

        val focusCoordinator = AndroidAudioFocusCoordinator(this)
        mixer = MultiTrackAudioMixer(
            playerFactory = { soundId, assetUri ->
                ExoTrackAudioPlayer(
                    context = applicationContext,
                    looper = Looper.getMainLooper(),
                    soundId = soundId,
                    assetUri = assetUri
                )
            },
            audioFocusCoordinator = focusCoordinator,
            onStateChanged = { snapshot ->
                onMixerSnapshotChanged(snapshot)
            }
        )

        sessionPlayer = MixerSessionPlayer(
            looper = Looper.getMainLooper(),
            mixer = mixer,
            resolveTitle = { snap -> resolveNotificationTitle(snap) },
            resolveSubtitle = { snap -> resolveNotificationSubtitle(snap) },
            onStopSessionRequested = {
                stopCompleteSession()
            }
        )

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionPendingIntent)
            .setCallback(sessionCallback)
            .build()

        registerBecomingNoisyReceiver()

        // Restore persisted mixer tracks, individual volumes & master volume WITHOUT auto-playing
        serviceScope.launch {
            val savedPrefs = preferences.preferencesFlow.first()
            sleepTimer.setFadeOutEnabled(savedPrefs.timerFadeOutEnabled)

            val resolvedTracks = savedPrefs.persistedMixerTracks.mapNotNull { entry ->
                val sound = catalogRepository.getById(entry.soundId) ?: return@mapNotNull null
                Triple(sound.id, sound.assetUriString, entry.volume)
            }
            val enabledIds = savedPrefs.persistedMixerTracks
                .filter { it.isEnabled }
                .map { it.soundId }
                .toSet()

            mixer.restoreConfiguration(
                persistedTracks = resolvedTracks,
                enabledIds = enabledIds,
                masterVol = savedPrefs.defaultVolume,
                selectedId = savedPrefs.selectedSoundId
            )
            isRestoredFromDisk = true
            onMixerSnapshotChanged(mixer.snapshot.value)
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
        // Keep playing in background if any tracks are actively playing; stop cleanly if paused/idle.
        if (!mixer.snapshot.value.isPlaying) {
            sleepTimer.cancel()
            stopSelf()
        }
    }

    override fun onDestroy() {
        unregisterBecomingNoisyReceiver()
        persistJob?.cancel()
        stopElapsedTicker()
        sessionClock.reset(startRunning = false)
        sleepTimer.cancel()
        mixer.releaseAll()
        mediaSession?.release()
        mediaSession = null
        isSessionActive = false
        LunivaPlaybackStateHolder.update { state ->
            PlaybackUiState(masterVolume = state.masterVolume)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun registerBecomingNoisyReceiver() {
        if (!noisyReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterBecomingNoisyReceiver() {
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(becomingNoisyReceiver) }
            noisyReceiverRegistered = false
        }
    }

    @OptIn(UnstableApi::class)
    private fun onMixerSnapshotChanged(snapshot: MixerSnapshot) {
        if (snapshot.isPlaying) {
            isSessionActive = true
        }
        if (snapshot.tracks.isEmpty()) {
            isSessionActive = false
            sessionClock.reset(startRunning = false)
            stopElapsedTicker()
        } else {
            sessionClock.onPlayingChanged(snapshot.isPlaying)
            if (snapshot.isPlaying) {
                startElapsedTickerIfNeeded()
            } else {
                stopElapsedTicker()
            }
        }

        val currentElapsed = sessionClock.currentElapsedMs()
        LunivaPlaybackStateHolder.update { current ->
            current
                .withMixerSnapshot(snapshot)
                .copy(
                    hasActiveSession = isSessionActive && snapshot.tracks.isNotEmpty(),
                    sessionElapsedMs = currentElapsed
                )
        }

        if (::sessionPlayer.isInitialized) {
            sessionPlayer.notifyMixerStateChanged()
        }

        if (isRestoredFromDisk) {
            schedulePersistMixerConfig(snapshot)
        }
    }

    private fun startElapsedTickerIfNeeded() {
        if (elapsedTickerJob?.isActive == true) return
        elapsedTickerJob = serviceScope.launch {
            while (sessionClock.isRunning) {
                LunivaPlaybackStateHolder.update { current ->
                    current.copy(sessionElapsedMs = sessionClock.currentElapsedMs())
                }
                delay(1_000L)
            }
        }
    }

    private fun stopElapsedTicker() {
        elapsedTickerJob?.cancel()
        elapsedTickerJob = null
    }

    private fun schedulePersistMixerConfig(snapshot: MixerSnapshot) {
        persistJob?.cancel()
        persistJob = serviceScope.launch {
            delay(250L)
            preferences.saveMixerConfiguration(
                tracks = mixer.getPersistedTracks(),
                selectedSoundId = snapshot.selectedSoundId,
                masterVolume = snapshot.masterVolume
            )
        }
    }

    private fun stopCompleteSession() {
        sleepTimer.cancel()
        isSessionActive = false
        sessionClock.reset(startRunning = false)
        stopElapsedTicker()
        mixer.stopAllAndReleasePlayers(clearTracks = false)
    }

    private fun localizedContext(): Context {
        return LocaleHelper.createLocalizedContext(
            applicationContext,
            LocaleHelper.getSavedLanguageSync(applicationContext)
        )
    }

    private fun resolveNotificationTitle(snapshot: MixerSnapshot): String {
        val ctx = localizedContext()
        if (snapshot.activeMixIsPreset && !snapshot.activeMixId.isNullOrBlank()) {
            val preset = PresetMixCatalog.getById(snapshot.activeMixId)
            if (preset != null) {
                return ctx.getString(preset.titleRes)
            }
        }
        if (!snapshot.activeMixIsPreset && !snapshot.activeMixName.isNullOrBlank()) {
            return snapshot.activeMixName
        }

        val enabled = snapshot.activeTracks
        val primaryId = snapshot.selectedSoundId
            ?.takeIf { id -> enabled.any { it.soundId == id } }
            ?: enabled.firstOrNull()?.soundId
            ?: snapshot.tracks.firstOrNull()?.soundId
        val primarySound = catalogRepository.getById(primaryId)
        val primaryTitle = primarySound?.let { ctx.getString(it.titleRes) }
            ?: ctx.getString(R.string.app_name)

        return if (enabled.size > 1) {
            "$primaryTitle + ${enabled.size - 1}"
        } else {
            primaryTitle
        }
    }

    private fun resolveNotificationSubtitle(snapshot: MixerSnapshot): String {
        val ctx = localizedContext()
        val count = snapshot.activeTrackCount
        return if (count > 1) {
            ctx.getString(R.string.mixer_active_count, count)
        } else {
            ctx.getString(R.string.brand_tagline)
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val builder = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
            LunivaSessionCommands.ALL_CUSTOM_COMMANDS.forEach { builder.add(it) }

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(builder.build())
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
                LunivaSessionCommands.ACTION_ADD_OR_ACTIVATE_TRACK -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    val assetUri = args.getString(LunivaSessionCommands.EXTRA_ASSET_URI)
                        ?: catalogRepository.getById(soundId)?.assetUriString
                    val initialVolume = args.getFloat(
                        LunivaSessionCommands.EXTRA_VOLUME,
                        MultiTrackAudioMixer.DEFAULT_TRACK_VOLUME
                    )
                    val selectTrack = args.getBoolean(LunivaSessionCommands.EXTRA_SELECT_TRACK, true)
                    val startImmediately = args.getBoolean(LunivaSessionCommands.EXTRA_START_IMMEDIATELY, true)

                    if (!soundId.isNullOrBlank() && !assetUri.isNullOrBlank()) {
                        if (startImmediately) {
                            isSessionActive = true
                        }
                        mixer.addOrActivateTrack(
                            soundId = soundId,
                            assetUri = assetUri,
                            initialVolume = initialVolume,
                            selectTrack = selectTrack,
                            startImmediately = startImmediately
                        )
                        serviceScope.launch {
                            preferences.recordSoundPlayed(soundId)
                        }
                    }
                }

                LunivaSessionCommands.ACTION_TOGGLE_TRACK_ENABLED -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    if (!soundId.isNullOrBlank()) {
                        mixer.toggleTrackEnabled(soundId)
                    }
                }

                LunivaSessionCommands.ACTION_SET_TRACK_ENABLED -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    val enabled = args.getBoolean(LunivaSessionCommands.EXTRA_ENABLED, true)
                    if (!soundId.isNullOrBlank()) {
                        mixer.setTrackEnabled(soundId, enabled)
                    }
                }

                LunivaSessionCommands.ACTION_REMOVE_TRACK -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    if (!soundId.isNullOrBlank()) {
                        mixer.removeTrack(soundId)
                    }
                }

                LunivaSessionCommands.ACTION_REPLACE_TRACK -> {
                    val oldSoundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    val newSoundId = args.getString(LunivaSessionCommands.EXTRA_NEW_SOUND_ID)
                    val newAssetUri = args.getString(LunivaSessionCommands.EXTRA_ASSET_URI)
                        ?: catalogRepository.getById(newSoundId)?.assetUriString
                    if (!oldSoundId.isNullOrBlank() && !newSoundId.isNullOrBlank() && !newAssetUri.isNullOrBlank()) {
                        mixer.replaceTrack(oldSoundId, newSoundId, newAssetUri)
                        serviceScope.launch {
                            preferences.recordSoundPlayed(newSoundId)
                        }
                    }
                }

                LunivaSessionCommands.ACTION_SELECT_TRACK -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    if (!soundId.isNullOrBlank()) {
                        mixer.selectTrack(soundId)
                    }
                }

                LunivaSessionCommands.ACTION_SET_TRACK_VOLUME -> {
                    val soundId = args.getString(LunivaSessionCommands.EXTRA_SOUND_ID)
                    val volume = args.getFloat(
                        LunivaSessionCommands.EXTRA_VOLUME,
                        MultiTrackAudioMixer.DEFAULT_TRACK_VOLUME
                    )
                    if (!soundId.isNullOrBlank()) {
                        mixer.setTrackVolume(soundId, volume)
                    }
                }

                LunivaSessionCommands.ACTION_SET_MASTER_VOLUME -> {
                    val volume = args.getFloat(
                        LunivaSessionCommands.EXTRA_VOLUME,
                        mixer.snapshot.value.masterVolume
                    )
                    mixer.setMasterVolume(volume)
                }

                LunivaSessionCommands.ACTION_PLAY_ALL -> {
                    isSessionActive = true
                    mixer.playAll()
                }

                LunivaSessionCommands.ACTION_PAUSE_ALL -> {
                    mixer.pauseAll()
                }

                LunivaSessionCommands.ACTION_STOP_SESSION -> {
                    stopCompleteSession()
                }

                LunivaSessionCommands.ACTION_LOAD_MIX -> {
                    val serializedTracks = args.getString(LunivaSessionCommands.EXTRA_MIX_TRACKS_SERIALIZED).orEmpty()
                    val mixId = args.getString(LunivaSessionCommands.EXTRA_MIX_ID)
                    val mixName = args.getString(LunivaSessionCommands.EXTRA_MIX_NAME)
                    val isPreset = args.getBoolean(LunivaSessionCommands.EXTRA_MIX_IS_PRESET, false)
                    val presetSourceId = args.getString(LunivaSessionCommands.EXTRA_MIX_PRESET_SOURCE_ID)
                    val startImmediately = args.getBoolean(LunivaSessionCommands.EXTRA_START_IMMEDIATELY, true)

                    val resolvedSpecs = MixTrackSerializer.parse(serializedTracks).mapNotNull { entry ->
                        val sound = catalogRepository.getById(entry.soundId)
                            ?.takeIf { it.isPlayableNow } ?: return@mapNotNull null
                        MixerTrackLoadSpec(
                            soundId = sound.id,
                            assetUri = sound.assetUriString,
                            volume = entry.volume
                        )
                    }

                    isSessionActive = resolvedSpecs.isNotEmpty() && startImmediately
                    sessionClock.reset(startRunning = false)
                    stopElapsedTicker()
                    mixer.loadMix(
                        tracks = resolvedSpecs,
                        mixId = mixId,
                        mixName = mixName,
                        isPreset = isPreset,
                        presetSourceId = presetSourceId,
                        startImmediately = startImmediately
                    )

                    val firstSoundId = resolvedSpecs.firstOrNull()?.soundId
                    if (firstSoundId != null) {
                        serviceScope.launch {
                            preferences.recordSoundPlayed(firstSoundId)
                        }
                    }
                }

                LunivaSessionCommands.ACTION_UPDATE_ACTIVE_MIX_META -> {
                    val mixId = args.getString(LunivaSessionCommands.EXTRA_MIX_ID)
                    val mixName = args.getString(LunivaSessionCommands.EXTRA_MIX_NAME)
                    val isPreset = args.getBoolean(LunivaSessionCommands.EXTRA_MIX_IS_PRESET, false)
                    val presetSourceId = args.getString(LunivaSessionCommands.EXTRA_MIX_PRESET_SOURCE_ID)
                    mixer.updateActiveMixMetadata(
                        mixId = mixId,
                        mixName = mixName,
                        isPreset = isPreset,
                        presetSourceId = presetSourceId,
                        markUnmodified = true
                    )
                }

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
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }
}
