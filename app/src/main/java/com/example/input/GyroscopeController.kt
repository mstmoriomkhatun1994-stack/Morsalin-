package com.example.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

/**
 * Landscape gyroscope aim controller using Android SensorManager (TYPE_GYROSCOPE).
 * Requires no Android manifest or runtime permissions.
 */
class GyroscopeController(
    context: Context,
    private val onGyroDelta: (yawDeltaRad: Float, pitchDeltaRad: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gyroSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val isAvailable: Boolean
        get() = gyroSensor != null

    private var registered = false
    private var lastTimestampNs = 0L

    fun setEnabled(enabled: Boolean) {
        if (enabled && !registered && gyroSensor != null) {
            lastTimestampNs = 0L
            registered = sensorManager?.registerListener(
                this,
                gyroSensor,
                SensorManager.SENSOR_DELAY_GAME
            ) == true
        } else if (!enabled && registered) {
            sensorManager?.unregisterListener(this)
            registered = false
            lastTimestampNs = 0L
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return
        val ts = event.timestamp
        if (lastTimestampNs == 0L) {
            lastTimestampNs = ts
            return
        }
        val dt = ((ts - lastTimestampNs) * 1e-9f).coerceIn(0f, 0.05f)
        lastTimestampNs = ts
        if (dt <= 0f) return

        // In landscape orientation: device X axis = yaw rotation, device Y axis = pitch tilt
        val wx = event.values[0]
        val wy = event.values[1]
        val yawRate = if (abs(wx) > 0.018f) -wx else 0f
        val pitchRate = if (abs(wy) > 0.018f) wy else 0f
        if (yawRate != 0f || pitchRate != 0f) {
            onGyroDelta(yawRate * dt * 0.72f, pitchRate * dt * 0.72f)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun release() {
        setEnabled(false)
    }
}
