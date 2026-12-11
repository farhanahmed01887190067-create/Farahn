package com.example.audio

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
import kotlin.random.Random

/**
 * Synthesizes subtle, realistic paper-rustle and leather-cover audio in memory
 * via AudioTrack without requiring external audio asset files.
 */
object PaperSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playPageFlip(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playSynthesizedRustle(durationMs = 190, brightFactor = 0.72f, baseVolume = 0.22f)
        }
    }

    fun playCoverOpen(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playSynthesizedRustle(durationMs = 260, brightFactor = 0.45f, baseVolume = 0.26f)
        }
    }

    private fun playSynthesizedRustle(
        durationMs: Int,
        brightFactor: Float,
        baseVolume: Float
    ) {
        try {
            val sampleRate = 22050
            val sampleCount = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(sampleCount)

            var prev = 0f
            var prev2 = 0f
            val rng = Random(System.nanoTime())

            for (i in 0 until sampleCount) {
                val t = i.toFloat() / sampleCount.toFloat()
                // Smooth attack + whisper-like paper decay envelope + subtle double-crispness
                val attack = (t / 0.14f).coerceIn(0f, 1f)
                val decay = exp(-3.8f * t)
                val crisp = 0.75f + 0.25f * sin(2f * PI.toFloat() * 3.5f * t)
                val env = attack * decay * crisp

                val white = rng.nextFloat() * 2f - 1f
                // High-pass / band-shape difference filter for crisp paper texture
                val high = white - (1f - brightFactor) * prev
                val smoothed = 0.55f * high + 0.30f * prev - 0.15f * prev2
                prev2 = prev
                prev = white

                val sample = (smoothed * env * baseVolume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }

            val bufferSize = maxOf(
                pcm.size * 2,
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            )
            if (bufferSize <= 0) return

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationMs + 40).toLong())
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Gracefully ignore when audio device is unavailable (e.g., JVM unit tests)
        }
    }
}
