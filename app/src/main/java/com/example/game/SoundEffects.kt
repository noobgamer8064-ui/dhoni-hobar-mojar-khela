package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound synthesizer so the game has tactile audio effects
 * without shipping large external audio files.
 */
object SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private const val SAMPLE_RATE = 22050

    fun playDiceRoll(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            repeat(5) { i ->
                playTone(220.0 + i * 45.0, 28, 0.20, noiseMix = 0.45)
                Thread.sleep(36)
            }
            playTone(320.0, 55, 0.25, noiseMix = 0.25)
        }
    }

    fun playStep(enabled: Boolean) {
        if (!enabled) return
        scope.launch { playTone(360.0 + Random.nextInt(-30, 30), 28, 0.14) }
    }

    fun playCoinGain(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playTone(660.0, 55, 0.22)
            Thread.sleep(50)
            playTone(880.0, 95, 0.25)
        }
    }

    fun playCoinLoss(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playTone(310.0, 75, 0.22)
            Thread.sleep(60)
            playTone(230.0, 120, 0.22)
        }
    }

    fun playBuild(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playTone(180.0, 55, 0.28, noiseMix = 0.25)
            Thread.sleep(45)
            playTone(520.0, 90, 0.22)
        }
    }

    fun playCardFlip(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playTone(420.0, 45, 0.15, noiseMix = 0.55)
            Thread.sleep(40)
            playTone(580.0, 70, 0.18)
        }
    }

    fun playDoubles(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            listOf(523.25, 659.25, 783.99, 1046.5).forEach { freq ->
                playTone(freq, 70, 0.22)
                Thread.sleep(55)
            }
        }
    }

    fun playJail(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playTone(165.0, 140, 0.28)
            Thread.sleep(90)
            playTone(125.0, 210, 0.28)
        }
    }

    fun playVictory(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            listOf(523.25, 659.25, 783.99, 659.25, 1046.5).forEachIndexed { idx, freq ->
                playTone(freq, if (idx == 4) 260 else 95, 0.26)
                Thread.sleep(80)
            }
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double, noiseMix: Double = 0.0) {
        try {
            val numSamples = (SAMPLE_RATE * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val env = (1.0 - i.toDouble() / numSamples).coerceIn(0.0, 1.0)
                val sine = sin(2.0 * PI * i / (SAMPLE_RATE / freqHz))
                val noise = (Random.nextDouble() * 2.0 - 1.0)
                val mixed = sine * (1.0 - noiseMix) + noise * noiseMix
                pcm[i] = (mixed * volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(pcm.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 20L)
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable in headless/test environments
        }
    }
}
