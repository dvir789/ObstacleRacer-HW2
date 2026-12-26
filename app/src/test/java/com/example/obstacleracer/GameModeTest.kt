package com.example.obstacleracer

import org.junit.Assert.*
import org.junit.Test

class GameModeTest {
    @Test fun selectionAndIntervals() {
        assertEquals(GameMode.SLOW, GameMode.fromName(null))
        assertEquals(GameMode.SLOW, GameMode.fromName("bad"))
        assertEquals(GameMode.FAST, GameMode.fromName("FAST"))
        assertEquals(700L, GameMode.SLOW.intervalMs)
        assertEquals(350L, GameMode.FAST.intervalMs)
        assertEquals(500L, GameMode.SENSOR.intervalMs)
        assertTrue(GameMode.SENSOR.usesSensor)
        assertFalse(GameMode.FAST.usesSensor)
    }

    @Test fun tiltFiltersNoiseRepeatsAndStopsAtNeutral() {
        val filter = TiltFilter()
        assertEquals(0, filter.update(1f, 0))
        var right = 0
        repeat(10) { right += filter.update(8f, it * 50L) }
        assertTrue(right >= 1)
        assertEquals(0, filter.update(8f, 451))
        repeat(20) { filter.update(0f, 500L + it * 50) }
        assertEquals(0, filter.update(0f, 2000))
        var left = 0
        repeat(10) { left += filter.update(-8f, 2100L + it * 50) }
        assertTrue(left < 0)
        filter.reset()
        assertEquals(0, filter.update(0f, 3000))
    }
}
