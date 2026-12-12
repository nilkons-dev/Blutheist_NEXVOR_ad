package com.ankan.nofaptracker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class TrackerRepository(context: Context) {
    private val prefs = context.getSharedPreferences("tracker", Context.MODE_PRIVATE)

    fun registerListener(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(l)

    fun unregisterListener(l: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(l)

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
            why = prefs.getString("why", "") ?: "",
            urgeLog = parseUrgeLog(prefs.getString("ulog", "[]")),
            themeMode = prefs.getInt("themeMode", 2),
            accent = prefs.getInt("accent", 0),
            pin = prefs.getString("pin", "") ?: "",
            checkinDay = prefs.getString("checkinDay", "") ?: "",
            checkinMood = prefs.getInt("checkinMood", 0),
            panicUsed = prefs.getBoolean("panicUsed", false),
            challengeName = prefs.getString("chName", "No Fap") ?: "No Fap",
            challengeMode = prefs.getInt("chMode", 0),
            settings = parseSettings(prefs.getString("settings", "{}"))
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
            .putString("tasks", tasksJson(s).toString())
            .putString("done", doneJson(s).toString())
            .putString("journal", journalJson(s).toString())
            .putInt("urges", s.urges)
            .putString("why", s.why)
            .putString("ulog", urgeJson(s).toString())
            .putInt("themeMode", s.themeMode)
            .putString("settings", settingsJson(s.settings).toString())
            .putInt("accent", s.accent)
            .putString("pin", s.pin)
            .putString("checkinDay", s.checkinDay)
            .putInt("checkinMood", s.checkinMood)
            .putBoolean("panicUsed", s.panicUsed)
            .putString("chName", s.challengeName)
            .putInt("chMode", s.challengeMode)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    /** Plain-text JSON backup the user can share. The PIN is never included. */
    fun export(s: TrackerState): String {
        val o = JSONObject()
        o.put("app", "Challenge Tracker")
        o.put("challenge", s.challengeName)
        o.put("version", APP_VERSION)
        o.put("start", s.startMs ?: JSONObject.NULL)
        o.put("goalDays", s.goalDays)
        o.put("bestMs", s.bestMs)
        o.put("urges", s.urges)
        o.put("why", s.why)
        o.put("resets", JSONArray().also { a ->
            s.history.forEach {
                a.put(JSONObject().put("start", it.startMs).put("end", it.endMs).put("reason", it.reason))
            }
        })
        o.put("tasks", tasksJson(s))
        o.put("completions", doneJson(s))
        o.put("journal", journalJson(s))
        o.put("urgeLog", urgeJson(s))
        return o.toString(2)
    }

    private fun tasksJson(s: TrackerState): JSONArray {
        val a = JSONArray()
        s.tasks.forEach {
            a.put(
                JSONObject().put("id", it.id).put("title", it.title).put("cat", it.category)
                    .put("icon", it.icon).put("rem", it.remindMin)
                    .put("alm", it.alarmMin).put("tone", it.alarmTone)
            )
        }
        return a
    }

    private fun doneJson(s: TrackerState): JSONObject {
        val o = JSONObject()
        s.completions.forEach { (day, ids) ->
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            o.put(day, arr)
        }
        return o
    }

    private fun journalJson(s: TrackerState): JSONArray {
        val a = JSONArray()
        s.journal.forEach {
            a.put(
                JSONObject().put("ms", it.ms).put("mood", it.mood).put("note", it.note)
                    .put("tags", it.tags.joinToString(","))
            )
        }
        return a
    }

    private fun urgeJson(s: TrackerState): JSONArray {
        val a = JSONArray()
        s.urgeLog.forEach {
            a.put(JSONObject().put("ms", it.ms).put("i", it.intensity).put("t", it.trigger).put("h", it.help))
        }
        return a
    }

    private fun parseTasks(json: String?): List<Task> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Task(o.getLong("id"), o.getString("title"), o.optString("cat", "Body"), o.optInt("icon", 0), o.optInt("rem", -1),
                o.optInt("alm", -1), o.optInt("tone", 0))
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
            val tags = o.optString("tags", "").split(",").filter { t -> t.isNotBlank() }
            JournalEntry(o.getLong("ms"), o.getInt("mood"), o.getString("note"), tags)
        }
    } catch (e: Exception) { emptyList() }

    private fun parseUrgeLog(json: String?): List<UrgeLog> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            UrgeLog(o.getLong("ms"), o.getInt("i"), o.optInt("t", -1), o.optInt("h", -1))
        }
    } catch (e: Exception) { emptyList() }

    private fun settingsJson(c: AppSettings): JSONObject = JSONObject()
        .put("name", c.name).put("aff", c.affirmation).put("ts", c.textScale)
        .put("tree", c.showTree).put("hWeek", c.homeWeek).put("hStats", c.homeStats)
        .put("hMile", c.homeMilestone).put("hCheck", c.homeCheckin).put("hTool", c.homeToolkit)
        .put("hWhy", c.homeWhy).put("hQuote", c.homeQuote).put("hGoals", c.homeGoals)
        .put("sound", c.sound).put("haptic", c.haptics).put("confetti", c.confetti)
        .put("anim", c.animations).put("notify", c.notify)
        .put("inten", c.intensity).put("sMin", c.startMin).put("eMin", c.endMin)
        .put("nudge", c.taskNudges).put("hQuest", c.homeQuests).put("hTasks", c.homeTasks).put("alarms", c.alarms).put("keep", c.keepAlive)
        .put("mileN", c.milestoneNotify).put("lockLeave", c.lockOnLeave).put("secure", c.secureScreen)

    private fun parseSettings(json: String?): AppSettings = try {
        val o = JSONObject(json ?: "{}")
        val d = AppSettings()
        AppSettings(
            name = o.optString("name", d.name),
            affirmation = o.optString("aff", d.affirmation),
            textScale = o.optInt("ts", d.textScale).coerceIn(0, 2),
            showTree = o.optBoolean("tree", d.showTree),
            homeWeek = o.optBoolean("hWeek", d.homeWeek),
            homeStats = o.optBoolean("hStats", d.homeStats),
            homeMilestone = o.optBoolean("hMile", d.homeMilestone),
            homeCheckin = o.optBoolean("hCheck", d.homeCheckin),
            homeToolkit = o.optBoolean("hTool", d.homeToolkit),
            homeWhy = o.optBoolean("hWhy", d.homeWhy),
            homeQuote = o.optBoolean("hQuote", d.homeQuote),
            homeGoals = o.optBoolean("hGoals", d.homeGoals),
            sound = o.optBoolean("sound", d.sound),
            haptics = o.optBoolean("haptic", d.haptics),
            confetti = o.optBoolean("confetti", d.confetti),
            animations = o.optBoolean("anim", d.animations),
            notify = o.optBoolean("notify", d.notify),
            intensity = o.optInt("inten", d.intensity).coerceIn(0, 2),
            startMin = o.optInt("sMin", d.startMin).coerceIn(0, 1439),
            endMin = o.optInt("eMin", d.endMin).coerceIn(0, 1439),
            taskNudges = o.optBoolean("nudge", d.taskNudges),
            homeQuests = o.optBoolean("hQuest", d.homeQuests),
            homeTasks = o.optBoolean("hTasks", d.homeTasks),
            alarms = o.optBoolean("alarms", d.alarms),
            keepAlive = o.optBoolean("keep", d.keepAlive),
            milestoneNotify = o.optBoolean("mileN", d.milestoneNotify),
            lockOnLeave = o.optBoolean("lockLeave", d.lockOnLeave),
            secureScreen = o.optBoolean("secure", d.secureScreen)
        )
    } catch (e: Exception) { AppSettings() }
}
