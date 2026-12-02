package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_sessions")
data class LocalSessionEntity(
    @PrimaryKey val dateKey: String,
    val spotName: String = "",
    val notes: String = "",
    val totalHits: Long = 0L,
    val totalMisses: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_session_entries",
    primaryKeys = ["sessionId", "trickId"]
)
data class LocalEntryEntity(
    val sessionId: String,
    val trickId: String,
    val trickName: String,
    val category: String,
    val level: Long,
    val hits: Long,
    val misses: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface SessionDao {
    @Query("SELECT * FROM local_sessions ORDER BY dateKey DESC")
    fun observeSessions(): Flow<List<LocalSessionEntity>>

    @Query("SELECT * FROM local_session_entries WHERE sessionId = :sessionId ORDER BY (hits + misses) DESC")
    fun observeEntries(sessionId: String): Flow<List<LocalEntryEntity>>

    @Query("SELECT * FROM local_sessions ORDER BY dateKey DESC")
    suspend fun getAllSessionsOnce(): List<LocalSessionEntity>

    @Query("SELECT * FROM local_session_entries WHERE sessionId = :sessionId")
    suspend fun getEntriesOnce(sessionId: String): List<LocalEntryEntity>

    @Query("SELECT * FROM local_sessions WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getSession(dateKey: String): LocalSessionEntity?

    @Query("SELECT * FROM local_session_entries WHERE sessionId = :sessionId AND trickId = :trickId LIMIT 1")
    suspend fun getEntry(sessionId: String, trickId: String): LocalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: LocalSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: LocalEntryEntity)

    @Query("DELETE FROM local_session_entries WHERE sessionId = :sessionId")
    suspend fun deleteEntriesForSession(sessionId: String)

    @Query("DELETE FROM local_sessions WHERE dateKey = :dateKey")
    suspend fun deleteSession(dateKey: String)

    @Query("DELETE FROM local_session_entries")
    suspend fun clearAllEntries()

    @Query("DELETE FROM local_sessions")
    suspend fun clearAllSessions()
}
