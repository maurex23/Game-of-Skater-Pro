package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SessionTrickEntry
import com.example.data.model.SkateTrick
import com.example.data.model.TrainingSession
import com.example.data.model.TrickLogInput
import com.example.data.model.UiState
import com.example.data.repository.SessionRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionActionFeedback(
    val message: String? = null,
    val isSubmitting: Boolean = false
)

class SessionsViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String
) : ViewModel() {

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> =
        repository.observeSessions(currentUserId)
            .map<List<TrainingSession>, UiState<List<TrainingSession>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing sessions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Falha ao carregar sessões."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _selectedSessionId = MutableStateFlow<String?>(null)
    val selectedSessionId: StateFlow<String?> = _selectedSessionId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedEntriesState: StateFlow<UiState<List<SessionTrickEntry>>> =
        _selectedSessionId.flatMapLatest { sessionId ->
            if (sessionId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeSessionEntries(currentUserId, sessionId)
                    .map<List<SessionTrickEntry>, UiState<List<SessionTrickEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing session entries", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Falha ao carregar manobras."))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    private val _actionState = MutableStateFlow(SessionActionFeedback())
    val actionState: StateFlow<SessionActionFeedback> = _actionState.asStateFlow()

    fun selectSession(sessionId: String?) {
        _selectedSessionId.value = sessionId
    }

    fun saveSessionDay(
        dateKey: String,
        spotName: String,
        notes: String
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isSubmitting = true, message = null) }
            val res = repository.createEmptyOrUpdateSession(
                userId = currentUserId,
                dateKey = dateKey,
                spotName = spotName,
                notes = notes
            )
            _actionState.update {
                if (res.isSuccess) {
                    _selectedSessionId.value = dateKey
                    it.copy(isSubmitting = false, message = "Sessão do dia $dateKey salva!")
                } else {
                    it.copy(
                        isSubmitting = false,
                        message = res.exceptionOrNull()?.localizedMessage ?: "Erro ao salvar sessão."
                    )
                }
            }
        }
    }

    fun logTrickToSession(
        dateKey: String,
        spotName: String,
        notes: String,
        trick: SkateTrick,
        hits: Int,
        misses: Int
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isSubmitting = true, message = null) }
            val res = repository.recordTrickResults(
                userId = currentUserId,
                dateKey = dateKey,
                spotName = spotName,
                notes = notes,
                results = listOf(TrickLogInput(trick, hits, misses))
            )
            _actionState.update {
                if (res.isSuccess) {
                    _selectedSessionId.value = dateKey
                    it.copy(isSubmitting = false, message = "${trick.name} registrada em $dateKey!")
                } else {
                    it.copy(
                        isSubmitting = false,
                        message = res.exceptionOrNull()?.localizedMessage ?: "Erro ao registrar manobra."
                    )
                }
            }
        }
    }

    fun adjustEntry(sessionId: String, entry: SessionTrickEntry, newHits: Long, newMisses: Long) {
        viewModelScope.launch {
            val res = repository.updateEntryCounts(currentUserId, sessionId, entry, newHits, newMisses)
            if (res.isFailure) {
                _actionState.update {
                    it.copy(message = res.exceptionOrNull()?.localizedMessage ?: "Erro ao atualizar contagem.")
                }
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isSubmitting = true) }
            val res = repository.deleteSession(currentUserId, sessionId)
            _actionState.update {
                if (res.isSuccess) {
                    if (_selectedSessionId.value == sessionId) _selectedSessionId.value = null
                    it.copy(isSubmitting = false, message = "Sessão removida.")
                } else {
                    it.copy(
                        isSubmitting = false,
                        message = res.exceptionOrNull()?.localizedMessage ?: "Erro ao excluir sessão."
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _actionState.update { it.copy(message = null) }
    }

    private companion object {
        const val TAG = "SessionsVM"
    }
}
