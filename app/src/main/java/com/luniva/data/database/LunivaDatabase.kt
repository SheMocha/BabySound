package com.luniva.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CustomMixEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LunivaDatabase : RoomDatabase() {
    abstract fun customMixDao(): CustomMixDao

    companion object {
        private const val DATABASE_NAME = "luniva_local.db"

        fun create(context: Context): LunivaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LunivaDatabase::class.java,
                DATABASE_NAME
            ).build()
        }
    }
}
