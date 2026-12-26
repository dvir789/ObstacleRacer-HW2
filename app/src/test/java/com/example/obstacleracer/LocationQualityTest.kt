package com.example.obstacleracer

import org.junit.Assert.*
import org.junit.Test

class LocationQualityTest {
    private fun entry(id: String, points: Int) =
        HighScore(id, points, points, 0, "FAST", 1, locationPending = true)

    @Test fun validatesAgeAccuracyAndCoordinates() {
        assertTrue(LocationQuality.valid(32.0, 34.0, 1000, 20f, true))
        assertFalse(LocationQuality.valid(32.0, 34.0, 120001, 20f, true))
        assertFalse(LocationQuality.valid(32.0, 34.0, -1, 20f, true))
        assertFalse(LocationQuality.valid(32.0, 34.0, 100, 2000f, true))
        assertTrue(LocationQuality.valid(32.0, 34.0, 100, 2000f, false))
        assertFalse(LocationQuality.valid(Double.NaN, 34.0, 100, 20f, false))
        assertFalse(LocationQuality.valid(91.0, 34.0, 100, 20f, false))
    }

    @Test fun delayedResultsStayWithTheirOwnSession() {
        val original = ScoreRanking.rank(listOf(entry("first", 500), entry("second", 900)))
        val second = ScoreRanking.locate(original, "second", 31.0, 35.0)
        val first = ScoreRanking.locate(second, "first", 32.0, 34.0)
        assertEquals(listOf("second", "first"), first.map { it.id })
        assertEquals(31.0, first[0].latitude!!, 0.0)
        assertEquals(32.0, first[1].latitude!!, 0.0)
        assertTrue(first.all { it.locationStatus == "LOCATION AVAILABLE" })
        assertEquals(first, ScoreRanking.locate(first, "evicted", 32.0, 34.0))
        assertEquals(first, ScoreRanking.add(first, entry("first", 9999)))
    }

    @Test fun pendingAndFailedLocationStates() {
        val pending = listOf(entry("a", 20))
        assertEquals("LOCATING...", pending[0].locationStatus)
        val failed = ScoreRanking.finishWithoutLocation(pending, "a")
        assertEquals("NO LOCATION", failed[0].locationStatus)
        assertEquals(pending, ScoreRanking.locate(pending, "a", 0.0, Double.NaN))
    }
}
