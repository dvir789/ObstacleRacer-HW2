package com.example.obstacleracer

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameManagerTest {
    private class SpawnOnce(private val obstacle: Boolean) : Random() {
        private var ticks = 0
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(until: Int): Int = when (until) {
            2 -> { ticks++; if (obstacle && ticks == 1) 1 else 0 }
            100 -> if (!obstacle && ticks == 1) 0 else 99
            else -> 2
        }
    }

    @Test fun gameOverStopsTicksAndResetRestoresAllState() {
        val random = object : Random() {
            override fun nextBits(bitCount: Int) = 0
            override fun nextInt(until: Int) = when (until) {
                2 -> 1
                100 -> 99
                else -> 2
            }
        }
        val game = GameManager(random)
        repeat(12) { game.tick() }
        assertTrue(game.isGameOver)
        val distance = game.distance
        game.tick()
        game.move(-1)
        assertEquals(distance, game.distance)
        assertEquals(2, game.playerLane)
        game.reset()
        assertFalse(game.isGameOver)
        assertEquals(0, game.distance)
        assertEquals(3, game.lives)
        assertTrue(game.obstacles.isEmpty())
    }

    @Test fun laneBoundaries() {
        val game = GameManager()
        repeat(10) { game.move(-1) }
        assertEquals(0, game.playerLane)
        repeat(10) { game.move(1) }
        assertEquals(4, game.playerLane)
    }

    @Test fun coinCollectedOnTickOnlyOnceAndScores() {
        val game = GameManager(SpawnOnce(false))
        repeat(9) { game.tick() }
        assertEquals(90, game.distance)
        assertTrue(game.tick().collected)
        assertEquals(1, game.coinCount)
        assertEquals(200, game.score)
        assertTrue(game.coins.isEmpty())
        game.tick()
        assertEquals(1, game.coinCount)
        assertEquals(210, game.score)
    }

    @Test fun coinCollectedByMovement() {
        val game = GameManager(SpawnOnce(false))
        game.move(-1)
        repeat(10) { game.tick() }
        assertEquals(0, game.coinCount)
        assertTrue(game.move(1).collected)
        assertEquals(1, game.coinCount)
        assertFalse(game.move(-1).collected)
        assertFalse(game.move(1).collected)
    }

    @Test fun collisionRemovesObstacleAndResetClearsState() {
        val game = GameManager(SpawnOnce(true))
        repeat(9) { game.tick() }
        assertTrue(game.tick().crashed)
        assertEquals(2, game.lives)
        assertTrue(game.obstacles.isEmpty())
        assertFalse(game.move(-1).crashed)
        game.reset()
        assertEquals(3, game.lives)
        assertEquals(2, game.playerLane)
        assertEquals(0, game.distance)
        assertEquals(0, game.coinCount)
        assertEquals(0, game.score)
        assertFalse(game.isGameOver)
        assertTrue(game.obstacles.isEmpty())
        assertTrue(game.coins.isEmpty())
    }
}
