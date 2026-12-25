package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GradeWeights
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nilaisheet_prefs")

data class AppSettings(
    val webAppUrl: String = "",
    val apiToken: String = "",
    val lastSyncedAt: String = "",
    val weights: GradeWeights = GradeWeights(),
) {
    val isConfigured: Boolean get() = webAppUrl.isNotBlank()
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val WEB_APP_URL = stringPreferencesKey("gas_web_app_url")
        val API_TOKEN = stringPreferencesKey("gas_api_token")
        val LAST_SYNCED_AT = stringPreferencesKey("last_synced_at")
        val WEIGHT_TUGAS = intPreferencesKey("weight_tugas")
        val WEIGHT_UTS = intPreferencesKey("weight_uts")
        val WEIGHT_UAS = intPreferencesKey("weight_uas")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            webAppUrl = prefs[Keys.WEB_APP_URL].orEmpty(),
            apiToken = prefs[Keys.API_TOKEN].orEmpty(),
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT].orEmpty(),
            weights = GradeWeights(
                tugas = prefs[Keys.WEIGHT_TUGAS] ?: 30,
                uts = prefs[Keys.WEIGHT_UTS] ?: 30,
                uas = prefs[Keys.WEIGHT_UAS] ?: 40,
            ),
        )
    }

    suspend fun saveConnection(webAppUrl: String, apiToken: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEB_APP_URL] = webAppUrl.trim()
            prefs[Keys.API_TOKEN] = apiToken.trim()
        }
    }

    suspend fun clearConnection() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.WEB_APP_URL)
            prefs.remove(Keys.API_TOKEN)
            prefs.remove(Keys.LAST_SYNCED_AT)
        }
    }

    suspend fun updateLastSynced(timestamp: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }

    suspend fun saveWeights(weights: GradeWeights) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_TUGAS] = weights.tugas
            prefs[Keys.WEIGHT_UTS] = weights.uts
            prefs[Keys.WEIGHT_UAS] = weights.uas
        }
    }
}
