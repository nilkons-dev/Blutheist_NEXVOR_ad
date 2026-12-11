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
}
