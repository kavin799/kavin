package com.example.game

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class FeedbackHelper(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 45)
    }.getOrNull()

    fun triggerEvent(event: RaceEvent, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled) {
            val durationMs = when (event) {
                RaceEvent.COIN_PICKUP -> 18L
                RaceEvent.NITRO_PICKUP -> 28L
                RaceEvent.SHIELD_PICKUP -> 32L
                RaceEvent.NEAR_MISS -> 26L
                RaceEvent.NITRO_START -> 40L
                RaceEvent.SHIELD_HIT -> 85L
                RaceEvent.CRASH -> 180L
            }
            vibrate(durationMs)
        }
        if (soundEnabled) {
            val tone = when (event) {
                RaceEvent.COIN_PICKUP -> ToneGenerator.TONE_PROP_BEEP to 60
                RaceEvent.NITRO_PICKUP -> ToneGenerator.TONE_PROP_BEEP2 to 85
                RaceEvent.SHIELD_PICKUP -> ToneGenerator.TONE_PROP_ACK to 90
                RaceEvent.NEAR_MISS -> ToneGenerator.TONE_SUP_PIP to 70
                RaceEvent.NITRO_START -> ToneGenerator.TONE_DTMF_D to 110
                RaceEvent.SHIELD_HIT -> ToneGenerator.TONE_PROP_NACK to 120
                RaceEvent.CRASH -> ToneGenerator.TONE_SUP_ERROR to 240
            }
            runCatching {
                toneGenerator?.startTone(tone.first, tone.second)
            }
        }
    }

    private fun vibrate(ms: Long) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
