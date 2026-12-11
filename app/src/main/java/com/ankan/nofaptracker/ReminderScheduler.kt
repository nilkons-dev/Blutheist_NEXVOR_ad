package com.ankan.nofaptracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderScheduler {
    private fun pending(context: Context, slot: Int): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra("slot", slot)
        return PendingIntent.getBroadcast(
            context, slot, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun nextAt(minuteOfDay: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        c.set(Calendar.MINUTE, minuteOfDay % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis() + 1000L) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    /** Sets or cancels every reminder so it matches the current settings. Safe to call often. */
    fun scheduleAll(context: Context, s: TrackerState) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val c = s.settings
            fun setAlarm(slot: Int, on: Boolean, at: Long) {
                val pi = pending(context, slot)
                if (on) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) else am.cancel(pi)
            }
            val master = c.notify
            setAlarm(SLOT_MORNING, master && c.morningOn, nextAt(c.morningMin))
            setAlarm(SLOT_NOON, master && c.noonOn, nextAt(c.noonMin))
            setAlarm(SLOT_EVENING, master && c.eveningOn, nextAt(c.eveningMin))
            val start = s.startMs
            val now = System.currentTimeMillis()
            val upcoming = if (start != null) {
                MILESTONES.map { start + it * DAY_MS }.firstOrNull { it > now + 1000L }
            } else null
            setAlarm(SLOT_MILESTONE, master && c.milestoneNotify && upcoming != null, upcoming ?: 0L)
        } catch (e: Exception) {
            // Scheduling problems must never crash the app.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getIntExtra("slot", 0)
        val s = TrackerRepository(context).load()
        if (s.settings.notify) {
            val (title, body) = buildMessage(slot, s, System.currentTimeMillis())
            Notifier.show(context, slot, title, body)
        }
        ReminderScheduler.scheduleAll(context, s)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleAll(context, TrackerRepository(context).load())
    }
}
