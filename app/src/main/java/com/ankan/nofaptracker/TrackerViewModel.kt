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

    private fun change(transform: (TrackerState) -> TrackerState) {
        _state.value = transform(_state.value)
        repo.save(_state.value)
    }

    fun start() = change { it.copy(startMs = System.currentTimeMillis()) }
    fun setGoal(days: Int) = change { it.copy(goalDays = days) }
    fun urgeResisted() = change { it.copy(urges = it.urges + 1) }
    fun setWhy(text: String) = change { it.copy(why = text.trim()) }

    fun reset(reason: String) = change { s ->
        val begin = s.startMs ?: return@change s
        val now = System.currentTimeMillis()
        s.copy(
            startMs = now,
            bestMs = maxOf(s.bestMs, now - begin),
            history = s.history + Relapse(begin, now, reason.trim())
        )
    }

    fun addTask(title: String) = change {
        it.copy(tasks = it.tasks + Task(System.currentTimeMillis(), title.trim()))
    }

    fun deleteTask(id: Long) = change { s -> s.copy(tasks = s.tasks.filter { it.id != id }) }

    fun toggleTask(id: Long, day: String) = change { s ->
        val cur = s.completions[day] ?: emptySet()
        val next = if (id in cur) cur - id else cur + id
        s.copy(completions = s.completions + (day to next))
    }

    fun addJournal(mood: Int, note: String) = change {
        it.copy(journal = listOf(JournalEntry(System.currentTimeMillis(), mood, note.trim())) + it.journal)
    }

    fun deleteJournal(ms: Long) = change { s -> s.copy(journal = s.journal.filter { it.ms != ms }) }

    fun eraseAll() {
        repo.clear()
        _state.value = TrackerState()
        repo.save(_state.value)
    }
}
