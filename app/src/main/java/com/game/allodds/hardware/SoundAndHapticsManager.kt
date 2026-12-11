package com.game.allodds.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundAndHapticsManager(context: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun updateMotionAudio(rollSpeed: Float, slideSpeed: Float, enabled: Boolean) = Unit

    fun playImpact(impactSpeed: Float, soundEnabled: Boolean, hapticsEnabled: Boolean) {
        val norm = ((impactSpeed - 120f) / 700f).coerceIn(0f, 1f)
        if (!hapticsEnabled || norm <= 0.15f) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            val eff = VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, norm)
                .compose()
            vibrator.vibrate(eff)
        }
    }

    fun playGoalChime(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (!hapticsEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
        ) {
            val eff = VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.9f)
                .compose()
            vibrator.vibrate(eff)
        }
    }

    fun stopLoops() = Unit
    fun release() = Unit
}
