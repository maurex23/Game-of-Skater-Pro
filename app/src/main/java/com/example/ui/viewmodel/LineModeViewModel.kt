package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.example.data.repository.ModeSessionSnapshot
import com.example.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LineSlot(
    val trick: SkateTrick,
    val locked: Boolean = false,
    val landed: Boolean? = null
)

data class LineModeUiState(
    val selectedLevels: Set<Int> = setOf(1, 2),
    val trickCount: Int = 3,
    val selectedCategories: Set<TrickCategory> = setOf(TrickCategory.SOLO, TrickCategory.GRIND),
    val lineSlots: List<LineSlot> = emptyList(),
    val completedLinesCount: Int = 0,
    val activeSessionId: String? = null,
    val sessionTrickLog: Map<String, TrickAttemptCount> = emptyMap(),
    val autoSaveStatus: String? = null,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null
) {
    val totalLinePoints: Int
        get() = lineSlots.sumOf { it.trick.points } * lineSlots.size.coerceAtLeast(1)

    val totalSessionHits: Int
        get() = sessionTrickLog.values.sumOf { it.hits }

    val totalSessionMisses: Int
        get() = sessionTrickLog.values.sumOf { it.misses }

    val formattedLevels: String
        get() = if (selectedLevels.size == 5) {
            "N1–N5 (Todos)"
        } else {
            selectedLevels.sorted().joinToString(", ") { "N$it" }
        }

    companion object {
        val TRICK_COUNT_OPTIONS = listOf(2, 3, 4, 5, 6)
    }
}

class LineModeViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(LineModeUiState())
    val uiState: StateFlow<LineModeUiState> = _uiState.asStateFlow()

    init {
        generateLine()
    }

    fun toggleLevel(level: Int) {
        val clamped = level.coerceIn(1, 5)
        _uiState.update { state ->
            val next = if (clamped in state.selectedLevels) {
                if (state.selectedLevels.size > 1) state.selectedLevels - clamped else state.selectedLevels
            } else {
                state.selectedLevels + clamped
            }
            state.copy(selectedLevels = next)
        }
        generateLine()
    }

    fun selectPresetLevels(levels: Set<Int>) {
        val valid = levels.map { it.coerceIn(1, 5) }.toSet().ifEmpty { setOf(1) }
        _uiState.update { it.copy(selectedLevels = valid) }
        generateLine()
    }

    fun selectTrickCount(count: Int) {
        val clamped = count.coerceIn(2, 6)
        _uiState.update { it.copy(trickCount = clamped) }
        generateLine()
    }

    fun toggleCategory(category: TrickCategory) {
        _uiState.update { state ->
            val next = if (category in state.selectedCategories) {
                if (state.selectedCategories.size > 1) state.selectedCategories - category else state.selectedCategories
            } else {
                state.selectedCategories + category
            }
            state.copy(selectedCategories = next)
        }
        generateLine()
    }

    fun generateLine() {
        _uiState.update { state ->
            val targetCount = state.trickCount.coerceIn(2, 6)
            val exactPool = TrickCatalog.filterTricks(state.selectedLevels, state.selectedCategories)
            val maxSelectedLevel = state.selectedLevels.maxOrNull() ?: 5
            val levelFallbackPool = TrickCatalog.tricksUpToLevel(maxSelectedLevel, state.selectedCategories)
            val allCategoryPool = TrickCatalog.filterTricks(emptySet(), state.selectedCategories)

            val pool = when {
                exactPool.size >= targetCount -> exactPool
                levelFallbackPool.size >= targetCount -> levelFallbackPool
                allCategoryPool.size >= targetCount -> allCategoryPool
                else -> TrickCatalog.allTricks
            }

            val currentSlots = state.lineSlots.take(targetCount)
            val lockedIds = currentSlots.filter { it.locked }.map { it.trick.id }.toSet()
            val available = pool.filter { it.id !in lockedIds }.shuffled().toMutableList()

            val nextSlots = (0 until targetCount).map { index ->
                val existing = currentSlots.getOrNull(index)
                if (existing != null && existing.locked) {
                    existing.copy(landed = null)
                } else {
                    val picked = if (available.isNotEmpty()) {
                        available.removeAt(0)
                    } else {
                        pool.random()
                    }
                    LineSlot(trick = picked, locked = false, landed = null)
                }
            }
            state.copy(lineSlots = nextSlots)
        }
    }

    fun toggleLock(index: Int) {
        _uiState.update { state ->
            val updated = state.lineSlots.mapIndexed { idx, slot ->
                if (idx == index) slot.copy(locked = !slot.locked) else slot
            }
            state.copy(lineSlots = updated)
        }
    }

    fun markSlotResult(index: Int, landed: Boolean) {
        var snapshotToSave: ModeSessionSnapshot? = null
        _uiState.update { state ->
            val currentSlot = state.lineSlots.getOrNull(index) ?: return@update state
            if (currentSlot.landed == landed) return@update state

            val targetCount = state.trickCount
            val updated = state.lineSlots.mapIndexed { idx, slot ->
                if (idx == index) slot.copy(landed = landed) else slot
            }
            val allLanded = updated.size == targetCount && updated.all { it.landed == true }
            val wasAllLanded = state.lineSlots.size == targetCount && state.lineSlots.all { it.landed == true }
            val bonusCount = if (allLanded && !wasAllLanded) 1 else 0

            val trick = currentSlot.trick
            val prevCount = state.sessionTrickLog[trick.id] ?: TrickAttemptCount(trick)
            val adjHits = prevCount.hits - (if (currentSlot.landed == true) 1 else 0) + (if (landed) 1 else 0)
            val adjMisses = prevCount.misses - (if (currentSlot.landed == false) 1 else 0) + (if (!landed) 1 else 0)
            val updatedCount = prevCount.copy(
                hits = adjHits.coerceAtLeast(0),
                misses = adjMisses.coerceAtLeast(0)
            )
            val updatedLog = state.sessionTrickLog + (trick.id to updatedCount)
            val sessionId = state.activeSessionId ?: SessionRepository.newModeSessionId("linha")

            val nextState = state.copy(
                activeSessionId = sessionId,
                lineSlots = updated,
                completedLinesCount = state.completedLinesCount + bonusCount,
                sessionTrickLog = updatedLog,
                autoSaveStatus = "Salvando..."
            )
            snapshotToSave = buildSessionSnapshot(nextState)
            nextState
        }
        snapshotToSave?.let { persistSessionSnapshot(it) }
    }

    fun startNewLineSession() {
        if (_uiState.value.activeSessionId == null) {
            generateLine()
            return
        }
        _uiState.update {
            it.copy(
                activeSessionId = null,
                sessionTrickLog = emptyMap(),
                completedLinesCount = 0,
                autoSaveStatus = null,
                feedbackMessage = "Sessão de linha encerrada no histórico! Nova linha pronta."
            )
        }
        generateLine()
    }

    private fun buildSessionSnapshot(state: LineModeUiState): ModeSessionSnapshot? {
        val sessionId = state.activeSessionId ?: return null
        val entries = state.sessionTrickLog.values
            .filter { it.hits > 0 || it.misses > 0 }
            .sortedByDescending { it.hits + it.misses }
            .map { TrickLogInput(it.trick, it.hits, it.misses) }
        if (entries.isEmpty()) return null

        val currentLineSummary = state.lineSlots.joinToString(" -> ") { slot ->
            val mark = when (slot.landed) {
                true -> "✓"
                false -> "✗"
                null -> "•"
            }
            "${slot.trick.name}($mark)"
        }
        val tricksSummary = entries.joinToString(", ") { "${it.trick.name} (${it.hits}A/${it.misses}E)" }
        val summary = "Modo: Modo Linha (${state.trickCount}x • ${state.formattedLevels}) • " +
            "${state.completedLinesCount} linha(s) fechada(s) • " +
            "Última linha: $currentLineSummary • Executadas: $tricksSummary"

        return ModeSessionSnapshot(
            sessionId = sessionId,
            dateKey = SessionRepository.todayDateKey(),
            spotName = "Modo Linha (${state.trickCount}x • ${state.formattedLevels})".take(60),
            summaryNotes = summary.take(300),
            totalHits = entries.sumOf { it.hits.toLong() },
            totalMisses = entries.sumOf { it.misses.toLong() },
            entries = entries
        )
    }

    private fun persistSessionSnapshot(snapshot: ModeSessionSnapshot) {
        repository.enqueueModeSessionSave(currentUserId, snapshot) { res ->
            _uiState.update { state ->
                if (state.activeSessionId == snapshot.sessionId) {
                    state.copy(
                        autoSaveStatus = if (res.isSuccess) "Gravado automaticamente" else "Erro ao gravar"
                    )
                } else {
                    state
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }
}
