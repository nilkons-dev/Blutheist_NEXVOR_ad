package com.ankan.nofaptracker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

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
            history = history,
            tasks = if (prefs.contains("tasks")) parseTasks(prefs.getString("tasks", "[]")) else DEFAULT_TASKS,
            completions = parseDone(prefs.getString("done", "{}")),
            journal = parseJournal(prefs.getString("journal", "[]")),
            urges = prefs.getInt("urges", 0),
            why = prefs.getString("why", "") ?: ""
        )
    }

    fun save(s: TrackerState) {
        val hist = s.history.joinToString("\n") {
            "${it.startMs}|${it.endMs}|${it.reason.replace("|", " ").replace("\n", " ")}"
        }
        val tasks = JSONArray()
        s.tasks.forEach { tasks.put(JSONObject().put("id", it.id).put("title", it.title)) }
        val done = JSONObject()
        s.completions.forEach { (day, ids) ->
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            done.put(day, arr)
        }
        val journal = JSONArray()
        s.journal.forEach {
            journal.put(JSONObject().put("ms", it.ms).put("mood", it.mood).put("note", it.note))
        }
        prefs.edit()
            .putLong("start", s.startMs ?: -1L)
            .putInt("goal", s.goalDays)
            .putLong("best", s.bestMs)
            .putString("history", hist)
            .putString("tasks", tasks.toString())
            .putString("done", done.toString())
            .putString("journal", journal.toString())
            .putInt("urges", s.urges)
            .putString("why", s.why)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    private fun parseTasks(json: String?): List<Task> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Task(o.getLong("id"), o.getString("title"))
        }
    } catch (e: Exception) { emptyList() }

    private fun parseDone(json: String?): Map<String, Set<Long>> = try {
        val o = JSONObject(json ?: "{}")
        val out = HashMap<String, Set<Long>>()
        for (k in o.keys().asSequence()) {
            val a = o.getJSONArray(k)
            out[k] = (0 until a.length()).map { a.getLong(it) }.toSet()
        }
        out
    } catch (e: Exception) { emptyMap() }

    private fun parseJournal(json: String?): List<JournalEntry> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            JournalEntry(o.getLong("ms"), o.getInt("mood"), o.getString("note"))
        }
    } catch (e: Exception) { emptyList() }
}
