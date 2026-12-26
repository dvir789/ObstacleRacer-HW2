package com.example.obstacleracer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.modules.DatabaseFileArchive
import org.osmdroid.tileprovider.modules.SqlTileWriter
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class ScoreMapFragment : Fragment() {
    private var map: MapView? = null
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        Configuration.getInstance().userAgentValue = "ObstacleRacer-HW2/1.0 (+https://github.com/dvir789/ObstacleRacer-HW2)"
        Configuration.getInstance().osmdroidBasePath = requireContext().filesDir
        Configuration.getInstance().osmdroidTileCache = java.io.File(requireContext().cacheDir, "map_tiles")
        removeCachedBlockedTiles()
        return inflater.inflate(R.layout.fragment_score_map, container, false)
    }
    // Remove only the exact OSM block image returned with HTTP 200 by the old User-Agent.
    private fun removeCachedBlockedTiles() {
        val file = java.io.File(Configuration.getInstance().osmdroidTileCache, SqlTileWriter.DATABASE_FILENAME)
        if (!file.exists()) return
        val expected = "109722facb0459991ce2c9983b3ae40232e84be7273aaa454071b50049e3d88b"
        try {
            android.database.sqlite.SQLiteDatabase.openDatabase(file.path, null,
                android.database.sqlite.SQLiteDatabase.OPEN_READWRITE).use { db ->
                val keys = mutableListOf<Pair<Long, String>>()
                db.query(DatabaseFileArchive.TABLE,
                    arrayOf(DatabaseFileArchive.COLUMN_KEY, DatabaseFileArchive.COLUMN_PROVIDER, DatabaseFileArchive.COLUMN_TILE),
                    "length(${DatabaseFileArchive.COLUMN_TILE}) = 6725", null, null, null, null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val hash = java.security.MessageDigest.getInstance("SHA-256")
                            .digest(cursor.getBlob(2)).joinToString("") { "%02x".format(it) }
                        if (hash == expected) keys.add(cursor.getLong(0) to cursor.getString(1))
                    }
                }
                keys.forEach { (key, provider) ->
                    db.delete(DatabaseFileArchive.TABLE,
                        "${DatabaseFileArchive.COLUMN_KEY} = ? AND ${DatabaseFileArchive.COLUMN_PROVIDER} = ?",
                        arrayOf(key.toString(), provider))
                }
            }
        } catch (error: android.database.sqlite.SQLiteException) {
            android.util.Log.w("ScoreMap", "Unable to remove cached block tiles", error)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        map = view.findViewById<MapView>(R.id.score_map).apply {
            setTileSource(XYTileSource(
                "Mapnik", 0, 19, 256, ".png",
                arrayOf("https://tile.openstreetmap.org/"),
                "© OpenStreetMap contributors",
                TileSourcePolicy(2, TileSourcePolicy.FLAG_NO_BULK or
                    TileSourcePolicy.FLAG_NO_PREVENTIVE or TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL)
            ))
            setMultiTouchControls(true)
            controller.setZoom(2.0)
        }
        showScores(true)
    }

    fun showScores(center: Boolean) {
        val mapView = map ?: return
        val host = activity as? HighScoresActivity ?: return
        val selected = host.scores.firstOrNull { it.id == host.selectedId }
        val message = view?.findViewById<TextView>(R.id.map_message) ?: return
        val located = host.scores.filter { it.hasLocation }
        message.visibility = if (selected != null && !selected.hasLocation || located.isEmpty()) View.VISIBLE else View.GONE
        message.text = if (selected?.locationPending == true) "Locating this score…" else if (selected != null && !selected.hasLocation) "No location recorded for this score" else "No score locations available"
        mapView.overlays.clear()
        located.forEach { score ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(score.latitude!!, score.longitude!!)
            marker.title = "${score.score} points · ${GameMode.fromName(score.mode).label}"
            marker.snippet = "${score.distance} m · ${score.coins} coins\n%.5f, %.5f".format(java.util.Locale.US, score.latitude, score.longitude)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.alpha = if (score.id == host.selectedId) 1f else 0.6f
            marker.setOnMarkerClickListener { _, _ ->
                host.selectScore(score.id)
                true
            }
            mapView.overlays.add(marker)
            if (score.id == host.selectedId && center) {
                mapView.controller.setZoom(14.0)
                mapView.controller.animateTo(marker.position)
                marker.showInfoWindow()
            }
        }
        mapView.invalidate()
    }
    override fun onResume() { super.onResume(); map?.onResume() }
    override fun onPause() { map?.onPause(); super.onPause() }
    override fun onDestroyView() { map?.onDetach(); map = null; super.onDestroyView() }
}
