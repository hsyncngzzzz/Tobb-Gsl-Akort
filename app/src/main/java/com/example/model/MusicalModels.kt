package com.example.model

import androidx.annotation.StringRes
import com.example.R
import com.example.ui.theme.ThemeMode
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

enum class InstrumentProfile(
    @StringRes val labelRes: Int,
    val strings: List<InstrumentString>,
    val minFreqHz: Double,
    val maxFreqHz: Double,
    val highPassHz: Double,
    val lowPassHz: Double,
    val supportsFifthDrones: Boolean = false,
) {
    VIOLIN(
        labelRes = R.string.inst_violin,
        strings = listOf(
            InstrumentString(id = "G3", midiNote = 55, fifthOffsetFromA = -2),
            InstrumentString(id = "D4", midiNote = 62, fifthOffsetFromA = -1),
            InstrumentString(id = "A4", midiNote = 69, fifthOffsetFromA = 0),
            InstrumentString(id = "E5", midiNote = 76, fifthOffsetFromA = 1),
        ),
        minFreqHz = 155.0,
        maxFreqHz = 1100.0,
        highPassHz = 130.0,
        lowPassHz = 1900.0,
        supportsFifthDrones = true,
    ),
    VIOLA(
        labelRes = R.string.inst_viola,
        strings = listOf(
            InstrumentString(id = "C3", midiNote = 48, fifthOffsetFromA = -3),
            InstrumentString(id = "G3", midiNote = 55, fifthOffsetFromA = -2),
            InstrumentString(id = "D4", midiNote = 62, fifthOffsetFromA = -1),
            InstrumentString(id = "A4", midiNote = 69, fifthOffsetFromA = 0),
        ),
        minFreqHz = 105.0,
        maxFreqHz = 800.0,
        highPassHz = 90.0,
        lowPassHz = 1600.0,
        supportsFifthDrones = true,
    ),
    CELLO(
        labelRes = R.string.inst_cello,
        strings = listOf(
            InstrumentString(id = "C2", midiNote = 36, fifthOffsetFromA = -3, octaveAdjust = -1),
            InstrumentString(id = "G2", midiNote = 43, fifthOffsetFromA = -2, octaveAdjust = -1),
            InstrumentString(id = "D3", midiNote = 50, fifthOffsetFromA = -1, octaveAdjust = -1),
            InstrumentString(id = "A3", midiNote = 57, fifthOffsetFromA = 0, octaveAdjust = -1),
        ),
        minFreqHz = 52.0,
        maxFreqHz = 520.0,
        highPassHz = 45.0,
        lowPassHz = 1350.0,
        supportsFifthDrones = true,
    ),
    GUITAR(
        labelRes = R.string.inst_guitar,
        strings = listOf(
            InstrumentString(id = "E2", midiNote = 40),
            InstrumentString(id = "A2", midiNote = 45),
            InstrumentString(id = "D3", midiNote = 50),
            InstrumentString(id = "G3", midiNote = 55),
            InstrumentString(id = "B3", midiNote = 59),
            InstrumentString(id = "E4", midiNote = 64),
        ),
        minFreqHz = 66.0,
        maxFreqHz = 660.0,
        highPassHz = 60.0,
        lowPassHz = 1750.0,
    ),
    CHROMATIC(
        labelRes = R.string.inst_chromatic,
        strings = emptyList(),
        minFreqHz = 55.0,
        maxFreqHz = 1480.0,
        highPassHz = 48.0,
        lowPassHz = 2500.0,
    );

    fun targetFrequency(
        string: InstrumentString,
        a4Hz: Double,
        temperament: Temperament,
    ): Double {
        return if (temperament == Temperament.PYTHAGOREAN_FIFTHS && string.fifthOffsetFromA != null) {
            // Exact 3:2 pure fifths anchored to A4
            val raw = a4Hz * (1.5).pow(string.fifthOffsetFromA)
            val octaveShifted = if (string.fifthOffsetFromA < 0) {
                // Keep within natural octave relative to MIDI note
                val equal = equalTemperamentFreq(string.midiNote, a4Hz)
                var candidate = raw
                while (candidate > equal * 1.4) candidate /= 2.0
                while (candidate < equal * 0.7) candidate *= 2.0
                candidate
            } else {
                val equal = equalTemperamentFreq(string.midiNote, a4Hz)
                var candidate = raw
                while (candidate > equal * 1.4) candidate /= 2.0
                while (candidate < equal * 0.7) candidate *= 2.0
                candidate
            }
            octaveShifted
        } else {
            equalTemperamentFreq(string.midiNote, a4Hz)
        }
    }
}

