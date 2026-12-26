package com.example.obstacleracer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock

/** Filters portrait accelerometer X, with hysteresis and a repeat cooldown. */
class TiltFilter {
    companion object {
        const val THRESHOLD = 2.5f
        const val NEUTRAL = 1.5f
        const val ALPHA = 0.25f
        const val COOLDOWN_MS = 300L
    }

    private var filtered = 0f
    private var direction = 0
    private var lastMove = -COOLDOWN_MS

    fun reset() { filtered = 0f; direction = 0; lastMove = -COOLDOWN_MS }

    fun update(x: Float, nowMs: Long): Int {
        filtered += ALPHA * (x - filtered)
        direction = when {
            filtered >= THRESHOLD -> 1
            filtered <= -THRESHOLD -> -1
            kotlin.math.abs(filtered) <= NEUTRAL -> 0
            else -> direction
        }
        if (direction != 0 && nowMs - lastMove >= COOLDOWN_MS) {
            lastMove = nowMs
            return direction
        }
        return 0
    }
}

class TiltController(context: Context, private val onMove: (Int) -> Unit, private val onSpeed: (TiltSpeed) -> Unit) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val filter = TiltFilter()
    private val speedFilter = TiltSpeedFilter()
    private var registered = false

    fun start(): Boolean {
        if (registered) return true
        filter.reset()
        speedFilter.reset()
        registered = accelerometer?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } ?: false
        return registered
    }
    fun stop() {
        if (registered) manager.unregisterListener(this)
        registered = false
        filter.reset()
        speedFilter.reset()
    }
    override fun onSensorChanged(event: SensorEvent) {
        if (!registered || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val direction = filter.update(event.values[0], SystemClock.elapsedRealtime())
        if (direction != 0) onMove(direction)
        if (registered) onSpeed(speedFilter.update(event.values[1], event.values[2]))
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
