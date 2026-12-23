package com.rootine.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "rootine_settings")

data class AppSettings(
    val themeMode: String = "system", // "system" | "light" | "dark"
    val dynamicColor: Boolean = true,
    val paletteKey: String = "sage", // "sage" | "ocean" | "forest" | "slate" | "amber" | "plum"
    val use24Hour: Boolean = true,
    val languageCode: String = "fr", // "fr" | "en" | "system"
    val defaultSoundName: String = "default", // "default" | "chime" | "silent"
    val defaultVibration: Boolean = true,
    val confirmStop: Boolean = true,
    val saveHistory: Boolean = true,
    val defaultAutoAdvance: Boolean = false,
    val globalRestDaysCsv: String = "", // comma-separated ISO DayOfWeek 1..7
    val headerSurface: String = "code_rain", // "snow" | "maze" | "circuit" | "code_rain" | "still"
    val autoCheckUpdates: Boolean = true
) {
    val globalRestDays: Set<Int>
        get() = globalRestDaysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val PALETTE_KEY = stringPreferencesKey("palette_key")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DEFAULT_SOUND = stringPreferencesKey("default_sound")
        val DEFAULT_VIBRATION = booleanPreferencesKey("default_vibration")
        val CONFIRM_STOP = booleanPreferencesKey("confirm_stop")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val DEFAULT_AUTO_ADVANCE = booleanPreferencesKey("default_auto_advance")
        val GLOBAL_REST_DAYS = stringPreferencesKey("global_rest_days")
        val HEADER_SURFACE = stringPreferencesKey("header_surface")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            paletteKey = prefs[Keys.PALETTE_KEY] ?: "sage",
            use24Hour = prefs[Keys.USE_24_HOUR] ?: true,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "fr",
            defaultSoundName = prefs[Keys.DEFAULT_SOUND] ?: "default",
            defaultVibration = prefs[Keys.DEFAULT_VIBRATION] ?: true,
            confirmStop = prefs[Keys.CONFIRM_STOP] ?: true,
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            defaultAutoAdvance = prefs[Keys.DEFAULT_AUTO_ADVANCE] ?: false,
            globalRestDaysCsv = prefs[Keys.GLOBAL_REST_DAYS] ?: "",
            headerSurface = prefs[Keys.HEADER_SURFACE] ?: "code_rain",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true
        )
    }

    suspend fun getCurrent(): AppSettings = settings.first()

    suspend fun updateThemeMode(mode: String) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun updateDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun updatePaletteKey(key: String) {
        context.settingsDataStore.edit { it[Keys.PALETTE_KEY] = key }
    }

    suspend fun updateUse24Hour(use24: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_24_HOUR] = use24 }
    }

    suspend fun updateLanguageCode(code: String) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun updateDefaultSound(sound: String) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_SOUND] = sound }
    }

    suspend fun updateDefaultVibration(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_VIBRATION] = enabled }
    }

    suspend fun updateConfirmStop(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CONFIRM_STOP] = enabled }
    }

    suspend fun updateSaveHistory(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun updateDefaultAutoAdvance(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_AUTO_ADVANCE] = enabled }
    }

    suspend fun updateGlobalRestDays(days: Set<Int>) {
        context.settingsDataStore.edit {
            it[Keys.GLOBAL_REST_DAYS] = days.sorted().joinToString(",")
        }
    }

    suspend fun updateHeaderSurface(surface: String) {
        context.settingsDataStore.edit { it[Keys.HEADER_SURFACE] = surface }
    }

    suspend fun updateAutoCheckUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun replaceAll(s: AppSettings) {
        context.settingsDataStore.edit {
            it[Keys.THEME_MODE] = s.themeMode
            it[Keys.DYNAMIC_COLOR] = s.dynamicColor
            it[Keys.PALETTE_KEY] = s.paletteKey
            it[Keys.USE_24_HOUR] = s.use24Hour
            it[Keys.LANGUAGE_CODE] = s.languageCode
            it[Keys.DEFAULT_SOUND] = s.defaultSoundName
            it[Keys.DEFAULT_VIBRATION] = s.defaultVibration
            it[Keys.CONFIRM_STOP] = s.confirmStop
            it[Keys.SAVE_HISTORY] = s.saveHistory
            it[Keys.DEFAULT_AUTO_ADVANCE] = s.defaultAutoAdvance
            it[Keys.GLOBAL_REST_DAYS] = s.globalRestDaysCsv
            it[Keys.HEADER_SURFACE] = s.headerSurface
            it[Keys.AUTO_CHECK_UPDATES] = s.autoCheckUpdates
        }
    }
}
