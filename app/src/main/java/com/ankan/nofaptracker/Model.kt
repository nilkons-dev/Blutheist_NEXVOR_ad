package com.ankan.nofaptracker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val DAY_MS = 86_400_000L
const val APP_VERSION = "1.6.0"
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
val SUGGESTIONS = listOf(
    "Take a cold shower" to "Body", "Go for a 20 minute walk" to "Body",
    "Meditate for 10 minutes" to "Mind", "Write 3 things I am grateful for" to "Mind",
    "Study for 30 minutes" to "Focus", "No phone in bed" to "Focus",
    "Plan tomorrow before sleeping" to "Focus", "Stretch for 10 minutes" to "Body"
)
val DEFAULT_TASKS = listOf(
    Task(1, "Drink 2L of water", "Body", 2),
    Task(2, "Exercise for 20 minutes", "Body", 0),
    Task(3, "Read 10 pages", "Mind", 6)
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
/** [icon] is an index into the task icon list, [remindMin] is minutes after midnight or -1 for no reminder. */
data class Task(
    val id: Long,
    val title: String,
    val category: String = "Body",
    val icon: Int = 0,
    val remindMin: Int = -1,
    /** Daily alarm time in minutes after midnight, or -1 for no alarm. */
    val alarmMin: Int = -1,
    /** Index into ALARM_TONES. */
    val alarmTone: Int = 0
)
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
    /** 0 = light, 1 = dark, 2 = follow system (default) */
    val themeMode: Int = 2,
    val accent: Int = 0,
    val pin: String = "",
    val checkinDay: String = "",
    val checkinMood: Int = 0,
    val panicUsed: Boolean = false,
    val settings: AppSettings = AppSettings(),
    /** The challenge being tracked, for example "No Fap", "Fitness" or "Learn guitar". */
    val challengeName: String = "No Fap",
    /** 0 = quit a habit, 1 = build a habit. Only changes the wording. */
    val challengeMode: Int = 0
)

/** Words used in the UI. They change with the type of challenge. */
class Wording(
    val heading: String,
    val winButton: String,
    val winTitle: String,
    val winSingular: String,
    val winPlural: String,
    val sos: String,
    val dayWord: String,
    val quest: String,
    val sheetTitle: String
)

private val QUIT_WORDS = Wording(
    "Clean for", "I resisted an urge", "Urges beaten", "urge", "urges",
    "Urge Help (SOS)", "clean", "Stay clean today", "Urge beaten. Log it?"
)
private val BUILD_WORDS = Wording(
    "On track for", "I beat an excuse", "Excuses beaten", "excuse", "excuses",
    "Need a push (SOS)", "on track", "Stay on track today", "Excuse beaten. Log it?"
)

fun wordingFor(mode: Int): Wording = if (mode == 1) BUILD_WORDS else QUIT_WORDS

/** Ready made challenges: name and mode (0 = quit, 1 = build). */
val CHALLENGE_PRESETS = listOf(
    "No Fap" to 0, "No Smoking" to 0, "No Sugar" to 0, "No Social Media" to 0, "No Junk Food" to 0,
    "Fitness" to 1, "Learn a Skill" to 1, "Daily Reading" to 1, "Meditation" to 1,
    "Study Hard" to 1, "Drink Water" to 1, "Wake Up Early" to 1
)

/** User customisation. Stored as one JSON object. Times are minutes after midnight. */
data class AppSettings(
    val name: String = "",
    val affirmation: String = "",
    /** 0 = small, 1 = normal, 2 = large */
    val textScale: Int = 1,
    val showTree: Boolean = true,
    val homeWeek: Boolean = true,
    val homeStats: Boolean = true,
    val homeMilestone: Boolean = true,
    val homeCheckin: Boolean = false,
    val homeToolkit: Boolean = false,
    val homeWhy: Boolean = false,
    val homeQuote: Boolean = false,
    val homeGoals: Boolean = false,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val confetti: Boolean = true,
    val animations: Boolean = true,
    val notify: Boolean = true,
    /** 0 = calm, 1 = normal, 2 = intense. Reminders arrive at random gaps inside the active window. */
    val intensity: Int = 2,
    val startMin: Int = 8 * 60,
    val endMin: Int = 22 * 60,
    /** Also remind about tasks that are still pending today. */
    val taskNudges: Boolean = true,
    val homeQuests: Boolean = true,
    val homeTasks: Boolean = true,
    /** Master switch for task alarms. */
    val alarms: Boolean = true,
    /** Keep a small notification so the app keeps running in the background. */
    val keepAlive: Boolean = true,
    val milestoneNotify: Boolean = true,
    val lockOnLeave: Boolean = false,
    val secureScreen: Boolean = false
)

/** Minimum and maximum minutes between two random reminders for each intensity level. */
val INTENSITY_GAPS = listOf(30 to 90, 10 to 40, 5 to 20)
val INTENSITY_NAMES = listOf("Calm", "Normal", "Intense")

fun textScaleValue(i: Int): Float = when (i) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }

fun clockText(min: Int): String {
    val h = (min / 60) % 24
    val m = min % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "%d:%02d %s".format(h12, m, if (h < 12) "AM" else "PM")
}

/** Short stage names for the growing tree on the Home screen. */
val TREE_STAGES = listOf(
    0L to "Seed", 1L to "Sprout", 3L to "Sapling", 7L to "Young tree",
    14L to "Growing tree", 30L to "Blooming tree", 90L to "Ancient tree"
)

fun treeStage(days: Long): String = TREE_STAGES.last { days >= it.first }.second

fun nextTreeStage(days: Long): Pair<Long, String>? = TREE_STAGES.firstOrNull { it.first > days }

data class TimeParts(val d: Long, val h: Long, val m: Long, val s: Long)

fun timeParts(ms: Long): TimeParts {
    val t = ms.coerceAtLeast(0L) / 1000
    return TimeParts(t / 86400, (t % 86400) / 3600, (t % 3600) / 60, t % 60)
}

fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))

fun longDate(ms: Long): String =
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(ms))

fun weekdayLetter(ms: Long): String {
    val c = Calendar.getInstance()
    c.timeInMillis = ms
    return "SMTWTFS"[c.get(Calendar.DAY_OF_WEEK) - 1].toString()
}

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
