package com.ankan.nofaptracker

import java.util.Calendar
import kotlin.random.Random

/** Alarm slots (also used as PendingIntent request codes). */
const val SLOT_TICK = 1
const val SLOT_MILESTONE = 4
const val SLOT_TASK = 5
const val SLOT_ALARM = 6

/** What a notification is about. */
const val KIND_MORNING = 1
const val KIND_MOTIVATE = 2
const val KIND_TASKS = 3
const val KIND_EVENING = 4
const val KIND_MILESTONE = 5
const val KIND_TEST = 9

private val STRONG = listOf(
    "The pain of discipline weighs grams. The pain of regret weighs tons.",
    "Nobody is coming to save you. Get up and win this day.",
    "Your future self is watching what you do right now.",
    "The urge is a liar. It promises pleasure and delivers shame.",
    "Every clean day is another log on the fire. Burn the old you.",
    "You are not tired. You are being tested. Pass it.",
    "Comfort is a slow death. Choose the hard road today.",
    "Be the man your younger self prayed to become.",
    "Discipline is the bridge between your goals and your reality.",
    "Silence the craving. Let your results do the talking.",
    "Every relapse starts with the same lie: just this once.",
    "You do not rise to your wishes. You fall to your habits. Build better ones.",
    "Dark thoughts end when you move. Stand up. Walk. Now.",
    "Your streak is your armor. Do not take it off.",
    "A king rules himself first.",
    "Win the next ten minutes. Then win the next ten.",
    "Hard days make unbreakable men.",
    "Not today. Not ever again. Stay dangerous to your old habits.",
    "The version of you that quits is the one you are leaving behind.",
    "Control your mind or it will control you.",
    "Greatness is built in silence, in private, in moments no one sees.",
    "Sweat now or regret later. Finish your tasks.",
    "Your focus is a weapon. Do not waste it on a moment of weakness.",
    "Every urge you beat adds to your power.",
    "Be ruthless with your habits and kind to your future.",
    "You were not built to be average. Act like it.",
    "Discipline today. Freedom tomorrow.",
    "The fire in you can heal or destroy. You choose.",
    "Pressure builds diamonds. Do not crack now.",
    "Stay sharp. The night is when weak men fall and strong men are made.",
    "One more clean day. That is the only war you need to win today.",
    "Respect yourself enough to keep every promise you made."
)

private val BUILD_STRONG = listOf(
    "Small steps every day beat big plans you never start.",
    "Motion creates motivation. Start before you feel ready.",
    "You do not need more time. You need to begin now.",
    "Skill is built in the boring repetitions nobody claps for.",
    "Your future self is built by the work you do today.",
    "Excuses feel reasonable. Results feel better.",
    "Consistency beats intensity. Show up again today.",
    "Every rep, every page, every hour adds up. Keep stacking.",
    "Discipline is a promise you keep when nobody is watching.",
    "Do it tired. Do it bored. Do it anyway.",
    "Progress is quiet. Keep going until it is loud.",
    "The only bad session is the one you skipped.",
    "You are one habit away from a different life.",
    "Hard now, easy later. Easy now, hard later. Choose.",
    "Be proud of showing up, then show up again.",
    "Winners repeat what others do once.",
    "Ten focused minutes beat an hour of waiting for motivation.",
    "Today's effort is tomorrow's strength.",
    "A streak is built one honest day at a time.",
    "Stop negotiating with yourself. Start the task."
)

private fun quotes(s: TrackerState): List<String> = if (s.challengeMode == 1) BUILD_STRONG else STRONG

private val MORNING = listOf(
    "A new day, a new chance to level up. Take it.",
    "Rise. Drink water. Move your body. Protect the streak.",
    "Today you build the man you will be tomorrow.",
    "Start the day with a win. Finish your first task now."
)
private val EVENING = listOf(
    "Night is the hardest battle. Phone down, stay busy, stay strong.",
    "Close the day with pride. Finish what is pending and write one line in your journal.",
    "Late hours are when urges lie the loudest. Do not listen.",
    "Another day almost won. Do not give it away tonight."
)

private fun <T> rnd(list: List<T>): T = list[Random(System.nanoTime()).nextInt(list.size)]

private fun names(list: List<String>): String = when {
    list.isEmpty() -> ""
    list.size == 1 -> list[0]
    list.size == 2 -> "${list[0]} and ${list[1]}"
    else -> "${list[0]}, ${list[1]} and ${list.size - 2} more"
}

