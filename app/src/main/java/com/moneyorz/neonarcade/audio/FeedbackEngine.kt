package com.moneyorz.neonarcade.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.moneyorz.neonarcade.data.ArcadeStorage
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

class FeedbackEngine(
    context: Context,
    private val storage: ArcadeStorage
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playTap() {
        vibrate(10, 40)
        playTone(frequency = 520.0, durationMs = 28, volume = 0.14)
    }

    fun playSimonPad(padIndex: Int, durationMs: Int = 180) {
        vibrate(18, 70)
        // Musical pentatonic / synth chord pitches for the 4 neon pads
        val freq = when (padIndex) {
            0 -> 329.63 // E4 (Cyan)
            1 -> 440.00 // A4 (Pink)
            2 -> 554.37 // C#5 (Lime)
            else -> 659.25 // E5 (Amber)
        }
        playTone(frequency = freq, durationMs = durationMs, volume = 0.22)
    }

    fun playKeyDigit(digit: Int) {
        vibrate(10, 42)
        val freq = 380.0 + digit * 34.0
        playTone(frequency = freq, durationMs = 36, volume = 0.15)
    }

    fun playTileHit(stepIndex: Int) {
        vibrate(14, 60)
        val freq = (440.0 + stepIndex * 45.0).coerceAtMost(1100.0)
        playTone(frequency = freq, durationMs = 55, volume = 0.18)
    }

    fun playFlip() {
        vibrate(10, 40)
        playTone(frequency = 460.0, durationMs = 26, volume = 0.14)
    }

    fun playMatch(combo: Int) {
        vibrate(22, 95)
        val base = 523.25 * (1.0 + (combo - 1).coerceAtMost(5) * 0.1)
        playToneSequence(listOf(base to 45, base * 1.25 to 45, base * 1.5 to 85), volume = 0.20)
    }

    fun playRoundClear() {
        vibrate(28, 110)
        playToneSequence(
            listOf(523.25 to 55, 659.25 to 55, 783.99 to 95),
            volume = 0.22
        )
    }

    fun playMismatch() {
        vibrate(24, 90)
        playToneSequence(listOf(280.0 to 60, 200.0 to 90), volume = 0.18)
    }

    fun playVictory() {
        vibrate(45, 140)
        playToneSequence(
            listOf(523.25 to 65, 659.25 to 65, 783.99 to 65, 1046.5 to 140),
            volume = 0.24
        )
    }

    fun playGameOver() {
        vibrate(70, 160)
        playToneSequence(
            listOf(392.0 to 80, 329.63 to 80, 261.63 to 90, 196.0 to 160),
            volume = 0.20
        )
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!storage.hapticsEnabled) return
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator support
        }
    }

    private fun playTone(frequency: Double, durationMs: Int, volume: Double) {
        playToneSequence(listOf(frequency to durationMs), volume)
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>, volume: Double) {
        if (!storage.soundEnabled) return
        executor.execute {
            try {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
                if (totalSamples <= 0) return@execute
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, ms) in notes) {
                    val count = (sampleRate * ms) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val env = when {
                            i < count * 0.08 -> i / (count * 0.08)
                            i > count * 0.78 -> (count - i) / (count * 0.22)
                            else -> 1.0
                        }.coerceIn(0.0, 1.0)
                        val wave = 0.75 * sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)
                        buffer[offset + i] = (wave * env * volume * Short.MAX_VALUE).toInt().toShort()
                    }
                    offset += count
                }
                val minBufBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val byteCount = maxOf(buffer.size * 2, minBufBytes)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                val waitMs = notes.sumOf { it.second }.toLong() + 20L
                Thread.sleep(waitMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Fail silently if audio hardware is busy
            }
        }
    }
}
