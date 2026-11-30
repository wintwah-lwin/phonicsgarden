package com.example.phonicsgarden.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class AppSettings(
    val soundEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    /** Minutes of play per day before the app suggests a break. 0 means no limit. */
    val dailyLimitMinutes: Int = 0,
    val darkModeEnabled: Boolean = false,
    /** Off until a grown-up turns it on: flashcards ask Datamuse for words that end the same way. */
    val wordFamiliesEnabled: Boolean = false
)

private val Context.dataStore by preferencesDataStore(name = "settings")

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setReducedMotion(enabled: Boolean)
    suspend fun setDailyLimitMinutes(minutes: Int)
    suspend fun setDarkModeEnabled(enabled: Boolean)
    suspend fun setWordFamiliesEnabled(enabled: Boolean)
}

/** Stores parent/teacher preferences on the device using Preferences DataStore. */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DAILY_LIMIT = intPreferencesKey("daily_limit_minutes")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val WORD_FAMILIES = booleanPreferencesKey("word_families_enabled")
    }

    override val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            dailyLimitMinutes = prefs[Keys.DAILY_LIMIT] ?: 0,
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            wordFamiliesEnabled = prefs[Keys.WORD_FAMILIES] ?: false
        )
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND] = enabled }
    }

    override suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    override suspend fun setDailyLimitMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_LIMIT] = minutes }
    }

    override suspend fun setDarkModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    override suspend fun setWordFamiliesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WORD_FAMILIES] = enabled }
    }
}
