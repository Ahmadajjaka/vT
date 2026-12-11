package com.noorwarahma.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noor_tv_prefs")

data class QuickPrefs(
    val languageCode: String = "ar",
    val lastFocusKey: String = "hero_next_prayer",
    val fontScale: Float = 1.0f,
    val nightMode: Boolean = false,
    val lastAudioSurah: Int = 1,
    val lastAudioPosMs: Long = 0L
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val LAST_FOCUS = stringPreferencesKey("last_focus_key")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val NIGHT_MODE = booleanPreferencesKey("night_mode")
        val LAST_AUDIO_SURAH = intPreferencesKey("last_audio_surah")
        val LAST_AUDIO_POS = longPreferencesKey("last_audio_pos_ms")
    }

    val prefsFlow: Flow<QuickPrefs> = context.dataStore.data.map { prefs ->
        QuickPrefs(
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            lastFocusKey = prefs[Keys.LAST_FOCUS] ?: "hero_next_prayer",
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            nightMode = prefs[Keys.NIGHT_MODE] ?: false,
            lastAudioSurah = prefs[Keys.LAST_AUDIO_SURAH] ?: 1,
            lastAudioPosMs = prefs[Keys.LAST_AUDIO_POS] ?: 0L
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setLastFocusKey(key: String) {
        context.dataStore.edit { it[Keys.LAST_FOCUS] = key }
    }

    suspend fun saveAudioProgress(surah: Int, posMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_AUDIO_SURAH] = surah
            it[Keys.LAST_AUDIO_POS] = posMs
        }
    }
}
