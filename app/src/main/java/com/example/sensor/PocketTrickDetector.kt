package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

enum class GyroPhase(val label: String) {
    IDLE("PRONTO PARA INICIAR"),
    ARMING("COLOQUE NO BOLSO"),
    ROLLING_WAIT("ANDANDO • AGUARDANDO POP"),
    IN_AIR_TRICK("MANOBRA DETECTADA NO AR"),
    LANDING_CHECK("ANALISANDO ROLL-AWAY"),
    RESULT_LANDED("ACERTO! SKATE CONTINUOU"),
    RESULT_BAILED("ERRO! SKATE PAROU / QUEDA")
}

data class SensorTelemetry(
    val hasGyroscope: Boolean = false,
    val hasAccelerometer: Boolean = false,
    val gyroMag: Float = 0f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val accelMag: Float = 0f,
    val peakGyroInAttempt: Float = 0f,
    val peakAccelInAttempt: Float = 0f,
    val postLandingRollingEnergy: Float = 0f,
    val phase: GyroPhase = GyroPhase.IDLE,
    val armCountdownSec: Int = 0,
    val statusDetail: String = "Selecione uma manobra e inicie o teste de bolso.",
    val gyroHistory: List<Float> = emptyList(),
    val accelHistory: List<Float> = emptyList()
)

/**
 * Real-time pocket gyroscope + linear acceleration trick analyzer.
 * Uses SENSOR_DELAY_GAME (~50Hz) and analyzes:
 * 1) Trick impulse (pop + rotation burst in gyroscope & acceleration),
 * 2) Landing impact & post-landing 1.8s roll-away cadence vs sudden stop or crash tumble.
 */
