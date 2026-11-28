package com.arrowkiller.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arrowkiller.ads.AdConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "arrow_killer_prefs")

class GamePreferences(private val context: Context) {
    companion object {
        private val KEY_LEVEL = intPreferencesKey("current_level")
        private val KEY_HINTS = intPreferencesKey("hints_v2")
        private val KEY_IQ = intPreferencesKey("iq_score")
        private val KEY_STARS = intPreferencesKey("total_stars")
        private val KEY_STREAK = intPreferencesKey("streak")
        private val KEY_THEME = stringPreferencesKey("theme")
        private val KEY_ARROW_STYLE = stringPreferencesKey("arrow_style")
        private val KEY_SOUND = booleanPreferencesKey("sound_enabled")
        private val KEY_HAPTIC = booleanPreferencesKey("haptic_enabled")
        private val KEY_3D_MODE = booleanPreferencesKey("is_3d_mode")
        private val KEY_DAILY_DAY = intPreferencesKey("daily_day")
        private val KEY_LAST_DAILY_TS = longPreferencesKey("last_daily_ts")
    }

    val currentLevel: Flow<Int> = context.dataStore.data.map { it[KEY_LEVEL] ?: 1 }
    val hints: Flow<Int> = context.dataStore.data.map { it[KEY_HINTS] ?: AdConfig.FREE_HINTS }
    val iqScore: Flow<Int> = context.dataStore.data.map { it[KEY_IQ] ?: 100 }
    val totalStars: Flow<Int> = context.dataStore.data.map { it[KEY_STARS] ?: 0 }
    val streak: Flow<Int> = context.dataStore.data.map { it[KEY_STREAK] ?: 1 }
    val currentTheme: Flow<String> = context.dataStore.data.map { it[KEY_THEME] ?: "Sky Paper" }
    val arrowStyle: Flow<String> = context.dataStore.data.map { it[KEY_ARROW_STYLE] ?: "Colorful" }
    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_SOUND] ?: true }
    val hapticEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_HAPTIC] ?: true }
    val is3DMode: Flow<Boolean> = context.dataStore.data.map { it[KEY_3D_MODE] ?: true }
    val dailyDay: Flow<Int> = context.dataStore.data.map { it[KEY_DAILY_DAY] ?: 0 }
    val lastDailyTimestamp: Flow<Long> = context.dataStore.data.map { it[KEY_LAST_DAILY_TS] ?: 0L }

    suspend fun saveLevel(level: Int) {
        context.dataStore.edit { it[KEY_LEVEL] = level }
    }

    suspend fun saveHints(hints: Int) {
        context.dataStore.edit { it[KEY_HINTS] = hints }
    }

    suspend fun saveIq(iq: Int) {
        context.dataStore.edit { it[KEY_IQ] = iq }
    }

    suspend fun addStars(earned: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STARS] = (prefs[KEY_STARS] ?: 0) + earned
        }
    }

    suspend fun saveStreak(streak: Int) {
        context.dataStore.edit { it[KEY_STREAK] = streak }
    }

    suspend fun saveTheme(theme: String) {
        context.dataStore.edit { it[KEY_THEME] = theme }
    }

    suspend fun saveArrowStyle(style: String) {
        context.dataStore.edit { it[KEY_ARROW_STYLE] = style }
    }

    suspend fun saveSound(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SOUND] = enabled }
    }

    suspend fun saveHaptic(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC] = enabled }
    }

    suspend fun save3DMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_3D_MODE] = enabled }
    }

    suspend fun claimDailyReward(newDay: Int, bonusHints: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DAILY_DAY] = newDay
            prefs[KEY_LAST_DAILY_TS] = System.currentTimeMillis()
            prefs[KEY_HINTS] = (prefs[KEY_HINTS] ?: AdConfig.FREE_HINTS) + bonusHints
        }
    }
}
