package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reader_prefs")

class LocalPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_STUDENT_ID = longPreferencesKey("active_student_id")
        val SHOW_WORD_NUMBERS = booleanPreferencesKey("show_word_numbers")
        val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
    }

    val activeStudentId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_STUDENT_ID]
    }

    val showWordNumbers: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SHOW_WORD_NUMBERS] ?: true
    }

    val fontSizeSp: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.FONT_SIZE_SP] ?: 24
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
            prefs[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18, 36)
        }
    }
}
