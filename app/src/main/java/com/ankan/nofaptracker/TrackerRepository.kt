package com.ankan.nofaptracker

import android.content.Context

class TrackerRepository(context: Context) {
    private val prefs = context.getSharedPreferences("tracker", Context.MODE_PRIVATE)

    fun load(): TrackerState {
        val history = (prefs.getString("history", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val p = line.split("|", limit = 3)
                if (p.size < 3) return@mapNotNull null
                val a = p[0].toLongOrNull() ?: return@mapNotNull null
                val b = p[1].toLongOrNull() ?: return@mapNotNull null
                Relapse(a, b, p[2])
            }
        val start = prefs.getLong("start", -1L)
        return TrackerState(
            startMs = if (start > 0) start else null,
            goalDays = prefs.getInt("goal", 30),
            bestMs = prefs.getLong("best", 0L),
            history = history
        )
    }

    fun save(s: TrackerState) {
        val hist = s.history.joinToString("\n") {
            "${it.startMs}|${it.endMs}|${it.reason.replace("|", " ").replace("\n", " ")}"
        }
        prefs.edit()
            .putLong("start", s.startMs ?: -1L)
            .putInt("goal", s.goalDays)
            .putLong("best", s.bestMs)
            .putString("history", hist)
            .apply()
    }
}
