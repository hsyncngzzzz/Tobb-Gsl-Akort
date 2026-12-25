package com.example

import com.example.audio.YinPitchDetector
import com.example.model.EnvironmentProfile
import com.example.model.InstrumentProfile
import com.example.model.Temperament
import com.example.model.centsBetween
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class YinPitchDetectorTest {

    private val sampleRate = 44100
    private val frameSize = 4096

    private fun generateHarmonicWave(
        fundamentalHz: Double,
        harmonics: DoubleArray,
        amplitude: Double = 0.45,
        dcOffset: Double = 0.0,
    ): FloatArray {
        val out = FloatArray(frameSize)
        var maxVal = 0.0
        for (i in 0 until frameSize) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (h in harmonics.indices) {
                sample += harmonics[h] * sin(2.0 * PI * fundamentalHz * (h + 1) * t)
            }
            out[i] = sample.toFloat()
            if (abs(sample) > maxVal) maxVal = abs(sample)
        }
        val norm = if (maxVal > 0.0) amplitude / maxVal else 1.0
        for (i in 0 until frameSize) {
            out[i] = (out[i] * norm + dcOffset).toFloat()
        }
        return out
    }

    @Test
    fun `detects violin open strings within 1 cent`() {
        val detector = YinPitchDetector(sampleRate, frameSize)
        val violin = InstrumentProfile.VIOLIN
        val env = EnvironmentProfile.BALANCED
        val stringsHz = listOf(196.00, 293.66, 440.00, 659.25, 442.00)

        for (targetHz in stringsHz) {
            val wave = generateHarmonicWave(targetHz, doubleArrayOf(1.0, 0.35, 0.15))
            val result = detector.detect(
                samples = wave,
                minFreqHz = violin.minFreqHz,
                maxFreqHz = violin.maxFreqHz,
                highPassHz = violin.highPassHz,
                lowPassHz = violin.lowPassHz,
                yinThreshold = env.yinThreshold,
                minRmsDb = env.minRmsDb,
                minConfidence = env.minConfidence,
            )
            assertNotNull("Expected pitch detection for $targetHz Hz", result.frequencyHz)
            val errCents = abs(centsBetween(result.frequencyHz!!, targetHz))
            assertTrue("Expected < 1.0 cent error for $targetHz Hz, got $errCents cents (freq=${result.frequencyHz})", errCents < 1.0)
        }
    }

    @Test
    fun `avoids octave error on violin G3 with strong second harmonic`() {
        val detector = YinPitchDetector(sampleRate, frameSize)
        val violin = InstrumentProfile.VIOLIN
        val env = EnvironmentProfile.BALANCED
        // Simulate small phone microphone capturing weak G3 fundamental and much stronger 2nd harmonic
        val g3Hz = 195.5556 // Pythagorean G3 at A4=440
        val wave = generateHarmonicWave(
            fundamentalHz = g3Hz,
            harmonics = doubleArrayOf(0.45, 1.0, 0.55, 0.25),
            dcOffset = 0.03,
        )
        val result = detector.detect(
            samples = wave,
            minFreqHz = violin.minFreqHz,
            maxFreqHz = violin.maxFreqHz,
            highPassHz = violin.highPassHz,
            lowPassHz = violin.lowPassHz,
            yinThreshold = env.yinThreshold,
            minRmsDb = env.minRmsDb,
            minConfidence = env.minConfidence,
        )
        assertNotNull("Expected G3 detection even with strong overtones", result.frequencyHz)
        val errCents = abs(centsBetween(result.frequencyHz!!, g3Hz))
        assertTrue("Expected fundamental G3 (~195.56 Hz), got ${result.frequencyHz} Hz (err=$errCents ¢)", errCents < 2.0)
    }

    @Test
    fun `detects low cello C2 accurately`() {
        val detector = YinPitchDetector(sampleRate, frameSize)
        val cello = InstrumentProfile.CELLO
        val env = EnvironmentProfile.BALANCED
        val c2Hz = 65.406
        val wave = generateHarmonicWave(c2Hz, doubleArrayOf(0.8, 0.6, 0.25))
        val result = detector.detect(
            samples = wave,
            minFreqHz = cello.minFreqHz,
            maxFreqHz = cello.maxFreqHz,
            highPassHz = cello.highPassHz,
            lowPassHz = cello.lowPassHz,
            yinThreshold = env.yinThreshold,
            minRmsDb = env.minRmsDb,
            minConfidence = env.minConfidence,
        )
        assertNotNull("Expected C2 detection", result.frequencyHz)
        val errCents = abs(centsBetween(result.frequencyHz!!, c2Hz))
        assertTrue("Expected < 2.0 cent error for C2, got $errCents cents (freq=${result.frequencyHz})", errCents < 2.0)
    }

    @Test
    fun `rejects silence and sub-threshold rumble`() {
        val detector = YinPitchDetector(sampleRate, frameSize)
        val violin = InstrumentProfile.VIOLIN
        val env = EnvironmentProfile.BALANCED
        val silence = FloatArray(frameSize)
        val result = detector.detect(
            samples = silence,
            minFreqHz = violin.minFreqHz,
            maxFreqHz = violin.maxFreqHz,
            highPassHz = violin.highPassHz,
            lowPassHz = violin.lowPassHz,
            yinThreshold = env.yinThreshold,
            minRmsDb = env.minRmsDb,
            minConfidence = env.minConfidence,
        )
        assertNull("Expected null pitch for silence", result.frequencyHz)
    }

    @Test
    fun `pythagorean violin fifths match exact 3 to 2 ratios`() {
        val violin = InstrumentProfile.VIOLIN
        val a4 = 440.0
        val g = violin.targetFrequency(violin.strings[0], a4, Temperament.PYTHAGOREAN_FIFTHS)
        val d = violin.targetFrequency(violin.strings[1], a4, Temperament.PYTHAGOREAN_FIFTHS)
        val a = violin.targetFrequency(violin.strings[2], a4, Temperament.PYTHAGOREAN_FIFTHS)
        val e = violin.targetFrequency(violin.strings[3], a4, Temperament.PYTHAGOREAN_FIFTHS)

        assertTrue(abs(a - 440.0) < 0.001)
        assertTrue(abs(e / a - 1.5) < 0.0001)
        assertTrue(abs(a / d - 1.5) < 0.0001)
        assertTrue(abs(d / g - 1.5) < 0.0001)
    }
}