class PocketTrickDetector(
    context: Context,
    private val onTelemetry: (SensorTelemetry) -> Unit,
    private val onResult: (landed: Boolean, reason: String) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val linearAccelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val hasGyroscope: Boolean = gyroSensor != null
    val hasMotionSensors: Boolean = gyroSensor != null || linearAccelSensor != null || accelSensor != null

    private var isListening = false
    private var phase: GyroPhase = GyroPhase.IDLE
    private var sensitivity: Float = 1.0f // 0.6f..1.5f

    private var lastGyroX = 0f
    private var lastGyroY = 0f
    private var lastGyroZ = 0f
    private var lastGyroMag = 0f

    private var gravityFiltered = FloatArray(3)
    private var lastAccelMag = 0f

    private var phaseStartMs = 0L
    private var lastEmitMs = 0L

    private var peakGyro = 0f
    private var peakAccel = 0f
    private val postLandingGyroSamples = mutableListOf<Float>()
    private val postLandingAccelSamples = mutableListOf<Float>()

    private val gyroHistory = ArrayDeque<Float>(MAX_HISTORY)
    private val accelHistory = ArrayDeque<Float>(MAX_HISTORY)

    fun setSensitivity(value: Float) {
        sensitivity = value.coerceIn(0.6f, 1.6f)
    }

    fun startMonitoring() {
        if (isListening) return
        isListening = true
        phase = GyroPhase.ARMING
        phaseStartMs = System.currentTimeMillis()
        peakGyro = 0f
        peakAccel = 0f
        postLandingGyroSamples.clear()
        postLandingAccelSamples.clear()
        gyroHistory.clear()
        accelHistory.clear()

        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        val activeAccel = linearAccelSensor ?: accelSensor
        activeAccel?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }

        emitTelemetry("Guarde o celular no bolso (3s)...")
    }

    fun rearmForNextAttempt() {
        if (!isListening) {
            startMonitoring()
            return
        }
        phase = GyroPhase.ROLLING_WAIT
        phaseStartMs = System.currentTimeMillis()
        peakGyro = 0f
        peakAccel = 0f
        postLandingGyroSamples.clear()
        postLandingAccelSamples.clear()
        emitTelemetry("Andando... execute a manobra quando estiver pronto!")
    }

    fun stopMonitoring() {
        if (!isListening) return
        isListening = false
        sensorManager.unregisterListener(this)
        phase = GyroPhase.IDLE
        emitTelemetry("Monitoramento parado.")
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isListening) return
        val now = System.currentTimeMillis()

        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                lastGyroX = event.values[0]
                lastGyroY = event.values[1]
                lastGyroZ = event.values[2]
                lastGyroMag = sqrt(
                    lastGyroX * lastGyroX + lastGyroY * lastGyroY + lastGyroZ * lastGyroZ
                )
                if (gyroHistory.size >= MAX_HISTORY) gyroHistory.removeFirst()
                gyroHistory.addLast(lastGyroMag)
            }

            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                lastAccelMag = sqrt(ax * ax + ay * ay + az * az)
                if (accelHistory.size >= MAX_HISTORY) accelHistory.removeFirst()
                accelHistory.addLast(lastAccelMag)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.8f
                gravityFiltered[0] = alpha * gravityFiltered[0] + (1 - alpha) * event.values[0]
                gravityFiltered[1] = alpha * gravityFiltered[1] + (1 - alpha) * event.values[1]
                gravityFiltered[2] = alpha * gravityFiltered[2] + (1 - alpha) * event.values[2]
                val lx = event.values[0] - gravityFiltered[0]
                val ly = event.values[1] - gravityFiltered[1]
                val lz = event.values[2] - gravityFiltered[2]
                lastAccelMag = sqrt(lx * lx + ly * ly + lz * lz)
                if (accelHistory.size >= MAX_HISTORY) accelHistory.removeFirst()
                accelHistory.addLast(lastAccelMag)
            }
        }

        evaluateStateMachine(now)

        if (now - lastEmitMs >= 55L) {
            lastEmitMs = now
            emitTelemetry(currentDetailText(now))
        }
    }

    private fun evaluateStateMachine(now: Long) {
        val elapsed = now - phaseStartMs
        // Higher sensitivity lowers detection threshold
        val popGyroThreshold = 3.2f / sensitivity
        val popAccelThreshold = 6.5f / sensitivity
        val crashGyroThreshold = 7.8f / sensitivity

        when (phase) {
            GyroPhase.ARMING -> {
                if (elapsed >= ARM_DURATION_MS) {
                    phase = GyroPhase.ROLLING_WAIT
                    phaseStartMs = now
                    emitTelemetry("Pronto no bolso! Reme e mande a manobra.")
                }
            }

            GyroPhase.ROLLING_WAIT -> {
                if (lastGyroMag > popGyroThreshold || lastAccelMag > popAccelThreshold) {
                    phase = GyroPhase.IN_AIR_TRICK
                    phaseStartMs = now
                    peakGyro = lastGyroMag
                    peakAccel = lastAccelMag
                    emitTelemetry("Pop detectado! Analisando rotação...")
                }
            }

            GyroPhase.IN_AIR_TRICK -> {
                if (lastGyroMag > peakGyro) peakGyro = lastGyroMag
                if (lastAccelMag > peakAccel) peakAccel = lastAccelMag

                // Trick flight phase typically lasts 350ms - 1100ms
                if (elapsed >= 550L && lastGyroMag < popGyroThreshold * 0.9f) {
                    phase = GyroPhase.LANDING_CHECK
                    phaseStartMs = now
                    postLandingGyroSamples.clear()
                    postLandingAccelSamples.clear()
                    emitTelemetry("Pouso detectado! Verificando roll-away...")
                } else if (elapsed >= 1600L) {
                    // Long spin or slam -> move to landing/roll check
                    phase = GyroPhase.LANDING_CHECK
                    phaseStartMs = now
                    postLandingGyroSamples.clear()
                    postLandingAccelSamples.clear()
                }
            }

            GyroPhase.LANDING_CHECK -> {
                postLandingGyroSamples.add(lastGyroMag)
                postLandingAccelSamples.add(lastAccelMag)

                // If massive tumble occurs right after landing -> immediate bail!
                if (elapsed > 250L && lastGyroMag > crashGyroThreshold) {
                    concludeAttempt(
                        landed = false,
                        reason = "Queda ou desequilíbrio brusco detectado após o pouso (${String.format("%.1f", lastGyroMag)} rad/s)."
                    )
                    return
                }

                if (elapsed >= LANDING_WINDOW_MS) {
                    val avgGyro = postLandingGyroSamples.average().toFloat()
                    val avgAccel = postLandingAccelSamples.average().toFloat()
                    val maxPostGyro = postLandingGyroSamples.maxOrNull() ?: 0f

                    // Compute rolling vibration consistency (std-like variation of accel)
                    val accelVariance = if (postLandingAccelSamples.size > 4) {
                        postLandingAccelSamples.zipWithNext { a, b -> abs(a - b) }.average().toFloat()
                    } else 0f

                    // Criteria:
                    // 1) Not dead-stopped completely (skate rolling on concrete creates gentle vibration/micro-sway)
                    // 2) Not violently tumbling after landing
                    val keptRolling = (avgAccel >= 0.45f / sensitivity || accelVariance >= 0.18f / sensitivity)
                    val stayedStable = maxPostGyro < crashGyroThreshold && avgGyro < (3.4f / sensitivity)

                    if (keptRolling && stayedStable) {
                        concludeAttempt(
                            landed = true,
                            reason = "Base estável e rolamento contínuo confirmado após o pouso!"
                        )
                    } else if (!stayedStable) {
                        concludeAttempt(
                            landed = false,
                            reason = "Instabilidade forte após o pouso (possível queda ou pé no chão)."
                        )
                    } else {
                        concludeAttempt(
                            landed = false,
                            reason = "Skate parou logo após a manobra (sem rolamento contínuo)."
                        )
                    }
                }
            }

            else -> Unit
        }
    }

    private fun concludeAttempt(landed: Boolean, reason: String) {
        phase = if (landed) GyroPhase.RESULT_LANDED else GyroPhase.RESULT_BAILED
        phaseStartMs = System.currentTimeMillis()
        emitTelemetry(reason)
        onResult(landed, reason)
    }

    private fun currentDetailText(now: Long): String {
        val elapsed = now - phaseStartMs
        return when (phase) {
            GyroPhase.IDLE -> "Selecione uma manobra e inicie o teste de bolso."
            GyroPhase.ARMING -> {
                val rem = ((ARM_DURATION_MS - elapsed + 999) / 1000).toInt().coerceAtLeast(1)
                "Coloque o celular no bolso... iniciando em ${rem}s"
            }
            GyroPhase.ROLLING_WAIT -> "Andando • Aguardando pop da manobra..."
            GyroPhase.IN_AIR_TRICK -> "Manobra no ar! Pico: ${String.format("%.1f", peakGyro)} rad/s"
            GyroPhase.LANDING_CHECK -> "Verificando se o skate continuou andando..."
            GyroPhase.RESULT_LANDED -> "ACERTOU! Skate continuou andando firme."
            GyroPhase.RESULT_BAILED -> "ERRO! Skate parou ou queda detectada."
        }
    }

    private fun emitTelemetry(detail: String) {
        val now = System.currentTimeMillis()
        val countdown = if (phase == GyroPhase.ARMING) {
            ((ARM_DURATION_MS - (now - phaseStartMs) + 999) / 1000).toInt().coerceAtLeast(0)
        } else 0

        val postEnergy = if (postLandingAccelSamples.isNotEmpty()) {
            postLandingAccelSamples.average().toFloat()
        } else 0f

        onTelemetry(
            SensorTelemetry(
                hasGyroscope = hasGyroscope,
                hasAccelerometer = (linearAccelSensor != null || accelSensor != null),
                gyroMag = lastGyroMag,
                gyroX = lastGyroX,
                gyroY = lastGyroY,
                gyroZ = lastGyroZ,
                accelMag = lastAccelMag,
                peakGyroInAttempt = peakGyro,
                peakAccelInAttempt = peakAccel,
                postLandingRollingEnergy = postEnergy,
                phase = phase,
                armCountdownSec = countdown,
                statusDetail = detail,
                gyroHistory = gyroHistory.toList(),
                accelHistory = accelHistory.toList()
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val ARM_DURATION_MS = 3200L
        private const val LANDING_WINDOW_MS = 1800L
        private const val MAX_HISTORY = 64
    }
}
