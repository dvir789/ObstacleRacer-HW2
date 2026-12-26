package com.example.obstacleracer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.UUID

class GameActivity : AppCompatActivity() {
    private val game = GameManager()
    private lateinit var repository: HighScoreRepository
    private val locations get() = (application as RacerApplication).locations
    private var sessionId = UUID.randomUUID().toString()
    private var pendingLocationId: String? = null
    private val locationPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (hasLocationPermission()) {
            if (resumed) capturePendingLocation()
        } else {
            pendingLocationId = null
            Toast.makeText(this, "Score saved without location", Toast.LENGTH_LONG).show()
            if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                AlertDialog.Builder(this).setMessage("Location is off for this app. You can enable it in app settings for future scores.")
                    .setPositiveButton("Settings") { _, _ ->
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                    }.setNegativeButton("Not now", null).show()
            }
        }
    }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var mode: GameMode
    private lateinit var tilt: TiltController
    private var running = false
    private var resumed = false
    private var ready = false
    private var sensorSpeed = TiltSpeed.NORMAL
    private var soundPool: SoundPool? = null
    private var soundId = 0
    private var soundReady = false
    private var pendingCrashes = 0

    private lateinit var road: GridLayout
    private lateinit var distance: TextView
    private lateinit var coins: TextView
    private lateinit var score: TextView
    private lateinit var lives: TextView
    private lateinit var finalStats: TextView
    private lateinit var overlay: FrameLayout
    private val cells = Array(GameManager.ROWS) { arrayOfNulls<ImageView>(GameManager.LANES) }

    private val loop = object : Runnable {
        override fun run() {
            if (!running || game.isGameOver) return
            handleEvents(game.tick())
            render()
            if (running && !game.isGameOver) handler.postDelayed(this, tickInterval())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = HighScoreRepository(this)
        mode = GameMode.fromName(intent.getStringExtra(GameMode.EXTRA))
        tilt = TiltController(this, { move(it) }, { updateSpeed(it) })
        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        road = findViewById(R.id.main_GRID_road)
        distance = findViewById(R.id.hud_distance)
        coins = findViewById(R.id.hud_coins)
        score = findViewById(R.id.hud_score)
        lives = findViewById(R.id.main_LBL_lives)
        finalStats = findViewById(R.id.main_LBL_finalStats)
        overlay = findViewById(R.id.main_LAYOUT_gameOver)
        findViewById<TextView>(R.id.hud_mode).text = mode.label
        findViewById<TextView>(R.id.hud_speed).visibility = if (mode.usesSensor) View.VISIBLE else View.GONE
        updateSpeedLabel()
        findViewById<View>(R.id.game_controls).visibility = if (mode.usesSensor) View.GONE else View.VISIBLE
        soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build().also { pool ->
            pool.setOnLoadCompleteListener { _, id, status ->
                if (id == soundId && status == 0) {
                    soundReady = true
                    repeat(pendingCrashes) { playCrash() }
                    pendingCrashes = 0
                }
            }
            soundId = pool.load(this, R.raw.crash, 1)
        }
        findViewById<Button>(R.id.main_BTN_left).setOnClickListener { move(-1) }
        findViewById<Button>(R.id.main_BTN_right).setOnClickListener { move(1) }
        findViewById<View>(R.id.game_menu).setOnClickListener { finish() }
        findViewById<View>(R.id.game_over_menu).setOnClickListener { finish() }
        findViewById<Button>(R.id.main_BTN_playAgain).setOnClickListener {
            stopLoop()
            pendingLocationId = null
            sessionId = UUID.randomUUID().toString()
            game.reset()
            resetSpeed()
            overlay.visibility = View.GONE
            render()
            startLoop()
            startSensor()
            locations.prepare(sessionId)
        }
        road.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                createRoad()
                ready = true
                render()
                startLoop()
            }
        }
    }

    private fun createRoad() {
        road.removeAllViews()
        val width = road.width / GameManager.LANES
        val height = road.height / GameManager.ROWS
        for (row in 0 until GameManager.ROWS) for (lane in 0 until GameManager.LANES) {
            val image = ImageView(this)
            image.layoutParams = GridLayout.LayoutParams(GridLayout.spec(row), GridLayout.spec(lane)).apply {
                this.width = width
                this.height = height
                setGravity(Gravity.CENTER)
            }
            image.scaleType = ImageView.ScaleType.FIT_CENTER
            val padding = (2 * resources.displayMetrics.density).toInt()
            image.setPadding(padding, padding, padding, padding)
            cells[row][lane] = image
            road.addView(image)
        }
    }

    private fun move(direction: Int) {
        if (!running || !ready) return
        handleEvents(game.move(direction))
        render()
    }

    private fun playCrash() {
        if (soundReady) soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
        else pendingCrashes++
    }

    private fun handleEvents(events: GameManager.Events) {
        if (events.crashed) {
            playCrash()
            vibrate()
            if (game.isGameOver) {
                stopLoop()
                tilt.stop()
                overlay.visibility = View.VISIBLE
                saveCompletedGame()
            } else {
                Toast.makeText(this, "Crash! Lives left: ${game.lives}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun saveCompletedGame() {
        val entry = HighScore(sessionId, game.score, game.distance, game.coinCount, mode.name, System.currentTimeMillis(), locationPending = hasLocationPermission())
        if (!repository.add(entry)) return
        pendingLocationId = entry.id
        if (hasLocationPermission()) {
            capturePendingLocation()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Add a location?")
                .setMessage("Allow foreground location to show where this score was recorded on the map. Your score is saved even if you decline.")
                .setPositiveButton("Continue") { _, _ ->
                    locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
                .setNegativeButton("Not now") { _, _ -> pendingLocationId = null }
                .setOnCancelListener { pendingLocationId = null }
                .show()
        }
    }

    private fun capturePendingLocation() {
        val id = pendingLocationId ?: return
        pendingLocationId = null
        repository.markLocating(id)
        locations.complete(id)
    }

    private fun render() {
        for (row in cells) for (cell in row) cell?.setImageDrawable(null)
        for (cell in game.obstacles) cells[cell.row][cell.lane]?.setImageResource(R.drawable.fighter_jet)
        for (cell in game.coins) cells[cell.row][cell.lane]?.setImageResource(R.drawable.coin)
        cells[GameManager.ROWS - 1][game.playerLane]?.setImageResource(R.drawable.mojtaba_obstacle)
        lives.text = "❤️ ".repeat(game.lives)
        distance.text = "${game.distance} m"
        coins.text = game.coinCount.toString()
        score.text = game.score.toString()
        finalStats.text = "DISTANCE  ${game.distance} m\nCOINS  ${game.coinCount}\nSCORE  ${game.score}"
    }

    private fun startLoop() {
        if (!ready || !resumed || running || game.isGameOver) return
        running = true
        handler.removeCallbacks(loop)
        handler.postDelayed(loop, tickInterval())
    }
    private fun tickInterval() = if (mode.usesSensor) sensorSpeed.intervalMs else mode.intervalMs

    private fun updateSpeed(speed: TiltSpeed) {
        if (!resumed || !running || game.isGameOver || !mode.usesSensor || sensorSpeed == speed) return
        sensorSpeed = speed
        updateSpeedLabel()
        handler.removeCallbacks(loop)
        handler.postDelayed(loop, tickInterval())
    }

    private fun updateSpeedLabel() {
        findViewById<TextView>(R.id.hud_speed).text = "SPEED: ${sensorSpeed.name}"
    }

    private fun resetSpeed() {
        sensorSpeed = TiltSpeed.NORMAL
        updateSpeedLabel()
    }

    private fun stopLoop() { running = false; handler.removeCallbacks(loop) }

    private fun startSensor() {
        if (!resumed || !mode.usesSensor || game.isGameOver) return
        if (!tilt.start()) {
            findViewById<View>(R.id.game_controls).visibility = View.VISIBLE
            findViewById<TextView>(R.id.hud_mode).text = "SENSOR UNAVAILABLE · BUTTONS"
            Toast.makeText(this, "Accelerometer unavailable; using buttons", Toast.LENGTH_LONG).show()
        } else {
            findViewById<View>(R.id.game_controls).visibility = View.GONE
            findViewById<TextView>(R.id.hud_mode).text = mode.label
            findViewById<TextView>(R.id.hud_speed).visibility = if (mode.usesSensor) View.VISIBLE else View.GONE
            updateSpeedLabel()
        }
    }

    private fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(200)
        }
    }

    override fun onResume() { super.onResume(); resumed = true; startLoop(); startSensor(); if (hasLocationPermission()) { if (!game.isGameOver) locations.prepare(sessionId); capturePendingLocation() } }
    override fun onPause() { resumed = false; tilt.stop(); stopLoop(); resetSpeed(); super.onPause() }
    override fun onDestroy() {
        tilt.stop()
        stopLoop()
        if (!game.isGameOver) locations.abandon(sessionId)
        soundPool?.release()
        soundPool = null
        super.onDestroy()
    }
}
