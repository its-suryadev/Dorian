package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sargamDataStore by preferencesDataStore(name = "sargam_settings")

class SettingsStore(private val context: Context) {

    val apiBaseUrl: Flow<String> = context.sargamDataStore.data.map { prefs ->
        prefs[KEY_API_BASE_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_API_BASE_URL
    }

    suspend fun setApiBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        context.sargamDataStore.edit { prefs ->
            prefs[KEY_API_BASE_URL] = normalized
        }
    }

    suspend fun resetApiBaseUrl() {
        context.sargamDataStore.edit { prefs ->
            prefs[KEY_API_BASE_URL] = DEFAULT_API_BASE_URL
        }
    }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://saavnx.vercel.app"
        private val KEY_API_BASE_URL = stringPreferencesKey("api_base_url")

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return DEFAULT_API_BASE_URL
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
