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

    /** Minutes before the due time when an alert is sent. */
    val PRE_OFFSETS = listOf(15, 5, 1)

    class TaskEvent(val time: Long, val task: Task, val minutesBefore: Int) {
        /** 0 means the due time itself. */
        val isDue: Boolean get() = minutesBefore == 0
    }

    /** Every alert and due check around today for all tasks that have a time, plus saved Wait snoozes. */
    fun taskEvents(s: TrackerState, context: Context): List<TaskEvent> {
        val p = prefs(context)
        val out = ArrayList<TaskEvent>()
        for (t in s.tasks) {
            if (t.remindMin < 0) continue
            for (day in -1..1) {
                val due = atMinute(day, t.remindMin).timeInMillis
                for (off in PRE_OFFSETS) out.add(TaskEvent(due - off * 60_000L, t, off))
                out.add(TaskEvent(due, t, 0))
            }
            val snooze = p.getLong("snooze_${t.id}", 0L)
            if (snooze > 0L) out.add(TaskEvent(snooze, t, 0))
        }
        return out
    }

    /** Events that should be shown right now (the alarm fired at about this time). */
    fun dueEvents(s: TrackerState, context: Context, now: Long): List<TaskEvent> =
        taskEvents(s, context).filter { it.time in (now - 90_000L)..(now + 5_000L) }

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

            // Task alerts and due checks.
            val taskAt = taskEvents(s, context).map { it.time }.filter { it > now + 1000L }.minOrNull()
            setAlarm(SLOT_TASK, c.notify && taskAt != null, taskAt ?: 0L)

            // Milestones.
            val start = s.startMs
            val upcoming = if (start != null) {
                MILESTONES.map { start + it * DAY_MS }.firstOrNull { it > now + 1000L }
            } else null
            AlarmController.scheduleAll(context, s)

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
                    for (e in ReminderScheduler.dueEvents(s, context, now)) {
                        val t = e.task
                        if (t.id in done || p.getString("skip_${t.id}", "") == today) continue
                        if (e.isDue) {
                            TaskActions.showDueCheck(context, t, s)
                        } else {
                            val (title, body) = buildPreAlert(t, e.minutesBefore, s)
                            Notifier.show(context, 3000 + (t.id % 1000).toInt(), title, body, CH_ALERT)
                        }
                    }
                    // Forget Wait snoozes that have now been shown.
                    val ed = p.edit()
                    for (t in s.tasks) {
                        if (p.getLong("snooze_${t.id}", 0L) in 1L..(now + 5_000L)) ed.remove("snooze_${t.id}")
                    }
                    ed.apply()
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
        val s = TrackerRepository(context).load()
        ReminderScheduler.scheduleAll(context, s)
        if (s.settings.keepAlive) KeepAliveService.start(context)
    }
}
