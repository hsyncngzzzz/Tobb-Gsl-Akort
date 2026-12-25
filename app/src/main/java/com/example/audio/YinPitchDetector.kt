package com.example.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

data class RawPitchDetection(
    val frequencyHz: Double?,
    val confidence: Double,
    val rmsDb: Double,
    val signalNormalized: Float,
)

/**
 * High-precision CMNDF YIN pitch detector (de Cheveigné & Kawahara) tailored
 * specifically for bowed violin and acoustic string instruments:
 *  - DC offset removal
 *  - Per-instrument biquad band-pass filtering (rejects hum & rosin scratch)
 *  - RMS energy gate (environment-configurable)
 *  - Octave-error safeguard for weak fundamentals on small phone microphones
 *  - Parabolic interpolation for sub-sample (~0.1–0.3 cent) accuracy
 */
class YinPitchDetector(
    private val sampleRate: Int = 44100,
    val frameSize: Int = 4096,
) {
    private val workBuffer = FloatArray(frameSize)
    private val integrationSize = frameSize / 2
    private val difference = DoubleArray(integrationSize)
    private val cmndf = DoubleArray(integrationSize)

    private val highPass = BiquadFilter()
    private val lowPass = BiquadFilter()
    private var configuredHp = -1.0
    private var configuredLp = -1.0

    fun detect(
        samples: FloatArray,
        minFreqHz: Double,
        maxFreqHz: Double,
        highPassHz: Double,
        lowPassHz: Double,
        yinThreshold: Double,
        minRmsDb: Double,
        minConfidence: Double,
    ): RawPitchDetection {
        val len = minOf(samples.size, frameSize)
        if (len < integrationSize * 2) {
            return RawPitchDetection(null, 0.0, -90.0, 0f)
        }

        // 1. Copy and remove DC offset
        var mean = 0.0
        for (i in 0 until len) {
            mean += samples[i]
        }
        mean /= len
        var rawSumSq = 0.0
        for (i in 0 until len) {
            val v = (samples[i] - mean).toFloat()
            workBuffer[i] = v
            rawSumSq += v * v
        }
        val rawRms = sqrt(rawSumSq / len)
        val rawRmsDb = if (rawRms > 1e-7) 20.0 * log10(rawRms) else -90.0
        val signalNormalized = ((rawRmsDb + 62.0) / 50.0).toFloat().coerceIn(0f, 1f)

        // Energy gate before expensive YIN loop
        if (rawRmsDb < minRmsDb) {
            return RawPitchDetection(null, 0.0, rawRmsDb, signalNormalized)
        }

        // 2. Band-pass filter (reset per frame for phase purity and statelessness)
        if (configuredHp != highPassHz) {
            highPass.configureHighPass(highPassHz, sampleRate)
            configuredHp = highPassHz
        } else {
            highPass.reset()
        }
        if (configuredLp != lowPassHz) {
            lowPass.configureLowPass(lowPassHz, sampleRate)
            configuredLp = lowPassHz
        } else {
            lowPass.reset()
        }

        highPass.processInPlace(workBuffer, len)
        lowPass.processInPlace(workBuffer, len)

        // Re-check filtered RMS so out-of-band noise (footsteps/hiss) doesn't trigger detection
        // Skip first 512 samples (~11.6 ms) so the biquad transient has settled cleanly
        val startIdx = 512
        var filtSumSq = 0.0
        for (i in startIdx until len) {
            val v = workBuffer[i].toDouble()
            filtSumSq += v * v
        }
        val filtRms = sqrt(filtSumSq / max(1, len - startIdx))
        val filtRmsDb = if (filtRms > 1e-7) 20.0 * log10(filtRms) else -90.0
        if (filtRmsDb < minRmsDb - 2.0) {
            return RawPitchDetection(null, 0.0, rawRmsDb, signalNormalized)
        }

        // 3. YIN Lag Bounds (integration window w=2048 starting after settled region)
        val w = minOf(2048, (len - startIdx) / 2).coerceAtLeast(1024)
        val maxAllowedTau = (len - startIdx - w - 2).coerceAtMost(integrationSize - 2)
        val minTau = (sampleRate / maxFreqHz).toInt().coerceAtLeast(16)
        val maxTau = (sampleRate / minFreqHz).toInt().coerceAtMost(maxAllowedTau)
        if (maxTau <= minTau + 4) {
            return RawPitchDetection(null, 0.0, rawRmsDb, signalNormalized)
        }

        // 4. Difference function d(tau) over settled signal
        difference[0] = 0.0
        for (tau in 1..maxTau + 1) {
            var sum = 0.0
            for (j in startIdx until startIdx + w) {
                val delta = (workBuffer[j] - workBuffer[j + tau]).toDouble()
                sum += delta * delta
            }
            difference[tau] = sum
        }

        // 5. Cumulative Mean Normalized Difference Function d'(tau)
        cmndf[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxTau + 1) {
            runningSum += difference[tau]
            cmndf[tau] = if (runningSum > 0.0) {
                difference[tau] * tau / runningSum
            } else {
                1.0
            }
        }

        // 6. Absolute threshold search: pick the first local minimum below threshold
        var tauEstimate = -1
        var t = minTau
        while (t <= maxTau) {
            if (cmndf[t] < yinThreshold) {
                while (t + 1 <= maxTau && cmndf[t + 1] < cmndf[t]) {
                    t++
                }
                tauEstimate = t
                break
            }
            t++
        }

        // Fallback to global minimum inside search band if close to threshold
        if (tauEstimate == -1) {
            var minVal = Double.MAX_VALUE
            var minIdx = -1
            for (tau in minTau..maxTau) {
                if (cmndf[tau] < minVal) {
                    minVal = cmndf[tau]
                    minIdx = tau
                }
            }
            if (minIdx != -1 && (1.0 - minVal) >= minConfidence) {
                tauEstimate = minIdx
            }
        }

        if (tauEstimate == -1) {
            return RawPitchDetection(null, 0.0, rawRmsDb, signalNormalized)
        }

        // 7. Acoustic fundamental / octave-error safeguard:
        // Only promote 2*tau when the dip at tau is genuinely weaker than a true period
        // (e.g. G3 fundamental masked by a strong 2nd harmonic on a small phone mic).
        // Clean fundamentals (cmndf < 0.03) must never jump down an octave to a sub-harmonic lag.
        if (cmndf[tauEstimate] > 0.03) {
            val doubleTau = tauEstimate * 2
            if (doubleTau <= maxTau) {
                var bestNearDouble = doubleTau
                val searchStart = (doubleTau - 3).coerceAtLeast(minTau)
                val searchEnd = (doubleTau + 3).coerceAtMost(maxTau)
                for (k in searchStart..searchEnd) {
                    if (cmndf[k] < cmndf[bestNearDouble]) {
                        bestNearDouble = k
                    }
                }
                if (cmndf[bestNearDouble] < cmndf[tauEstimate] * 0.45) {
                    tauEstimate = bestNearDouble
                }
            }
        }

        val confidence = (1.0 - cmndf[tauEstimate]).coerceIn(0.0, 1.0)
        if (confidence < minConfidence) {
            return RawPitchDetection(null, confidence, rawRmsDb, signalNormalized)
        }

        // 8. Parabolic interpolation on raw difference d(tau) (unbiased by CMNDF denominator)
        val betterTau = parabolicInterpolate(difference, tauEstimate, minTau, maxTau)
        if (betterTau <= 0.0 || betterTau.isNaN()) {
            return RawPitchDetection(null, 0.0, rawRmsDb, signalNormalized)
        }

        val freqHz = sampleRate.toDouble() / betterTau
        if (freqHz < minFreqHz || freqHz > maxFreqHz) {
            return RawPitchDetection(null, confidence, rawRmsDb, signalNormalized)
        }

        return RawPitchDetection(
            frequencyHz = freqHz,
            confidence = confidence,
            rmsDb = rawRmsDb,
            signalNormalized = signalNormalized,
        )
    }

    private fun parabolicInterpolate(values: DoubleArray, tau: Int, minTau: Int, maxTau: Int): Double {
        if (tau <= minTau || tau >= maxTau) return tau.toDouble()
        val s0 = values[tau - 1]
        val s1 = values[tau]
        val s2 = values[tau + 1]
        val denominator = 2.0 * (2.0 * s1 - s2 - s0)
        if (abs(denominator) < 1e-12) return tau.toDouble()
        val adjustment = (s2 - s0) / denominator
        return tau + adjustment.coerceIn(-0.5, 0.5)
    }
}
