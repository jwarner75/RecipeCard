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
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "recipecard_settings"
)

data class SavedBakingTimer(
    val id: String,
    val name: String,
    val durationSeconds: Int
)

object SavedBakingTimerCodec {
    fun encode(timers: List<SavedBakingTimer>): String {
        val array = JSONArray()
        timers.forEach { timer ->
            array.put(
                JSONObject().apply {
                    put("id", timer.id)
                    put("name", timer.name)
                    put("durationSeconds", timer.durationSeconds)
                }
            )
        }
        return array.toString()
    }

    fun decode(rawJson: String?): List<SavedBakingTimer> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    val seconds = obj.optInt("durationSeconds", 0)
                    if (id.isNotEmpty() && name.isNotEmpty() && seconds > 0) {
                        add(SavedBakingTimer(id = id, name = name, durationSeconds = seconds))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

enum class RecipeSortOrder(
    val label: String,
    val shortLabel: String
) {
    ASCENDING(
        label = "Ascending (A–Z)",
        shortLabel = "A–Z"
    ),
    DESCENDING(
        label = "Descending (Z–A)",
        shortLabel = "Z–A"
    );

    fun toggled(): RecipeSortOrder = when (this) {
        ASCENDING -> DESCENDING
        DESCENDING -> ASCENDING
    }

    companion object {
        fun fromStored(value: String?): RecipeSortOrder =
            entries.firstOrNull { it.name == value } ?: ASCENDING
    }
}

enum class RecipeViewMode(
    val label: String
) {
    LIST("List"),
    DETAILED_LIST("Detailed list"),
    SMALL_ICON("Small icons"),
    MEDIUM_ICON("Medium icons"),
    LARGE_ICON("Large icons");

    companion object {
        fun fromStored(value: String?): RecipeViewMode =
            entries.firstOrNull { it.name == value } ?: DETAILED_LIST
    }
}

data class AppSettings(
    val autoRotateEnabled: Boolean = true,
    val bakingTimerEnabled: Boolean = false,
    val unitConverterEnabled: Boolean = false,
    val sortOrder: RecipeSortOrder = RecipeSortOrder.ASCENDING,
    val viewMode: RecipeViewMode = RecipeViewMode.DETAILED_LIST,
    val savedTimers: List<SavedBakingTimer> = emptyList()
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
                sortOrder = RecipeSortOrder.fromStored(prefs[KEY_SORT_ORDER]),
                viewMode = RecipeViewMode.fromStored(prefs[KEY_VIEW_MODE]),
                savedTimers = SavedBakingTimerCodec.decode(prefs[KEY_SAVED_TIMERS])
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

    suspend fun setSortOrder(order: RecipeSortOrder) {
        dataStore.edit { prefs ->
            prefs[KEY_SORT_ORDER] = order.name
        }
    }

    suspend fun setViewMode(mode: RecipeViewMode) {
        dataStore.edit { prefs ->
            prefs[KEY_VIEW_MODE] = mode.name
        }
    }

    suspend fun addSavedTimer(timer: SavedBakingTimer) {
        dataStore.edit { prefs ->
            val existing = SavedBakingTimerCodec.decode(prefs[KEY_SAVED_TIMERS])
            val updated = (existing.filterNot { it.id == timer.id } + timer)
            prefs[KEY_SAVED_TIMERS] = SavedBakingTimerCodec.encode(updated)
        }
    }

    suspend fun deleteSavedTimer(id: String) {
        dataStore.edit { prefs ->
            val existing = SavedBakingTimerCodec.decode(prefs[KEY_SAVED_TIMERS])
            val updated = existing.filterNot { it.id == id }
            prefs[KEY_SAVED_TIMERS] = SavedBakingTimerCodec.encode(updated)
        }
    }

    private companion object {
        val KEY_AUTO_ROTATE_ENABLED = booleanPreferencesKey("auto_rotate_enabled")
        val KEY_BAKING_TIMER_ENABLED = booleanPreferencesKey("baking_timer_enabled")
        val KEY_UNIT_CONVERTER_ENABLED = booleanPreferencesKey("unit_converter_enabled")
        val KEY_LEGACY_ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val KEY_SORT_ORDER = stringPreferencesKey("sort_order")
        val KEY_VIEW_MODE = stringPreferencesKey("view_mode")
        val KEY_SAVED_TIMERS = stringPreferencesKey("saved_baking_timers")
    }
}
