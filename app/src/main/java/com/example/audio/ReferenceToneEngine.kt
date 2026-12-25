package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.ToneTimbre
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Polyphonic real-time reference tone & violin fifths drone synthesizer.
 * Uses AudioTrack streaming with smooth attack/release envelopes to eliminate clicks.
 */
class ReferenceToneEngine {
    private val sampleRate = 44100
    private var playJob: Job? = null

    @Volatile private var targetFrequencies: DoubleArray = DoubleArray(0)
    @Volatile private var currentTimbre: ToneTimbre = ToneTimbre.BOWED
    @Volatile private var currentVolume: Float = 0.7f
    @Volatile private var isStopping: Boolean = false

    fun play(
        scope: CoroutineScope,
        frequencies: List<Double>,
        timbre: ToneTimbre,
        volume: Float,
    ) {
        currentTimbre = timbre
        currentVolume = volume.coerceIn(0.05f, 1.0f)
        targetFrequencies = frequencies.toDoubleArray()
        isStopping = false

        if (playJob?.isActive == true) {
            return
        }

        playJob = scope.launch(Dispatchers.Default) {
            val chunkSize = 1024
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(chunkSize * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val pcm = ShortArray(chunkSize)
            val phases = DoubleArray(4)
            var envelope = 0.0
            val attackRate = 1.0 / (sampleRate * 0.045) // 45 ms silky bow attack
            val releaseRate = 1.0 / (sampleRate * 0.065)

            try {
                track.play()
                while (isActive) {
                    val freqs = targetFrequencies
                    val voiceCount = freqs.size.coerceIn(0, phases.size)
                    val timbreSnapshot = currentTimbre
                    val volSnapshot = currentVolume.toDouble()
                    val stopping = isStopping

                    if (voiceCount == 0 && envelope <= 0.0005) break

                    for (i in 0 until chunkSize) {
                        envelope = if (stopping || voiceCount == 0) {
                            (envelope - releaseRate).coerceAtLeast(0.0)
                        } else {
                            (envelope + attackRate).coerceAtMost(1.0)
                        }

                        var sample = 0.0
                        if (voiceCount > 0) {
                            for (v in 0 until voiceCount) {
                                val f = freqs[v]
                                val phase = phases[v]
                                sample += synthesizeSample(phase, timbreSnapshot)
                                var nextPhase = phase + 2.0 * PI * f / sampleRate
                                if (nextPhase >= 2.0 * PI) nextPhase -= 2.0 * PI
                                phases[v] = nextPhase
                            }
                            sample /= voiceCount.toDouble()
                        }

                        // Soft limiting and master gain
                        val scaled = (sample * envelope * volSnapshot * 0.62).coerceIn(-0.98, 0.98)
                        pcm[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
                    }

                    track.write(pcm, 0, chunkSize)
                    if (stopping && envelope <= 0.0005) break
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                runCatching { track.release() }
            }
        }
    }

    fun updateParams(timbre: ToneTimbre, volume: Float) {
        currentTimbre = timbre
        currentVolume = volume.coerceIn(0.05f, 1.0f)
    }

    fun stop() {
        isStopping = true
    }

    fun release() {
        isStopping = true
        playJob?.cancel()
        playJob = null
    }

    private fun synthesizeSample(phase: Double, timbre: ToneTimbre): Double {
        return when (timbre) {
            ToneTimbre.SINE -> sin(phase)
            ToneTimbre.BOWED -> {
                // Warm bowed string drone spectrum: gentle harmonic roll-off (1/n^1.35)
                (sin(phase) * 0.60 +
                    sin(phase * 2.0) * 0.24 +
                    sin(phase * 3.0) * 0.11 +
                    sin(phase * 4.0) * 0.04 +
                    sin(phase * 5.0) * 0.015)
            }
            ToneTimbre.FORK -> {
                // Crisp tuning fork with subtle upper metallic overtone
                (sin(phase) * 0.86 + sin(phase * 2.76) * 0.04 + sin(phase * 2.0) * 0.10)
            }
        }
    }
}
