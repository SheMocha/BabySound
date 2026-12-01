package com.luniva.audio.mixer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Centralized multi-track simultaneous audio mixer supporting up to [MAX_SIMULTANEOUS_TRACKS]
 * independent looping sound tracks playing at the exact same time.
 *
 * Key guarantees:
 * - Each enabled track owns its own independent [TrackAudioPlayer] (Media3 ExoPlayer in Android).
 * - Adding or starting a new track NEVER stops existing active tracks.
 * - Disabling or removing one track releases ONLY that track's player; all other active tracks continue playing.
 * - Individual track volume (0..100%) and Master volume (0..100%) combine multiplicatively
 *   (`effective = trackVolume * masterVolume * fadeMultiplier * duckMultiplier`) without ever
 *   overwriting individual track volumes.
 * - Audio focus is coordinated centrally via [AudioFocusCoordinator] so tracks never compete.
 * - Duplicate players for the same `soundId` are impossible.
 */
class MultiTrackAudioMixer(
    private val playerFactory: (soundId: String, assetUri: String) -> TrackAudioPlayer,
    private val audioFocusCoordinator: AudioFocusCoordinator,
    private val onStateChanged: (MixerSnapshot) -> Unit = {}
) : AudioFocusEventListener {

    companion object {
        /** Supports up to 8 simultaneous tracks (exceeding the minimum 5-track requirement). */
        const val MAX_SIMULTANEOUS_TRACKS = 8
        const val DEFAULT_TRACK_VOLUME = 0.70f
        const val DEFAULT_MASTER_VOLUME = 0.80f
        private const val DUCK_VOLUME_MULTIPLIER = 0.25f
    }

    private data class TrackSlot(
        val soundId: String,
        val assetUri: String,
        var volume: Float,
        var isEnabled: Boolean,
        var player: TrackAudioPlayer? = null
    )

    private val lock = Any()
    private val slots = LinkedHashMap<String, TrackSlot>()

    private var selectedSoundId: String? = null
    private var masterVolume: Float = DEFAULT_MASTER_VOLUME
    private var fadeMultiplier: Float = 1.0f
    private var duckMultiplier: Float = 1.0f
    private var isPlaying: Boolean = false
    private var resumeOnFocusGain: Boolean = false
    private var hasAudioFocus: Boolean = false
    private var errorMessage: String? = null

    private var activeMixId: String? = null
    private var activeMixName: String? = null
    private var activeMixIsPreset: Boolean = false
    private var activeMixPresetSourceId: String? = null
    private var isMixModified: Boolean = false

    private val _snapshot = MutableStateFlow(MixerSnapshot())
    val snapshot: StateFlow<MixerSnapshot> = _snapshot.asStateFlow()

    /**
     * Restores persisted mixer slots & volumes without auto-starting audio playback.
     */
    fun restoreConfiguration(
        persistedTracks: List<Triple<String, String, Float>>, // (soundId, assetUri, volume)
        enabledIds: Set<String>,
        masterVol: Float,
        selectedId: String?
    ) {
        synchronized(lock) {
            if (isPlaying || slots.isNotEmpty()) return
            masterVolume = masterVol.coerceIn(0f, 1f)
            persistedTracks.distinctBy { it.first }.take(MAX_SIMULTANEOUS_TRACKS).forEach { (id, uri, vol) ->
                slots[id] = TrackSlot(
                    soundId = id,
                    assetUri = uri,
                    volume = vol.coerceIn(0f, 1f),
                    isEnabled = enabledIds.contains(id),
                    player = null
                )
            }
            selectedSoundId = selectedId?.takeIf { slots.containsKey(it) } ?: slots.keys.firstOrNull()
            publishSnapshotLocked()
        }
    }

    /**
     * Atomically replaces the current mix with [tracks] (e.g. from a Ready Mix preset, a saved
     * Custom Mix, or an empty studio session).
     *
     * Strictly releases ALL previous track players first so old sounds NEVER keep playing in the
     * background, prevents duplicate players, applies exact per-track volumes, and starts all
     * tracks simultaneously if [startImmediately] is true.
     */
    fun loadMix(
        tracks: List<MixerTrackLoadSpec>,
        mixId: String? = null,
        mixName: String? = null,
        isPreset: Boolean = false,
        presetSourceId: String? = null,
        startImmediately: Boolean = true
    ) {
        synchronized(lock) {
            // 1. Cleanly stop & release every previously running player
            slots.values.forEach { slot ->
                slot.player?.release()
                slot.player = null
            }
            slots.clear()

            // 2. Populate new mix slots without duplicates
            tracks.distinctBy { it.soundId }.take(MAX_SIMULTANEOUS_TRACKS).forEach { spec ->
                slots[spec.soundId] = TrackSlot(
                    soundId = spec.soundId,
                    assetUri = spec.assetUri,
                    volume = spec.volume.coerceIn(0f, 1f),
                    isEnabled = true,
                    player = null
                )
            }

            selectedSoundId = slots.keys.firstOrNull()
            fadeMultiplier = 1.0f
            activeMixId = mixId
            activeMixName = mixName
            activeMixIsPreset = isPreset
            activeMixPresetSourceId = presetSourceId
            isMixModified = false
            resumeOnFocusGain = false
            errorMessage = null

            if (slots.isEmpty() || !startImmediately) {
                isPlaying = false
                abandonFocusLocked()
            } else {
                isPlaying = true
                syncPlayersLocked()
            }
            publishSnapshotLocked()
        }
    }

    /**
     * Updates the active mix identity (e.g. after saving a new mix, saving changes, renaming,
     * or deleting the active mix) WITHOUT interrupting playing audio.
     */
    fun updateActiveMixMetadata(
        mixId: String?,
        mixName: String?,
        isPreset: Boolean,
        presetSourceId: String?,
        markUnmodified: Boolean = true
    ) {
        synchronized(lock) {
            activeMixId = mixId
            activeMixName = mixName
            activeMixIsPreset = isPreset
            activeMixPresetSourceId = presetSourceId
            if (markUnmodified) {
                isMixModified = false
            }
            publishSnapshotLocked()
        }
    }

    /**
     * Adds a sound to the mixer (or activates it if already present) WITHOUT stopping any other
     * active tracks. If [autoStartIfMixerIdle] is true and mixer isn't playing, starts playback.
     * If mixer is already playing, immediately starts this new track simultaneously!
     */
    fun addOrActivateTrack(
        soundId: String,
        assetUri: String,
        initialVolume: Float = DEFAULT_TRACK_VOLUME,
        selectTrack: Boolean = true,
        startImmediately: Boolean = true
    ): Boolean {
        synchronized(lock) {
            val existing = slots[soundId]
            if (existing != null) {
                existing.isEnabled = true
                if (selectTrack) selectedSoundId = soundId
                if (startImmediately) {
                    isPlaying = true
                }
                syncPlayersLocked()
                publishSnapshotLocked()
                return true
            }

            // Enforce track cap cleanly: replace an inactive/disabled slot first if at capacity
            if (slots.size >= MAX_SIMULTANEOUS_TRACKS) {
                val removableDisabled = slots.values.firstOrNull { !it.isEnabled }
                if (removableDisabled != null) {
                    removableDisabled.player?.release()
                    slots.remove(removableDisabled.soundId)
                } else {
                    return false
                }
            }

            slots[soundId] = TrackSlot(
                soundId = soundId,
                assetUri = assetUri,
                volume = initialVolume.coerceIn(0f, 1f),
                isEnabled = true,
                player = null
            )
            if (activeMixId != null) isMixModified = true
            if (selectTrack) selectedSoundId = soundId
            if (startImmediately) {
                isPlaying = true
            }
            syncPlayersLocked()
            publishSnapshotLocked()
            return true
        }
    }

    /**
     * Replaces one slot's sound in-place while preserving all other active tracks untouched.
     */
    fun replaceTrack(
        oldSoundId: String,
        newSoundId: String,
        newAssetUri: String
    ) {
        synchronized(lock) {
            if (oldSoundId == newSoundId) return
            val oldSlot = slots[oldSoundId] ?: return
            val preservedVol = oldSlot.volume
            val preservedEnabled = oldSlot.isEnabled
            oldSlot.player?.release()

            // Rebuild LinkedHashMap preserving slot visual order without duplicates
            val ordered = LinkedHashMap<String, TrackSlot>()
            for ((key, value) in slots) {
                if (key == oldSoundId) {
                    if (!slots.containsKey(newSoundId)) {
                        ordered[newSoundId] = TrackSlot(
                            soundId = newSoundId,
                            assetUri = newAssetUri,
                            volume = preservedVol,
                            isEnabled = preservedEnabled,
                            player = null
                        )
                    }
                } else {
                    ordered[key] = value
                }
            }
            slots.clear()
            slots.putAll(ordered)
            if (activeMixId != null) isMixModified = true
            if (selectedSoundId == oldSoundId) {
                selectedSoundId = newSoundId
            }
            syncPlayersLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Enables or disables a single track independently WITHOUT affecting any other active tracks.
     * Disabling releases that track's player cleanly.
     */
    fun setTrackEnabled(soundId: String, enabled: Boolean) {
        synchronized(lock) {
            val slot = slots[soundId] ?: return
            slot.isEnabled = enabled
            if (activeMixId != null) isMixModified = true
            if (!enabled) {
                slot.player?.release()
                slot.player = null
                // If zero tracks remain enabled, mark mixer paused and abandon audio focus
                if (slots.values.none { it.isEnabled }) {
                    isPlaying = false
                    abandonFocusLocked()
                }
            } else if (isPlaying) {
                // Mixer is already playing -> start this track immediately alongside others
                syncPlayersLocked()
            }
            publishSnapshotLocked()
        }
    }

    /**
     * Toggles a single track on/off. If the mixer is paused and user enables a track,
     * starts the mix cleanly.
     */
    fun toggleTrackEnabled(soundId: String) {
        synchronized(lock) {
            val slot = slots[soundId] ?: return
            val newEnabled = !slot.isEnabled
            slot.isEnabled = newEnabled
            if (activeMixId != null) isMixModified = true
            if (!newEnabled) {
                slot.player?.release()
                slot.player = null
                if (slots.values.none { it.isEnabled }) {
                    isPlaying = false
                    abandonFocusLocked()
                }
            } else {
                isPlaying = true
                syncPlayersLocked()
            }
            publishSnapshotLocked()
        }
    }

    /**
     * Removes a track from the mixer and releases ONLY its player.
     * All remaining active tracks continue playing uninterrupted!
     */
    fun removeTrack(soundId: String) {
        synchronized(lock) {
            val removed = slots.remove(soundId) ?: return
            removed.player?.release()
            removed.player = null
            if (activeMixId != null) isMixModified = true

            if (selectedSoundId == soundId) {
                selectedSoundId = slots.values.firstOrNull { it.isEnabled }?.soundId
                    ?: slots.keys.firstOrNull()
            }
            if (slots.values.none { it.isEnabled }) {
                isPlaying = false
                abandonFocusLocked()
            }
            publishSnapshotLocked()
        }
    }

    /**
     * Updates the spotlighted track shown in the large central illustration.
     * NEVER stops or modifies playback of any track!
     */
    fun selectTrack(soundId: String) {
        synchronized(lock) {
            if (slots.containsKey(soundId)) {
                selectedSoundId = soundId
                publishSnapshotLocked()
            }
        }
    }

    /**
     * Sets ONLY [soundId]'s individual volume (0..1f).
     * Never alters any other track's volume or master volume.
     */
    fun setTrackVolume(soundId: String, volume: Float) {
        synchronized(lock) {
            val slot = slots[soundId] ?: return
            val clamped = volume.coerceIn(0f, 1f)
            if (slot.volume != clamped && activeMixId != null) {
                isMixModified = true
            }
            slot.volume = clamped
            slot.player?.setVolume(computeEffectiveVolumeLocked(slot))
            publishSnapshotLocked()
        }
    }

    /**
     * Sets the overall Master Volume (0..1f) scaling ALL active tracks together
     * WITHOUT overwriting any track's individual saved volume.
     */
    fun setMasterVolume(volume: Float) {
        synchronized(lock) {
            masterVolume = volume.coerceIn(0f, 1f)
            applyVolumesToAllActivePlayersLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Applied by SleepTimerController during gradual 30-second fade-out across ALL active tracks.
     */
    fun setFadeMultiplier(multiplier: Float) {
        synchronized(lock) {
            fadeMultiplier = multiplier.coerceIn(0f, 1f)
            applyVolumesToAllActivePlayersLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Starts or resumes ALL enabled tracks simultaneously.
     * If all loaded slots are disabled, enables the selected (or first) track so Play always works.
     */
    fun playAll() {
        synchronized(lock) {
            if (slots.isEmpty()) return
            if (slots.values.none { it.isEnabled }) {
                val target = slots[selectedSoundId] ?: slots.values.first()
                target.isEnabled = true
            }
            isPlaying = true
            resumeOnFocusGain = false
            syncPlayersLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Pauses ALL active tracks simultaneously while preserving mixer slots and individual volumes.
     */
    fun pauseAll() {
        synchronized(lock) {
            isPlaying = false
            resumeOnFocusGain = false
            slots.values.forEach { slot ->
                slot.player?.pause()
            }
            abandonFocusLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Stops ALL active tracks and releases all underlying audio player resources (used by
     * Sleep Timer expiration and Mini-Player Stop button), while preserving saved track list
     * and individual volumes so the user can restart their mix cleanly next time.
     */
    fun stopAllAndReleasePlayers(clearTracks: Boolean = false) {
        synchronized(lock) {
            isPlaying = false
            resumeOnFocusGain = false
            fadeMultiplier = 1.0f
            duckMultiplier = 1.0f
            slots.values.forEach { slot ->
                slot.player?.release()
                slot.player = null
            }
            if (clearTracks) {
                slots.clear()
                selectedSoundId = null
            }
            abandonFocusLocked()
            publishSnapshotLocked()
        }
    }

    /**
     * Full teardown on Service.onDestroy().
     */
    fun releaseAll() {
        stopAllAndReleasePlayers(clearTracks = true)
    }

    fun getPersistedTracks(): List<PersistedMixerTrack> = synchronized(lock) {
        slots.values.map { PersistedMixerTrack(it.soundId, it.volume, it.isEnabled) }
    }

    /** Exposed for verification tests to inspect active live player instances. */
    internal fun activePlayersForTesting(): Map<String, TrackAudioPlayer> = synchronized(lock) {
        slots.values.mapNotNull { slot ->
            slot.player?.let { slot.soundId to it }
        }.toMap()
    }

    // ==================== Centralized AudioFocusEventListener ====================

    override fun onFocusGained() {
        synchronized(lock) {
            hasAudioFocus = true
            duckMultiplier = 1.0f
            if (resumeOnFocusGain) {
                resumeOnFocusGain = false
                isPlaying = true
                syncPlayersLocked()
            } else {
                applyVolumesToAllActivePlayersLocked()
            }
            publishSnapshotLocked()
        }
    }

    override fun onFocusLostTransient() {
        synchronized(lock) {
            if (isPlaying) {
                resumeOnFocusGain = true
                isPlaying = false
                slots.values.forEach { it.player?.pause() }
                publishSnapshotLocked()
            }
        }
    }

    override fun onFocusLostCanDuck() {
        synchronized(lock) {
            duckMultiplier = DUCK_VOLUME_MULTIPLIER
            applyVolumesToAllActivePlayersLocked()
            publishSnapshotLocked()
        }
    }

    override fun onFocusLostPermanent() {
        synchronized(lock) {
            resumeOnFocusGain = false
            hasAudioFocus = false
            isPlaying = false
            slots.values.forEach { it.player?.pause() }
            publishSnapshotLocked()
        }
    }

    // ==================== Internal Synchronization ====================

    private fun syncPlayersLocked() {
        val enabledSlots = slots.values.filter { it.isEnabled }
        if (!isPlaying || enabledSlots.isEmpty()) {
            slots.values.forEach { it.player?.pause() }
            if (enabledSlots.isEmpty()) {
                isPlaying = false
            }
            abandonFocusLocked()
            return
        }

        // Request centralized audio focus ONCE for the entire multi-track mix
        if (!hasAudioFocus) {
            val granted = audioFocusCoordinator.requestFocus(this)
            if (!granted) {
                isPlaying = false
                errorMessage = "Audio focus unavailable"
                slots.values.forEach { it.player?.pause() }
                return
            }
            hasAudioFocus = true
            duckMultiplier = 1.0f
            errorMessage = null
        }

        // Start/maintain one independent player per enabled track; release disabled ones
        for (slot in slots.values) {
            if (slot.isEnabled) {
                val effectiveVol = computeEffectiveVolumeLocked(slot)
                val existingPlayer = slot.player
                if (existingPlayer == null || existingPlayer.isReleased) {
                    val created = playerFactory(slot.soundId, slot.assetUri)
                    slot.player = created
                    created.prepareAndPlay(effectiveVol)
                } else {
                    existingPlayer.setVolume(effectiveVol)
                    if (!existingPlayer.isPlaying) {
                        existingPlayer.prepareAndPlay(effectiveVol)
                    }
                }
            } else {
                slot.player?.release()
                slot.player = null
            }
        }
    }

    private fun applyVolumesToAllActivePlayersLocked() {
        slots.values.forEach { slot ->
            if (slot.isEnabled) {
                slot.player?.setVolume(computeEffectiveVolumeLocked(slot))
            }
        }
    }

    private fun computeEffectiveVolumeLocked(slot: TrackSlot): Float {
        if (!slot.isEnabled) return 0f
        return (slot.volume * masterVolume * fadeMultiplier * duckMultiplier).coerceIn(0f, 1f)
    }

    private fun abandonFocusLocked() {
        if (hasAudioFocus) {
            audioFocusCoordinator.abandonFocus()
            hasAudioFocus = false
        }
    }

    private fun publishSnapshotLocked() {
        val trackStates = slots.values.map { slot ->
            MixerTrackState(
                soundId = slot.soundId,
                assetUri = slot.assetUri,
                volume = slot.volume,
                isEnabled = slot.isEnabled,
                isActuallyPlaying = slot.isEnabled && isPlaying && (slot.player?.isPlaying == true)
            )
        }
        val snap = MixerSnapshot(
            tracks = trackStates,
            selectedSoundId = selectedSoundId ?: trackStates.firstOrNull()?.soundId,
            masterVolume = masterVolume,
            fadeMultiplier = fadeMultiplier,
            duckMultiplier = duckMultiplier,
            isPlaying = isPlaying && trackStates.any { it.isEnabled },
            errorMessage = errorMessage,
            activeMixId = activeMixId,
            activeMixName = activeMixName,
            activeMixIsPreset = activeMixIsPreset,
            activeMixPresetSourceId = activeMixPresetSourceId,
            isMixModified = isMixModified
        )
        _snapshot.value = snap
        onStateChanged(snap)
    }
}
