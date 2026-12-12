package com.ankan.nofaptracker

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

const val ACT_DONE = "done"
const val ACT_NOT_DONE = "no"
const val ACT_WAIT = "wait"
const val WAIT_MINUTES = 10

/** Notification id of the "Did you finish it?" check for a task. */
fun dueNotificationId(t: Task): Int = 2000 + (t.id % 1000).toInt()

object TaskActions {
    private fun actionIntent(context: Context, t: Task, act: String): PendingIntent {
        val i = Intent(context, TaskActionReceiver::class.java)
            .setAction("com.ankan.nofaptracker.TASK_" + act.uppercase())
            .putExtra("taskId", t.id)
            .putExtra("act", act)
        val code = (t.id % 100000).toInt() * 10 + when (act) { ACT_DONE -> 1; ACT_NOT_DONE -> 2; else -> 3 }
        return PendingIntent.getBroadcast(context, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** The due time notification with three buttons: Done, Not done and Wait. */
    fun showDueCheck(context: Context, t: Task, s: TrackerState) {
        val (title, body) = buildDueCheck(t, s)
        val actions = listOf(
            NotificationCompat.Action(R.drawable.ic_notif, "Done", actionIntent(context, t, ACT_DONE)),
            NotificationCompat.Action(R.drawable.ic_notif, "Not done", actionIntent(context, t, ACT_NOT_DONE)),
            NotificationCompat.Action(R.drawable.ic_notif, "Wait $WAIT_MINUTES min", actionIntent(context, t, ACT_WAIT))
        )
        Notifier.show(context, dueNotificationId(t), title, body, CH_ALERT, actions)
    }

    /** Marks a task as done for today in the saved data. Does nothing when it is already done. */
    fun markDone(context: Context, taskId: Long, now: Long): Boolean {
        val repo = TrackerRepository(context)
        val s = repo.load()
        if (s.tasks.none { it.id == taskId }) return false
        val key = dayKey(now)
        val today = s.completions[key] ?: emptySet()
        if (taskId in today) return false
        repo.save(s.copy(completions = s.completions + (key to (today + taskId))))
        return true
    }
}

class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("taskId", 0L)
        val act = intent.getStringExtra("act") ?: return
        val now = System.currentTimeMillis()
        val repo = TrackerRepository(context)
        val s = repo.load()
        val t = s.tasks.firstOrNull { it.id == id }
        val p = ReminderScheduler.prefs(context)
        Notifier.cancel(context, 2000 + (id % 1000).toInt())
        Notifier.cancel(context, 3000 + (id % 1000).toInt())
        if (t == null) return
        when (act) {
            ACT_DONE -> {
                TaskActions.markDone(context, id, now)
                p.edit().remove("snooze_$id").apply()
                AlarmController.markStarted(context, id, now)
                AlarmController.stop(context, id)
                Notifier.show(
                    context, 2000 + (id % 1000).toInt(), "Great work",
                    "\"${t.title}\" is done. +$XP_TASK XP. Keep the momentum going."
                )
            }
            ACT_NOT_DONE -> {
                p.edit().putString("skip_$id", dayKey(now)).remove("snooze_$id").apply()
                Notifier.show(
                    context, 2000 + (id % 1000).toInt(), "Not done yet",
                    "\"${t.title}\" is still open. You can still tick it off today. Do not let one miss become a habit."
                )
            }
            ACT_WAIT -> {
                p.edit().putLong("snooze_$id", now + WAIT_MINUTES * 60_000L).apply()
            }
        }
        ReminderScheduler.scheduleAll(context, repo.load())
    }
}