data class InstrumentString(
    val id: String,
    val midiNote: Int,
    val fifthOffsetFromA: Int? = null,
    val octaveAdjust: Int = 0,
)

enum class Temperament(@StringRes val labelRes: Int, @StringRes val descRes: Int) {
    EQUAL(R.string.settings_temp_equal, R.string.settings_temp_equal_desc),
    PYTHAGOREAN_FIFTHS(R.string.settings_temp_pyth, R.string.settings_temp_pyth_desc),
}

enum class NotationStyle(@StringRes val labelRes: Int) {
    SOLFEGE(R.string.settings_notation_solfege),
    INTERNATIONAL(R.string.settings_notation_intl),
    BOTH(R.string.settings_notation_both),
}

enum class EnvironmentProfile(
    @StringRes val labelRes: Int,
    val yinThreshold: Double,
    val minRmsDb: Double,
    val minConfidence: Double,
) {
    QUIET(
        labelRes = R.string.settings_env_quiet,
        yinThreshold = 0.16,
        minRmsDb = -58.0,
        minConfidence = 0.62,
    ),
    BALANCED(
        labelRes = R.string.settings_env_balanced,
        yinThreshold = 0.12,
        minRmsDb = -49.0,
        minConfidence = 0.72,
    ),
    NOISY(
        labelRes = R.string.settings_env_noisy,
        yinThreshold = 0.085,
        minRmsDb = -40.0,
        minConfidence = 0.80,
    ),
}

enum class ToneTimbre(@StringRes val labelRes: Int) {
    SINE(R.string.drone_timbre_sine),
    BOWED(R.string.drone_timbre_bowed),
    FORK(R.string.drone_timbre_fork),
}

data class TunerSettings(
    val a4Hz: Double = 440.0,
    val instrument: InstrumentProfile = InstrumentProfile.VIOLIN,
    val temperament: Temperament = Temperament.PYTHAGOREAN_FIFTHS,
    val notation: NotationStyle = NotationStyle.BOTH,
    val environment: EnvironmentProfile = EnvironmentProfile.BALANCED,
    val toleranceCents: Double = 2.5,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val keepScreenOn: Boolean = true,
    val hapticOnTune: Boolean = true,
    val droneTimbre: ToneTimbre = ToneTimbre.BOWED,
    val droneVolume: Float = 0.70f,
)

data class NoteDisplay(
    val midiNote: Int,
    val primaryLabel: String,
    val secondaryLabel: String?,
    val octave: Int,
    val targetHz: Double,
    val centsDeviation: Double,
    val stringId: String? = null,
)

enum class TuningDirection {
    IN_TUNE,
    FLAT_MINOR,
    SHARP_MINOR,
    FLAT_MAJOR,
    SHARP_MAJOR,
}

data class PitchReading(
    val frequencyHz: Double,
    val noteDisplay: NoteDisplay,
    val direction: TuningDirection,
    val confidence: Double,
    val rmsDb: Double,
    val signalNormalized: Float,
    val isHeld: Boolean = false,
)

data class ActiveDrone(
    val label: String,
    val frequencies: List<Double>,
    val keyId: String,
)

