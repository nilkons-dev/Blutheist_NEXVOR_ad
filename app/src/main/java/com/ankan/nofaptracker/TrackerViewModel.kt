package com.ankan.nofaptracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TrackerViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TrackerRepository(app)
    private val _state = MutableStateFlow(repo.load())
    val state: StateFlow<TrackerState> = _state.asStateFlow()

    // Notification buttons change the saved data while the app may be open, so reload when that happens.
    private val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reload() }

    init { repo.registerListener(listener) }

    override fun onCleared() { repo.unregisterListener(listener) }

    fun reload() {
        val fresh = repo.load()
        if (fresh != _state.value) _state.value = fresh
    }

    private fun change(transform: (TrackerState) -> TrackerState) {
        _state.value = transform(_state.value)
        repo.save(_state.value)
    }

    fun start() = change { it.copy(startMs = System.currentTimeMillis()) }
    fun setGoal(days: Int) = change { it.copy(goalDays = days) }
    fun setWhy(text: String) = change { it.copy(why = text.trim()) }

    /** Quick +1 with no details. */
    fun urgeResisted() = change { it.copy(urges = it.urges + 1) }

    /** +1 with intensity (1-10), trigger and help indexes (-1 when not chosen). */
    fun urgeLogged(intensity: Int, trigger: Int, help: Int) = change {
        it.copy(
            urges = it.urges + 1,
            urgeLog = it.urgeLog + UrgeLog(System.currentTimeMillis(), intensity.coerceIn(1, 10), trigger, help)
        )
    }

    fun reset(reason: String) = change { s ->
        val begin = s.startMs ?: return@change s
        val now = System.currentTimeMillis()
        s.copy(
            startMs = now,
            bestMs = maxOf(s.bestMs, now - begin),
            history = s.history + Relapse(begin, now, reason.trim()),
            checkinDay = "",
            checkinMood = 0
        )
    }

    fun addTask(title: String, category: String, icon: Int, remindMin: Int, alarmMin: Int, alarmTone: Int) = change {
        it.copy(tasks = it.tasks + Task(System.currentTimeMillis(), title.trim(), category, icon, remindMin, alarmMin, alarmTone))
    }

    fun updateTask(id: Long, icon: Int, remindMin: Int, alarmMin: Int, alarmTone: Int) = change { s ->
        s.copy(tasks = s.tasks.map {
            if (it.id == id) it.copy(icon = icon, remindMin = remindMin, alarmMin = alarmMin, alarmTone = alarmTone) else it
        })
    }

    fun deleteTask(id: Long) = change { s -> s.copy(tasks = s.tasks.filter { it.id != id }) }

    fun toggleTask(id: Long, day: String) = change { s ->
        val cur = s.completions[day] ?: emptySet()
        val next = if (id in cur) cur - id else cur + id
        s.copy(completions = s.completions + (day to next))
    }

    fun addJournal(mood: Int, note: String, tags: List<String>) = change {
        it.copy(journal = listOf(JournalEntry(System.currentTimeMillis(), mood, note.trim(), tags)) + it.journal)
    }

    fun deleteJournal(ms: Long) = change { s -> s.copy(journal = s.journal.filter { it.ms != ms }) }

    fun checkIn(mood: Int, day: String) = change {
        it.copy(
            checkinDay = day,
            checkinMood = mood,
            journal = listOf(JournalEntry(System.currentTimeMillis(), mood, "", listOf("Check-in"))) + it.journal
        )
    }

    fun markPanicUsed() {
        if (!_state.value.panicUsed) change { it.copy(panicUsed = true) }
    }

    fun setTheme(mode: Int) = change { it.copy(themeMode = mode, accent = 0) }
    fun setAccent(index: Int) = change { it.copy(accent = index) }
    fun setChallenge(name: String, mode: Int) = change {
        it.copy(challengeName = name.trim().ifEmpty { "My Challenge" }.take(24), challengeMode = if (mode == 1) 1 else 0)
    }

    fun updateSettings(f: (AppSettings) -> AppSettings) = change { it.copy(settings = f(it.settings)) }
    fun setPin(pin: String) = change { it.copy(pin = pin) }

    fun exportText(): String = repo.export(_state.value)

    fun eraseAll() {
        repo.clear()
        _state.value = TrackerState()
        repo.save(_state.value)
    }
}
