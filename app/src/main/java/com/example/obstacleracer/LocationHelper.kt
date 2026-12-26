package com.example.obstacleracer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

object LocationQuality {
    const val MAX_AGE_MS = 120_000L
    const val FINE_ACCURACY_METERS = 1_000f
    const val COARSE_ACCURACY_METERS = 10_000f
    const val TIMEOUT_MS = 15_000L
    fun valid(latitude: Double, longitude: Double, ageMs: Long, accuracy: Float, precise: Boolean): Boolean =
        latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            ageMs in 0..MAX_AGE_MS && accuracy.isFinite() && accuracy > 0f &&
            accuracy <= if (precise) FINE_ACCURACY_METERS else COARSE_ACCURACY_METERS
}

class LocationHelper(context: Context) {
    private val app = context.applicationContext
    private val manager = app.getSystemService(LocationManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var signal: CancellationSignal? = null
    private var timeout: Runnable? = null

    fun cancel() {
        signal?.cancel()
        signal = null
        timeout?.let(handler::removeCallbacks)
        timeout = null
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun precise(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun isUsable(location: Location?): Boolean {
        if (!hasPermission() || !LocationManagerCompat.isLocationEnabled(manager) || location == null || !location.hasAccuracy()) return false
        val age = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000
        return LocationQuality.valid(location.latitude, location.longitude, age, location.accuracy, precise())
    }

    private fun providers(): List<String> = buildList {
        if (precise()) add(LocationManager.GPS_PROVIDER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
    }

    fun recent(): Location? {
        if (!hasPermission() || !LocationManagerCompat.isLocationEnabled(manager)) return null
        val providers = providers()
        return try {
            providers.filter { manager.isProviderEnabled(it) }
                .mapNotNull { manager.getLastKnownLocation(it) }
                .filter { isUsable(it) }
                .maxByOrNull { it.elapsedRealtimeNanos }
        } catch (_: SecurityException) { null } catch (_: IllegalArgumentException) { null }
    }

    fun capture(callback: (Location?) -> Unit) {
        cancel()
        if (!hasPermission() || !LocationManagerCompat.isLocationEnabled(manager)) { callback(null); return }
        val providers = providers()
        val provider = providers.firstOrNull { manager.isProviderEnabled(it) }
        if (provider == null) { callback(null); return }
        val request = CancellationSignal()
        signal = request
        val task = Runnable { if (signal === request) { cancel(); callback(null) } }
        timeout = task
        handler.postDelayed(task, LocationQuality.TIMEOUT_MS)
        try {
            LocationManagerCompat.getCurrentLocation(manager, provider, request, ContextCompat.getMainExecutor(app)) { location ->
                if (signal === request) {
                    cancel()
                    callback(location?.takeIf { isUsable(it) })
                }
            }
        } catch (_: SecurityException) { cancel(); callback(null) }
        catch (_: IllegalArgumentException) { cancel(); callback(null) }
    }
}
