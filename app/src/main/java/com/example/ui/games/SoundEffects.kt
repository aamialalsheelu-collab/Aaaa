package com.example.ui.games

import android.media.AudioManager
import android.media.ToneGenerator

class SoundEffects {
    private fun playTone(tone: Int, durationMs: Int, enabled: Boolean) {
        if (!enabled) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
            tg.startTone(tone, durationMs)
            // Release asynchronously on a short daemon thread after tone completes
            Thread {
                try {
                    Thread.sleep((durationMs + 60).toLong())
                } catch (_: InterruptedException) {
                } finally {
                    try {
                        tg.release()
                    } catch (_: Exception) {
                    }
                }
            }.apply { isDaemon = true; start() }
        } catch (_: Exception) {
            // Device audio unavailable (e.g., silent container/emulator) — fail gracefully
        }
    }

    fun playTap(enabled: Boolean) = playTone(ToneGenerator.TONE_PROP_BEEP, 45, enabled)
    fun playWin(enabled: Boolean) = playTone(ToneGenerator.TONE_PROP_ACK, 180, enabled)
    fun playLoss(enabled: Boolean) = playTone(ToneGenerator.TONE_PROP_NACK, 200, enabled)
    fun playGem(enabled: Boolean) = playTone(ToneGenerator.TONE_PROP_BEEP2, 75, enabled)
}
