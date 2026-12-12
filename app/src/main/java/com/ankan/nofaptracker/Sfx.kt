package com.ankan.nofaptracker

import android.content.Context
import android.media.MediaPlayer

/** Plays the short task-complete sound. Never throws. */
object Sfx {
    fun playComplete(context: Context) {
        try {
            val player = MediaPlayer.create(context.applicationContext, R.raw.task_complete) ?: return
            player.setOnCompletionListener { it.release() }
            player.setOnErrorListener { p, _, _ -> p.release(); true }
            player.start()
        } catch (e: Exception) {
            // Sound is optional; ignore any device problem.
        }
    }

    private var preview: MediaPlayer? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    /** Plays the first seconds of an alarm tone so the player can choose. */
    fun previewTone(context: Context, index: Int) {
        stopPreview()
        try {
            val res = AlarmTones.resId(context, index)
            if (res == 0) return
            val p = MediaPlayer.create(context.applicationContext, res) ?: return
            p.setOnCompletionListener { it.release(); if (preview === it) preview = null }
            p.start()
            preview = p
            handler.postDelayed({ stopPreview() }, 7000L)
        } catch (e: Exception) { }
    }

    fun stopPreview() {
        handler.removeCallbacksAndMessages(null)
        try { preview?.stop() } catch (e: Exception) { }
        try { preview?.release() } catch (e: Exception) { }
        preview = null
    }
}
