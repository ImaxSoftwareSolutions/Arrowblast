package com.arrowkiller.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sin

object SoundManager {
    private var soundEnabled = true

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    suspend fun playWhoosh() {
        if (!soundEnabled) return
        withContext(Dispatchers.IO) {
            playToneSweep(400.0, 150.0, 180, 0.4f)
        }
    }

    suspend fun playClick() {
        if (!soundEnabled) return
        withContext(Dispatchers.IO) {
            playTone(800.0, 40, 0.3f)
        }
    }

    suspend fun playError() {
        if (!soundEnabled) return
        withContext(Dispatchers.IO) {
            playTone(180.0, 220, 0.5f)
        }
    }

    suspend fun playWin() {
        if (!soundEnabled) return
        withContext(Dispatchers.IO) {
            playChord(listOf(523.25, 659.25, 783.99, 1046.50), 300, 0.5f)
        }
    }

    suspend fun playLevelUp() {
        if (!soundEnabled) return
        withContext(Dispatchers.IO) {
            playToneSweep(300.0, 900.0, 250, 0.5f)
        }
    }

    private fun playTone(freq: Double, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val sample = ByteArray(numSamples * 2)
            for (i in 0 until numSamples) {
                val angle = i / (sampleRate.toDouble() / freq) * 2.0 * Math.PI
                val valSample = (sin(angle) * 32767 * volume * (1.0 - i.toDouble() / numSamples)).toInt()
                sample[2 * i] = (valSample and 0xff).toByte()
                sample[2 * i + 1] = ((valSample shr 8) and 0xff).toByte()
            }
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                sample.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(sample, 0, sample.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            // ignore audio errors on restricted devices
        }
    }

    private fun playToneSweep(startFreq: Double, endFreq: Double, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val sample = ByteArray(numSamples * 2)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * progress
                phase += currentFreq / sampleRate * 2.0 * Math.PI
                val valSample = (sin(phase) * 32767 * volume * (1.0 - progress)).toInt()
                sample[2 * i] = (valSample and 0xff).toByte()
                sample[2 * i + 1] = ((valSample shr 8) and 0xff).toByte()
            }
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                sample.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(sample, 0, sample.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {}
    }

    private fun playChord(freqs: List<Double>, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val sample = ByteArray(numSamples * 2)
            for (i in 0 until numSamples) {
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(i / (sampleRate.toDouble() / f) * 2.0 * Math.PI)
                }
                val valSample = (sum / freqs.size * 32767 * volume * (1.0 - i.toDouble() / numSamples)).toInt()
                sample[2 * i] = (valSample and 0xff).toByte()
                sample[2 * i + 1] = ((valSample shr 8) and 0xff).toByte()
            }
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                sample.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(sample, 0, sample.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {}
    }
}
