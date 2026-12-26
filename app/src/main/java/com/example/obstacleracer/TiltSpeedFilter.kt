package com.example.obstacleracer

import kotlin.math.PI
import kotlin.math.atan2

enum class TiltSpeed(val intervalMs: Long) { SLOW(700L), NORMAL(500L), FAST(250L) }

/** Uses the first portrait Y/Z gravity angle as the player's comfortable neutral position. */
class TiltSpeedFilter {
    companion object {
        const val ENTER_RADIANS = 0.30f
        const val EXIT_RADIANS = 0.15f
        const val ALPHA = 0.20f
    }

    private var reference: Float? = null
    private var filteredDelta = 0f
    var speed = TiltSpeed.NORMAL
        private set

    fun reset() {
        reference = null
        filteredDelta = 0f
        speed = TiltSpeed.NORMAL
    }

    fun update(y: Float, z: Float): TiltSpeed {
        if (!y.isFinite() || !z.isFinite() || y * y + z * z < 1f) return speed
        val angle = atan2(y, z)
        val neutral = reference ?: angle.also { reference = it }
        var delta = angle - neutral
        if (delta > PI) delta -= (2 * PI).toFloat()
        if (delta < -PI) delta += (2 * PI).toFloat()
        filteredDelta += ALPHA * (delta - filteredDelta)
        speed = when {
            filteredDelta <= -ENTER_RADIANS -> TiltSpeed.FAST
            filteredDelta >= ENTER_RADIANS -> TiltSpeed.SLOW
            filteredDelta in -EXIT_RADIANS..EXIT_RADIANS -> TiltSpeed.NORMAL
            else -> speed
        }
        return speed
    }
}
