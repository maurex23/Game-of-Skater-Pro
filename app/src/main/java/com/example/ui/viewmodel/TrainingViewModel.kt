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

data class TrickAttemptCount(
    val trick: SkateTrick,
    val hits: Int = 0,
    val misses: Int = 0
)

data class TrainingUiState(
    val selectedLevels: Set<Int> = setOf(1, 2),
    val selectedCategories: Set<TrickCategory> = setOf(TrickCategory.SOLO),
    val filteredTricks: List<SkateTrick> = emptyList(),
    val currentTrickIndex: Int = 0,
    val sessionLog: Map<String, TrickAttemptCount> = emptyMap(),
    val currentCombo: Int = 0,
    val bestCombo: Int = 0,
    val spotName: String = "",
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null
) {
    val currentTrick: SkateTrick?
        get() = filteredTricks.getOrNull(currentTrickIndex)

    val totalHits: Int
        get() = sessionLog.values.sumOf { it.hits }

    val totalMisses: Int
        get() = sessionLog.values.sumOf { it.misses }
}

class TrainingViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    init {
        refreshFilteredTricks()
    }

    fun toggleLevel(level: Int) {
        _uiState.update { state ->
            val next = if (level in state.selectedLevels) {
                if (state.selectedLevels.size > 1) state.selectedLevels - level else state.selectedLevels
            } else {
                state.selectedLevels + level
            }
            val tricks = TrickCatalog.filterTricks(next, state.selectedCategories)
            state.copy(
                selectedLevels = next,
                filteredTricks = tricks,
                currentTrickIndex = 0
            )
        }
    }

    fun selectPresetTier(levels: Set<Int>) {
        _uiState.update { state ->
            val tricks = TrickCatalog.filterTricks(levels, state.selectedCategories)
            state.copy(
                selectedLevels = levels,
                filteredTricks = tricks,
                currentTrickIndex = 0
            )
        }
    }

    fun toggleCategory(category: TrickCategory) {
        _uiState.update { state ->
            val next = if (category in state.selectedCategories) {
                if (state.selectedCategories.size > 1) state.selectedCategories - category else state.selectedCategories
            } else {
                state.selectedCategories + category
            }
            val tricks = TrickCatalog.filterTricks(state.selectedLevels, next)
            state.copy(
                selectedCategories = next,
                filteredTricks = tricks,
                currentTrickIndex = 0
            )
        }
    }

    fun selectTrick(trick: SkateTrick) {
        _uiState.update { state ->
            val idx = state.filteredTricks.indexOfFirst { it.id == trick.id }
            if (idx >= 0) state.copy(currentTrickIndex = idx) else state
        }
    }

    fun nextTrick() {
        _uiState.update { state ->
            if (state.filteredTricks.isEmpty()) return@update state
            val nextIdx = (state.currentTrickIndex + 1) % state.filteredTricks.size
            state.copy(currentTrickIndex = nextIdx)
        }
    }

    fun randomTrick() {
        _uiState.update { state ->
            if (state.filteredTricks.size <= 1) return@update state
            val candidates = state.filteredTricks.indices.filter { it != state.currentTrickIndex }
            state.copy(currentTrickIndex = candidates.random())
        }
    }

    fun recordHit() {
        _uiState.update { state ->
            val trick = state.currentTrick ?: return@update state
            val prev = state.sessionLog[trick.id] ?: TrickAttemptCount(trick)
            val updated = prev.copy(hits = prev.hits + 1)
            val nextCombo = state.currentCombo + 1
            state.copy(
                sessionLog = state.sessionLog + (trick.id to updated),
                currentCombo = nextCombo,
                bestCombo = maxOf(state.bestCombo, nextCombo)
            )
        }
    }

    fun recordMiss() {
        _uiState.update { state ->
            val trick = state.currentTrick ?: return@update state
            val prev = state.sessionLog[trick.id] ?: TrickAttemptCount(trick)
            val updated = prev.copy(misses = prev.misses + 1)
            state.copy(
                sessionLog = state.sessionLog + (trick.id to updated),
                currentCombo = 0
            )
        }
    }

    fun updateSpotName(value: String) {
        _uiState.update { it.copy(spotName = value.take(60)) }
    }

    fun saveSessionToCloud() {
        val snapshot = _uiState.value
        val entries = snapshot.sessionLog.values
            .filter { it.hits > 0 || it.misses > 0 }
            .map { TrickLogInput(it.trick, it.hits, it.misses) }

        if (entries.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Marque ao menos 1 acerto ou erro para salvar.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, feedbackMessage = null) }
            val result = repository.recordTrickResults(
                userId = currentUserId,
                spotName = snapshot.spotName,
                results = entries
            )
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isSaving = false,
                        sessionLog = emptyMap(),
                        currentCombo = 0,
                        feedbackMessage = "Sessão salva no registro de hoje!"
                    )
                } else {
                    state.copy(
                        isSaving = false,
                        feedbackMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Erro ao salvar sessão."
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun refreshFilteredTricks() {
        _uiState.update { state ->
            state.copy(
                filteredTricks = TrickCatalog.filterTricks(
                    state.selectedLevels,
                    state.selectedCategories
                )
            )
        }
    }
}
