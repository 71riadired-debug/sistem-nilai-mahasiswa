package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GradeSchemaConfig
import com.example.model.GradeWeights
import com.example.model.StorageMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nilaisheet_prefs")

data class AppSettings(
    val storageMode: StorageMode = StorageMode.LOCAL,
    val webAppUrl: String = "",
    val apiToken: String = "",
    val lastSyncedAt: String = "",
    val schema: GradeSchemaConfig = GradeSchemaConfig(),
) {
    val isConfigured: Boolean get() = storageMode == StorageMode.LOCAL || webAppUrl.isNotBlank()
    val isCloudMode: Boolean get() = storageMode == StorageMode.GOOGLE_SHEETS
    val weights: GradeWeights get() = schema.toLegacyWeights()
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val STORAGE_MODE = stringPreferencesKey("storage_mode")
        val WEB_APP_URL = stringPreferencesKey("gas_web_app_url")
        val API_TOKEN = stringPreferencesKey("gas_api_token")
        val LAST_SYNCED_AT = stringPreferencesKey("last_synced_at")

        val LABEL_TUGAS = stringPreferencesKey("schema_label_tugas")
        val WEIGHT_TUGAS = intPreferencesKey("weight_tugas")
        val LABEL_KUIS = stringPreferencesKey("schema_label_kuis")
        val WEIGHT_KUIS = intPreferencesKey("weight_kuis")
        val LABEL_UTS = stringPreferencesKey("schema_label_uts")
        val WEIGHT_UTS = intPreferencesKey("weight_uts")
        val LABEL_UAS = stringPreferencesKey("schema_label_uas")
        val WEIGHT_UAS = intPreferencesKey("weight_uas")

        val MIN_A = intPreferencesKey("schema_min_a")
        val MIN_B = intPreferencesKey("schema_min_b")
        val MIN_C = intPreferencesKey("schema_min_c")
        val MIN_D = intPreferencesKey("schema_min_d")
        val KKM = intPreferencesKey("schema_kkm")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.STORAGE_MODE] ?: StorageMode.LOCAL.name
        val mode = runCatching { StorageMode.valueOf(modeName) }.getOrDefault(StorageMode.LOCAL)
        AppSettings(
            storageMode = mode,
            webAppUrl = prefs[Keys.WEB_APP_URL].orEmpty(),
            apiToken = prefs[Keys.API_TOKEN].orEmpty(),
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT].orEmpty(),
            schema = GradeSchemaConfig(
                labelTugas = prefs[Keys.LABEL_TUGAS]?.ifBlank { null } ?: "Tugas",
                weightTugas = prefs[Keys.WEIGHT_TUGAS] ?: 30,
                labelKuis = prefs[Keys.LABEL_KUIS]?.ifBlank { null } ?: "Kuis / Prak",
                weightKuis = prefs[Keys.WEIGHT_KUIS] ?: 0,
                labelUts = prefs[Keys.LABEL_UTS]?.ifBlank { null } ?: "UTS",
                weightUts = prefs[Keys.WEIGHT_UTS] ?: 30,
                labelUas = prefs[Keys.LABEL_UAS]?.ifBlank { null } ?: "UAS",
                weightUas = prefs[Keys.WEIGHT_UAS] ?: 40,
                minA = prefs[Keys.MIN_A] ?: 85,
                minB = prefs[Keys.MIN_B] ?: 70,
                minC = prefs[Keys.MIN_C] ?: 60,
                minD = prefs[Keys.MIN_D] ?: 50,
                kkm = prefs[Keys.KKM] ?: 60,
            ),
        )
    }

    suspend fun setStorageMode(mode: StorageMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STORAGE_MODE] = mode.name
        }
    }

    suspend fun saveConnection(webAppUrl: String, apiToken: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STORAGE_MODE] = StorageMode.GOOGLE_SHEETS.name
            prefs[Keys.WEB_APP_URL] = webAppUrl.trim()
            prefs[Keys.API_TOKEN] = apiToken.trim()
        }
    }

    suspend fun clearConnection() {
        context.dataStore.edit { prefs ->
            prefs[Keys.STORAGE_MODE] = StorageMode.LOCAL.name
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

    suspend fun saveSchema(schema: GradeSchemaConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LABEL_TUGAS] = schema.labelTugas.trim().ifBlank { "Tugas" }
            prefs[Keys.WEIGHT_TUGAS] = schema.weightTugas
            prefs[Keys.LABEL_KUIS] = schema.labelKuis.trim().ifBlank { "Kuis / Prak" }
            prefs[Keys.WEIGHT_KUIS] = schema.weightKuis
            prefs[Keys.LABEL_UTS] = schema.labelUts.trim().ifBlank { "UTS" }
            prefs[Keys.WEIGHT_UTS] = schema.weightUts
            prefs[Keys.LABEL_UAS] = schema.labelUas.trim().ifBlank { "UAS" }
            prefs[Keys.WEIGHT_UAS] = schema.weightUas
            prefs[Keys.MIN_A] = schema.minA
            prefs[Keys.MIN_B] = schema.minB
            prefs[Keys.MIN_C] = schema.minC
            prefs[Keys.MIN_D] = schema.minD
            prefs[Keys.KKM] = schema.kkm
        }
    }
}
