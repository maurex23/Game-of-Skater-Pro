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

data class GyroAttemptLog(
    val trickName: String,
    val landed: Boolean,
    val reason: String
)

data class GyroTestUiState(
    val selectedTrick: SkateTrick? = null,
    val selectedCategoryFilter: TrickCategory? = null,
    val availableTricks: List<SkateTrick> = TrickCatalog.allTricks,
    val telemetry: SensorTelemetry = SensorTelemetry(),
    val isMonitoring: Boolean = false,
    val autoRearm: Boolean = true,
    val sensitivity: Float = 1.0f,
    val hits: Int = 0,
    val misses: Int = 0,
    val attemptHistory: List<GyroAttemptLog> = emptyList(),
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null
)

class GyroTestViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String,
    appContext: Context
) : ViewModel() {

    private val context = appContext.applicationContext
    private val _uiState = MutableStateFlow(GyroTestUiState())
    val uiState: StateFlow<GyroTestUiState> = _uiState.asStateFlow()

    private val detector: PocketTrickDetector = PocketTrickDetector(
        context = context,
        onTelemetry = { telemetry ->
            _uiState.update { state ->
                val wasArming = state.telemetry.phase == GyroPhase.ARMING
                val nowWaiting = telemetry.phase == GyroPhase.ROLLING_WAIT
                if (wasArming && nowWaiting) {
                    playReadyCue()
                }
                state.copy(telemetry = telemetry)
            }
        },
        onResult = { landed, reason ->
            onAttemptEvaluated(landed, reason)
        }
    )

    init {
        _uiState.update {
            it.copy(
                telemetry = it.telemetry.copy(
                    hasGyroscope = detector.hasGyroscope,
                    hasAccelerometer = detector.hasMotionSensors
                )
            )
        }
    }

    fun selectCategoryFilter(category: TrickCategory?) {
        _uiState.update { state ->
            val filtered = if (category == null) {
                TrickCatalog.allTricks
            } else {
                TrickCatalog.allTricks.filter { it.category == category }
            }
            state.copy(
                selectedCategoryFilter = category,
                availableTricks = filtered
            )
        }
    }

    fun selectTrick(trick: SkateTrick) {
        if (_uiState.value.isMonitoring) return
        _uiState.update {
            it.copy(
                selectedTrick = trick,
                hits = 0,
                misses = 0,
                attemptHistory = emptyList(),
                feedbackMessage = null
            )
        }
    }

    fun updateSensitivity(value: Float) {
        val clamped = value.coerceIn(0.6f, 1.5f)
        detector.setSensitivity(clamped)
        _uiState.update { it.copy(sensitivity = clamped) }
    }

    fun toggleAutoRearm() {
        _uiState.update { it.copy(autoRearm = !it.autoRearm) }
    }

    fun startTestSession() {
        val trick = _uiState.value.selectedTrick
        if (trick == null) {
            _uiState.update { it.copy(feedbackMessage = "Escolha uma manobra específica antes de começar.") }
            return
        }
        if (!detector.hasMotionSensors) {
            _uiState.update { it.copy(feedbackMessage = "Sensores de movimento não disponíveis neste dispositivo.") }
            return
        }
        _uiState.update { it.copy(isMonitoring = true, feedbackMessage = null) }
        detector.startMonitoring()
    }

    fun stopTestSession() {
        detector.stopMonitoring()
        _uiState.update { it.copy(isMonitoring = false) }
    }

    fun rearmNow() {
        if (_uiState.value.isMonitoring) {
            detector.rearmForNextAttempt()
        }
    }

    private fun onAttemptEvaluated(landed: Boolean, reason: String) {
        val trickName = _uiState.value.selectedTrick?.name ?: "Manobra"
        playVerdictCue(landed)
        _uiState.update { state ->
            state.copy(
                hits = if (landed) state.hits + 1 else state.hits,
                misses = if (!landed) state.misses + 1 else state.misses,
                attemptHistory = (listOf(GyroAttemptLog(trickName, landed, reason)) + state.attemptHistory).take(10)
            )
        }
        if (_uiState.value.autoRearm) {
            viewModelScope.launch {
                delay(2400L)
                if (_uiState.value.isMonitoring) {
                    detector.rearmForNextAttempt()
                }
            }
        }
    }

    fun saveResultsToSession() {
        val state = _uiState.value
        val trick = state.selectedTrick
        if (trick == null || (state.hits == 0 && state.misses == 0)) {
            _uiState.update { it.copy(feedbackMessage = "Execute ao menos 1 tentativa antes de salvar.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val res = repository.recordTrickResults(
                userId = currentUserId,
                spotName = "Teste Giroscópio",
                results = listOf(TrickLogInput(trick, state.hits, state.misses))
            )
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(
                        isSaving = false,
                        hits = 0,
                        misses = 0,
                        feedbackMessage = "Resultados do Detector Gyro salvos na sessão de hoje!"
                    )
                } else {
                    it.copy(
                        isSaving = false,
                        feedbackMessage = res.exceptionOrNull()?.localizedMessage ?: "Erro ao salvar."
                    )
                }
            }
        }
    }

    fun clearAttemptHistory() {
        _uiState.update {
            if (it.attemptHistory.isEmpty() && it.hits == 0 && it.misses == 0) {
                it
            } else {
                it.copy(
                    hits = 0,
                    misses = 0,
                    attemptHistory = emptyList(),
                    feedbackMessage = "Registro do giroscópio limpo!"
                )
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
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
