package com.ankan.nofaptracker

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

const val CH_MOTIVATION = "motivation"
const val CH_ALERT = "task_alerts_v1"
const val CH_ALARM = "task_alarm_v1"
const val CH_BACKGROUND = "background_v1"

object Notifier {
    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Creates every notification channel the app uses. Safe to call many times. */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CH_MOTIVATION) == null) {
            val ch = NotificationChannel(CH_MOTIVATION, "Motivation", NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = "Random motivation and pending task reminders"
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_ALERT) == null) {
            val ch = NotificationChannel(CH_ALERT, "Task alerts", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Alerts before a task is due and the Did you finish it check"
            val sound = Uri.parse("android.resource://" + context.packageName + "/" + R.raw.alert_sound)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ch.setSound(sound, attrs)
            ch.enableVibration(true)
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_ALARM) == null) {
            val ch = NotificationChannel(CH_ALARM, "Task alarms", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Alarm for tasks. The ringing sound is played by the app."
            ch.setSound(null, null)
            ch.enableVibration(true)
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_BACKGROUND) == null) {
            val ch = NotificationChannel(CH_BACKGROUND, "Running in background", NotificationManager.IMPORTANCE_MIN)
            ch.description = "Keeps reminders and alarms reliable"
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
    }

    fun openAppIntent(context: Context): PendingIntent {
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /** Builds a notification. Used by [show] and by the foreground services. */
    fun build(
        context: Context,
        channel: String,
        title: String,
        text: String,
        actions: List<NotificationCompat.Action> = emptyList()
    ): NotificationCompat.Builder {
        ensureChannels(context)
        val b = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text.lineSequence().firstOrNull() ?: text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
        if (channel == CH_ALERT || channel == CH_ALARM) {
            b.setPriority(NotificationCompat.PRIORITY_HIGH)
            b.setCategory(NotificationCompat.CATEGORY_REMINDER)
        }
        actions.forEach { b.addAction(it) }
        return b
    }

    @SuppressLint("MissingPermission")
    fun show(
        context: Context,
        id: Int,
        title: String,
        text: String,
        channel: String = CH_MOTIVATION,
        actions: List<NotificationCompat.Action> = emptyList()
    ) {
        if (!canPost(context)) return
        try {
            NotificationManagerCompat.from(context).notify(id, build(context, channel, title, text, actions).build())
        } catch (e: Exception) {
            // A notification must never crash the app.
        }
    }

    fun cancel(context: Context, id: Int) {
        try { NotificationManagerCompat.from(context).cancel(id) } catch (e: Exception) { }
    }
}
