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
        val BALLOON_CATEGORY = stringPreferencesKey("balloon_category")
        val BALLOON_SPEED = stringPreferencesKey("balloon_speed")
        val BALLOON_DURATION = intPreferencesKey("balloon_duration")
        val BALLOON_DIFFICULTY = stringPreferencesKey("balloon_difficulty")
        val BALLOON_LEVEL = stringPreferencesKey("balloon_level")
        val BALLOON_FONT_STYLE = stringPreferencesKey("balloon_font_style")
        val BALLOON_FONT_SIZE = intPreferencesKey("balloon_font_size")
        val ASSESSMENT_ACCURACY_MODE = stringPreferencesKey("assessment_accuracy_mode")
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

    val balloonCategory: Flow<String> = context.dataStore.data.map { it[Keys.BALLOON_CATEGORY] ?: "ALL" }
    val balloonSpeed: Flow<String> = context.dataStore.data.map { it[Keys.BALLOON_SPEED] ?: "MEDIUM" }
    val balloonDuration: Flow<Int> = context.dataStore.data.map { it[Keys.BALLOON_DURATION] ?: 60 }
    val balloonDifficulty: Flow<String> = context.dataStore.data.map { it[Keys.BALLOON_DIFFICULTY] ?: "BALANCED" }
    val balloonLevel: Flow<String> = context.dataStore.data.map { it[Keys.BALLOON_LEVEL] ?: "BEGINNER" }
    val balloonFontStyle: Flow<String> = context.dataStore.data.map { it[Keys.BALLOON_FONT_STYLE] ?: "AMIRI" }
    val balloonFontSize: Flow<Int> = context.dataStore.data.map { it[Keys.BALLOON_FONT_SIZE] ?: 26 }
    val assessmentAccuracyMode: Flow<String> = context.dataStore.data.map { it[Keys.ASSESSMENT_ACCURACY_MODE] ?: "HIGH" }

    suspend fun setBalloonCategory(value: String) {
        require(value in setOf("ALL", "DUAL_FORM", "SHADDAH_TANWEEN", "CHALLENGE_WORDS"))
        context.dataStore.edit { it[Keys.BALLOON_CATEGORY] = value }
    }

    suspend fun setBalloonSpeed(value: String) {
        require(value in setOf("SLOW", "MEDIUM", "FAST"))
        context.dataStore.edit { it[Keys.BALLOON_SPEED] = value }
    }

    suspend fun setBalloonDuration(value: Int) {
        require(value in setOf(30, 60, 120))
        context.dataStore.edit { it[Keys.BALLOON_DURATION] = value }
    }

    suspend fun setBalloonDifficulty(value: String) {
        require(value in setOf("RELAXED", "BALANCED", "CHALLENGE"))
        context.dataStore.edit { it[Keys.BALLOON_DIFFICULTY] = value }
    }

    suspend fun setBalloonLevel(value: String) {
        require(value in setOf("BEGINNER", "INTERMEDIATE", "ADVANCED"))
        context.dataStore.edit { it[Keys.BALLOON_LEVEL] = value }
    }

    suspend fun setBalloonFontStyle(value: String) {
        require(value in setOf("AMIRI", "SYSTEM"))
        context.dataStore.edit { it[Keys.BALLOON_FONT_STYLE] = value }
    }

    suspend fun setAssessmentAccuracyMode(value: String) {
        require(value in setOf("HIGH", "BASE_WORDS_ONLY"))
        context.dataStore.edit { it[Keys.ASSESSMENT_ACCURACY_MODE] = value }
    }

    suspend fun setBalloonFontSize(value: Int) {
        context.dataStore.edit { it[Keys.BALLOON_FONT_SIZE] = value.coerceIn(22, 36) }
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
