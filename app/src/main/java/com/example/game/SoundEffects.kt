package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural sound effects (no external audio assets needed).
 */
class SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var muted: Boolean = false

    fun playDiceRoll() {
        if (muted) return
        scope.launch {
            playTone(freqStart = 320.0, freqEnd = 520.0, durationMs = 70, gain = 0.25)
            Thread.sleep(60)
            playTone(freqStart = 440.0, freqEnd = 290.0, durationMs = 65, gain = 0.22)
        }
    }

    fun playHop() {
        if (muted) return
        scope.launch {
            playTone(freqStart = 420.0, freqEnd = 640.0, durationMs = 55, gain = 0.20)
        }
    }

    fun playCapture() {
        if (muted) return
        scope.launch {
            playTone(freqStart = 620.0, freqEnd = 190.0, durationMs = 150, gain = 0.35)
            Thread.sleep(30)
            playTone(freqStart = 520.0, freqEnd = 780.0, durationMs = 110, gain = 0.28)
        }
    }

    fun playHome() {
        if (muted) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99)
            notes.forEach { f ->
                playTone(f, f * 1.01, durationMs = 95, gain = 0.25)
                Thread.sleep(40)
            }
        }
    }

    fun playWin() {
        if (muted) return
        scope.launch {
            val fanfare = listOf(523.25, 659.25, 783.99, 1046.5)
            fanfare.forEach { f ->
                playTone(f, f, durationMs = 140, gain = 0.30)
                Thread.sleep(45)
            }
        }
    }

    private fun playTone(freqStart: Double, freqEnd: Double, durationMs: Int, gain: Double) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val freq = freqStart + (freqEnd - freqStart) * t
                phase += 2.0 * PI * freq / sampleRate
                val envelope = exp(-4.0 * t) * gain
                buffer[i] = (sin(phase) * envelope * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((durationMs + 40).toLong())
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable on headless environments; fail silently
        }
    }
}
