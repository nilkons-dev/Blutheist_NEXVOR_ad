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

    fun reset(reason: String) = change { s ->
        val begin = s.startMs ?: return@change s
        val now = System.currentTimeMillis()
        s.copy(
            startMs = now,
            bestMs = maxOf(s.bestMs, now - begin),
            history = s.history + Relapse(begin, now, reason.trim())
        )
    }
}
