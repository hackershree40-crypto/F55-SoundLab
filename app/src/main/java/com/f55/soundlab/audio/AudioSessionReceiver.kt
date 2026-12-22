package com.f55.soundlab.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.core.content.ContextCompat

/**
 * Automatically intercepts audio sessions from Spotify, YouTube Music, Samsung Music, etc.
 */
class AudioSessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
        val pkg = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME) ?: "Music App"
        if (sessionId <= 0) return

        val svcIntent = Intent(context, EqualizerService::class.java).apply {
            this.action = when (action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> EqualizerService.ACTION_OPEN_SESSION
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> EqualizerService.ACTION_CLOSE_SESSION
                else -> return
            }
            putExtra(EqualizerService.EXTRA_SESSION_ID, sessionId)
            putExtra(EqualizerService.EXTRA_PACKAGE_NAME, pkg)
        }
        try {
            ContextCompat.startForegroundService(context, svcIntent)
        } catch (_: Throwable) {
            // Android 12+ background start restriction fallback
        }
    }
}
