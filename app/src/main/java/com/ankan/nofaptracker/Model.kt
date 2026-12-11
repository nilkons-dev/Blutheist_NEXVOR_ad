package com.ankan.nofaptracker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val DAY_MS = 86_400_000L
const val APP_VERSION = "1.1.0"
val MILESTONES = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)
val GOALS = listOf(7, 14, 30, 60, 90, 180, 365)
val RANKS = listOf(
    0L to "Rookie", 3L to "Fighter", 7L to "Warrior", 14L to "Guardian",
    30L to "Champion", 60L to "Master", 90L to "Legend", 180L to "Immortal"
)
val MOODS = listOf(
    Triple(1, "\uD83D\uDE1E", "Rough"),
    Triple(2, "\uD83D\uDE15", "Low"),
    Triple(3, "\uD83D\uDE10", "Okay"),
    Triple(4, "\uD83D\uDE42", "Good"),
    Triple(5, "\uD83D\uDE04", "Great")
)
val DEFAULT_TASKS = listOf(
    Task(1, "Drink 2L of water"),
    Task(2, "Exercise for 20 minutes"),
    Task(3, "Read 10 pages")
)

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
data class Task(val id: Long, val title: String)
data class JournalEntry(val ms: Long, val mood: Int, val note: String)

data class TrackerState(
    val startMs: Long? = null,
    val goalDays: Int = 30,
    val bestMs: Long = 0L,
    val history: List<Relapse> = emptyList(),
    val tasks: List<Task> = DEFAULT_TASKS,
    val completions: Map<String, Set<Long>> = emptyMap(),
    val journal: List<JournalEntry> = emptyList(),
    val urges: Int = 0,
    val why: String = ""
)

data class TimeParts(val d: Long, val h: Long, val m: Long, val s: Long)

fun timeParts(ms: Long): TimeParts {
    val t = ms.coerceAtLeast(0L) / 1000
    return TimeParts(t / 86400, (t % 86400) / 3600, (t % 3600) / 60, t % 60)
}

fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))

fun dayKey(ms: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

fun rankFor(days: Long): String = RANKS.last { days >= it.first }.second

fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 12 -> "Good morning"
        h < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

fun dailyQuote(): String =
    QUOTES[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % QUOTES.size]
