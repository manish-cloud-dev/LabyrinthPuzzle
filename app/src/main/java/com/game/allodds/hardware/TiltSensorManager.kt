package com.game.allodds.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TiltVector(val x: Float = 0f, val y: Float = 0f)

class TiltSensorManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var rawX = 0f
    private var rawY = 0f
    private var zeroOffsetX = 0f
    private var zeroOffsetY = 0f

    private val _tilt = MutableStateFlow(TiltVector())
    val tilt: StateFlow<TiltVector> = _tilt.asStateFlow()

    fun start() {
        sensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun calibrateZeroPoint() {
        zeroOffsetX = rawX
        zeroOffsetY = rawY
        _tilt.value = TiltVector(0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        // Portrait screen coordinates: left tilt = negative X, forward tilt = positive Y
        rawX = -event.values[0] / 9.81f
        rawY = event.values[1] / 9.81f

        val calX = (rawX - zeroOffsetX).coerceIn(-1f, 1f)
        val calY = (rawY - zeroOffsetY).coerceIn(-1f, 1f)

        // Low-pass filter for smooth jitter-free physics
        val alpha = 0.25f
        val prev = _tilt.value
        _tilt.value = TiltVector(
            x = prev.x + alpha * (calX - prev.x),
            y = prev.y + alpha * (calY - prev.y)
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
