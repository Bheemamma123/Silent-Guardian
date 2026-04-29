package com.example.silentguardian

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

class ShakeDetector(
    private val sensorManager: SensorManager,
    private val onShake: () -> Unit
) : SensorEventListener {

    private var shakeCount = 0
    private var firstShakeTime = 0L
    private var lastShakeEventTime = 0L
    private val minShakeGap = 800L

    private var lastTriggerTime = 0L
    private val triggerCooldown = 10_000L

    private val shakeThreshold = 9f
    private val timeWindow = 5000L

    private var isRegistered = false

    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    fun start() {
        if (isRegistered) return

        if (accelerometer == null) {
            Log.e("SHAKE_TEST", "Accelerometer not found")
            return
        }

        sensorManager.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_NORMAL
        )

        isRegistered = true
        Log.d("SHAKE_TEST", "ShakeDetector started")
    }

    fun stop() {
        if (!isRegistered) return

        sensorManager.unregisterListener(this)
        isRegistered = false
        Log.d("SHAKE_TEST", "ShakeDetector stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val g = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        val now = System.currentTimeMillis()

        Log.d("SHAKE_TEST", "gForce = $g")

        if (now - lastShakeEventTime < minShakeGap) return

        if (g > shakeThreshold) {
            lastShakeEventTime = now
            Log.d("SHAKE_TEST", "Shake movement detected count=$shakeCount")

            if (shakeCount == 0) {
                firstShakeTime = now
                shakeCount = 1
            } else {
                if (now - firstShakeTime <= timeWindow) {
                    shakeCount++
                } else {
                    shakeCount = 1
                    firstShakeTime = now
                }
            }

            if (shakeCount >= 3) {
                shakeCount = 0

                if (now - lastTriggerTime >= triggerCooldown) {
                    lastTriggerTime = now
                    Log.d("SHAKE_TEST", "3 shakes detected -> SOS")
                    onShake()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}