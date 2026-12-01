package com.luniva.data.mix

import com.luniva.data.database.CustomMixDao
import com.luniva.data.database.CustomMixEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Local repository managing user-created custom mixes backed by Room SQLite.
 * Preserves exact user-entered names, stable sound IDs, individual track volumes,
 * optional timer durations, timestamps, and optional preset source references.
 */
class CustomMixRepository(
    private val dao: CustomMixDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    val customMixes: Flow<List<CustomMix>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun getMixById(id: String): CustomMix? = dao.getById(id)?.toDomain()

    suspend fun createMix(
        name: String,
        tracks: List<MixTrackVolume>,
        timerDurationMinutes: Int? = null,
        presetSourceId: String? = null
    ): CustomMix {
        val cleanName = name.trim().ifEmpty { "My Mix" }
        val cleanTracks = sanitizeTracks(tracks)
        val now = clock()
        val mix = CustomMix(
            id = idGenerator(),
            name = cleanName,
            createdAtEpochMs = now,
            lastModifiedAtEpochMs = now,
            tracks = cleanTracks,
            timerDurationMinutes = timerDurationMinutes?.takeIf { it > 0 }?.coerceIn(1, 480),
            presetSourceId = presetSourceId
        )
        dao.upsert(CustomMixEntity.fromDomain(mix))
        return mix
    }

    suspend fun updateMix(
        existingId: String,
        name: String,
        tracks: List<MixTrackVolume>,
        timerDurationMinutes: Int? = null
    ): CustomMix? {
        val existing = dao.getById(existingId)?.toDomain() ?: return null
        val cleanName = name.trim().ifEmpty { existing.name }
        val updated = existing.copy(
            name = cleanName,
            lastModifiedAtEpochMs = clock(),
            tracks = sanitizeTracks(tracks),
            timerDurationMinutes = timerDurationMinutes?.takeIf { it > 0 }?.coerceIn(1, 480)
        )
        dao.upsert(CustomMixEntity.fromDomain(updated))
        return updated
    }

    suspend fun renameMix(id: String, newName: String): CustomMix? {
        val existing = dao.getById(id)?.toDomain() ?: return null
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return existing
        val updated = existing.copy(
            name = cleanName,
            lastModifiedAtEpochMs = clock()
        )
        dao.upsert(CustomMixEntity.fromDomain(updated))
        return updated
    }

    suspend fun duplicateMix(id: String, copyName: String): CustomMix? {
        val existing = dao.getById(id)?.toDomain() ?: return null
        val now = clock()
        val copy = CustomMix(
            id = idGenerator(),
            name = copyName.trim().ifEmpty { "${existing.name} (Copy)" },
            createdAtEpochMs = now,
            lastModifiedAtEpochMs = now,
            tracks = existing.tracks.map { it.copy() },
            timerDurationMinutes = existing.timerDurationMinutes,
            presetSourceId = existing.presetSourceId
        )
        dao.upsert(CustomMixEntity.fromDomain(copy))
        return copy
    }

    suspend fun deleteMix(id: String) {
        dao.deleteById(id)
    }

    private fun sanitizeTracks(tracks: List<MixTrackVolume>): List<MixTrackVolume> {
        return tracks
            .filter { it.soundId.isNotBlank() }
            .distinctBy { it.soundId }
            .map { MixTrackVolume(soundId = it.soundId.trim(), volume = it.volume.coerceIn(0f, 1f)) }
    }
}
