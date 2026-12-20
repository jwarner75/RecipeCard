package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "recipecard_settings"
)

enum class RecipeUnitPreference(
    val label: String,
    val subtitle: String
) {
    ORIGINAL(
        label = "Original",
        subtitle = "Keep units as written in each recipe"
    ),
    US_CUSTOMARY(
        label = "US (cups / tbsp / oz)",
        subtitle = "Display measurements in US customary units"
    ),
    METRIC(
        label = "Metric (ml / g)",
        subtitle = "Display measurements in milliliters & grams"
    );

    companion object {
        fun fromStored(value: String?): RecipeUnitPreference =
            entries.firstOrNull { it.name == value } ?: ORIGINAL
    }
}

data class AppSettings(
    val autoRotateEnabled: Boolean = true,
    val bakingTimerEnabled: Boolean = false,
    val unitConverterEnabled: Boolean = false,
    val unitPreference: RecipeUnitPreference = RecipeUnitPreference.ORIGINAL
)

class AppSettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val autoRotate = prefs[KEY_AUTO_ROTATE_ENABLED]
                ?: (prefs[KEY_LEGACY_ORIENTATION_MODE] != "LANDSCAPE_OFF")
            AppSettings(
                autoRotateEnabled = autoRotate,
                bakingTimerEnabled = prefs[KEY_BAKING_TIMER_ENABLED] ?: false,
                unitConverterEnabled = prefs[KEY_UNIT_CONVERTER_ENABLED] ?: false,
                unitPreference = RecipeUnitPreference.fromStored(prefs[KEY_UNIT_PREFERENCE])
            )
        }

    suspend fun setAutoRotateEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_ROTATE_ENABLED] = enabled
        }
    }

    suspend fun setBakingTimerEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BAKING_TIMER_ENABLED] = enabled
        }
    }

    suspend fun setUnitConverterEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_UNIT_CONVERTER_ENABLED] = enabled
        }
    }

    suspend fun setUnitPreference(preference: RecipeUnitPreference) {
        dataStore.edit { prefs ->
            prefs[KEY_UNIT_PREFERENCE] = preference.name
        }
    }

    private companion object {
        val KEY_AUTO_ROTATE_ENABLED = booleanPreferencesKey("auto_rotate_enabled")
        val KEY_BAKING_TIMER_ENABLED = booleanPreferencesKey("baking_timer_enabled")
        val KEY_UNIT_CONVERTER_ENABLED = booleanPreferencesKey("unit_converter_enabled")
        val KEY_LEGACY_ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val KEY_UNIT_PREFERENCE = stringPreferencesKey("unit_preference")
    }
}
