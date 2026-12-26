package com.example.obstacleracer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class HighScoresActivity : AppCompatActivity() {
    private lateinit var repository: HighScoreRepository
    private val scoreListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "scores") refreshScores()
    }
    lateinit var scores: List<HighScore>
        private set
    var selectedId: String? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContentView(R.layout.activity_high_scores)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scores_root)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        findViewById<android.view.View>(R.id.scores_back).setOnClickListener { finish() }
        repository = HighScoreRepository(this)
        scores = repository.getScores()
        selectedId = savedInstanceState?.getString("selected") ?: scores.firstOrNull()?.id
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.scores_table_container, HighScoresFragment())
                .replace(R.id.scores_map_container, ScoreMapFragment())
                .commit()
        }
    }

    override fun onStart() {
        super.onStart()
        repository.registerListener(scoreListener)
        refreshScores()
    }

    override fun onStop() {
        repository.unregisterListener(scoreListener)
        super.onStop()
    }

    private fun refreshScores() {
        val before = scores.firstOrNull { it.id == selectedId }
        val updated = repository.getScores()
        if (updated == scores) return
        scores = updated
        if (scores.none { it.id == selectedId }) selectedId = scores.firstOrNull()?.id
        val after = scores.firstOrNull { it.id == selectedId }
        (supportFragmentManager.findFragmentById(R.id.scores_table_container) as? HighScoresFragment)?.showScores()
        (supportFragmentManager.findFragmentById(R.id.scores_map_container) as? ScoreMapFragment)
            ?.showScores(before?.hasLocation != true && after?.hasLocation == true)
    }

    fun selectScore(id: String) {
        if (scores.none { it.id == id }) return
        selectedId = id
        (supportFragmentManager.findFragmentById(R.id.scores_table_container) as? HighScoresFragment)?.showScores()
        (supportFragmentManager.findFragmentById(R.id.scores_map_container) as? ScoreMapFragment)?.showScores(true)
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("selected", selectedId)
        super.onSaveInstanceState(outState)
    }
}
