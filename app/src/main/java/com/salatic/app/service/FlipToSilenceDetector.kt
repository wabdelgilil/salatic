package com.salatic.app.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Pure, testable state machine for Flip-to-Silence detection.
 *
 * Rules:
 * - Z-axis points out of the screen: upright ~ +9.8 m/s², face-down ~ -9.8 m/s².
 * - Face-down threshold: z <= -7.5 m/s² sustained for >= 350 ms.
 * - False-positive protection: If the phone is ALREADY face-down when sound begins,
 *   do NOT silence immediately. Wait until the phone is lifted (z >= -2.0 m/s²)
 *   and then flipped face-down again.
 */
class FlipStateMachine(
    private val faceDownThresholdZ: Float = -7.5f,
    private val uprightThresholdZ: Float = -2.0f,
    private val holdDurationMs: Long = 350L
) {
    private var initialized = false
    private var hasBeenNonFaceDown = false
    private var faceDownStartMs: Long? = null
    private var triggered = false

    fun reset() {
        initialized = false
        hasBeenNonFaceDown = false
        faceDownStartMs = null
        triggered = false
    }

    /**
     * Feeds a Z-axis gravity/accelerometer sample and timestamp (ms).
     * Returns true ONCE when a valid flip-to-silence gesture is confirmed.
     */
    fun onSample(z: Float, timestampMs: Long): Boolean {
        if (triggered) return false

        val isFaceDown = z <= faceDownThresholdZ
        val isUpright = z >= uprightThresholdZ

        if (!initialized) {
            initialized = true
            hasBeenNonFaceDown = !isFaceDown
            faceDownStartMs = null
            return false
        }

        if (!hasBeenNonFaceDown) {
            if (isUpright) {
                hasBeenNonFaceDown = true
            }
            return false
        }

        if (isFaceDown) {
            val start = faceDownStartMs
            if (start == null) {
                faceDownStartMs = timestampMs
            } else if (timestampMs - start >= holdDurationMs) {
                triggered = true
                return true
            }
        } else {
            faceDownStartMs = null
        }

        return false
    }
}

/**
 * Registers the Gravity (or Accelerometer fallback) sensor ONLY while audio is playing.
 * Consumes 0% battery when idle.
 */
class FlipToSilenceDetector(
    context: Context,
    private val onFlipDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val stateMachine = FlipStateMachine()
    private var isListening = false

    fun isAvailable(): Boolean = sensor != null

    fun start() {
        if (isListening || sensor == null) return
        stateMachine.reset()
        isListening = sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )
    }

    fun stop() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isListening || event.values.size < 3) return
        val z = event.values[2]
        val nowMs = System.currentTimeMillis()
        if (stateMachine.onSample(z, nowMs)) {
            stop()
            onFlipDetected()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
