package com.example.obstacleracer

import org.junit.Assert.*
import org.junit.Test

class ScoreRankingTest {
    private fun score(id: String, points: Int, time: Long = 1) =
        HighScore(id, points, points, 0, "SLOW", time)

    @Test fun ordersDescendingAndLimitsToTen() {
        val input = (1..12).map { score(it.toString(), it * 10) }
        val result = ScoreRanking.rank(input)
        assertEquals(10, result.size)
        assertEquals((12 downTo 3).map { it * 10 }, result.map { it.score })
    }

    @Test fun tiesAreOrderedByTimeThenId() {
        val result = ScoreRanking.rank(listOf(score("z", 100, 2), score("b", 100), score("a", 100)))
        assertEquals(listOf("a", "b", "z"), result.map { it.id })
    }

    @Test fun duplicateAndLowerScoreDoNotReplaceExisting() {
        val current = (1..10).map { score("$it", it * 100) }.let(ScoreRanking::rank)
        assertEquals(current, ScoreRanking.add(current, score("1", 9999)))
        assertEquals(current, ScoreRanking.add(current, score("new", 1)))
    }

    @Test fun locationUpdatesOnlyMatchingRetainedId() {
        val original = listOf(score("a", 5), score("b", 10))
        val updated = ScoreRanking.locate(original, "a", 32.0, 34.0)
        assertEquals(32.0, updated[0].latitude!!, 0.0)
        assertFalse(updated[1].hasLocation)
        assertEquals(updated, ScoreRanking.locate(updated, "missing", 1.0, 2.0))
        assertEquals(updated, ScoreRanking.locate(updated, "a", 100.0, 2.0))
    }
}
