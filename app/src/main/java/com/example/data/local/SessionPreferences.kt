package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "taran_session")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val LOCAL_USER_ID = intPreferencesKey("local_user_id")
        val USE_REMOTE_API = booleanPreferencesKey("use_remote_api")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
    }

    val useRemoteApiFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.USE_REMOTE_API] ?: false
    }

    val apiBaseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.API_BASE_URL] ?: BuildConfig.API_BASE_URL
    }

    suspend fun getAuthToken(): String? = context.dataStore.data.first()[Keys.AUTH_TOKEN]

    suspend fun setAuthToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token == null) prefs.remove(Keys.AUTH_TOKEN) else prefs[Keys.AUTH_TOKEN] = token
        }
    }

    suspend fun getLocalUserId(): Int? = context.dataStore.data.first()[Keys.LOCAL_USER_ID]

    suspend fun setLocalUserId(userId: Int?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.LOCAL_USER_ID) else prefs[Keys.LOCAL_USER_ID] = userId
        }
    }

    suspend fun isRemoteApiEnabled(): Boolean = context.dataStore.data.first()[Keys.USE_REMOTE_API] ?: false

    suspend fun setRemoteApiEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_REMOTE_API] = enabled
        }
    }

    suspend fun getApiBaseUrl(): String =
        context.dataStore.data.first()[Keys.API_BASE_URL] ?: BuildConfig.API_BASE_URL

    suspend fun setApiBaseUrl(url: String) {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.startsWith("https://")) {
            context.dataStore.edit { prefs ->
                prefs[Keys.API_BASE_URL] = trimmed
            }
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.LOCAL_USER_ID)
        }
    }
}
