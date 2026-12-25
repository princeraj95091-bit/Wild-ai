package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PersonaId
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wildDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wild_ai_prefs"
)

data class UserPreferences(
    val displayName: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultPersona: PersonaId = PersonaId.COMPANION,
    val autoSpeakReplies: Boolean = false,
    val speechRate: Float = 1.0f
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_PERSONA = stringPreferencesKey("default_persona")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
    }

    val preferencesFlow: Flow<UserPreferences> = context.wildDataStore.data.map { prefs ->
        UserPreferences(
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            themeMode = ThemeMode.entries.firstOrNull {
                it.name == prefs[Keys.THEME_MODE]
            } ?: ThemeMode.DARK,
            defaultPersona = PersonaId.fromId(prefs[Keys.DEFAULT_PERSONA]),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f)
        )
    }

    suspend fun setDisplayName(name: String) {
        context.wildDataStore.edit { it[Keys.DISPLAY_NAME] = name.trim().take(40) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.wildDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultPersona(personaId: PersonaId) {
        context.wildDataStore.edit { it[Keys.DEFAULT_PERSONA] = personaId.name }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        context.wildDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.wildDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }
}
