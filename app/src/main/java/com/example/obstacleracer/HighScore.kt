package com.example.obstacleracer

data class HighScore(
    val id: String, val score: Int, val distance: Int, val coins: Int,
    val mode: String, val timestamp: Long,
    val latitude: Double? = null, val longitude: Double? = null,
    val locationPending: Boolean = false
) {
    val locationStatus: String get() = if (hasLocation) "LOCATION AVAILABLE" else if (locationPending) "LOCATING..." else "NO LOCATION"
    val hasLocation: Boolean get() = latitude != null && longitude != null &&
        latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0
}

object ScoreRanking {
    private val order = compareByDescending<HighScore> { it.score }.thenBy { it.timestamp }.thenBy { it.id }
    fun rank(scores: List<HighScore>): List<HighScore> =
        scores.distinctBy { it.id }.sortedWith(order).take(10)
    fun add(scores: List<HighScore>, score: HighScore): List<HighScore> =
        if (scores.any { it.id == score.id }) rank(scores) else rank(scores + score)
    fun finishWithoutLocation(scores: List<HighScore>, id: String): List<HighScore> =
        scores.map { if (it.id == id && it.locationPending) it.copy(locationPending = false) else it }
    fun locate(scores: List<HighScore>, id: String, latitude: Double, longitude: Double): List<HighScore> {
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return scores
        return scores.map { if (it.id == id) it.copy(latitude = latitude, longitude = longitude, locationPending = false) else it }
    }
}
