package com.game.allodds.hardware

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundAndHapticsManager(context: Context) {
    private val soundPool: SoundPool
    private val vibrator: Vibrator

    private var rollSoundId = 0
    private var scrapeSoundId = 0
    private var clinkSoundId = 0
    private var goalSoundId = 0

    private var rollStreamId = 0
    private var scrapeStreamId = 0
    private var lastClinkTimeMs = 0L

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Synthesize procedural WAV files in cacheDir for zero-asset compilation
        val cache = context.cacheDir
        rollSoundId = soundPool.load(writeSynthWav(File(cache, "roll.wav"), 0.5f) { t ->
            (0.45 * sin(2 * PI * 92 * t) + 0.35 * sin(2 * PI * 184 * t) + 0.2 * (Random.nextFloat() * 2 - 1)).toFloat()
        }, 1)

        scrapeSoundId = soundPool.load(writeSynthWav(File(cache, "scrape.wav"), 0.4f) { t ->
            (0.5 * sin(2 * PI * 1450 * t) + 0.3 * sin(2 * PI * 2180 * t) + 0.2 * (Random.nextFloat() * 2 - 1)).toFloat()
        }, 1)

        clinkSoundId = soundPool.load(writeSynthWav(File(cache, "clink.wav"), 0.14f) { t ->
            val env = exp(-38.0 * t)
            (env * (0.6 * sin(2 * PI * 2850 * t) + 0.4 * sin(2 * PI * 4320 * t))).toFloat()
        }, 1)

        goalSoundId = soundPool.load(writeSynthWav(File(cache, "goal.wav"), 0.45f) { t ->
            val env = exp(-6.5 * t)
            (env * (0.55 * sin(2 * PI * 880 * t) + 0.45 * sin(2 * PI * 1320 * t))).toFloat()
        }, 1)
    }

    fun updateMotionAudio(rollSpeed: Float, slideSpeed: Float, enabled: Boolean) {
        if (!enabled) {
            stopLoops()
            return
        }
        val rollNorm = (rollSpeed / 550f).coerceIn(0f, 1f)
        if (rollNorm > 0.04f) {
            val pitch = 0.75f + rollNorm * 0.60f // 0.75x to 1.35x
            val vol = (rollNorm * 0.65f).coerceIn(0f, 0.65f)
            if (rollStreamId == 0) {
                rollStreamId = soundPool.play(rollSoundId, vol, vol, 1, -1, pitch)
            } else {
                soundPool.setVolume(rollStreamId, vol, vol)
                soundPool.setRate(rollStreamId, pitch)
            }
        } else if (rollStreamId != 0) {
            soundPool.setVolume(rollStreamId, 0f, 0f)
        }

        val slideNorm = (slideSpeed / 450f).coerceIn(0f, 1f)
        if (slideNorm > 0.08f) {
            val pitch = 0.85f + slideNorm * 0.50f
            val vol = (slideNorm * 0.50f).coerceIn(0f, 0.50f)
            if (scrapeStreamId == 0) {
                scrapeStreamId = soundPool.play(scrapeSoundId, vol, vol, 1, -1, pitch)
            } else {
                soundPool.setVolume(scrapeStreamId, vol, vol)
                soundPool.setRate(scrapeStreamId, pitch)
            }
        } else if (scrapeStreamId != 0) {
            soundPool.setVolume(scrapeStreamId, 0f, 0f)
        }
    }

    fun playImpact(impactSpeed: Float, soundEnabled: Boolean, hapticsEnabled: Boolean) {
        val norm = ((impactSpeed - 45f) / 500f).coerceIn(0f, 1f)
        if (norm <= 0.05f) return

        val now = System.currentTimeMillis()
        if (soundEnabled && now - lastClinkTimeMs > 35L) {
            lastClinkTimeMs = now
            val rate = 0.92f + Random.nextFloat() * 0.16f
            soundPool.play(clinkSoundId, norm * 0.85f, norm * 0.85f, 2, 0, rate)
        }
        if (hapticsEnabled && norm > 0.18f) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            ) {
                val eff = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, norm)
                    .compose()
                vibrator.vibrate(eff)
            }
        }
    }

    fun playGoalChime(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            soundPool.play(goalSoundId, 0.9f, 0.9f, 3, 0, 1.0f)
        }
        if (hapticsEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
            ) {
                val eff = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.9f)
                    .compose()
                vibrator.vibrate(eff)
            }
        }
    }

    fun stopLoops() {
        if (rollStreamId != 0) {
            soundPool.stop(rollStreamId)
            rollStreamId = 0
        }
        if (scrapeStreamId != 0) {
            soundPool.stop(scrapeStreamId)
            scrapeStreamId = 0
        }
    }

    fun release() {
        stopLoops()
        soundPool.release()
    }

    private fun writeSynthWav(file: File, durationSec: Float, sampleFn: (Double) -> Float): String {
        val sampleRate = 22050
        val numSamples = (sampleRate * durationSec).toInt()
        val dataSize = numSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dataSize); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
            putInt(sampleRate); putInt(sampleRate * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(dataSize)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                val s = (sampleFn(i.toDouble() / sampleRate).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                pcm.putShort(s)
            }
            out.write(pcm.array())
        }
        return file.absolutePath
    }
}

