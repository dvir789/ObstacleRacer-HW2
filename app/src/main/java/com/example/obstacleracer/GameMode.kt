package com.example.obstacleracer

enum class GameMode(val label: String, val intervalMs: Long, val usesSensor: Boolean) {
    SLOW("SLOW MODE", 700L, false),
    FAST("FAST MODE", 350L, false),
    SENSOR("SENSOR MODE", 500L, true);

    companion object {
        const val EXTRA = "game_mode"
        fun fromName(name: String?): GameMode = entries.firstOrNull { it.name == name } ?: SLOW
    }
}
