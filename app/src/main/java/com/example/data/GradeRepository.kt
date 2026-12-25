package com.example.data

import com.example.data.gas.GasResult
import com.example.data.gas.GoogleSheetsApiClient
import com.example.data.local.AppPreferences
import com.example.data.local.AppSettings
import com.example.data.local.CachedGradeEntity
import com.example.data.local.GradeCacheDao
import com.example.model.AuthSession
import com.example.model.GradeWeights
import com.example.model.StudentGrade
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GradeRepository(
    private val apiClient: GoogleSheetsApiClient,
    private val cacheDao: GradeCacheDao,
    private val preferences: AppPreferences,
) {
    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow

    val cachedGradesFlow: Flow<List<StudentGrade>> = cacheDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    fun isValidGasUrl(url: String): Boolean = apiClient.isValidGasUrl(url)

    suspend fun checkAuthStatus(webAppUrl: String, apiToken: String): GasResult<Boolean> {
        return apiClient.fetchAuthStatus(webAppUrl, apiToken)
    }

    suspend fun testAndSaveConnection(
        webAppUrl: String,
        apiToken: String,
    ): GasResult<Boolean> {
        val cleanUrl = webAppUrl.trim()
        val cleanToken = apiToken.trim()
        if (!apiClient.isValidGasUrl(cleanUrl)) {
            return GasResult.Error("URL harus diawali https://script.google.com/macros/s/ dan berakhiran /exec")
        }
        return when (val result = apiClient.fetchAuthStatus(cleanUrl, cleanToken)) {
            is GasResult.Success -> {
                preferences.saveConnection(cleanUrl, cleanToken)
                GasResult.Success(
                    data = result.data,
                    message = if (result.data) {
                        "Terhubung! Akun Admin sudah aktif, silakan login."
                    } else {
                        "Terhubung! Belum ada Admin — silakan buat akun Admin pertama di layar Login."
                    },
                )
            }
            is GasResult.Error -> result
        }
    }

    suspend fun setupFirstAdmin(
        settings: AppSettings,
        username: String,
        nama: String,
        password: String,
    ): GasResult<AuthSession> {
        return apiClient.setupFirstAdmin(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            username = username,
            nama = nama,
            password = password,
        )
    }

    suspend fun login(
        settings: AppSettings,
        role: UserRole,
        username: String,
        password: String,
    ): GasResult<AuthSession> {
        return apiClient.login(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            role = role,
            username = username,
            password = password,
        )
    }

    suspend fun logout(settings: AppSettings, sessionToken: String) {
        apiClient.logout(settings.webAppUrl, settings.apiToken, sessionToken)
        cacheDao.clearAll()
    }

    suspend fun upsertStudentAccount(
        settings: AppSettings,
        sessionToken: String,
        nim: String,
        nama: String,
        password: String,
    ): GasResult<Unit> {
        return apiClient.upsertStudentAccount(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = sessionToken,
            nim = nim,
            nama = nama,
            password = password,
        )
    }

    suspend fun syncFromSheets(
        webAppUrl: String,
        apiToken: String,
        session: AuthSession,
    ): GasResult<List<StudentGrade>> {
        val isStudent = session.role == UserRole.STUDENT
        return when (val result = apiClient.fetchGrades(webAppUrl, apiToken, session.sessionToken, studentOnly = isStudent)) {
            is GasResult.Success -> {
                val records = result.data.first
                cacheDao.replaceAll(records.map { CachedGradeEntity.fromDomain(it) })
                preferences.updateLastSynced(formatCurrentTimestamp())
                GasResult.Success(records, result.message)
            }
            is GasResult.Error -> result
        }
    }

    suspend fun disconnect() {
        preferences.clearConnection()
        cacheDao.clearAll()
    }

    suspend fun saveWeights(weights: GradeWeights) {
        preferences.saveWeights(weights)
    }

    suspend fun addGrade(
        settings: AppSettings,
        sessionToken: String,
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        uts: Double,
        uas: Double,
    ): GasResult<StudentGrade> {
        val result = apiClient.createGrade(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = sessionToken,
            nim = nim,
            nama = nama,
            mataKuliah = mataKuliah,
            semester = semester,
            tugas = tugas,
            uts = uts,
            uas = uas,
            weights = settings.weights,
        )
        if (result is GasResult.Success) {
            cacheDao.insertAll(listOf(CachedGradeEntity.fromDomain(result.data)))
            preferences.updateLastSynced(formatCurrentTimestamp())
        }
        return result
    }

    suspend fun updateGrade(
        settings: AppSettings,
        sessionToken: String,
        id: String,
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        uts: Double,
        uas: Double,
    ): GasResult<StudentGrade> {
        val result = apiClient.updateGrade(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = sessionToken,
            id = id,
            nim = nim,
            nama = nama,
            mataKuliah = mataKuliah,
            semester = semester,
            tugas = tugas,
            uts = uts,
            uas = uas,
            weights = settings.weights,
        )
        if (result is GasResult.Success) {
            cacheDao.insertAll(listOf(CachedGradeEntity.fromDomain(result.data)))
            preferences.updateLastSynced(formatCurrentTimestamp())
        }
        return result
    }

    suspend fun deleteGrade(
        settings: AppSettings,
        session: AuthSession,
        item: StudentGrade,
    ): GasResult<Unit> {
        val result = apiClient.deleteGrade(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = session.sessionToken,
            id = item.id,
        )
        if (result is GasResult.Success) {
            syncFromSheets(settings.webAppUrl, settings.apiToken, session)
        }
        return result
    }

    private fun formatCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
        return formatter.format(Date())
    }
}
