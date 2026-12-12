package com.ankan.nofaptracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

private const val RING_MS = 60_000L
private const val REPEAT_MS = 6 * 60_000L   // 1 minute of ringing plus 5 minutes of silence
private const val ALARM_NOTIF_ID = 7001
private const val WAITING_NOTIF_BASE = 7100

const val ALARM_START = "start"
const val ALARM_SILENCE = "silence"

/** Schedules the daily task alarms and repeats them every 5 minutes until the task is started. */
object AlarmController {
    private fun prefs(context: Context) = ReminderScheduler.prefs(context)

    private fun code(id: Long): Int = 5000 + (id % 100000).toInt()

    private fun pending(context: Context, id: Long): PendingIntent {
        val i = Intent(context, AlarmReceiver::class.java).putExtra("taskId", id)
        return PendingIntent.getBroadcast(context, code(id), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun nextBase(minute: Int): Long {
        val now = System.currentTimeMillis()
        for (day in 0..1) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, day)
            c.set(Calendar.HOUR_OF_DAY, minute / 60)
            c.set(Calendar.MINUTE, minute % 60)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            if (c.timeInMillis > now + 1000L) return c.timeInMillis
        }
        return now + 86_400_000L
    }

    private fun set(context: Context, id: Long, at: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val info = AlarmManager.AlarmClockInfo(at, Notifier.openAppIntent(context))
        am.setAlarmClock(info, pending(context, id))
        prefs(context).edit().putLong("alarm_next_$id", at).apply()
    }

