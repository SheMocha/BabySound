package com.luniva.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomMixDao {

    @Query("SELECT * FROM custom_mixes ORDER BY last_modified_at DESC, created_at DESC")
    fun observeAll(): Flow<List<CustomMixEntity>>

    @Query("SELECT * FROM custom_mixes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomMixEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomMixEntity)

    @Query("DELETE FROM custom_mixes WHERE id = :id")
    suspend fun deleteById(id: String)
}
