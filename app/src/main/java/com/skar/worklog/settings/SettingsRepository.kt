package com.skar.worklog.settings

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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TimeFormat { SYSTEM, H24, H12 }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val showSeconds: Boolean = false,
    /** A [java.time.format.DateTimeFormatter] pattern, or [DatePatterns.SYSTEM]. */
    val datePattern: String = DatePatterns.DEFAULT,
    val relativeDates: Boolean = true,
    val includeLocationByDefault: Boolean = false,
)

object DatePatterns {
    const val SYSTEM = "@system"
    const val DEFAULT = "EEE, d MMM yyyy"
    val presets = listOf(
        SYSTEM,
        "EEE, d MMM yyyy",
        "EEEE, d MMMM yyyy",
        "EEE d.M.yyyy",
        "dd.MM.yyyy",
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "MM/dd/yyyy",
        "EEE, MMM d, yyyy",
    )
}

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.settingsDataStore)

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val SECONDS = booleanPreferencesKey("show_seconds")
        val DATE_PATTERN = stringPreferencesKey("date_pattern")
        val RELATIVE = booleanPreferencesKey("relative_dates")
        val LOCATION_DEFAULT = booleanPreferencesKey("include_location_default")
    }

    val settings: Flow<AppSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val d = AppSettings()
            AppSettings(
                themeMode = p[Keys.THEME].toEnum(d.themeMode),
                dynamicColor = p[Keys.DYNAMIC] ?: d.dynamicColor,
                timeFormat = p[Keys.TIME_FORMAT].toEnum(d.timeFormat),
                showSeconds = p[Keys.SECONDS] ?: d.showSeconds,
                datePattern = p[Keys.DATE_PATTERN] ?: d.datePattern,
                relativeDates = p[Keys.RELATIVE] ?: d.relativeDates,
                includeLocationByDefault = p[Keys.LOCATION_DEFAULT] ?: d.includeLocationByDefault,
            )
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(value: ThemeMode) = store.edit { it[Keys.THEME] = value.name }
    suspend fun setDynamicColor(value: Boolean) = store.edit { it[Keys.DYNAMIC] = value }
    suspend fun setTimeFormat(value: TimeFormat) = store.edit { it[Keys.TIME_FORMAT] = value.name }
    suspend fun setShowSeconds(value: Boolean) = store.edit { it[Keys.SECONDS] = value }
    suspend fun setDatePattern(value: String) = store.edit { it[Keys.DATE_PATTERN] = value }
    suspend fun setRelativeDates(value: Boolean) = store.edit { it[Keys.RELATIVE] = value }
    suspend fun setIncludeLocationByDefault(value: Boolean) = store.edit { it[Keys.LOCATION_DEFAULT] = value }
}

private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