/** Returns title and body. Uses the streak, level, name, reason and the tasks still pending. */
fun buildMessage(kind: Int, s: TrackerState, now: Long): Pair<String, String> {
    val c = s.settings
    val who = c.name.trim()
    val days = s.startMs?.let { ((now - it).coerceAtLeast(0L) / DAY_MS).toInt() } ?: -1
    val ids = (s.completions[dayKey(now)] ?: emptySet())
    val pending = s.tasks.filter { it.id !in ids }.map { it.title }
    val total = s.tasks.size
    val lv = levelOf(totalXp(s, now))
    val tag = "Level ${lv.level} ${lv.title}"
    val first = if (who.isNotEmpty()) "$who, " else ""

    if (kind == KIND_MILESTONE) {
        return "$days days strong" to "${first}you reached a $days-day milestone. +$XP_MILESTONE XP earned. Be proud and keep going."
    }
    if (days < 0) {
        return "Start your journey" to "Open the app and begin your streak today. Day one is the hardest and the most important."
    }
    val streakLine = "${s.challengeName}: $days ${if (days == 1) "day" else "days"} · $tag"
    return when (kind) {
        KIND_MORNING -> {
            val line = c.affirmation.trim().ifEmpty { rnd(MORNING) }
            (if (who.isNotEmpty()) "Rise, $who" else "Rise and conquer") to
                "$line\n$streakLine" + if (total > 0) "\nToday's missions: $total tasks. Each gives +$XP_TASK XP." else ""
        }
        KIND_TASKS -> {
            if (pending.isEmpty()) {
                "All missions complete" to "${first}every task is done today. Perfect day bonus earned. Stay strong tonight.\n$streakLine"
            } else {
                val head = rnd(listOf("Did you finish your tasks?", "Mission check", "Pending missions", "Time to act"))
                head to "${first}${pending.size} of $total tasks still pending: ${names(pending)}.\n" +
                    rnd(listOf(
                        "Open the app and finish them now. +$XP_TASK XP each.",
                        "Do not postpone. Discipline is doing it before you feel like it.",
                        "Finish all of them for a +$XP_PERFECT_DAY XP perfect day bonus."
                    ))
            }
        }
        KIND_EVENING -> {
            val note = if (pending.isNotEmpty()) "\nStill pending: ${names(pending)}. Finish before midnight."
            else if (total > 0) "\nAll tasks done today. Well earned." else ""
            (if (who.isNotEmpty()) "Night watch, $who" else "Night watch") to "${rnd(EVENING)}\n$streakLine$note"
        }
        KIND_TEST -> "Test notification" to "${first}notifications are working.\n${rnd(quotes(s))}"
        else -> {
            val extra = if (s.why.isNotBlank() && Random(System.nanoTime()).nextInt(3) == 0)
                "\nYour why: ${s.why.trim()}" else ""
            (if (who.isNotEmpty()) "Stay strong, $who" else "Stay strong") to "${rnd(quotes(s))}\n$streakLine$extra"
        }
    }
}

/** Alert a few minutes before a task is due. */
fun buildPreAlert(t: Task, minutesBefore: Int, s: TrackerState): Pair<String, String> {
    val who = s.settings.name.trim()
    val first = if (who.isNotEmpty()) "$who, " else ""
    val whenText = if (minutesBefore == 1) "in 1 minute" else "in $minutesBefore minutes"
    val title = when (minutesBefore) {
        1 -> "Starting now: ${t.title}"
        else -> "Get ready: ${t.title}"
    }
    val push = when (minutesBefore) {
        15 -> "Finish what you are doing and prepare."
        5 -> "Get everything ready. No excuses."
        else -> "Time to start. Do it now."
    }
    return title to "${first}this task is due $whenText (${clockText(t.remindMin)}). $push"
}

/** The "Did you finish it?" check at the time the task is due. */
fun buildDueCheck(t: Task, s: TrackerState): Pair<String, String> {
    val who = s.settings.name.trim()
    val first = if (who.isNotEmpty()) "$who, " else ""
    return "Time is up: ${t.title}" to "${first}it is ${clockText(t.remindMin)}. Did you complete \"${t.title}\"? " +
        "Tap Done, Not done or Wait. Done gives +$XP_TASK XP."
}

fun minuteOfDay(ms: Long): Int {
    val c = Calendar.getInstance()
    c.timeInMillis = ms
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}
