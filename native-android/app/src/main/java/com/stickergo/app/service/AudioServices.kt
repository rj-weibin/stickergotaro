package com.stickergo.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.sin

@Singleton
class HapticService @Inject constructor(@ApplicationContext private val context: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun light() = vibrate(30L, 80)
    fun medium() = vibrate(50L, 150)
    fun heavy() = vibrate(80L, 255)
    fun success() {
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), intArrayOf(0, 150, 0, 200), -1)
            )
        }
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, amplitude))
        }
    }
}

@Singleton
class SoundService @Inject constructor(@ApplicationContext context: Context) {

    private val sampleRate = 22050

    /**
     * Task completion: rising tone 880→1760Hz, 0.15s
     */
    suspend fun playEarn() = withContext(Dispatchers.IO) {
        val duration = 0.15
        val samples = generateSweep(880.0, 1760.0, duration, 0.4)
        playBuffer(samples)
    }

    /**
     * Spending: two-tone "cha-ching" 600Hz then 800Hz
     */
    suspend fun playSpend() = withContext(Dispatchers.IO) {
        val t1 = generateTone(600.0, 0.08, 0.3, WaveType.TRIANGLE)
        val gap = ShortArray((sampleRate * 0.03).toInt())
        val t2 = generateTone(800.0, 0.08, 0.3, WaveType.TRIANGLE)
        playBuffer(t1 + gap + t2)
    }

    /**
     * Home run / milestone fanfare: major triad arpeggio C5→E5→G5→C6
     */
    suspend fun playFanfare() = withContext(Dispatchers.IO) {
        val notes = listOf(523.25, 659.25, 783.99, 1046.5)
        val buffer = ShortArray(0).toMutableList()
        for (freq in notes) {
            buffer.addAll(generateTone(freq, 0.12, 0.35, WaveType.SQUARE).toList())
            buffer.addAll(ShortArray((sampleRate * 0.02).toInt()).toList())
        }
        playBuffer(buffer.toShortArray())
    }

    /**
     * Mood chime: gentle sine rise 440→880, 0.6s
     */
    suspend fun playChime() = withContext(Dispatchers.IO) {
        val samples = generateSweep(440.0, 880.0, 0.6, 0.25)
        playBuffer(samples)
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE }

    private fun generateTone(freq: Double, durationSec: Double, volume: Double, wave: WaveType = WaveType.SINE): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val phase = 2.0 * PI * freq * t
            val value = when (wave) {
                WaveType.SINE -> sin(phase)
                WaveType.TRIANGLE -> 2.0 * kotlin.math.abs(2.0 * (t * freq - kotlin.math.floor(t * freq + 0.5))) - 1.0
                WaveType.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
            }
            // Apply envelope (attack + decay)
            val envelope = if (i < count / 10) i.toDouble() / (count / 10) else 1.0 - (i.toDouble() / count) * 0.7
            samples[i] = (value * volume * envelope * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun generateSweep(startFreq: Double, endFreq: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * progress
            val phase = 2.0 * PI * freq * t
            val envelope = if (i < count / 10) i.toDouble() / (count / 10) else (1.0 - progress) * 1.2
            val value = sin(phase) * volume * envelope.coerceIn(0.0, 1.0) * Short.MAX_VALUE
            samples[i] = value.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun playBuffer(samples: ShortArray) {
        val bufSize = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.play()
        // Auto-release after playback
        track.setNotificationMarkerPosition(samples.size)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack) { t.release() }
            override fun onPeriodicNotification(t: AudioTrack) {}
        })
    }
}
