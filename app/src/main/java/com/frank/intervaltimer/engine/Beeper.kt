package com.frank.intervaltimer.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors

/**
 * Generates square-wave beeps (like a gym wall timer) with AudioTrack.
 * Each beep gets a short attack/release envelope so it doesn't click.
 * Playback runs on a single background thread; beeps are short and rarely overlap.
 */
class Beeper {

    private val sampleRate = 44100
    private val exec = Executors.newSingleThreadExecutor()

    @Volatile
    private var volume: Float = 0.8f

    fun setVolume(v: Float) {
        volume = v.coerceIn(0f, 1f)
    }

    fun play(freq: Double, durSec: Double) {
        val vol = volume
        if (vol <= 0f) return
        exec.execute {
            try {
                playBlocking(freq, durSec, vol)
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        exec.shutdownNow()
    }

    private fun playBlocking(freq: Double, durSec: Double, vol: Float) {
        val n = (sampleRate * durSec).toInt().coerceAtLeast(1)
        val buf = ShortArray(n)
        val peak = 0.22 * vol * Short.MAX_VALUE
        val attack = (sampleRate * 0.006).toInt().coerceAtLeast(1)
        val release = (sampleRate * 0.03).toInt().coerceAtLeast(1)
        val period = sampleRate / freq

        for (i in 0 until n) {
            val phase = (i % period) / period
            val square = if (phase < 0.5) 1.0 else -1.0
            var amp = peak
            if (i < attack) amp *= i.toDouble() / attack
            val fromEnd = n - i
            if (fromEnd < release) amp *= fromEnd.toDouble() / release
            buf[i] = (square * amp).toInt().toShort()
        }

        val track = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
            AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
            n * 2,
            AudioTrack.MODE_STATIC,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )
        track.write(buf, 0, n)
        track.play()
        Thread.sleep((durSec * 1000).toLong() + 40)
        try {
            track.stop()
        } catch (_: Exception) {
        }
        track.release()
    }
}
