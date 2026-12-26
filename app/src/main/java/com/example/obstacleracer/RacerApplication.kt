package com.example.obstacleracer

import android.app.Activity
import android.app.Application
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/** Holds only application context; requests are bounded and stopped when the app leaves foreground. */
class RacerApplication : Application(), Application.ActivityLifecycleCallbacks {
    lateinit var locations: ScoreLocationCoordinator
        private set
    private var started = 0
    private val handler = Handler(Looper.getMainLooper())
    private val background = Runnable { if (started == 0) locations.stopForBackground() }

    override fun onCreate() {
        super.onCreate()
        HighScoreRepository(this).clearInterruptedRequests()
        locations = ScoreLocationCoordinator(this)
        registerActivityLifecycleCallbacks(this)
    }
    override fun onActivityStarted(activity: Activity) { started++; handler.removeCallbacks(background) }
    override fun onActivityStopped(activity: Activity) {
        started = (started - 1).coerceAtLeast(0)
        if (started == 0) handler.postDelayed(background, 1000)
    }
    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}

class ScoreLocationCoordinator(private val app: Application) {
    private data class Session(val helper: LocationHelper, var location: Location? = null,
                               var requestActive: Boolean = false, var scoreId: String? = null)
    private val sessions = mutableMapOf<String, Session>()
    private val repo = HighScoreRepository(app)

    fun prepare(id: String) {
        if (sessions.containsKey(id)) return
        val helper = LocationHelper(app)
        if (!helper.hasPermission()) return
        val session = Session(helper)
        sessions[id] = session
        session.location = helper.recent()
        request(id, session)
    }

    fun complete(id: String) {
        prepare(id)
        val session = sessions[id]
        if (session == null) { repo.finishWithoutLocation(id); return }
        session.scoreId = id
        val recent = session.location?.takeIf { session.helper.isUsable(it) } ?: session.helper.recent()
        if (recent != null) {
            repo.updateLocation(id, recent.latitude, recent.longitude)
            session.helper.cancel()
            sessions.remove(id)
        } else if (!session.requestActive) request(id, session)
    }

    private fun request(id: String, session: Session) {
        session.requestActive = true
        session.helper.capture { result ->
            if (sessions[id] !== session) return@capture
            session.requestActive = false
            if (result != null) session.location = result
            session.scoreId?.let { scoreId ->
                if (result == null) repo.finishWithoutLocation(scoreId)
                else repo.updateLocation(scoreId, result.latitude, result.longitude)
                sessions.remove(id)
            }
        }
    }

    fun abandon(id: String) {
        val session = sessions[id] ?: return
        if (session.scoreId == null) { session.helper.cancel(); sessions.remove(id) }
    }

    fun stopForBackground() {
        sessions.values.forEach { session ->
            session.helper.cancel()
            session.scoreId?.let(repo::finishWithoutLocation)
        }
        sessions.clear()
    }
}
