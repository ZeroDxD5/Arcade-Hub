package com.arcadehub.app.utils

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Efectos de sonido sutiles estilo consola generados localmente (100% offline, sin archivos externos).
 */
object ConsoleAudioHelper {

    private var toneGenerator: ToneGenerator? = null

    private fun generator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 28)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun playNavigate(enabled: Boolean) {
        if (!enabled) return
        runCatching { generator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 28) }
    }

    fun playSelect(enabled: Boolean) {
        if (!enabled) return
        runCatching { generator()?.startTone(ToneGenerator.TONE_PROP_ACK, 42) }
    }

    fun playLaunch(enabled: Boolean) {
        if (!enabled) return
        runCatching { generator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 95) }
    }

    fun playAlert() {
        runCatching { generator()?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180) }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
