package com.ankan.nofaptracker

import java.util.Calendar

const val SLOT_MORNING = 1
const val SLOT_NOON = 2
const val SLOT_EVENING = 3
const val SLOT_MILESTONE = 4
const val SLOT_TEST = 9

private val MORNING = listOf(
    "A fresh day. Your streak grows only if you decide it does.",
    "Start strong. Drink water, move your body, protect your streak.",
    "Today is another chance to keep a promise to yourself.",
    "Small choices this morning decide who you are tonight.",
    "You are building something that lasts. Show up today."
)
private val NOON = listOf(
    "Halfway through the day. Stay busy, stay strong.",
    "If an urge shows up, breathe. It will pass in a few minutes.",
    "Check your tasks. One more done is one more win.",
    "Boredom is the enemy. Do something useful right now.",
    "You have come this far. Do not trade it for a moment."
)
private val EVENING = listOf(
    "Evenings are the hardest. Put the phone down and stay active.",
    "Write one line in your journal before bed. Reflection keeps you honest.",
    "Finish your tasks, then rest. You earned another strong day.",
    "Late night is when urges lie the loudest. Do not listen.",
    "Close the day proud. Tomorrow's streak starts with tonight."
)

private fun pick(list: List<String>): String =
    list[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % list.size]

/** Returns title and body for a reminder. Uses the streak, name, reason and task progress. */
fun buildMessage(slot: Int, s: TrackerState, now: Long): Pair<String, String> {
    val c = s.settings
    val who = c.name.trim()
    val days = s.startMs?.let { ((now - it).coerceAtLeast(0L) / DAY_MS).toInt() } ?: -1
    val done = (s.completions[dayKey(now)] ?: emptySet()).count { id -> s.tasks.any { it.id == id } }
    val total = s.tasks.size

    if (slot == SLOT_MILESTONE) {
        val title = if (who.isNotEmpty()) "$who, $days days strong" else "$days days strong"
        return title to "You reached a ${days}-day milestone. Be proud of how far you have come."
    }
    if (days < 0) {
        return "Start your journey" to "Open the app and begin your streak today. Day one is the hardest and the most important."
    }
    val base = when (slot) {
        SLOT_MORNING -> pick(MORNING)
        SLOT_NOON -> pick(NOON)
        SLOT_EVENING -> pick(EVENING)
        else -> "Notifications are working. Keep going."
    }
    val title = when (slot) {
        SLOT_MORNING -> if (who.isNotEmpty()) "Good morning, $who" else "Good morning"
        SLOT_NOON -> "Day ${days + 1} check-in"
        SLOT_EVENING -> if (who.isNotEmpty()) "Evening, $who" else "Evening reminder"
        else -> "Test notification"
    }
    val extra = StringBuilder()
    if (slot == SLOT_MORNING) {
        if (c.affirmation.isNotBlank()) extra.append(c.affirmation.trim())
        else extra.append(base)
        extra.append("\nStreak: ").append(days).append(if (days == 1) " day." else " days.")
    } else if (slot == SLOT_NOON) {
        extra.append(base)
        if (s.why.isNotBlank()) extra.append("\nYour why: ").append(s.why.trim())
    } else {
        extra.append(base)
        if (total > 0) extra.append("\nTasks today: ").append(done).append(" of ").append(total).append(".")
    }
    return title to extra.toString()
}
