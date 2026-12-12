package com.ankan.nofaptracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import kotlin.random.Random

object ReminderScheduler {
    fun prefs(context: Context) = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)

    private fun pending(context: Context, slot: Int): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra("slot", slot)
        return PendingIntent.getBroadcast(
            context, slot, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun atMinute(dayOffset: Int, minute: Int): Calendar {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        cal.set(Calendar.HOUR_OF_DAY, minute / 60)
        cal.set(Calendar.MINUTE, minute % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    /** Moves a time into the active window. Before the window it goes to today's start, after it to tomorrow's. */
    private fun clampToWindow(c: AppSettings, t: Long): Long {
        val end = maxOf(c.endMin, c.startMin)
        val m = minuteOfDay(t)
        if (m in c.startMin..end) return t
        val cal = Calendar.getInstance()
        cal.timeInMillis = t
        cal.set(Calendar.HOUR_OF_DAY, c.startMin / 60)
        cal.set(Calendar.MINUTE, c.startMin % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (m > end) cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.add(Calendar.MINUTE, Random.nextInt(0, 6))
        return cal.timeInMillis
    }

    /** A random moment a few minutes from [from], inside the active window. */
    fun randomNext(c: AppSettings, from: Long): Long {
        val (lo, hi) = INTENSITY_GAPS[c.intensity.coerceIn(0, 2)]
        val gap = lo + Random.nextInt(hi - lo + 1)
        return clampToWindow(c, from + gap * 60_000L)
    }

    /** The next time any task with a reminder is due, or null when there is none. */
    private fun nextTaskTime(s: TrackerState): Long? {
        val now = System.currentTimeMillis()
        var best: Long? = null
        for (t in s.tasks) {
            if (t.remindMin < 0) continue
            for (day in 0..1) {
                val at = atMinute(day, t.remindMin).timeInMillis
                if (at > now + 1000L) {
                    if (best == null || at < best) best = at
                    break
                }
            }
        }
        return best
    }

    fun canUseExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /** Sets or cancels every reminder so it matches the current settings. Safe to call often. */
    fun scheduleAll(context: Context, s: TrackerState) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val c = s.settings
            val exact = canUseExact(context)
            fun setAlarm(slot: Int, on: Boolean, at: Long) {
                val pi = pending(context, slot)
                if (!on) { am.cancel(pi); return }
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
            val p = prefs(context)
            val now = System.currentTimeMillis()

            // Random motivation reminders. Keep the planned time unless the settings changed.
            val sig = "${c.notify}|${c.intensity}|${c.startMin}|${c.endMin}"
            var next = p.getLong("next", 0L)
            if (sig != p.getString("sig", "") || next <= now + 1000L) {
                next = randomNext(c, now)
                p.edit().putLong("next", next).putString("sig", sig).apply()
            }
            setAlarm(SLOT_TICK, c.notify, next)

            // Per task reminders.
            val taskAt = nextTaskTime(s)
            setAlarm(SLOT_TASK, c.notify && taskAt != null, taskAt ?: 0L)

            // Milestones.
            val start = s.startMs
            val upcoming = if (start != null) {
                MILESTONES.map { start + it * DAY_MS }.firstOrNull { it > now + 1000L }
            } else null
            setAlarm(SLOT_MILESTONE, c.notify && c.milestoneNotify && upcoming != null, upcoming ?: 0L)
        } catch (e: Exception) {
            // Scheduling problems must never crash the app.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getIntExtra("slot", 0)
        val s = TrackerRepository(context).load()
        val c = s.settings
        val now = System.currentTimeMillis()
        if (c.notify) {
            val p = ReminderScheduler.prefs(context)
            val today = dayKey(now)
            val nowMin = minuteOfDay(now)
            when (slot) {
                SLOT_MILESTONE -> {
                    val (title, body) = buildMessage(KIND_MILESTONE, s, now)
                    Notifier.show(context, 100 + KIND_MILESTONE, title, body)
                }
                SLOT_TASK -> {
                    val done = s.completions[today] ?: emptySet()
                    for (t in s.tasks) {
                        val late = nowMin - t.remindMin
                        if (t.remindMin >= 0 && late in 0..5 && t.id !in done) {
                            val (title, body) = buildTaskReminder(t, s, now)
                            Notifier.show(context, 2000 + (t.id % 1000).toInt(), title, body)
                        }
                    }
                }
                else -> {
                    val end = maxOf(c.endMin, c.startMin)
                    val done = s.completions[today] ?: emptySet()
                    val hasPending = s.tasks.any { it.id !in done }
                    val kind = when {
                        p.getString("morning", "") != today && nowMin < 12 * 60 -> {
                            p.edit().putString("morning", today).apply()
                            KIND_MORNING
                        }
                        p.getString("evening", "") != today && nowMin >= end - 45 -> {
                            p.edit().putString("evening", today).apply()
                            KIND_EVENING
                        }
                        c.taskNudges && hasPending && Random.nextInt(100) < 55 -> KIND_TASKS
                        else -> KIND_MOTIVATE
                    }
                    val (title, body) = buildMessage(kind, s, now)
                    Notifier.show(context, 100 + kind, title, body)
                }
            }
        }
        ReminderScheduler.scheduleAll(context, s)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleAll(context, TrackerRepository(context).load())
    }
}
