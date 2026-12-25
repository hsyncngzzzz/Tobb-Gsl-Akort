package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

data class AudioFrame(
    val samples: FloatArray,
    val sampleRate: Int,
    val isUnprocessedSource: Boolean,
)

sealed interface AudioCaptureEvent {
    data class Frame(val data: AudioFrame) : AudioCaptureEvent
    data object ErrorInitFailed : AudioCaptureEvent
}

/**
 * Low-latency acoustic AudioRecord capture engine.
 * Prioritizes MediaRecorder.AudioSource.UNPROCESSED when supported by hardware
 * so AGC, noise suppression, and voice EQ do not distort violin overtones.
 */
class AudioCaptureEngine(private val context: Context) {

    fun captureFrames(frameSize: Int = 4096, hopSize: Int = 1024): Flow<AudioCaptureEvent> = flow {
        val sampleRate = selectBestSampleRate()
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT

        val minBufBytes = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(hopSize * 4)
        val bufferSizeBytes = maxOf(minBufBytes * 2, frameSize * 2)

        val (audioRecord, isUnprocessed) = createBestAudioRecord(sampleRate, channelConfig, encoding, bufferSizeBytes)
        if (audioRecord == null) {
            emit(AudioCaptureEvent.ErrorInitFailed)
            return@flow
        }

        val readBuffer = ShortArray(hopSize)
        val ringBuffer = FloatArray(frameSize)
        var ringIndex = 0
        var totalSamplesRead = 0
        val analysisFrame = FloatArray(frameSize)

        try {
            audioRecord.startRecording()
            while (currentCoroutineContext().isActive) {
                val read = audioRecord.read(readBuffer, 0, hopSize, AudioRecord.READ_BLOCKING)
                if (read <= 0) continue

                for (i in 0 until read) {
                    ringBuffer[ringIndex] = readBuffer[i] / 32768f
                    ringIndex = (ringIndex + 1) % frameSize
                }
                totalSamplesRead += read

                if (totalSamplesRead >= frameSize) {
                    // Unroll ring buffer chronologically into analysisFrame
                    val tailLen = frameSize - ringIndex
                    System.arraycopy(ringBuffer, ringIndex, analysisFrame, 0, tailLen)
                    System.arraycopy(ringBuffer, 0, analysisFrame, tailLen, ringIndex)
                    emit(
                        AudioCaptureEvent.Frame(
                            AudioFrame(
                                samples = analysisFrame,
                                sampleRate = sampleRate,
                                isUnprocessedSource = isUnprocessed,
                            )
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            emit(AudioCaptureEvent.ErrorInitFailed)
        } finally {
            runCatching {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            }
            runCatching { audioRecord.release() }
        }
    }.flowOn(Dispatchers.Default)

    private fun selectBestSampleRate(): Int {
        val candidates = intArrayOf(44100, 48000)
        for (rate in candidates) {
            val min = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (min > 0) return rate
        }
        return 44100
    }

    @SuppressLint("MissingPermission")
    private fun createBestAudioRecord(
        sampleRate: Int,
        channelConfig: Int,
        encoding: Int,
        bufferSizeBytes: Int,
    ): Pair<AudioRecord?, Boolean> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val supportsUnprocessed = audioManager?.getProperty(
            AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED
        ) == "true"

        val sources = buildList {
            if (supportsUnprocessed) add(MediaRecorder.AudioSource.UNPROCESSED to true)
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION to false)
            add(MediaRecorder.AudioSource.MIC to false)
        }

        for ((source, isRaw) in sources) {
            val record = runCatching {
                AudioRecord(source, sampleRate, channelConfig, encoding, bufferSizeBytes)
            }.getOrNull()
            if (record != null && record.state == AudioRecord.STATE_INITIALIZED) {
                return record to isRaw
            } else {
                runCatching { record?.release() }
            }
        }
        return null to false
    }
}
