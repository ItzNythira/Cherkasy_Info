package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "svitlo_settings_prefs"
)

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = false,
    val notifyLeadMinutes: Int = 15,
    val notifiedEventKeys: Set<String> = emptySet()
)

class SettingsRepository(private val context: Context) {

    companion object {
        const val DEFAULT_LEAD_MINUTES = 15
        const val MIN_CUSTOM_LEAD_MINUTES = 1
        const val MAX_CUSTOM_LEAD_MINUTES = 120
        private const val MAX_STORED_NOTIFIED_KEYS = 60

        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val KEY_NOTIFY_LEAD_MINUTES = intPreferencesKey("notify_lead_minutes")
        private val KEY_NOTIFIED_EVENT_KEYS = stringSetPreferencesKey("notified_event_keys")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val rawTheme = prefs[KEY_THEME_MODE]
        val themeMode = runCatching {
            if (rawTheme != null) AppThemeMode.valueOf(rawTheme) else AppThemeMode.SYSTEM
        }.getOrDefault(AppThemeMode.SYSTEM)

        val notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: false
        val leadMinutes = (prefs[KEY_NOTIFY_LEAD_MINUTES] ?: DEFAULT_LEAD_MINUTES)
            .coerceIn(MIN_CUSTOM_LEAD_MINUTES, MAX_CUSTOM_LEAD_MINUTES)
        val notifiedKeys = prefs[KEY_NOTIFIED_EVENT_KEYS] ?: emptySet()

        AppSettings(
            themeMode = themeMode,
            notificationsEnabled = notificationsEnabled,
            notifyLeadMinutes = leadMinutes,
            notifiedEventKeys = notifiedKeys
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setNotifyLeadMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(MIN_CUSTOM_LEAD_MINUTES, MAX_CUSTOM_LEAD_MINUTES)
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_NOTIFY_LEAD_MINUTES] = clamped
        }
    }

    suspend fun markEventsNotified(newKeys: Collection<String>) {
        if (newKeys.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[KEY_NOTIFIED_EVENT_KEYS].orEmpty()
            val combined = (current + newKeys).toList()
            val trimmed = if (combined.size > MAX_STORED_NOTIFIED_KEYS) {
                combined.takeLast(MAX_STORED_NOTIFIED_KEYS).toSet()
            } else {
                combined.toSet()
            }
            prefs[KEY_NOTIFIED_EVENT_KEYS] = trimmed
        }
    }

    suspend fun resetUserPreferences() {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = AppThemeMode.SYSTEM.name
            prefs[KEY_NOTIFICATIONS_ENABLED] = false
            prefs[KEY_NOTIFY_LEAD_MINUTES] = DEFAULT_LEAD_MINUTES
            // Intentionally keep KEY_NOTIFIED_EVENT_KEYS intact so old notifications never re-trigger
        }
    }
}
