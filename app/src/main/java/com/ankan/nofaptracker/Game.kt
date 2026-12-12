package com.ankan.nofaptracker

const val XP_TASK = 10
const val XP_PERFECT_DAY = 30
const val XP_CLEAN_DAY = 20
const val XP_URGE = 15
const val XP_JOURNAL = 8
const val XP_MILESTONE = 40
const val XP_SOS = 10

val LEVEL_TITLES = listOf(
    "Recruit", "Initiate", "Seeker", "Fighter", "Defender", "Warrior", "Guardian", "Knight",
    "Champion", "Master", "Grandmaster", "Legend", "Titan", "Mythic", "Immortal"
)

/** XP needed to go from level [level] to the next one. */
fun xpToNext(level: Int): Int = 120 + (level - 1) * 40

data class XpInfo(
    val total: Int,
    val level: Int,
    val into: Int,
    val need: Int,
    val title: String
) {
    val fraction: Float get() = if (need <= 0) 0f else (into.toFloat() / need).coerceIn(0f, 1f)
}

fun levelOf(xp: Int): XpInfo {
    var level = 1
    var left = xp.coerceAtLeast(0)
    while (left >= xpToNext(level)) {
        left -= xpToNext(level)
        level++
    }
    return XpInfo(xp, level, left, xpToNext(level), LEVEL_TITLES[(level - 1).coerceAtMost(LEVEL_TITLES.lastIndex)])
}

/** Total XP is worked out from saved data, so it can never be counted twice. */
fun totalXp(s: TrackerState, now: Long): Int {
    val current = s.startMs?.let { ((now - it).coerceAtLeast(0L) / DAY_MS).toInt() } ?: 0
    val past = s.history.sumOf { ((it.endMs - it.startMs).coerceAtLeast(0L) / DAY_MS).toInt() }
    var xp = (current + past) * XP_CLEAN_DAY
    val ids = s.tasks.map { it.id }.toSet()
    for ((_, done) in s.completions) {
        val valid = done.count { it in ids }
        xp += valid * XP_TASK
        if (ids.isNotEmpty() && valid == ids.size) xp += XP_PERFECT_DAY
    }
    xp += s.urges * XP_URGE
    xp += s.journal.size * XP_JOURNAL
    val bestDays = (maxOf(s.bestMs, s.startMs?.let { now - it } ?: 0L) / DAY_MS).toInt()
    xp += MILESTONES.count { it <= bestDays } * XP_MILESTONE
    if (s.panicUsed) xp += XP_SOS
    return xp
}

data class Quest(val title: String, val reward: Int, val done: Boolean, val progress: String)

fun dailyQuests(s: TrackerState, now: Long): List<Quest> {
    val today = dayKey(now)
    val ids = s.tasks.map { it.id }.toSet()
    val doneToday = (s.completions[today] ?: emptySet()).count { it in ids }
    val wrote = s.journal.any { dayKey(it.ms) == today && "Check-in" !in it.tags }
    return listOf(
        Quest(wordingFor(s.challengeMode).quest, XP_CLEAN_DAY, s.startMs != null, if (s.startMs != null) "Active" else "Start your streak"),
        Quest("Finish every task", XP_PERFECT_DAY, ids.isNotEmpty() && doneToday == ids.size, "$doneToday / ${ids.size}"),
        Quest("Daily check-in", XP_JOURNAL, s.checkinDay == today && s.checkinMood > 0, if (s.checkinDay == today) "Done" else "Log your mood"),
        Quest("Write a journal entry", XP_JOURNAL, wrote, if (wrote) "Done" else "Reflect for a minute")
    )
}
