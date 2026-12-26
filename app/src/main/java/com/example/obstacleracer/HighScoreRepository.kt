package com.example.obstacleracer

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class HighScoreRepository(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("high_scores", Context.MODE_PRIVATE)

    @Synchronized fun getScores(): List<HighScore> {
        val array = try { JSONArray(preferences.getString("scores", "[]")) } catch (_: Exception) { return emptyList() }
        val scores = mutableListOf<HighScore>()
        for (i in 0 until array.length()) {
            try {
                val item = array.getJSONObject(i)
                val id = item.getString("id")
                val score = item.getInt("score")
                val distance = item.getInt("distance")
                val coins = item.getInt("coins")
                if (id.isBlank() || score < 0 || distance < 0 || coins < 0) continue
                val lat = if (item.has("latitude") && !item.isNull("latitude")) item.getDouble("latitude") else null
                val lon = if (item.has("longitude") && !item.isNull("longitude")) item.getDouble("longitude") else null
                val timestamp = item.getLong("timestamp")
                val pending = item.optBoolean("locationPending", false)
                val entry = HighScore(id, score, distance, coins, item.getString("mode"), timestamp, lat, lon, pending)
                scores.add(if (entry.hasLocation) entry else entry.copy(latitude = null, longitude = null))
            } catch (_: Exception) { /* Ignore malformed entries, preserve valid ones. */ }
        }
        return ScoreRanking.rank(scores)
    }

    @Synchronized fun add(score: HighScore): Boolean {
        val previous = getScores()
        if (previous.any { it.id == score.id }) return false
        val updated = ScoreRanking.add(previous, score)
        if (updated != previous) save(updated)
        return updated.any { it.id == score.id }
    }

    @Synchronized fun updateLocation(id: String, latitude: Double, longitude: Double) {
        val previous = getScores()
        val updated = ScoreRanking.locate(previous, id, latitude, longitude)
        if (updated != previous) save(updated)
    }

    @Synchronized fun clearInterruptedRequests() {
        val previous = getScores()
        val updated = previous.map { if (it.locationPending) it.copy(locationPending = false) else it }
        if (updated != previous) save(updated)
    }

    @Synchronized fun markLocating(id: String) {
        val previous = getScores()
        val updated = previous.map { if (it.id == id && !it.hasLocation) it.copy(locationPending = true) else it }
        if (updated != previous) save(updated)
    }

    @Synchronized fun finishWithoutLocation(id: String) {
        val previous = getScores()
        val updated = ScoreRanking.finishWithoutLocation(previous, id)
        if (updated != previous) save(updated)
    }

    fun registerListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.registerOnSharedPreferenceChangeListener(listener)
    fun unregisterListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.unregisterOnSharedPreferenceChangeListener(listener)

    private fun save(scores: List<HighScore>) {
        val array = JSONArray()
        scores.forEach { entry ->
            val item = JSONObject().put("id", entry.id).put("score", entry.score)
                .put("distance", entry.distance).put("coins", entry.coins)
                .put("mode", entry.mode).put("timestamp", entry.timestamp)
                .put("locationPending", entry.locationPending)
            if (entry.hasLocation) {
                item.put("latitude", entry.latitude)
                item.put("longitude", entry.longitude)
            }
            array.put(item)
        }
        preferences.edit().putString("scores", array.toString()).apply()
    }
}
