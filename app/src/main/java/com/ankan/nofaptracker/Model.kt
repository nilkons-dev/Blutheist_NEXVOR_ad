package com.ankan.nofaptracker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val DAY_MS = 86_400_000L
val MILESTONES = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)
val GOALS = listOf(7, 14, 30, 60, 90, 180, 365)

private val QUOTES = listOf(
    "Every day you resist makes you stronger.",
    "Urges are waves. They rise, peak, and pass.",
    "Today's discipline is tomorrow's freedom.",
    "You are in control, not the habit.",
    "Small wins build big change.",
    "Keeping promises to yourself builds self-respect.",
    "One day at a time. That's all it takes."
)

data class Relapse(val startMs: Long, val endMs: Long, val reason: String)

data class TrackerState(
    val startMs: Long? = null,
    val goalDays: Int = 30,
    val bestMs: Long = 0L,
    val history: List<Relapse> = emptyList()
)

data class TimeParts(val d: Long, val h: Long, val m: Long, val s: Long)

fun timeParts(ms: Long): TimeParts {
    val t = ms.coerceAtLeast(0L) / 1000
    return TimeParts(t / 86400, (t % 86400) / 3600, (t % 3600) / 60, t % 60)
}

fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))

fun dailyQuote(): String =
    QUOTES[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % QUOTES.size]
