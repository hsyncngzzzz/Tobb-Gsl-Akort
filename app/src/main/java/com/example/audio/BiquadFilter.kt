package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Second-order Butterworth biquad filter used to build an acoustic band-pass
 * stage ahead of YIN pitch detection (rejects low-frequency rumble/AC hum
 * and high-frequency rosin scratch/bow hiss).
 */
class BiquadFilter {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    private var z1 = 0.0
    private var z2 = 0.0

    fun configureHighPass(cutoffHz: Double, sampleRate: Int, q: Double = 1.0 / sqrt(2.0)) {
        val omega = 2.0 * PI * cutoffHz.coerceIn(15.0, sampleRate * 0.45) / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = ((1.0 + cs) * 0.5) / a0
        b1 = (-(1.0 + cs)) / a0
        b2 = ((1.0 + cs) * 0.5) / a0
        a1 = (-2.0 * cs) / a0
        a2 = (1.0 - alpha) / a0
        reset()
    }

    fun configureLowPass(cutoffHz: Double, sampleRate: Int, q: Double = 1.0 / sqrt(2.0)) {
        val omega = 2.0 * PI * cutoffHz.coerceIn(100.0, sampleRate * 0.45) / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = ((1.0 - cs) * 0.5) / a0
        b1 = (1.0 - cs) / a0
        b2 = ((1.0 - cs) * 0.5) / a0
        a1 = (-2.0 * cs) / a0
        a2 = (1.0 - alpha) / a0
        reset()
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
    }

    fun processInPlace(buffer: FloatArray, length: Int = buffer.size) {
        var lz1 = z1
        var lz2 = z2
        val lb0 = b0
        val lb1 = b1
        val lb2 = b2
        val la1 = a1
        val la2 = a2

        for (i in 0 until length) {
            val x = buffer[i].toDouble()
            val y = lb0 * x + lz1
            lz1 = lb1 * x - la1 * y + lz2
            lz2 = lb2 * x - la2 * y
            buffer[i] = y.toFloat()
        }
        z1 = lz1
        z2 = lz2
    }
}
