package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioCaptureEngine
import com.example.audio.AudioCaptureEvent
import com.example.audio.PitchStabilizer
import com.example.audio.ReferenceToneEngine
import com.example.audio.YinPitchDetector
import com.example.data.TunerPreferencesRepository
import com.example.model.ActiveDrone
import com.example.model.EnvironmentProfile
import com.example.model.InstrumentProfile
import com.example.model.InstrumentString
import com.example.model.NotationStyle
import com.example.model.PitchReading
import com.example.model.Temperament
import com.example.model.ToneTimbre
import com.example.model.TunerSettings
import com.example.model.TuningDirection
import com.example.model.classifyTuning
import com.example.model.matchNoteDisplay
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination { TUNER, DRONE, SETTINGS }

data class TunerUiState(
    val settings: TunerSettings = TunerSettings(),
    val hasMicPermission: Boolean = false,
    val isListening: Boolean = false,
    val isMicPaused: Boolean = false,
    val isMicError: Boolean = false,
    val isUnprocessedSource: Boolean = false,
    val activeSampleRate: Int = 44100,
    val lockedStringId: String? = null,
    val currentReading: PitchReading? = null,
    val signalNormalized: Float = 0f,
    val pitchHistoryCents: List<Float?> = emptyList(),
    val activeDrone: ActiveDrone? = null,
    val droneOctave: Int = 4,
    val currentDestination: AppDestination = AppDestination.TUNER,
)

sealed interface TunerHapticEvent {
    data object LockedInTune : TunerHapticEvent
}

class TunerViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = TunerPreferencesRepository(application.applicationContext)
    private val captureEngine = AudioCaptureEngine(application.applicationContext)
    private val referenceToneEngine = ReferenceToneEngine()
    private val stabilizer = PitchStabilizer()

    private var pitchDetector = YinPitchDetector(sampleRate = 44100, frameSize = 4096)
    private var captureJob: Job? = null
    private var previewStopJob: Job? = null
    private var wasInTuneLastFrame = false
    private var lastHapticMs = 0L

    private val historyBuffer = ArrayDeque<Float?>(48)

    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    private val _hapticEvents = Channel<TunerHapticEvent>(Channel.CONFLATED)
    val hapticEvents = _hapticEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            preferences.settings.collect { newSettings ->
                val instrumentChanged = newSettings.instrument != _uiState.value.settings.instrument
                _uiState.update { state ->
                    state.copy(
                        settings = newSettings,
                        lockedStringId = if (instrumentChanged) null else state.lockedStringId,
                    )
                }
                referenceToneEngine.updateParams(newSettings.droneTimbre, newSettings.droneVolume)
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        if (destination == AppDestination.TUNER) {
            stopDrone()
            refreshCaptureLifecycle()
        } else if (destination == AppDestination.DRONE) {
            stopCapture()
        }
    }

    fun onPermissionChanged(granted: Boolean) {
        _uiState.update { it.copy(hasMicPermission = granted, isMicError = false) }
        refreshCaptureLifecycle()
    }

    fun toggleMicPaused() {
        val nextPaused = !_uiState.value.isMicPaused
        _uiState.update { it.copy(isMicPaused = nextPaused, isMicError = false) }
        if (nextPaused) {
            stopCapture()
        } else {
            refreshCaptureLifecycle()
        }
    }

    fun retryMic() {
        _uiState.update { it.copy(isMicError = false, isMicPaused = false) }
        refreshCaptureLifecycle()
    }

    fun onAppResumed() {
        refreshCaptureLifecycle()
    }

    fun onAppPaused() {
        stopCapture()
        stopDrone()
    }

    fun selectInstrument(profile: InstrumentProfile) {
        stabilizer.reset()
        historyBuffer.clear()
        _uiState.update {
            it.copy(
                lockedStringId = null,
                currentReading = null,
                pitchHistoryCents = emptyList(),
            )
        }
        viewModelScope.launch { preferences.setInstrument(profile) }
    }

    fun toggleStringLock(stringId: String?) {
        val current = _uiState.value.lockedStringId
        val next = if (current == stringId) null else stringId
        stabilizer.reset()
        _uiState.update { it.copy(lockedStringId = next) }
    }

    fun previewStringTone(string: InstrumentString) {
        val settings = _uiState.value.settings
        val freq = settings.instrument.targetFrequency(string, settings.a4Hz, settings.temperament)
        previewStopJob?.cancel()
        referenceToneEngine.play(
            scope = viewModelScope,
            frequencies = listOf(freq),
            timbre = settings.droneTimbre,
            volume = settings.droneVolume,
        )
        _uiState.update {
            it.copy(
                activeDrone = ActiveDrone(
                    label = string.id,
                    frequencies = listOf(freq),
                    keyId = "preview_${string.id}",
                )
            )
        }
        previewStopJob = viewModelScope.launch {
            kotlinx.coroutines.delay(1800)
            stopDrone()
        }
    }

    fun toggleDrone(keyId: String, label: String, frequencies: List<Double>) {
        previewStopJob?.cancel()
        val current = _uiState.value.activeDrone
        if (current?.keyId == keyId) {
            stopDrone()
            return
        }
        val settings = _uiState.value.settings
        referenceToneEngine.play(
            scope = viewModelScope,
            frequencies = frequencies,
            timbre = settings.droneTimbre,
            volume = settings.droneVolume,
        )
        _uiState.update {
            it.copy(activeDrone = ActiveDrone(label = label, frequencies = frequencies, keyId = keyId))
        }
    }

    fun stopDrone() {
        previewStopJob?.cancel()
        referenceToneEngine.stop()
        _uiState.update { it.copy(activeDrone = null) }
    }

    fun setDroneOctave(octave: Int) {
        _uiState.update { it.copy(droneOctave = octave.coerceIn(2, 6)) }
    }

    fun setA4Hz(hz: Double) {
        val clamped = (Math.round(hz * 2.0) / 2.0).coerceIn(415.0, 466.0)
        viewModelScope.launch { preferences.setA4Hz(clamped) }
    }

    fun setTemperament(temperament: Temperament) {
        viewModelScope.launch { preferences.setTemperament(temperament) }
    }

    fun setNotation(style: NotationStyle) {
        viewModelScope.launch { preferences.setNotation(style) }
    }

    fun setEnvironment(profile: EnvironmentProfile) {
        viewModelScope.launch { preferences.setEnvironment(profile) }
    }

    fun setToleranceCents(cents: Double) {
        viewModelScope.launch { preferences.setToleranceCents(cents) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
    }

    fun setHapticOnTune(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticOnTune(enabled) }
    }

    fun setDroneTimbre(timbre: ToneTimbre) {
        referenceToneEngine.updateParams(timbre, _uiState.value.settings.droneVolume)
        viewModelScope.launch { preferences.setDroneTimbre(timbre) }
    }

    fun setDroneVolume(volume: Float) {
        val clamped = volume.coerceIn(0.1f, 1.0f)
        referenceToneEngine.updateParams(_uiState.value.settings.droneTimbre, clamped)
        viewModelScope.launch { preferences.setDroneVolume(clamped) }
    }

    private fun refreshCaptureLifecycle() {
        val state = _uiState.value
        val shouldListen = state.hasMicPermission &&
            !state.isMicPaused &&
            !state.isMicError &&
            state.currentDestination == AppDestination.TUNER

        if (shouldListen) {
            if (captureJob?.isActive != true) {
                startCapture()
            }
        } else {
            stopCapture()
        }
    }

    private fun startCapture() {
        captureJob?.cancel()
        stabilizer.reset()
        historyBuffer.clear()
        wasInTuneLastFrame = false

        _uiState.update { it.copy(isListening = true, isMicError = false) }

        captureJob = viewModelScope.launch(Dispatchers.Default) {
            captureEngine.captureFrames(frameSize = 4096, hopSize = 1024).collect { event ->
                when (event) {
                    is AudioCaptureEvent.ErrorInitFailed -> {
                        _uiState.update {
                            it.copy(isListening = false, isMicError = true, signalNormalized = 0f)
                        }
                    }

                    is AudioCaptureEvent.Frame -> {
                        val frame = event.data
                        if (_uiState.value.activeSampleRate != frame.sampleRate) {
                            pitchDetector = YinPitchDetector(sampleRate = frame.sampleRate, frameSize = 4096)
                        }

                        val snapshot = _uiState.value
                        val settings = snapshot.settings
                        val instrument = settings.instrument
                        val env = settings.environment

                        val raw = pitchDetector.detect(
                            samples = frame.samples,
                            minFreqHz = instrument.minFreqHz,
                            maxFreqHz = instrument.maxFreqHz,
                            highPassHz = instrument.highPassHz,
                            lowPassHz = instrument.lowPassHz,
                            yinThreshold = env.yinThreshold,
                            minRmsDb = env.minRmsDb,
                            minConfidence = env.minConfidence,
                        )

                        val nowMs = SystemClock.elapsedRealtime()
                        val (stableFreq, isHeld) = stabilizer.process(raw.frequencyHz, nowMs)

                        val reading = stableFreq?.let { freq ->
                            val note = matchNoteDisplay(
                                freqHz = freq,
                                instrument = instrument,
                                lockedStringId = snapshot.lockedStringId,
                                a4Hz = settings.a4Hz,
                                temperament = settings.temperament,
                                notation = settings.notation,
                            )
                            val dir = classifyTuning(note.centsDeviation, settings.toleranceCents)
                            PitchReading(
                                frequencyHz = freq,
                                noteDisplay = note,
                                direction = dir,
                                confidence = if (isHeld) snapshot.currentReading?.confidence ?: raw.confidence else raw.confidence,
                                rmsDb = raw.rmsDb,
                                signalNormalized = raw.signalNormalized,
                                isHeld = isHeld,
                            )
                        }

                        if (historyBuffer.size >= 48) historyBuffer.removeFirst()
                        historyBuffer.addLast(if (reading != null && !reading.isHeld) reading.noteDisplay.centsDeviation.toFloat() else null)

                        // Trigger subtle haptic pulse once when entering IN_TUNE stably
                        val inTuneNow = reading != null && !reading.isHeld && reading.direction == TuningDirection.IN_TUNE
                        if (inTuneNow && !wasInTuneLastFrame && settings.hapticOnTune && (nowMs - lastHapticMs) > 900L) {
                            lastHapticMs = nowMs
                            _hapticEvents.trySend(TunerHapticEvent.LockedInTune)
                        }
                        wasInTuneLastFrame = inTuneNow

                        _uiState.update { state ->
                            state.copy(
                                isUnprocessedSource = frame.isUnprocessedSource,
                                activeSampleRate = frame.sampleRate,
                                currentReading = reading,
                                signalNormalized = raw.signalNormalized,
                                pitchHistoryCents = historyBuffer.toList(),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun stopCapture() {
        captureJob?.cancel()
        captureJob = null
        stabilizer.reset()
        _uiState.update {
            it.copy(
                isListening = false,
                signalNormalized = 0f,
            )
        }
    }

    override fun onCleared() {
        stopCapture()
        referenceToneEngine.release()
        super.onCleared()
    }
}
