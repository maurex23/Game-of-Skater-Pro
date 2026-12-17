package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.safeFirebaseAuth
import com.example.data.firebase.safeFirestore
import com.example.data.local.LocalEntryEntity
import com.example.data.local.LocalSessionEntity
import com.example.data.local.SessionDao
import com.example.data.local.SkateDatabase
import com.example.data.model.SessionTrickEntry
import com.example.data.model.SkateTrick
import com.example.data.model.TrainingSession
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class ModeSessionSnapshot(
    val sessionId: String,
    val dateKey: String,
    val spotName: String,
    val summaryNotes: String,
    val totalHits: Long,
    val totalMisses: Long,
    val entries: List<TrickLogInput>
)

class SessionRepository(
    private val db: FirebaseFirestore?,
    private val sessionDao: SessionDao,
    private val auth: FirebaseAuth? = safeFirebaseAuth()
) {
    constructor(context: Context) : this(
        db = safeFirestore(context),
        sessionDao = SkateDatabase.getInstance(context.applicationContext).sessionDao(),
        auth = safeFirebaseAuth(context)
    )

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistMutex = Mutex()

    private fun isOffline(userId: String): Boolean = userId == OFFLINE_USER_ID

    private fun requireDb(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Firebase não configurado neste build (google-services.json ausente).")
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Usuário deve entrar com Google antes de acessar o Firestore.")
    }

    fun observeLocalSessionCount(): Flow<Int> =
        sessionDao.observeSessions().map { it.size }

    fun observeSessions(userId: String): Flow<List<TrainingSession>> {
        if (isOffline(userId)) {
            return sessionDao.observeSessions().map { list ->
                list.map { entity ->
                    TrainingSession(
                        id = entity.sessionId,
                        userId = OFFLINE_USER_ID,
                        dateKey = entity.dateKey,
                        spotName = entity.spotName,
                        notes = entity.notes,
                        totalHits = entity.totalHits,
                        totalMisses = entity.totalMisses,
                        createdAt = Timestamp(Date(entity.updatedAtMillis)),
                        updatedAt = Timestamp(Date(entity.updatedAtMillis))
                    )
                }
            }
        }

        return flow {
            require(userId.isNotBlank()) { "userId não pode ser vazio" }
            val firestore = requireDb()
            val path = "users/$userId/sessions"
            emitAll(
                firestore.collection("users").document(userId).collection("sessions")
                    .orderBy("dateKey", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            TrainingSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<TrainingSession> { it.dateKey }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                                .thenByDescending { it.updatedAt?.nanoseconds ?: 0 }
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeSessionEntries(userId: String, sessionId: String): Flow<List<SessionTrickEntry>> {
        if (isOffline(userId)) {
            return sessionDao.observeEntries(sessionId).map { list ->
                list.map { entity ->
                    SessionTrickEntry(
                        id = entity.trickId,
                        userId = OFFLINE_USER_ID,
                        sessionId = entity.sessionId,
                        trickId = entity.trickId,
                        trickName = entity.trickName,
                        category = entity.category,
                        level = entity.level,
                        hits = entity.hits,
                        misses = entity.misses,
                        createdAt = Timestamp(Date(entity.updatedAtMillis)),
                        updatedAt = Timestamp(Date(entity.updatedAtMillis))
                    )
                }
            }
        }

        return flow {
            require(userId.isNotBlank() && sessionId.isNotBlank()) { "IDs inválidos" }
            val firestore = requireDb()
            val path = "users/$userId/sessions/$sessionId/entries"
            emitAll(
                firestore.collection("users").document(userId)
                    .collection("sessions").document(sessionId)
                    .collection("entries")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            SessionTrickEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.hits + it.misses }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun recordTrickResults(
        userId: String,
        dateKey: String = todayDateKey(),
        spotName: String = "",
        notes: String = "",
        results: List<TrickLogInput>
    ): Result<Unit> {
        val cleanResults = results.filter { it.hits > 0 || it.misses > 0 }
        if (cleanResults.isEmpty()) {
            return Result.failure(IllegalArgumentException("Registre ao menos 1 acerto ou erro antes de salvar."))
        }
        if (!DATE_REGEX.matches(dateKey)) {
            return Result.failure(IllegalArgumentException("Formato de data inválido (YYYY-MM-DD)."))
        }

        if (isOffline(userId)) {
            return try {
                val now = System.currentTimeMillis()
                val existingSession = sessionDao.getSession(dateKey)
                val addedHits = cleanResults.sumOf { it.hits.toLong() }
                val addedMisses = cleanResults.sumOf { it.misses.toLong() }

                val finalSpot = if (spotName.isNotBlank()) spotName.trim().take(60) else existingSession?.spotName.orEmpty()
                val finalNotes = if (notes.isNotBlank()) notes.trim().take(300) else existingSession?.notes.orEmpty()

                sessionDao.upsertSession(
                    LocalSessionEntity(
                        sessionId = dateKey,
                        dateKey = dateKey,
                        spotName = finalSpot,
                        notes = finalNotes,
                        totalHits = (existingSession?.totalHits ?: 0L) + addedHits,
                        totalMisses = (existingSession?.totalMisses ?: 0L) + addedMisses,
                        updatedAtMillis = now
                    )
                )

                for (item in cleanResults) {
                    val safeTrickId = sanitizeId(item.trick.id)
                    val existingEntry = sessionDao.getEntry(dateKey, safeTrickId)
                    sessionDao.upsertEntry(
                        LocalEntryEntity(
                            sessionId = dateKey,
                            trickId = safeTrickId,
                            trickName = item.trick.name.trim().take(80),
                            category = item.trick.category.firestoreKey,
                            level = item.trick.level.toLong(),
                            hits = (existingEntry?.hits ?: 0L) + item.hits.toLong(),
                            misses = (existingEntry?.misses ?: 0L) + item.misses.toLong(),
                            updatedAtMillis = now
                        )
                    )
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val sessionId = dateKey
        var logPath = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sessão alterada; operação cancelada." }
            val firestore = requireDb()

            val sessionRef = firestore.collection("users").document(uid)
                .collection("sessions").document(sessionId)
            logPath = sessionRef.path

            val sessionSnap = sessionRef.get().await()
            val addedHits = cleanResults.sumOf { it.hits.toLong() }
            val addedMisses = cleanResults.sumOf { it.misses.toLong() }

            val entrySnaps = cleanResults.associate { item ->
                val safeTrickId = sanitizeId(item.trick.id)
                val entryRef = sessionRef.collection("entries").document(safeTrickId)
                safeTrickId to (entryRef to entryRef.get().await())
            }

            val batch = firestore.batch()
            if (sessionSnap.exists()) {
                val existingSpot = sessionSnap.getString("spotName") ?: ""
                val existingNotes = sessionSnap.getString("notes") ?: ""
                val finalSpot = if (spotName.isNotBlank()) spotName.trim().take(60) else existingSpot
                val finalNotes = if (notes.isNotBlank()) notes.trim().take(300) else existingNotes
                batch.update(
                    sessionRef,
                    mapOf(
                        "spotName" to finalSpot,
                        "notes" to finalNotes,
                        "totalHits" to FieldValue.increment(addedHits),
                        "totalMisses" to FieldValue.increment(addedMisses),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    sessionRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "spotName" to spotName.trim().take(60),
                        "notes" to notes.trim().take(300),
                        "totalHits" to addedHits,
                        "totalMisses" to addedMisses,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            for (item in cleanResults) {
                val safeTrickId = sanitizeId(item.trick.id)
                val (entryRef, entrySnap) = entrySnaps.getValue(safeTrickId)
                if (entrySnap.exists()) {
                    batch.update(
                        entryRef,
                        mapOf(
                            "trickName" to item.trick.name.trim().take(80),
                            "category" to item.trick.category.firestoreKey,
                            "level" to item.trick.level.toLong(),
                            "hits" to FieldValue.increment(item.hits.toLong()),
                            "misses" to FieldValue.increment(item.misses.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        entryRef,
                        mapOf(
                            "userId" to uid,
                            "sessionId" to sessionId,
                            "trickId" to safeTrickId,
                            "trickName" to item.trick.name.trim().take(80),
                            "category" to item.trick.category.firestoreKey,
                            "level" to item.trick.level.toLong(),
                            "hits" to item.hits.toLong(),
                            "misses" to item.misses.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }

    suspend fun createEmptyOrUpdateSession(
        userId: String,
        dateKey: String,
        spotName: String,
        notes: String
    ): Result<Unit> {
        if (!DATE_REGEX.matches(dateKey)) {
            return Result.failure(IllegalArgumentException("Data inválida (use AAAA-MM-DD)."))
        }

        if (isOffline(userId)) {
            return try {
                val existing = sessionDao.getSession(dateKey)
                sessionDao.upsertSession(
                    LocalSessionEntity(
                        sessionId = dateKey,
                        dateKey = dateKey,
                        spotName = spotName.trim().take(60),
                        notes = notes.trim().take(300),
                        totalHits = existing?.totalHits ?: 0L,
                        totalMisses = existing?.totalMisses ?: 0L,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/sessions/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sessão alterada; operação cancelada." }
            val firestore = requireDb()

            val sessionRef = firestore.collection("users").document(uid)
                .collection("sessions").document(dateKey)
            val snap = sessionRef.get().await()
            if (snap.exists()) {
                sessionRef.update(
                    mapOf(
                        "spotName" to spotName.trim().take(60),
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                sessionRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "spotName" to spotName.trim().take(60),
                        "notes" to notes.trim().take(300),
                        "totalHits" to 0L,
                        "totalMisses" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEntryCounts(
        userId: String,
        sessionId: String,
        entry: SessionTrickEntry,
        newHits: Long,
        newMisses: Long
    ): Result<Unit> {
        val clampedHits = newHits.coerceIn(0L, 10000L)
        val clampedMisses = newMisses.coerceIn(0L, 10000L)

        if (isOffline(userId)) {
            return try {
                val now = System.currentTimeMillis()
                val deltaHits = clampedHits - entry.hits
                val deltaMisses = clampedMisses - entry.misses
                val session = sessionDao.getSession(sessionId)
                sessionDao.upsertEntry(
                    LocalEntryEntity(
                        sessionId = sessionId,
                        trickId = entry.trickId,
                        trickName = entry.trickName,
                        category = entry.category,
                        level = entry.level,
                        hits = clampedHits,
                        misses = clampedMisses,
                        updatedAtMillis = now
                    )
                )
                if (session != null) {
                    sessionDao.upsertSession(
                        session.copy(
                            totalHits = (session.totalHits + deltaHits).coerceAtLeast(0L),
                            totalMisses = (session.totalMisses + deltaMisses).coerceAtLeast(0L),
                            updatedAtMillis = now
                        )
                    )
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/sessions/$sessionId/entries/${entry.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sessão alterada." }
            val firestore = requireDb()
            val deltaHits = clampedHits - entry.hits
            val deltaMisses = clampedMisses - entry.misses

            val sessionRef = firestore.collection("users").document(uid)
                .collection("sessions").document(sessionId)
            val entryRef = sessionRef.collection("entries").document(entry.id)

            val sessionSnap = sessionRef.get().await()
            val currentTotalHits = (sessionSnap.getLong("totalHits") ?: 0L) + deltaHits
            val currentTotalMisses = (sessionSnap.getLong("totalMisses") ?: 0L) + deltaMisses

            val batch = firestore.batch()
            batch.update(
                entryRef,
                mapOf(
                    "hits" to clampedHits,
                    "misses" to clampedMisses,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                sessionRef,
                mapOf(
                    "totalHits" to currentTotalHits.coerceAtLeast(0L),
                    "totalMisses" to currentTotalMisses.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        if (isOffline(userId)) {
            return try {
                sessionDao.deleteEntriesForSession(sessionId)
                sessionDao.deleteSession(sessionId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sessão alterada." }
            val firestore = requireDb()
            val sessionRef = firestore.collection("users").document(uid)
                .collection("sessions").document(sessionId)
            val entriesSnap = sessionRef.collection("entries").get().await()

            val batch = firestore.batch()
            entriesSnap.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.delete(sessionRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun enqueueModeSessionSave(
        userId: String,
        snapshot: ModeSessionSnapshot,
        onResult: ((Result<Unit>) -> Unit)? = null
    ) {
        persistScope.launch {
            val res = persistMutex.withLock {
                upsertModeSession(userId, snapshot)
            }
            onResult?.invoke(res)
        }
    }

    suspend fun upsertModeSession(
        userId: String,
        snapshot: ModeSessionSnapshot
    ): Result<Unit> {
        val safeSessionId = sanitizeId(snapshot.sessionId)
        if (!DATE_REGEX.matches(snapshot.dateKey)) {
            return Result.failure(IllegalArgumentException("Formato de data inválido (YYYY-MM-DD)."))
        }

        val cleanSpot = snapshot.spotName.trim().take(60)
        val cleanNotes = snapshot.summaryNotes.trim().take(300)
        val cleanHits = snapshot.totalHits.coerceIn(0L, 100000L)
        val cleanMisses = snapshot.totalMisses.coerceIn(0L, 100000L)
        val cleanEntries = snapshot.entries.filter { it.hits > 0 || it.misses > 0 }

        if (isOffline(userId)) {
            return try {
                val now = System.currentTimeMillis()
                val sessionEntity = LocalSessionEntity(
                    sessionId = safeSessionId,
                    dateKey = snapshot.dateKey,
                    spotName = cleanSpot,
                    notes = cleanNotes,
                    totalHits = cleanHits,
                    totalMisses = cleanMisses,
                    updatedAtMillis = now
                )
                val entryEntities = cleanEntries.map { item ->
                    val safeTrickId = sanitizeId(item.trick.id)
                    LocalEntryEntity(
                        sessionId = safeSessionId,
                        trickId = safeTrickId,
                        trickName = item.trick.name.trim().take(80),
                        category = item.trick.category.firestoreKey,
                        level = item.trick.level.toLong().coerceIn(1L, 5L),
                        hits = item.hits.toLong().coerceIn(0L, 10000L),
                        misses = item.misses.toLong().coerceIn(0L, 10000L),
                        updatedAtMillis = now
                    )
                }
                sessionDao.replaceModeSession(sessionEntity, entryEntities)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var logPath = "users/$userId/sessions/$safeSessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sessão alterada; operação cancelada." }
            val firestore = requireDb()

            val sessionRef = firestore.collection("users").document(uid)
                .collection("sessions").document(safeSessionId)
            logPath = sessionRef.path

            val sessionSnap = sessionRef.get().await()
            val existingEntryIds = if (sessionSnap.exists()) {
                sessionRef.collection("entries").get().await().documents.map { it.id }.toSet()
            } else {
                emptySet()
            }

            val batch = firestore.batch()
            if (sessionSnap.exists()) {
                batch.update(
                    sessionRef,
                    mapOf(
                        "spotName" to cleanSpot,
                        "notes" to cleanNotes,
                        "totalHits" to cleanHits,
                        "totalMisses" to cleanMisses,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    sessionRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to snapshot.dateKey,
                        "spotName" to cleanSpot,
                        "notes" to cleanNotes,
                        "totalHits" to cleanHits,
                        "totalMisses" to cleanMisses,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val targetIds = mutableSetOf<String>()
            for (item in cleanEntries) {
                val safeTrickId = sanitizeId(item.trick.id)
                targetIds += safeTrickId
                val entryRef = sessionRef.collection("entries").document(safeTrickId)
                val hitsVal = item.hits.toLong().coerceIn(0L, 10000L)
                val missesVal = item.misses.toLong().coerceIn(0L, 10000L)
                if (safeTrickId in existingEntryIds) {
                    batch.update(
                        entryRef,
                        mapOf(
                            "trickName" to item.trick.name.trim().take(80),
                            "category" to item.trick.category.firestoreKey,
                            "level" to item.trick.level.toLong().coerceIn(1L, 5L),
                            "hits" to hitsVal,
                            "misses" to missesVal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        entryRef,
                        mapOf(
                            "userId" to uid,
                            "sessionId" to safeSessionId,
                            "trickId" to safeTrickId,
                            "trickName" to item.trick.name.trim().take(80),
                            "category" to item.trick.category.firestoreKey,
                            "level" to item.trick.level.toLong().coerceIn(1L, 5L),
                            "hits" to hitsVal,
                            "misses" to missesVal,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            for (removedId in (existingEntryIds - targetIds)) {
                batch.delete(sessionRef.collection("entries").document(removedId))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }

    /**
     * Uploads locally saved offline Room sessions into the authenticated user's Firestore space
     * and clears local cache once synced so sessions aren't duplicated.
     */
    suspend fun syncOfflineSessionsToCloud(userId: String): Result<Int> {
        if (isOffline(userId)) {
            return Result.failure(IllegalStateException("Entre com uma conta Google para sincronizar."))
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado diferente." }
            val localSessions = sessionDao.getAllSessionsOnce()
            if (localSessions.isEmpty()) return Result.success(0)

            var syncedCount = 0
            for (localSession in localSessions) {
                val entries = sessionDao.getEntriesOnce(localSession.sessionId)
                val inputs = entries.map { entry ->
                    TrickLogInput(
                        trick = SkateTrick(
                            id = entry.trickId,
                            name = entry.trickName,
                            category = TrickCategory.fromFirestore(entry.category),
                            level = entry.level.toInt().coerceIn(1, 5),
                            points = 100,
                            tip = ""
                        ),
                        hits = entry.hits.toInt().coerceAtLeast(0),
                        misses = entry.misses.toInt().coerceAtLeast(0)
                    )
                }

                val res = if (localSession.sessionId != localSession.dateKey) {
                    upsertModeSession(
                        userId = uid,
                        snapshot = ModeSessionSnapshot(
                            sessionId = localSession.sessionId,
                            dateKey = localSession.dateKey,
                            spotName = localSession.spotName,
                            summaryNotes = localSession.notes,
                            totalHits = localSession.totalHits,
                            totalMisses = localSession.totalMisses,
                            entries = inputs
                        )
                    )
                } else if (inputs.isNotEmpty()) {
                    recordTrickResults(
                        userId = uid,
                        dateKey = localSession.dateKey,
                        spotName = localSession.spotName,
                        notes = localSession.notes,
                        results = inputs
                    )
                } else {
                    createEmptyOrUpdateSession(
                        userId = uid,
                        dateKey = localSession.dateKey,
                        spotName = localSession.spotName,
                        notes = localSession.notes
                    )
                }
                if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
                syncedCount++
            }
            sessionDao.clearAllEntries()
            sessionDao.clearAllSessions()
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val OFFLINE_USER_ID = "__offline_local__"
        private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val sessionNonce = AtomicLong(0L)

        fun todayDateKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }

        fun newModeSessionId(modeSlug: String): String {
            val cleanSlug = modeSlug.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
                .take(16)
                .ifBlank { "mode" }
            return "${todayDateKey()}_${cleanSlug}_${System.currentTimeMillis()}_${sessionNonce.incrementAndGet()}"
        }

        fun sanitizeId(raw: String): String {
            val cleaned = raw.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_\\-]"), "_")
                .trim('_')
                .take(80)
            return cleaned.ifBlank { "trick_custom" }
        }
    }
}
