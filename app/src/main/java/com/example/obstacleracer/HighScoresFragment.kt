package com.example.obstacleracer

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class HighScoresFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.fragment_high_scores, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) { showScores() }

    fun showScores() {
        val root = view ?: return
        val host = activity as? HighScoresActivity ?: return
        val list = root.findViewById<LinearLayout>(R.id.scores_list)
        list.removeAllViews()
        root.findViewById<View>(R.id.scores_empty).visibility = if (host.scores.isEmpty()) View.VISIBLE else View.GONE
        host.scores.forEachIndexed { index, score ->
            val row = TextView(requireContext())
            row.text = "#${index + 1}    ${score.score} pts     ${GameMode.fromName(score.mode).label}\n            ${score.locationStatus}  ·  ${score.distance} m  ·  ${score.coins} coins"
            row.textSize = 14f
            row.setTextColor(Color.parseColor(if (index == 0) "#FFD348" else "#E5F5FF"))
            row.setTypeface(null, if (index == 0) Typeface.BOLD else Typeface.NORMAL)
            val pad = (10 * resources.displayMetrics.density).toInt()
            row.setPadding(pad, pad, pad, pad)
            row.minHeight = (56 * resources.displayMetrics.density).toInt()
            row.setBackgroundColor(Color.parseColor(if (host.selectedId == score.id) "#365D70" else "#142739"))
            row.contentDescription = "Rank ${index + 1}, ${score.score} points, ${score.mode}, ${score.locationStatus}"
            row.setOnClickListener { host.selectScore(score.id) }
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (3 * resources.displayMetrics.density).toInt() })
        }
    }
}
