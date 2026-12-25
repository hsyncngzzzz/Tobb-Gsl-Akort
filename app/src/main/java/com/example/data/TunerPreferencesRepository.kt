package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EnvironmentProfile
import com.example.model.InstrumentProfile
import com.example.model.NotationStyle
import com.example.model.Temperament
import com.example.model.ToneTimbre
import com.example.model.TunerSettings
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tunerDataStore: DataStore<Preferences> by preferencesDataStore(name = "luthier_tuner_prefs")

class TunerPreferencesRepository(private val context: Context) {

    private object Keys {
        val A4_HZ = doublePreferencesKey("a4_hz")
        val INSTRUMENT = stringPreferencesKey("instrument")
        val TEMPERAMENT = stringPreferencesKey("temperament")
        val NOTATION = stringPreferencesKey("notation")
        val ENVIRONMENT = stringPreferencesKey("environment")
        val TOLERANCE_CENTS = doublePreferencesKey("tolerance_cents")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HAPTIC_ON_TUNE = booleanPreferencesKey("haptic_on_tune")
        val DRONE_TIMBRE = stringPreferencesKey("drone_timbre")
        val DRONE_VOLUME = floatPreferencesKey("drone_volume")
    }

    val settings: Flow<TunerSettings> = context.tunerDataStore.data.map { prefs ->
        TunerSettings(
            a4Hz = (prefs[Keys.A4_HZ] ?: 440.0).coerceIn(415.0, 466.0),
            instrument = prefs[Keys.INSTRUMENT].toEnumOrDefault(InstrumentProfile.VIOLIN),
            temperament = prefs[Keys.TEMPERAMENT].toEnumOrDefault(Temperament.PYTHAGOREAN_FIFTHS),
            notation = prefs[Keys.NOTATION].toEnumOrDefault(NotationStyle.BOTH),
            environment = prefs[Keys.ENVIRONMENT].toEnumOrDefault(EnvironmentProfile.BALANCED),
            toleranceCents = (prefs[Keys.TOLERANCE_CENTS] ?: 2.5).coerceIn(1.0, 6.0),
            themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.LIGHT),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            hapticOnTune = prefs[Keys.HAPTIC_ON_TUNE] ?: true,
            droneTimbre = prefs[Keys.DRONE_TIMBRE].toEnumOrDefault(ToneTimbre.BOWED),
            droneVolume = (prefs[Keys.DRONE_VOLUME] ?: 0.70f).coerceIn(0.1f, 1.0f),
        )
    }

    suspend fun setA4Hz(value: Double) {
        context.tunerDataStore.edit { it[Keys.A4_HZ] = value.coerceIn(415.0, 466.0) }
    }

    suspend fun setInstrument(profile: InstrumentProfile) {
        context.tunerDataStore.edit { it[Keys.INSTRUMENT] = profile.name }
    }

    suspend fun setTemperament(temperament: Temperament) {
        context.tunerDataStore.edit { it[Keys.TEMPERAMENT] = temperament.name }
    }

    suspend fun setNotation(style: NotationStyle) {
        context.tunerDataStore.edit { it[Keys.NOTATION] = style.name }
    }

    suspend fun setEnvironment(profile: EnvironmentProfile) {
        context.tunerDataStore.edit { it[Keys.ENVIRONMENT] = profile.name }
    }

    suspend fun setToleranceCents(cents: Double) {
        context.tunerDataStore.edit { it[Keys.TOLERANCE_CENTS] = cents.coerceIn(1.0, 6.0) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tunerDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.tunerDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHapticOnTune(enabled: Boolean) {
        context.tunerDataStore.edit { it[Keys.HAPTIC_ON_TUNE] = enabled }
    }

    suspend fun setDroneTimbre(timbre: ToneTimbre) {
        context.tunerDataStore.edit { it[Keys.DRONE_TIMBRE] = timbre.name }
    }

    suspend fun setDroneVolume(volume: Float) {
        context.tunerDataStore.edit { it[Keys.DRONE_VOLUME] = volume.coerceIn(0.1f, 1.0f) }
    }
}

private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
    if (this == null) return default
    return enumValues<T>().firstOrNull { it.name == this } ?: default
}
