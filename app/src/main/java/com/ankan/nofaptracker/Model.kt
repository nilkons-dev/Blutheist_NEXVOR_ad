package com.ankan.nofaptracker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val DAY_MS = 86_400_000L
const val APP_VERSION = "1.2.0"
val MILESTONES = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)
val GOALS = listOf(7, 14, 30, 60, 90, 180, 365)
val RANKS = listOf(
    0L to "Rookie", 3L to "Fighter", 7L to "Warrior", 14L to "Guardian",
    30L to "Champion", 60L to "Master", 90L to "Legend", 180L to "Immortal"
)
val MOODS = listOf(
    Mood(1, "Rough"), Mood(2, "Low"), Mood(3, "Okay"), Mood(4, "Good"), Mood(5, "Great")
)
val CATEGORIES = listOf("Body", "Mind", "Focus")
val TRIGGERS = listOf("Boredom", "Stress", "Late night", "Social media", "Loneliness")
val HELPS = listOf("Breathing", "Walk", "Cold water", "Called a friend", "Pushups")
val TAGS = listOf("Grateful", "Proud", "Stressed", "Tempted", "Calm")
val PROMPTS = listOf(
    "What is one thing I am proud of today?",
    "What triggered me most this week, and what helped?",
    "Who am I becoming by staying on this path?",
    "What will I do the next time an urge hits at night?"
)
val DEFAULT_TASKS = listOf(
    Task(1, "Drink 2L of water", "Body"),
    Task(2, "Exercise for 20 minutes", "Body"),
    Task(3, "Read 10 pages", "Mind")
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

data class Mood(val value: Int, val label: String)
data class Relapse(val startMs: Long, val endMs: Long, val reason: String)
data class Task(val id: Long, val title: String, val category: String = "Body")
data class JournalEntry(
    val ms: Long,
    val mood: Int,
    val note: String,
    val tags: List<String> = emptyList()
)
/** trigger and help are indexes into TRIGGERS / HELPS, or -1 when not chosen. */
data class UrgeLog(val ms: Long, val intensity: Int, val trigger: Int, val help: Int)

data class TrackerState(
    val startMs: Long? = null,
    val goalDays: Int = 30,
    val bestMs: Long = 0L,
    val history: List<Relapse> = emptyList(),
    val tasks: List<Task> = DEFAULT_TASKS,
    val completions: Map<String, Set<Long>> = emptyMap(),
    val journal: List<JournalEntry> = emptyList(),
    val urges: Int = 0,
    val why: String = "",
    val urgeLog: List<UrgeLog> = emptyList(),
    /** 0 = light, 1 = dark, 2 = follow system */
    val themeMode: Int = 0,
    val accent: Int = 0,
    val pin: String = "",
    val checkinDay: String = "",
    val checkinMood: Int = 0,
    val panicUsed: Boolean = false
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

fun nextRank(days: Long): Pair<Long, String>? = RANKS.firstOrNull { it.first > days }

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

fun dailyPrompt(): String =
    PROMPTS[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % PROMPTS.size]

fun hourOf(ms: Long): Int {
    val c = Calendar.getInstance()
    c.timeInMillis = ms
    return c.get(Calendar.HOUR_OF_DAY)
}

/** Consecutive days (ending today, or yesterday if today is not done yet) a task was completed. */
fun taskStreak(s: TrackerState, id: Long, now: Long): Int {
    var offset = if (id in (s.completions[dayKey(now)] ?: emptySet())) 0 else 1
    var count = 0
    while (offset < 400) {
        val ids = s.completions[dayKey(now - offset * DAY_MS)] ?: emptySet()
        if (id in ids) { count++; offset++ } else break
    }
    return count
}

data class Badge(val icon: String, val title: String, val value: Int, val target: Int, val unit: String) {
    val unlocked: Boolean get() = value >= target
}

fun badges(s: TrackerState, days: Int, perfectToday: Boolean): List<Badge> = listOf(
    Badge("sprout", "First step", days, 1, "day"),
    Badge("fire", "3-day streak", days, 3, "days"),
    Badge("medal", "Week warrior", days, 7, "days"),
    Badge("shield", "Fortnight", days, 14, "days"),
    Badge("premium", "Month strong", days, 30, "days"),
    Badge("wave", "Urge slayer", s.urges, 10, "urges"),
    Badge("bolt", "Urge master", s.urges, 25, "urges"),
    Badge("book", "Reflector", s.journal.size, 5, "entries"),
    Badge("done", "Perfect day", if (perfectToday) 1 else 0, 1, "day"),
    Badge("air", "Calm breather", if (s.panicUsed) 1 else 0, 1, "use")
)
