package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_prefs")

class LocalPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_STUDENT_ID = longPreferencesKey("active_student_id")
        val SHOW_WORD_NUMBERS = booleanPreferencesKey("show_word_numbers")
        val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
        val DEFAULT_DURATION_SECONDS = intPreferencesKey("default_duration_seconds")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val PREFER_OFFLINE_SPEECH = booleanPreferencesKey("prefer_offline_speech")
        val LIVE_COLORING_ENABLED = booleanPreferencesKey("live_coloring_enabled")
    }

    val activeStudentId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_STUDENT_ID]
    }

    val showWordNumbers: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SHOW_WORD_NUMBERS] ?: true
    }

    val fontSizeSp: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.FONT_SIZE_SP] ?: 26
    }

    val defaultDurationSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_DURATION_SECONDS] ?: 60
    }

    val engineMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ENGINE_MODE] ?: "AUTO_SPEECH"
    }

    val preferOfflineSpeech: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PREFER_OFFLINE_SPEECH] ?: true
    }

    val liveColoringEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.LIVE_COLORING_ENABLED] ?: true
    }

    suspend fun setDefaultDurationSeconds(seconds: Int) {
        require(seconds in setOf(0, 60, 120, 180))
        context.dataStore.edit { prefs -> prefs[Keys.DEFAULT_DURATION_SECONDS] = seconds }
    }

    suspend fun setEngineMode(mode: String) {
        require(mode in setOf("AUTO_SPEECH", "AUDIO_RECORD_ONLY"))
        context.dataStore.edit { prefs -> prefs[Keys.ENGINE_MODE] = mode }
    }

    suspend fun setPreferOfflineSpeech(preferOffline: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.PREFER_OFFLINE_SPEECH] = preferOffline }
    }

    suspend fun setLiveColoringEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.LIVE_COLORING_ENABLED] = enabled }
    }

    suspend fun setActiveStudentId(studentId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_STUDENT_ID] = studentId
        }
    }

    suspend fun setShowWordNumbers(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_WORD_NUMBERS] = show
        }
    }

    suspend fun setFontSizeSp(sizeSp: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(20, 38)
        }
    }
}
