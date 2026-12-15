package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LocalSessionEntity::class, LocalEntryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SkateDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: SkateDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_sessions_new` (
                        `sessionId` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `spotName` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `totalHits` INTEGER NOT NULL,
                        `totalMisses` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`sessionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `local_sessions_new` (`sessionId`, `dateKey`, `spotName`, `notes`, `totalHits`, `totalMisses`, `updatedAtMillis`)
                    SELECT `dateKey`, `dateKey`, `spotName`, `notes`, `totalHits`, `totalMisses`, `updatedAtMillis`
                    FROM `local_sessions`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `local_sessions`")
                db.execSQL("ALTER TABLE `local_sessions_new` RENAME TO `local_sessions`")
            }
        }

        fun getInstance(context: Context): SkateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkateDatabase::class.java,
                    "skatepark_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
