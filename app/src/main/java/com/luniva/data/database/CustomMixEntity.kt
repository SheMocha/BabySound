package com.luniva.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.luniva.data.mix.CustomMix
import com.luniva.data.mix.MixTrackSerializer

@Entity(tableName = "custom_mixes")
data class CustomMixEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "created_at")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "last_modified_at")
    val lastModifiedAtEpochMs: Long,
    @ColumnInfo(name = "tracks_serialized")
    val tracksSerialized: String,
    @ColumnInfo(name = "timer_duration_minutes")
    val timerDurationMinutes: Int?,
    @ColumnInfo(name = "preset_source_id")
    val presetSourceId: String?
) {
    fun toDomain(): CustomMix = CustomMix(
        id = id,
        name = name,
        createdAtEpochMs = createdAtEpochMs,
        lastModifiedAtEpochMs = lastModifiedAtEpochMs,
        tracks = MixTrackSerializer.parse(tracksSerialized),
        timerDurationMinutes = timerDurationMinutes,
        presetSourceId = presetSourceId
    )

    companion object {
        fun fromDomain(mix: CustomMix): CustomMixEntity = CustomMixEntity(
            id = mix.id,
            name = mix.name,
            createdAtEpochMs = mix.createdAtEpochMs,
            lastModifiedAtEpochMs = mix.lastModifiedAtEpochMs,
            tracksSerialized = MixTrackSerializer.serialize(mix.tracks),
            timerDurationMinutes = mix.timerDurationMinutes,
            presetSourceId = mix.presetSourceId
        )
    }
}
