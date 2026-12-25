package com.example.audio

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Hybrid median + pitch-space adaptive EMA smoother.
 * Rejects single-frame bow-attack glitches and rosin pops while remaining
 * instantaneous when changing strings and rock-steady near zero cents.
 */
class PitchStabilizer(
    private val medianWindowSize: Int = 5,
    private val holdDurationMs: Long = 700L,
) {
    private val recentFreqs = ArrayDeque<Double>(medianWindowSize)
    private var smoothedFreqHz: Double? = null
    private var lastValidTimestampMs: Long = 0L

    fun reset() {
        recentFreqs.clear()
        smoothedFreqHz = null
        lastValidTimestampMs = 0L
    }

    /**
     * Returns pair of (stabilizedFrequencyHz, isHeldFromPreviousReading).
     */
    fun process(rawFreqHz: Double?, nowMs: Long): Pair<Double?, Boolean> {
        if (rawFreqHz == null) {
            val current = smoothedFreqHz
            if (current != null && (nowMs - lastValidTimestampMs) <= holdDurationMs) {
                return current to true
            }
            if (current != null) {
                recentFreqs.clear()
                smoothedFreqHz = null
            }
            return null to false
        }

        lastValidTimestampMs = nowMs

        // Detect large note jump (> ~80 cents) -> flush median buffer for instant string switch
        val prev = smoothedFreqHz
        if (prev != null) {
            val jumpCents = abs(1200.0 * (ln(rawFreqHz / prev) / ln(2.0)))
            if (jumpCents > 80.0) {
                recentFreqs.clear()
                recentFreqs.addLast(rawFreqHz)
                smoothedFreqHz = rawFreqHz
                return rawFreqHz to false
            }
        }

        if (recentFreqs.size >= medianWindowSize) {
            recentFreqs.removeFirst()
        }
        recentFreqs.addLast(rawFreqHz)

        val medianFreq = recentFreqs.sorted()[recentFreqs.size / 2]

        val stabilized = if (prev == null) {
            medianFreq
        } else {
            val diffCents = abs(1200.0 * (ln(medianFreq / prev) / ln(2.0)))
            // Adaptive alpha: calm & heavy damping near target, snappy during tuning peg turns
            val alpha = when {
                diffCents < 1.8 -> 0.14
                diffCents < 6.0 -> 0.24
                diffCents < 18.0 -> 0.42
                else -> 0.65
            }
            // Smooth in logarithmic pitch space (cents)
            val prevLog = ln(prev)
            val targetLog = ln(medianFreq)
            val nextLog = prevLog + alpha * (targetLog - prevLog)
            Math.E.pow(nextLog)
        }

        smoothedFreqHz = stabilized
        return stabilized to false
    }
}
