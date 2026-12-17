package com.example.ui.viewmodel

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.example.data.repository.ModeSessionSnapshot
import com.example.data.repository.SessionRepository
import com.example.sensor.GyroPhase
import com.example.sensor.PocketTrickDetector
import com.example.sensor.SensorTelemetry
import kotlinx.coroutines.delay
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

data class TrainingGyroEvent(
    val trickName: String,
    val landed: Boolean,
    val reason: String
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
    val activeSessionId: String? = null,
    val usedGyroInSession: Boolean = false,
    val autoSaveStatus: String? = null,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null,
    // Integrated pocket gyroscope mode
    val gyroPanelExpanded: Boolean = false,
    val isGyroMonitoring: Boolean = false,
    val gyroAutoRearm: Boolean = true,
    val gyroSensitivity: Float = 1.0f,
    val gyroTelemetry: SensorTelemetry = SensorTelemetry(),
    val lastGyroEvents: List<TrainingGyroEvent> = emptyList(),
    val gyroSessionLog: Map<String, TrickAttemptCount> = emptyMap()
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
    private val currentUserId: String,
    appContext: Context
) : ViewModel() {

    private val context = appContext.applicationContext
    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    private val detector: PocketTrickDetector = PocketTrickDetector(
        context = context,
        onTelemetry = { telemetry ->
            _uiState.update { state ->
                val wasArming = state.gyroTelemetry.phase == GyroPhase.ARMING
                val nowWaiting = telemetry.phase == GyroPhase.ROLLING_WAIT
                if (wasArming && nowWaiting) {
                    playReadyCue()
                }
                state.copy(gyroTelemetry = telemetry)
            }
        },
        onResult = { landed, reason ->
            onGyroAttemptEvaluated(landed, reason)
        }
    )

    init {
        refreshFilteredTricks()
        _uiState.update {
            it.copy(
                gyroTelemetry = it.gyroTelemetry.copy(
                    hasGyroscope = detector.hasGyroscope,
                    hasAccelerometer = detector.hasMotionSensors
                )
            )
        }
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

    fun recordHit(fromGyro: Boolean = false) {
        var snapshotToSave: ModeSessionSnapshot? = null
        _uiState.update { state ->
            val trick = state.currentTrick ?: return@update state
            val prev = state.sessionLog[trick.id] ?: TrickAttemptCount(trick)
            val updated = prev.copy(hits = prev.hits + 1)
            val nextGyroLog = if (fromGyro) {
                val prevGyro = state.gyroSessionLog[trick.id] ?: TrickAttemptCount(trick)
                state.gyroSessionLog + (trick.id to prevGyro.copy(hits = prevGyro.hits + 1))
            } else {
                state.gyroSessionLog
            }
            val nextCombo = state.currentCombo + 1
            val sessionId = state.activeSessionId ?: SessionRepository.newModeSessionId("treino")
            val nextState = state.copy(
                activeSessionId = sessionId,
                usedGyroInSession = state.usedGyroInSession || fromGyro,
                sessionLog = state.sessionLog + (trick.id to updated),
                gyroSessionLog = nextGyroLog,
                currentCombo = nextCombo,
                bestCombo = maxOf(state.bestCombo, nextCombo),
                autoSaveStatus = "Salvando..."
            )
            snapshotToSave = buildSessionSnapshot(nextState)
            nextState
        }
        snapshotToSave?.let { persistSessionSnapshot(it) }
    }

    fun recordMiss(fromGyro: Boolean = false) {
        var snapshotToSave: ModeSessionSnapshot? = null
        _uiState.update { state ->
            val trick = state.currentTrick ?: return@update state
            val prev = state.sessionLog[trick.id] ?: TrickAttemptCount(trick)
            val updated = prev.copy(misses = prev.misses + 1)
            val nextGyroLog = if (fromGyro) {
                val prevGyro = state.gyroSessionLog[trick.id] ?: TrickAttemptCount(trick)
                state.gyroSessionLog + (trick.id to prevGyro.copy(misses = prevGyro.misses + 1))
            } else {
                state.gyroSessionLog
            }
            val sessionId = state.activeSessionId ?: SessionRepository.newModeSessionId("treino")
            val nextState = state.copy(
                activeSessionId = sessionId,
                usedGyroInSession = state.usedGyroInSession || fromGyro,
                sessionLog = state.sessionLog + (trick.id to updated),
                gyroSessionLog = nextGyroLog,
                currentCombo = 0,
                autoSaveStatus = "Salvando..."
            )
            snapshotToSave = buildSessionSnapshot(nextState)
            nextState
        }
        snapshotToSave?.let { persistSessionSnapshot(it) }
    }

    // === Integrated Pocket Gyroscope Mode ===
    fun toggleGyroPanel() {
        _uiState.update { it.copy(gyroPanelExpanded = !it.gyroPanelExpanded) }
    }

    fun updateGyroSensitivity(value: Float) {
        val clamped = value.coerceIn(0.6f, 1.5f)
        detector.setSensitivity(clamped)
        _uiState.update { it.copy(gyroSensitivity = clamped) }
    }

    fun toggleGyroAutoRearm() {
        _uiState.update { it.copy(gyroAutoRearm = !it.gyroAutoRearm) }
    }

    fun startGyroMonitoring() {
        val trick = _uiState.value.currentTrick
        if (trick == null) {
            _uiState.update { it.copy(feedbackMessage = "Selecione uma manobra antes de iniciar o giroscópio.") }
            return
        }
        if (!detector.hasMotionSensors) {
            _uiState.update { it.copy(feedbackMessage = "Sensores de movimento não disponíveis neste dispositivo.") }
            return
        }
        _uiState.update {
            it.copy(
                gyroPanelExpanded = true,
                isGyroMonitoring = true,
                feedbackMessage = null
            )
        }
        detector.startMonitoring()
    }

    fun stopGyroMonitoring() {
        detector.stopMonitoring()
        _uiState.update { it.copy(isGyroMonitoring = false) }
    }

    fun rearmGyroNow() {
        if (_uiState.value.isGyroMonitoring) {
            detector.rearmForNextAttempt()
        }
    }

    private fun onGyroAttemptEvaluated(landed: Boolean, reason: String) {
        if (landed) {
            recordHit(fromGyro = true)
        } else {
            recordMiss(fromGyro = true)
        }
        playVerdictCue(landed)

        val trickName = _uiState.value.currentTrick?.name ?: "Manobra"
        _uiState.update { state ->
            state.copy(
                lastGyroEvents = (listOf(TrainingGyroEvent(trickName, landed, reason)) + state.lastGyroEvents).take(15)
            )
        }

        if (_uiState.value.gyroAutoRearm) {
            viewModelScope.launch {
                delay(2400L)
                if (_uiState.value.isGyroMonitoring) {
                    detector.rearmForNextAttempt()
                }
            }
        }
    }

    fun clearGyroLog() {
        var snapshotToSave: ModeSessionSnapshot? = null
        var sessionIdToDelete: String? = null
        _uiState.update { state ->
            if (state.lastGyroEvents.isEmpty() && state.gyroSessionLog.isEmpty()) {
                return@update state
            }
            val remainingLog = state.sessionLog.mapNotNull { (trickId, totalCount) ->
                val gyroCount = state.gyroSessionLog[trickId]
                val nextHits = (totalCount.hits - (gyroCount?.hits ?: 0)).coerceAtLeast(0)
                val nextMisses = (totalCount.misses - (gyroCount?.misses ?: 0)).coerceAtLeast(0)
                if (nextHits == 0 && nextMisses == 0) {
                    null
                } else {
                    trickId to totalCount.copy(hits = nextHits, misses = nextMisses)
                }
            }.toMap()

            val hasRemainingEntries = remainingLog.isNotEmpty()
            val nextSessionId = if (hasRemainingEntries) state.activeSessionId else null
            if (!hasRemainingEntries && state.activeSessionId != null) {
                sessionIdToDelete = state.activeSessionId
            }

            val remainingTotalHits = remainingLog.values.sumOf { it.hits }
            val nextState = state.copy(
                activeSessionId = nextSessionId,
                usedGyroInSession = false,
                sessionLog = remainingLog,
                gyroSessionLog = emptyMap(),
                lastGyroEvents = emptyList(),
                currentCombo = if (hasRemainingEntries) minOf(state.currentCombo, remainingTotalHits) else 0,
                bestCombo = if (hasRemainingEntries) minOf(state.bestCombo, remainingTotalHits) else 0,
                autoSaveStatus = if (hasRemainingEntries && nextSessionId != null) "Salvando..." else null,
                feedbackMessage = "Registro de manobras do giroscópio limpo!"
            )
            snapshotToSave = buildSessionSnapshot(nextState)
            nextState
        }

        val deleteId = sessionIdToDelete
        if (deleteId != null) {
            viewModelScope.launch {
                repository.deleteSession(currentUserId, deleteId)
            }
        } else {
            snapshotToSave?.let { persistSessionSnapshot(it) }
        }
    }

    fun updateSpotName(value: String) {
        var snapshotToSave: ModeSessionSnapshot? = null
        _uiState.update { state ->
            val nextState = state.copy(spotName = value.take(60))
            snapshotToSave = buildSessionSnapshot(nextState)
            nextState
        }
        snapshotToSave?.let { persistSessionSnapshot(it) }
    }

    fun startNewTrainingSession() {
        if (_uiState.value.activeSessionId == null) return
        _uiState.update {
            it.copy(
                activeSessionId = null,
                usedGyroInSession = false,
                sessionLog = emptyMap(),
                gyroSessionLog = emptyMap(),
                lastGyroEvents = emptyList(),
                currentCombo = 0,
                bestCombo = 0,
                autoSaveStatus = null,
                feedbackMessage = "Sessão encerrada no histórico! A próxima manobra abre um novo registro."
            )
        }
    }

    private fun buildSessionSnapshot(state: TrainingUiState): ModeSessionSnapshot? {
        val sessionId = state.activeSessionId ?: return null
        val entries = state.sessionLog.values
            .filter { it.hits > 0 || it.misses > 0 }
            .sortedByDescending { it.hits + it.misses }
            .map { TrickLogInput(it.trick, it.hits, it.misses) }
        if (entries.isEmpty()) return null

        val levelsLabel = state.selectedLevels.sorted().joinToString(",") { "N$it" }
        val spotLabel = if (state.spotName.isNotBlank()) {
            "Treino • ${state.spotName.trim()}"
        } else {
            "Modo Treino ($levelsLabel)"
        }
        val modeDesc = if (state.usedGyroInSession) {
            "Modo: Treino + Giroscópio"
        } else {
            "Modo: Treino de Manobras"
        }
        val tricksSummary = entries.joinToString(", ") { "${it.trick.name} (${it.hits}A/${it.misses}E)" }
        val summary = "$modeDesc • $levelsLabel • Combo máx: ${state.bestCombo}x • $tricksSummary"

        return ModeSessionSnapshot(
            sessionId = sessionId,
            dateKey = SessionRepository.todayDateKey(),
            spotName = spotLabel.take(60),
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
                        autoSaveStatus = if (res.isSuccess) {
                            "Gravado automaticamente"
                        } else {
                            "Erro ao gravar"
                        }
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

    private fun playReadyCue() {
        vibratePulse(140L)
        playTone(ToneGenerator.TONE_PROP_BEEP, 180)
    }

    private fun playVerdictCue(landed: Boolean) {
        if (landed) {
            vibratePulse(100L)
            playTone(ToneGenerator.TONE_PROP_ACK, 260)
        } else {
            vibratePulse(320L)
            playTone(ToneGenerator.TONE_PROP_NACK, 340)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibratePulse(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            tg.startTone(tone, durationMs)
            viewModelScope.launch {
                delay(durationMs.toLong() + 120L)
                tg.release()
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        detector.stopMonitoring()
    }
}
