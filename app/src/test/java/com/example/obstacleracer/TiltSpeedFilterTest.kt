package com.example.obstacleracer

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class TiltSpeedFilterTest {
    private fun sample(filter: TiltSpeedFilter, angle: Float, count: Int = 40): TiltSpeed {
        var result = TiltSpeed.NORMAL
        repeat(count) { result = filter.update(9.8f * sin(angle), 9.8f * cos(angle)) }
        return result
    }

    @Test fun forwardBackwardAndNeutralChooseIntervals() {
        val filter = TiltSpeedFilter()
        assertEquals(TiltSpeed.NORMAL, sample(filter, 1.2f))
        assertEquals(TiltSpeed.FAST, sample(filter, 0.7f))
        assertEquals(250L, filter.speed.intervalMs)
        assertEquals(TiltSpeed.NORMAL, sample(filter, 1.2f))
        assertEquals(TiltSpeed.SLOW, sample(filter, 1.7f))
        assertEquals(700L, filter.speed.intervalMs)
        assertEquals(TiltSpeed.NORMAL, sample(filter, 1.2f))
        assertEquals(500L, filter.speed.intervalMs)
    }

    @Test fun hysteresisAndNoiseDoNotToggleSpeed() {
        val filter = TiltSpeedFilter()
        sample(filter, 1.0f)
        assertEquals(TiltSpeed.NORMAL, sample(filter, 1.2f))
        assertEquals(TiltSpeed.SLOW, sample(filter, 1.4f))
        assertEquals(TiltSpeed.SLOW, sample(filter, 1.2f))
        assertEquals(TiltSpeed.NORMAL, sample(filter, 1.1f))
    }

    @Test fun resetRecalibratesAndInvalidSamplesAreIgnored() {
        val filter = TiltSpeedFilter()
        sample(filter, 1f)
        sample(filter, 0.5f)
        assertEquals(TiltSpeed.FAST, filter.speed)
        filter.reset()
        assertEquals(TiltSpeed.NORMAL, filter.speed)
        assertEquals(TiltSpeed.NORMAL, filter.update(Float.NaN, 1f))
        assertEquals(TiltSpeed.NORMAL, sample(filter, 0.5f))
    }
}
