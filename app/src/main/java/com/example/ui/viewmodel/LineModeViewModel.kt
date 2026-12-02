package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.example.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LineSlot(
    val trick: SkateTrick,
    val locked: Boolean = false,
    val landed: Boolean? = null
)

data class LineModeUiState(
    val selectedLevel: Int = 2,
    val selectedCategories: Set<TrickCategory> = setOf(TrickCategory.SOLO, TrickCategory.GRIND),
    val lineSlots: List<LineSlot> = emptyList(),
    val completedLinesCount: Int = 0,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null
) {
    val totalLinePoints: Int
        get() = lineSlots.sumOf { it.trick.points } * lineSlots.size.coerceAtLeast(1)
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

    fun selectLevel(level: Int) {
        _uiState.update { it.copy(selectedLevel = level.coerceIn(1, 5)) }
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
            val exactPool = TrickCatalog.filterTricks(setOf(state.selectedLevel), state.selectedCategories)
            val fallbackPool = TrickCatalog.tricksUpToLevel(state.selectedLevel, state.selectedCategories)
            val pool = (if (exactPool.size >= 3) exactPool else fallbackPool).ifEmpty { TrickCatalog.allTricks }

            val currentSlots = state.lineSlots
            val lockedIds = currentSlots.filter { it.locked }.map { it.trick.id }.toSet()
            val available = pool.filter { it.id !in lockedIds }.shuffled().toMutableList()

            val nextSlots = (0 until 3).map { index ->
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
        _uiState.update { state ->
            val updated = state.lineSlots.mapIndexed { idx, slot ->
                if (idx == index) slot.copy(landed = landed) else slot
            }
            val allLanded = updated.size == 3 && updated.all { it.landed == true }
            val wasAllLanded = state.lineSlots.size == 3 && state.lineSlots.all { it.landed == true }
            val bonusCount = if (allLanded && !wasAllLanded) 1 else 0
            state.copy(
                lineSlots = updated,
                completedLinesCount = state.completedLinesCount + bonusCount
            )
        }
    }

    fun saveLineToSession() {
        val slots = _uiState.value.lineSlots
        val inputs = slots.mapNotNull { slot ->
            when (slot.landed) {
                true -> TrickLogInput(slot.trick, hits = 1, misses = 0)
                false -> TrickLogInput(slot.trick, hits = 0, misses = 1)
                null -> null
            }
        }
        if (inputs.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Marque Acertou ou Errou nas manobras da linha antes de salvar.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.recordTrickResults(
                userId = currentUserId,
                spotName = "Modo Linha (Nív. ${_uiState.value.selectedLevel})",
                results = inputs
            )
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isSaving = false,
                        feedbackMessage = "Resultado da linha salvo na sessão de hoje!"
                    )
                } else {
                    state.copy(
                        isSaving = false,
                        feedbackMessage = result.exceptionOrNull()?.localizedMessage ?: "Erro ao salvar linha."
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }
}
