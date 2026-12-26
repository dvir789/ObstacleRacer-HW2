package com.example.obstacleracer

import kotlin.random.Random

/** Pure game rules. Rows increase towards the player. */
class GameManager(private val random: Random = Random.Default) {
    companion object {
        const val LANES = 5
        const val ROWS = 10
        const val INITIAL_LIVES = 3
        const val METERS_PER_TICK = 10
        const val POINTS_PER_COIN = 100
        const val DEFAULT_TICK_MS = 700L
    }

    data class Cell(val row: Int, val lane: Int)
    data class Events(val crashed: Boolean = false, val collected: Boolean = false)

    var playerLane = LANES / 2
        private set
    var lives = INITIAL_LIVES
        private set
    var distance = 0
        private set
    var coinCount = 0
        private set
    val score: Int get() = distance + coinCount * POINTS_PER_COIN
    val isGameOver: Boolean get() = lives == 0

    private val mutableObstacles = mutableListOf<Cell>()
    private val mutableCoins = mutableListOf<Cell>()
    val obstacles: List<Cell> get() = mutableObstacles.toList()
    val coins: List<Cell> get() = mutableCoins.toList()

    fun move(direction: Int): Events {
        if (isGameOver || direction !in listOf(-1, 1)) return Events()
        val next = playerLane + direction
        if (next !in 0 until LANES) return Events()
        playerLane = next
        return resolvePlayerCell()
    }

    fun tick(): Events {
        if (isGameOver) return Events()
        distance += METERS_PER_TICK
        advance(mutableObstacles)
        advance(mutableCoins)
        // Preserve the original 50% obstacle spawn rate; coins have a 35% chance.
        if (random.nextInt(2) == 1) mutableObstacles.add(Cell(0, random.nextInt(LANES)))
        if (random.nextInt(100) < 35) {
            val available = (0 until LANES).filter { lane ->
                mutableObstacles.none { it.row == 0 && it.lane == lane }
            }
            if (available.isNotEmpty()) mutableCoins.add(Cell(0, available[random.nextInt(available.size)]))
        }
        return resolvePlayerCell()
    }

    private fun advance(items: MutableList<Cell>) {
        val moved = items.map { it.copy(row = it.row + 1) }.filter { it.row < ROWS }
        items.clear()
        items.addAll(moved)
    }

    private fun resolvePlayerCell(): Events {
        val cell = Cell(ROWS - 1, playerLane)
        val crashed = mutableObstacles.removeAll { it == cell }
        val collected = mutableCoins.removeAll { it == cell }
        if (crashed) lives--
        if (collected) coinCount++
        return Events(crashed, collected)
    }

    fun reset() {
        playerLane = LANES / 2
        lives = INITIAL_LIVES
        distance = 0
        coinCount = 0
        mutableObstacles.clear()
        mutableCoins.clear()
    }
}
