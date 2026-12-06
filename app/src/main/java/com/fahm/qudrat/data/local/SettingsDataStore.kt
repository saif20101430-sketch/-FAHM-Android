package com.fahm.qudrat.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fahm_settings")

data class UserSettings(
    val darkMode: Boolean = true,
    val useArabicNumerals: Boolean = false,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val dailyGoalQuestions: Int = 10,
    val adminSetupDismissed: Boolean = false
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ARABIC_NUMERALS = booleanPreferencesKey("arabic_numerals")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_GOAL_QUESTIONS = intPreferencesKey("daily_goal_questions")
        val ADMIN_SETUP_DISMISSED = booleanPreferencesKey("admin_setup_dismissed")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            useArabicNumerals = prefs[Keys.ARABIC_NUMERALS] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            dailyGoalQuestions = prefs[Keys.DAILY_GOAL_QUESTIONS] ?: 10,
            adminSetupDismissed = prefs[Keys.ADMIN_SETUP_DISMISSED] ?: false
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setArabicNumerals(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ARABIC_NUMERALS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDailyGoalQuestions(count: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_QUESTIONS] = count }
    }

    suspend fun setAdminSetupDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.ADMIN_SETUP_DISMISSED] = dismissed }
    }
}
