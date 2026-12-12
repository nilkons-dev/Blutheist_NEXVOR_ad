package com.ankan.nofaptracker

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat

/**
 * Keeps the app process alive with one quiet notification so reminders and alarms
 * keep working after the app is closed. Restarts itself if the system stops it.
 */
class KeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val s = TrackerRepository(this).load()
            val info = levelOf(totalXp(s, System.currentTimeMillis()))
            val text = s.challengeName + " - Level " + info.level + " " + info.title + ". Alerts and alarms are active."
            val n: Notification = Notifier.build(
                this, Notifier.CH_BACKGROUND, "Challenge Tracker is running", text, emptyList()
            ).setOngoing(true).setAutoCancel(false).build()
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, n)
            }
            ReminderScheduler.scheduleAll(this, s)
        } catch (e: Exception) {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // The app was swiped away: stay alive.
        super.onTaskRemoved(rootIntent)
    }

    companion object {
        private const val NOTIF_ID = 9001

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, KeepAliveService::class.java))
            } catch (e: Exception) { }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, KeepAliveService::class.java))
            } catch (e: Exception) { }
        }
    }
}
