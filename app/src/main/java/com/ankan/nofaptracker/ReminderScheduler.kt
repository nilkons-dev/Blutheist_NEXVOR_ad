package com.ankan.nofaptracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {
    private fun pending(context: Context, slot: Int): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra("slot", slot)
        return PendingIntent.getBroadcast(
            context, slot, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /** Minutes after midnight of every reminder in the active window. */
    fun ticks(c: AppSettings): List<Int> {
        val end = maxOf(c.endMin, c.startMin)
        val step = c.freqHours.coerceIn(1, 4) * 60
        val out = ArrayList<Int>()
        var t = c.startMin
        while (t <= end) { out.add(t); t += step }
        return out
    }

    private fun nextTick(c: AppSettings): Long {
        val list = ticks(c)
        val now = System.currentTimeMillis()
        for (dayOffset in 0..1) {
            for (m in list) {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, dayOffset)
                cal.set(Calendar.HOUR_OF_DAY, m / 60)
                cal.set(Calendar.MINUTE, m % 60)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                if (cal.timeInMillis > now + 1000L) return cal.timeInMillis
            }
        }
        return now + 3_600_000L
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
            setAlarm(SLOT_TICK, c.notify, nextTick(c))
            val start = s.startMs
            val now = System.currentTimeMillis()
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
        val now = System.currentTimeMillis()
        if (s.settings.notify) {
            val kind = if (slot == SLOT_MILESTONE) KIND_MILESTONE else {
                val list = ReminderScheduler.ticks(s.settings)
                val nowMin = minuteOfDay(now)
                val idx = list.indexOfLast { it <= nowMin + 1 }.coerceAtLeast(0)
                kindForTick(idx, list.size, s, now)
            }
            val (title, body) = buildMessage(kind, s, now)
            Notifier.show(context, 100 + kind, title, body)
        }
        ReminderScheduler.scheduleAll(context, s)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleAll(context, TrackerRepository(context).load())
    }
}
