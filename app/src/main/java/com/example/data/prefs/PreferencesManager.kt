package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "procut_settings")

data class AppSettings(
    val language: AppLanguage = AppLanguage.AR,
    val autoSaveEnabled: Boolean = true,
    val defaultFps: Int = 30
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: "ar"
        AppSettings(
            language = if (langCode == "en") AppLanguage.EN else AppLanguage.AR,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = if (language == AppLanguage.EN) "en" else "ar"
        }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE] = enabled
        }
    }

    suspend fun setDefaultFps(fps: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_FPS] = fps
        }
    }
}
