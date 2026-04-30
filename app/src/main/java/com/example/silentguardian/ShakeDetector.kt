package com.example.silentguardian

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs
import kotlin.math.sqrt

class ShakeDetector(
    private val sensorManager: SensorManager,
    private val onTripleShake: () -> Unit
) : SensorEventListener {

    private val TAG = "SHAKE_TEST"

    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var shakeCount = 0
    private var firstShakeTime = 0L
    private var lastShakeTime = 0L
    private var lastTriggerTime = 0L
    private var startTime = 0L

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var initialized = false

    private val START_IGNORE_TIME = 5000L
    private val SHAKE_DELTA_THRESHOLD = 18f
    private val MIN_TIME_BETWEEN_SHAKES = 600L
    private val TRIPLE_SHAKE_WINDOW = 3500L
    private val TRIGGER_COOLDOWN = 60_000L

    fun start() {
        shakeCount = 0
        firstShakeTime = 0L
        lastShakeTime = 0L

        // IMPORTANT FIX: do NOT set this to current time
        lastTriggerTime = 0L

        startTime = System.currentTimeMillis()
        initialized = false

        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        Log.d(TAG, "Shake detector started")
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        shakeCount = 0
        initialized = false
        Log.d(TAG, "Shake detector stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        val now = System.currentTimeMillis()

        if (now - startTime < START_IGNORE_TIME) {
            return
        }

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        if (!initialized) {
            lastX = x
            lastY = y
            lastZ = z
            initialized = true
            return
        }

        val deltaX = abs(x - lastX)
        val deltaY = abs(y - lastY)
        val deltaZ = abs(z - lastZ)

        lastX = x
        lastY = y
        lastZ = z

        val delta = sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)

        if (delta < SHAKE_DELTA_THRESHOLD) return

        if (lastTriggerTime != 0L && now - lastTriggerTime < TRIGGER_COOLDOWN) {
            Log.d(TAG, "Blocked: trigger cooldown")
            return
        }

        if (now - lastShakeTime < MIN_TIME_BETWEEN_SHAKES) return

        lastShakeTime = now

        if (shakeCount == 0) {
            firstShakeTime = now
        }

        if (now - firstShakeTime > TRIPLE_SHAKE_WINDOW) {
            shakeCount = 1
            firstShakeTime = now
            Log.d(TAG, "Shake count reset = 1")
            return
        }

        shakeCount++

        Log.d(TAG, "Shake count = $shakeCount, delta=$delta")

        if (shakeCount >= 3) {
            Log.d(TAG, "TRIPLE SHAKE DETECTED")

            lastTriggerTime = now
            shakeCount = 0
            firstShakeTime = 0L
            lastShakeTime = 0L

            onTripleShake.invoke()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}