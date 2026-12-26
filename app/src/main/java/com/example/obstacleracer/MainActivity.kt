package com.example.obstacleracer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContentView(R.layout.activity_menu)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.menu_root)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        findViewById<android.view.View>(R.id.menu_slow).setOnClickListener { launch(GameMode.SLOW) }
        findViewById<android.view.View>(R.id.menu_fast).setOnClickListener { launch(GameMode.FAST) }
        findViewById<android.view.View>(R.id.menu_sensor).setOnClickListener { launch(GameMode.SENSOR) }
        findViewById<android.view.View>(R.id.menu_scores).setOnClickListener {
            startActivity(Intent(this, HighScoresActivity::class.java))
        }
    }

    private fun launch(mode: GameMode) {
        startActivity(Intent(this, GameActivity::class.java).putExtra(GameMode.EXTRA, mode.name))
    }
}
