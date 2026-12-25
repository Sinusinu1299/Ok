package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioLanguage
import com.example.model.AudioSettings
import com.example.model.PresetId
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.audioDataStore: DataStore<Preferences> by preferencesDataStore(name = "awaaz_boost_prefs")

class AudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val BOOST_ENABLED = booleanPreferencesKey("boost_enabled")
        val BOOST_PERCENT = intPreferencesKey("boost_percent")
        val BASS_PERCENT = intPreferencesKey("bass_percent")
        val VIRTUALIZER_PERCENT = intPreferencesKey("virtualizer_percent")
        val EQ_LEVELS = stringPreferencesKey("eq_levels")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val SAFETY_CAP_TOTAL = intPreferencesKey("safety_cap_total")
        val WARNING_ACCEPTED = booleanPreferencesKey("warning_accepted")
        val AUTO_SAFE_HEADPHONES = booleanPreferencesKey("auto_safe_headphones")
        val BACKGROUND_SERVICE = booleanPreferencesKey("background_service")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<AudioSettings> = context.audioDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            val eqRaw = prefs[Keys.EQ_LEVELS]
            val eqParsed = eqRaw
                ?.split(",")
                ?.mapNotNull { it.toFloatOrNull()?.coerceIn(-1f, 1f) }
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(0f, 0f, 0f, 0f, 0f)

            val safetyCap = (prefs[Keys.SAFETY_CAP_TOTAL] ?: 160).coerceIn(120, 200)
            val maxBoost = safetyCap - 100

            AudioSettings(
                boostEnabled = prefs[Keys.BOOST_ENABLED] ?: true,
                boostPercent = (prefs[Keys.BOOST_PERCENT] ?: 0).coerceIn(0, maxBoost),
                bassPercent = (prefs[Keys.BASS_PERCENT] ?: 0).coerceIn(0, 100),
                virtualizerPercent = (prefs[Keys.VIRTUALIZER_PERCENT] ?: 0).coerceIn(0, 100),
                eqNormalized = eqParsed,
                activePresetId = PresetId.fromKey(prefs[Keys.ACTIVE_PRESET]),
                safetyCapTotalPercent = safetyCap,
                highBoostWarningAccepted = prefs[Keys.WARNING_ACCEPTED] ?: false,
                autoSafeHeadphones = prefs[Keys.AUTO_SAFE_HEADPHONES] ?: true,
                backgroundServiceEnabled = prefs[Keys.BACKGROUND_SERVICE] ?: false,
                language = AudioLanguage.fromCode(prefs[Keys.LANGUAGE]),
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE])
            )
        }

    suspend fun saveSettings(settings: AudioSettings) {
        context.audioDataStore.edit { prefs ->
            prefs[Keys.BOOST_ENABLED] = settings.boostEnabled
            prefs[Keys.BOOST_PERCENT] = settings.boostPercent.coerceIn(0, settings.maxAllowedBoostPercent)
            prefs[Keys.BASS_PERCENT] = settings.bassPercent.coerceIn(0, 100)
            prefs[Keys.VIRTUALIZER_PERCENT] = settings.virtualizerPercent.coerceIn(0, 100)
            prefs[Keys.EQ_LEVELS] = settings.eqNormalized.joinToString(",") { "%.3f".format(java.util.Locale.US, it) }
            prefs[Keys.ACTIVE_PRESET] = settings.activePresetId.key
            prefs[Keys.SAFETY_CAP_TOTAL] = settings.safetyCapTotalPercent.coerceIn(120, 200)
            prefs[Keys.WARNING_ACCEPTED] = settings.highBoostWarningAccepted
            prefs[Keys.AUTO_SAFE_HEADPHONES] = settings.autoSafeHeadphones
            prefs[Keys.BACKGROUND_SERVICE] = settings.backgroundServiceEnabled
            prefs[Keys.LANGUAGE] = settings.language.code
            prefs[Keys.THEME_MODE] = settings.themeMode.key
        }
    }
}