private val INTL_NAMES = arrayOf("C", "C♯", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")
private val SOLFEGE_NAMES = arrayOf("Do", "Do♯", "Re", "Mi♭", "Mi", "Fa", "Fa♯", "Sol", "La♭", "La", "Si♭", "Si")

fun equalTemperamentFreq(midiNote: Int, a4Hz: Double): Double {
    return a4Hz * 2.0.pow((midiNote - 69) / 12.0)
}

fun freqToMidiFloat(freqHz: Double, a4Hz: Double): Double {
    return 69.0 + 12.0 * (ln(freqHz / a4Hz) / ln(2.0))
}

fun centsBetween(actualHz: Double, targetHz: Double): Double {
    return 1200.0 * (ln(actualHz / targetHz) / ln(2.0))
}

fun noteName(midiNote: Int, style: NotationStyle): Pair<String, String?> {
    val pitchClass = ((midiNote % 12) + 12) % 12
    val intl = INTL_NAMES[pitchClass]
    val solf = SOLFEGE_NAMES[pitchClass]
    return when (style) {
        NotationStyle.SOLFEGE -> solf to null
        NotationStyle.INTERNATIONAL -> intl to null
        NotationStyle.BOTH -> solf to intl
    }
}

fun noteOctave(midiNote: Int): Int = (midiNote / 12) - 1

fun formatStringChipLabel(midiNote: Int, style: NotationStyle): String {
    val pitchClass = ((midiNote % 12) + 12) % 12
    return when (style) {
        NotationStyle.SOLFEGE -> SOLFEGE_NAMES[pitchClass]
        NotationStyle.INTERNATIONAL -> INTL_NAMES[pitchClass]
        NotationStyle.BOTH -> SOLFEGE_NAMES[pitchClass]
    }
}

fun formatStringSubLabel(midiNote: Int, style: NotationStyle): String {
    val pitchClass = ((midiNote % 12) + 12) % 12
    val octave = noteOctave(midiNote)
    return when (style) {
        NotationStyle.BOTH -> "${INTL_NAMES[pitchClass]}$octave"
        else -> "$octave"
    }
}

fun classifyTuning(cents: Double, toleranceCents: Double): TuningDirection {
    val absCents = abs(cents)
    return when {
        absCents <= toleranceCents -> TuningDirection.IN_TUNE
        absCents <= 10.0 && cents < 0 -> TuningDirection.FLAT_MINOR
        absCents <= 10.0 && cents > 0 -> TuningDirection.SHARP_MINOR
        cents < 0 -> TuningDirection.FLAT_MAJOR
        else -> TuningDirection.SHARP_MAJOR
    }
}

fun matchNoteDisplay(
    freqHz: Double,
    instrument: InstrumentProfile,
    lockedStringId: String?,
    a4Hz: Double,
    temperament: Temperament,
    notation: NotationStyle,
): NoteDisplay {
    val lockedString = lockedStringId?.let { id -> instrument.strings.firstOrNull { it.id == id } }
    if (lockedString != null) {
        val targetHz = instrument.targetFrequency(lockedString, a4Hz, temperament)
        val (primary, secondary) = noteName(lockedString.midiNote, notation)
        return NoteDisplay(
            midiNote = lockedString.midiNote,
            primaryLabel = primary,
            secondaryLabel = secondary,
            octave = noteOctave(lockedString.midiNote),
            targetHz = targetHz,
            centsDeviation = centsBetween(freqHz, targetHz).coerceIn(-50.0, 50.0),
            stringId = lockedString.id,
        )
    }

    // In instrument mode with strings, match nearest string if within reasonable range (~±350 cents)
    // so bowing a slightly detuned violin string locks directly onto the right string & Pythagorean target.
    if (instrument.strings.isNotEmpty()) {
        val nearestString = instrument.strings.minByOrNull { s ->
            abs(centsBetween(freqHz, instrument.targetFrequency(s, a4Hz, temperament)))
        }
        if (nearestString != null) {
            val targetHz = instrument.targetFrequency(nearestString, a4Hz, temperament)
            val rawCents = centsBetween(freqHz, targetHz)
            if (abs(rawCents) <= 220.0) {
                val (primary, secondary) = noteName(nearestString.midiNote, notation)
                return NoteDisplay(
                    midiNote = nearestString.midiNote,
                    primaryLabel = primary,
                    secondaryLabel = secondary,
                    octave = noteOctave(nearestString.midiNote),
                    targetHz = targetHz,
                    centsDeviation = rawCents.coerceIn(-50.0, 50.0),
                    stringId = nearestString.id,
                )
            }
        }
    }

    // Chromatic fallback (shows stopped fingered notes on violin accurately too!)
    val nearestMidi = freqToMidiFloat(freqHz, a4Hz).roundToInt().coerceIn(21, 108)
    val targetHz = equalTemperamentFreq(nearestMidi, a4Hz)
    val (primary, secondary) = noteName(nearestMidi, notation)
    return NoteDisplay(
        midiNote = nearestMidi,
        primaryLabel = primary,
        secondaryLabel = secondary,
        octave = noteOctave(nearestMidi),
        targetHz = targetHz,
        centsDeviation = centsBetween(freqHz, targetHz).coerceIn(-50.0, 50.0),
        stringId = null,
    )
}
