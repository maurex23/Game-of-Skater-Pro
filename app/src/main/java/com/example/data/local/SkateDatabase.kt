package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LocalSessionEntity::class, LocalEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SkateDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: SkateDatabase? = null

        fun getInstance(context: Context): SkateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkateDatabase::class.java,
                    "skatepark_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