    private fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context, id))
        prefs(context).edit().remove("alarm_next_$id").remove("alarm_sig_$id").apply()
    }

    /** Makes the alarms match the tasks. Keeps a running repeat chain untouched. */
    fun scheduleAll(context: Context, s: TrackerState) {
        try {
            val p = prefs(context)
            val now = System.currentTimeMillis()
            val known = p.getStringSet("alarm_ids", emptySet()) ?: emptySet()
            val active = HashSet<String>()
            for (t in s.tasks) {
                if (!s.settings.alarms || t.alarmMin < 0) continue
                active.add(t.id.toString())
                val sig = "${t.alarmMin}|${t.alarmTone}"
                val next = p.getLong("alarm_next_${t.id}", 0L)
                if (sig != p.getString("alarm_sig_${t.id}", "") || next <= now + 1000L) {
                    set(context, t.id, nextBase(t.alarmMin))
                    p.edit().putString("alarm_sig_${t.id}", sig).apply()
                } else {
                    set(context, t.id, next)
                }
            }
            for (old in known) if (old !in active) old.toLongOrNull()?.let { cancel(context, it) }
            p.edit().putStringSet("alarm_ids", active).apply()
        } catch (e: Exception) {
            // Alarms must never crash the app.
        }
    }

    fun isFinishedToday(context: Context, s: TrackerState, id: Long, now: Long): Boolean {
        val today = dayKey(now)
        val done = (s.completions[today] ?: emptySet())
        return id in done || prefs(context).getString("started_$id", "") == today
    }

    /** The player started the task, so today's alarm chain ends. */
    fun markStarted(context: Context, id: Long, now: Long) {
        prefs(context).edit().putString("started_$id", dayKey(now)).apply()
    }

    /** Stops the sound and the repeat chain. The next alarm is the normal one on the next matching day. */
    fun stop(context: Context, id: Long) {
        try {
            context.stopService(Intent(context, AlarmService::class.java))
            Notifier.cancel(context, WAITING_NOTIF_BASE + (id % 1000).toInt())
            val s = TrackerRepository(context).load()
            val t = s.tasks.firstOrNull { it.id == id }
            if (t != null && s.settings.alarms && t.alarmMin >= 0) set(context, id, nextBase(t.alarmMin)) else cancel(context, id)
        } catch (e: Exception) { }
    }

    /** Called when the alarm time arrives or a repeat is due. */
    fun fire(context: Context, id: Long) {
        val s = TrackerRepository(context).load()
        val t = s.tasks.firstOrNull { it.id == id }
        if (t == null || !s.settings.alarms || t.alarmMin < 0) { cancel(context, id); return }
        val now = System.currentTimeMillis()
        if (isFinishedToday(context, s, id, now)) {
            Notifier.cancel(context, WAITING_NOTIF_BASE + (id % 1000).toInt())
            set(context, id, nextBase(t.alarmMin))
            return
        }
        // Next ring in 6 minutes (1 minute of sound, then 5 minutes of silence), only until the end of today.
        val repeat = now + REPEAT_MS
        set(context, id, if (dayKey(repeat) == dayKey(now)) repeat else nextBase(t.alarmMin))
        try {
            ContextCompat.startForegroundService(context, Intent(context, AlarmService::class.java).putExtra("taskId", id))
        } catch (e: Exception) {
            val (title, body) = "Alarm: ${t.title}" to "Time to start your task."
            Notifier.show(context, WAITING_NOTIF_BASE + (id % 1000).toInt(), title, body, CH_ALERT)
        }
    }

    private fun actionIntent(context: Context, id: Long, act: String): PendingIntent {
        val i = Intent(context, AlarmActionReceiver::class.java)
            .setAction("com.ankan.nofaptracker.ALARM_" + act.uppercase())
            .putExtra("taskId", id).putExtra("act", act)
        val c = (id % 100000).toInt() * 10 + if (act == ALARM_START) 4 else 5
        return PendingIntent.getBroadcast(context, c, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun startAction(context: Context, id: Long) =
        NotificationCompat.Action(R.drawable.ic_notif, "Start task", actionIntent(context, id, ALARM_START))

    fun silenceAction(context: Context, id: Long) =
        NotificationCompat.Action(R.drawable.ic_notif, "Silence", actionIntent(context, id, ALARM_SILENCE))

    /** Shown after the ringing: the alarm comes back until the task is started. */
    fun showWaiting(context: Context, t: Task) {
        val at = prefs(context).getLong("alarm_next_${t.id}", 0L)
        val text = if (at > System.currentTimeMillis())
            "The alarm rings again at ${clockText(minuteOfDay(at))} until you start \"${t.title}\"."
        else "Start \"${t.title}\" to stop the alarm."
        Notifier.show(
            context, WAITING_NOTIF_BASE + (t.id % 1000).toInt(), "Task not started", text,
            CH_ALARM, listOf(startAction(context, t.id))
        )
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("taskId", 0L)
        if (id != 0L) AlarmController.fire(context, id)
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("taskId", 0L)
        val act = intent.getStringExtra("act") ?: return
        val now = System.currentTimeMillis()
        if (act == ALARM_START) {
            AlarmController.markStarted(context, id, now)
            AlarmController.stop(context, id)
            Notifier.show(
                context, 2000 + (id % 1000).toInt(), "Task started",
                "Good. Now finish it, then tick it off for +$XP_TASK XP."
            )
        } else {
            context.stopService(Intent(context, AlarmService::class.java))
            val t = TrackerRepository(context).load().tasks.firstOrNull { it.id == id }
            if (t != null) AlarmController.showWaiting(context, t)
        }
    }
}

/** Plays the chosen tone for one minute while showing a notification with Start and Silence buttons. */
class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var wake: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var task: Task? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra("taskId", 0L) ?: 0L
        val t = TrackerRepository(this).load().tasks.firstOrNull { it.id == id }
        if (t == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        cleanup()
        task = t
        val notification = Notifier.build(
            this, CH_ALARM, "Alarm: ${t.title}",
            "Time to start your task. Tap Start task to stop the alarm.",
            listOf(AlarmController.startAction(this, id), AlarmController.silenceAction(this, id))
        ).setOngoing(true).setAutoCancel(false).build()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(ALARM_NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(ALARM_NOTIF_ID, notification)
            }
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        startSound(t.alarmTone)
        handler.postDelayed({
            val finished = task
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            if (finished != null) AlarmController.showWaiting(applicationContext, finished)
        }, RING_MS)
        return START_NOT_STICKY
    }

    private fun startSound(tone: Int) {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "challenge:alarm").apply { acquire(RING_MS + 5000L) }
        } catch (e: Exception) { }
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val res = AlarmTones.resId(this, tone)
            if (res != 0) {
                val mp = MediaPlayer.create(this, res, attrs, AudioManager.AUDIO_SESSION_ID_GENERATE)
                if (mp != null) {
                    mp.isLooping = true
                    mp.start()
                    player = mp
                }
            }
        } catch (e: Exception) { }
        try {
            val v = if (Build.VERSION.SDK_INT >= 31) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0))
            vibrator = v
        } catch (e: Exception) { }
    }

    private fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
        try { vibrator?.cancel() } catch (e: Exception) { }
        vibrator = null
        try { if (wake?.isHeld == true) wake?.release() } catch (e: Exception) { }
        wake = null
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }
}
