package com.tohavpn.tschetchik.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tohavpn.tschetchik.domain.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tschetchik_settings",
)

/** App-wide settings (reminder time, sound, master switch) in DataStore. */
class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    val settingsFlow: Flow<ReminderSettings> = store.data.map { prefs ->
        ReminderSettings(
            reminderHour = (prefs[KEY_HOUR] ?: ReminderSettings().reminderHour).coerceIn(0, 23),
            reminderMinute = (prefs[KEY_MINUTE] ?: ReminderSettings().reminderMinute).coerceIn(0, 59),
            soundEnabled = prefs[KEY_SOUND] ?: true,
            notificationsEnabled = prefs[KEY_ENABLED] ?: true,
        )
    }

    suspend fun save(settings: ReminderSettings) {
        store.edit { prefs ->
            prefs[KEY_HOUR] = settings.reminderHour.coerceIn(0, 23)
            prefs[KEY_MINUTE] = settings.reminderMinute.coerceIn(0, 59)
            prefs[KEY_SOUND] = settings.soundEnabled
            prefs[KEY_ENABLED] = settings.notificationsEnabled
        }
    }

    companion object {
        private val KEY_HOUR = intPreferencesKey("reminder_hour")
        private val KEY_MINUTE = intPreferencesKey("reminder_minute")
        private val KEY_SOUND = booleanPreferencesKey("sound_enabled")
        private val KEY_ENABLED = booleanPreferencesKey("notifications_enabled")
    }
}
