package com.example.game.audio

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

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var muted: Boolean = false

    fun playShardChime() {
        playNotes(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.14f, 0.24f)
    }

    fun playLanternIgnite() {
        playNotes(floatArrayOf(392.0f, 587.33f, 783.99f), 0.18f, 0.26f)
    }

    fun playCrystalShatter() {
        playNotes(floatArrayOf(880f, 659.25f, 1174.66f), 0.11f, 0.22f)
    }

    fun playPulse() {
        if (muted) return
        scope.launch {
            val duration = 0.28f
            val count = (sampleRate * duration).toInt()
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val freq = 260.0 - 170.0 * (t / duration)
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-t * 9.0) * (1.0 - exp(-t * 80.0))
                val sample = (sin(phase) + 0.35 * sin(phase * 2.0)) * env * 0.35
                pcm[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    fun playJump() {
        if (muted) return
        scope.launch {
            val duration = 0.12f
            val count = (sampleRate * duration).toInt()
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val freq = 180.0 + 280.0 * (t / duration)
                phase += 2.0 * PI * freq / sampleRate
                val env = (1f - t / duration) * 0.22f
                pcm[i] = (sin(phase) * env * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    fun playHit() {
        if (muted) return
        scope.launch {
            val duration = 0.22f
            val count = (sampleRate * duration).toInt()
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val freq = 135.0 - 60.0 * (t / duration)
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-t * 10.0) * 0.42
                val raw = sin(phase) + 0.5 * sin(phase * 3.1)
                pcm[i] = (raw.coerceIn(-1.0, 1.0) * env * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    fun playChapterFanfare() {
        playNotes(floatArrayOf(261.63f, 329.63f, 392.0f, 523.25f, 659.25f), 0.22f, 0.24f)
    }

    fun playDialogueBlip() {
        playNotes(floatArrayOf(466.16f), 0.05f, 0.1f)
    }

    private fun playNotes(freqs: FloatArray, noteDuration: Float, gain: Float) {
        if (muted) return
        scope.launch {
            val step = (sampleRate * noteDuration * 0.72f).toInt().coerceAtLeast(1)
            val tail = (sampleRate * 0.35f).toInt()
            val total = step * freqs.size + tail
            val pcm = ShortArray(total)
            freqs.forEachIndexed { idx, freq ->
                val start = idx * step
                val noteLen = (sampleRate * (noteDuration + 0.22f)).toInt()
                for (i in 0 until noteLen) {
                    val dst = start + i
                    if (dst >= total) break
                    val t = i.toFloat() / sampleRate
                    val env = (1.0 - exp(-t * 70.0)) * exp(-t * 7.5)
                    val s = (sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)) * env * gain
                    val mixed = (pcm[dst] + (s * Short.MAX_VALUE).toInt()).coerceIn(
                        Short.MIN_VALUE.toInt(),
                        Short.MAX_VALUE.toInt()
                    )
                    pcm[dst] = mixed.toShort()
                }
            }
            writePcm(pcm)
        }
    }

    private fun writePcm(pcm: ShortArray) {
        try {
            val bytes = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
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
                .setBufferSizeInBytes(maxOf(bytes, minBuf))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable on headless environments; fail silently.
        }
    }
}
