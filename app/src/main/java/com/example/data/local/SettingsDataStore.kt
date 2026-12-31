package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.driveFolioPrefs: DataStore<Preferences> by preferencesDataStore(
    name = "drivefolio_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val CUSTOM_API_KEY = stringPreferencesKey("custom_drive_api_key")
        val DEFAULT_OAUTH_TOKEN = stringPreferencesKey("default_drive_oauth_token")
        val HAS_SEEDED_SAMPLES = booleanPreferencesKey("has_seeded_samples")
    }

    val customApiKeyFlow: Flow<String> = context.driveFolioPrefs.data.map { prefs ->
        prefs[Keys.CUSTOM_API_KEY].orEmpty()
    }

    val defaultOauthTokenFlow: Flow<String> = context.driveFolioPrefs.data.map { prefs ->
        prefs[Keys.DEFAULT_OAUTH_TOKEN].orEmpty()
    }

    suspend fun getCustomApiKey(): String = customApiKeyFlow.first()

    suspend fun getDefaultOauthToken(): String = defaultOauthTokenFlow.first()

    suspend fun saveCustomApiKey(apiKey: String) {
        context.driveFolioPrefs.edit { prefs ->
            val clean = apiKey.trim()
            if (clean.isEmpty()) {
                prefs.remove(Keys.CUSTOM_API_KEY)
            } else {
                prefs[Keys.CUSTOM_API_KEY] = clean
            }
        }
    }

    suspend fun saveDefaultOauthToken(token: String) {
        context.driveFolioPrefs.edit { prefs ->
            val clean = token.trim().removePrefix("Bearer ").trim()
            if (clean.isEmpty()) {
                prefs.remove(Keys.DEFAULT_OAUTH_TOKEN)
            } else {
                prefs[Keys.DEFAULT_OAUTH_TOKEN] = clean
            }
        }
    }

    suspend fun hasSeededSamples(): Boolean =
        context.driveFolioPrefs.data.first()[Keys.HAS_SEEDED_SAMPLES] ?: false

    suspend fun markSamplesSeeded(seeded: Boolean) {
        context.driveFolioPrefs.edit { prefs ->
            prefs[Keys.HAS_SEEDED_SAMPLES] = seeded
        }
    }
}
