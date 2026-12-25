package com.example.data

import com.example.data.gas.GasResult
import com.example.data.gas.GoogleSheetsApiClient
import com.example.data.local.AppPreferences
import com.example.data.local.AppSettings
import com.example.data.local.CachedGradeEntity
import com.example.data.local.GradeCacheDao
import com.example.data.local.LocalAccountDao
import com.example.data.local.LocalAccountEntity
import com.example.data.local.PasswordHasher
import com.example.model.AccountSummary
import com.example.model.AuthSession
import com.example.model.GradeHelper
import com.example.model.GradeSchemaConfig
import com.example.model.StorageMode
import com.example.model.StudentGrade
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class GradeRepository(
    private val apiClient: GoogleSheetsApiClient,
    private val cacheDao: GradeCacheDao,
    private val accountDao: LocalAccountDao,
    private val preferences: AppPreferences,
) {
    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow

    val cachedGradesFlow: Flow<List<StudentGrade>> = cacheDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val localStudentAccountsFlow: Flow<List<AccountSummary>> = accountDao.observeStudentAccounts().map { list ->
        list.map { it.toSummary() }
    }

    fun isValidGasUrl(url: String): Boolean = apiClient.isValidGasUrl(url)

    suspend fun switchToLocalMode() {
        preferences.setStorageMode(StorageMode.LOCAL)
    }

    suspend fun checkAuthStatus(settings: AppSettings): GasResult<Boolean> {
        return if (settings.isCloudMode && settings.webAppUrl.isNotBlank()) {
            apiClient.fetchAuthStatus(settings.webAppUrl, settings.apiToken)
        } else {
            GasResult.Success(accountDao.countAdmins() > 0)
        }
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
                        "Mode Google Sheets aktif! Akun Admin sudah terdaftar."
                    } else {
                        "Mode Google Sheets aktif! Silakan aktivasi akun Admin pertama."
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
        val cleanUser = username.trim()
        val cleanNama = nama.trim().ifBlank { cleanUser }
        if (settings.isCloudMode) {
            return apiClient.setupFirstAdmin(settings.webAppUrl, settings.apiToken, cleanUser, cleanNama, password)
        }

        if (accountDao.countAdmins() > 0) {
            return GasResult.Error("Akun Admin sudah aktif. Silakan langsung login.")
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        accountDao.upsert(
            LocalAccountEntity(
                usernameKey = cleanUser.lowercase(Locale.ROOT),
                username = cleanUser,
                nama = cleanNama,
                role = UserRole.ADMIN.apiValue,
                passwordHash = hash,
                salt = salt,
                updatedAt = formatCurrentTimestamp(),
            ),
        )
        return GasResult.Success(
            data = AuthSession(
                sessionToken = UUID.randomUUID().toString(),
                username = cleanUser,
                nama = cleanNama,
                role = UserRole.ADMIN,
            ),
            message = "Akun Admin lokal berhasil dibuat.",
        )
    }

    suspend fun login(
        settings: AppSettings,
        role: UserRole,
        username: String,
        password: String,
    ): GasResult<AuthSession> {
        val cleanUser = username.trim()
        if (settings.isCloudMode) {
            return apiClient.login(settings.webAppUrl, settings.apiToken, role, cleanUser, password)
        }

        val account = accountDao.findByUsernameAndRole(cleanUser, role.apiValue)
            ?: return GasResult.Error(
                if (role == UserRole.ADMIN) {
                    "Username Admin tidak ditemukan."
                } else {
                    "Akun NIM mahasiswa belum dibuat. Hubungi Admin untuk membuat akun di tab Struktur."
                },
            )
        if (!PasswordHasher.verifyPassword(password, account.salt, account.passwordHash)) {
            return GasResult.Error("Password salah. Silakan coba lagi.")
        }
        return GasResult.Success(
            data = AuthSession(
                sessionToken = UUID.randomUUID().toString(),
                username = account.username,
                nama = account.nama,
                role = role,
            ),
            message = "Login berhasil.",
        )
    }

    suspend fun logout(settings: AppSettings, sessionToken: String) {
        if (settings.isCloudMode) {
            apiClient.logout(settings.webAppUrl, settings.apiToken, sessionToken)
            cacheDao.clearAll()
        }
    }

    suspend fun upsertStudentAccount(
        settings: AppSettings,
        sessionToken: String,
        nim: String,
        nama: String,
        password: String,
    ): GasResult<Unit> {
        val cleanNim = nim.trim()
        val cleanNama = nama.trim()
        if (settings.isCloudMode) {
            return apiClient.upsertStudentAccount(
                webAppUrl = settings.webAppUrl,
                apiToken = settings.apiToken,
                sessionToken = sessionToken,
                nim = cleanNim,
                nama = cleanNama,
                password = password,
            )
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        accountDao.upsert(
            LocalAccountEntity(
                usernameKey = cleanNim.lowercase(Locale.ROOT),
                username = cleanNim,
                nama = cleanNama,
                role = UserRole.STUDENT.apiValue,
                passwordHash = hash,
                salt = salt,
                updatedAt = formatCurrentTimestamp(),
            ),
        )
        return GasResult.Success(Unit, "Akun login mahasiswa $cleanNim berhasil disimpan.")
    }

    suspend fun deleteLocalStudentAccount(nim: String) {
        accountDao.deleteStudent(nim)
    }

    suspend fun syncFromSheets(
        settings: AppSettings,
        session: AuthSession,
    ): GasResult<List<StudentGrade>> {
        if (!settings.isCloudMode) {
            val all = cacheDao.getAllNow().map { it.toDomain() }
            val filtered = if (session.role == UserRole.STUDENT) {
                all.filter { it.nim.equals(session.username, ignoreCase = true) }
            } else {
                all
            }
            return GasResult.Success(filtered, "Data lokal dimuat (${filtered.size} baris).")
        }

        val isStudent = session.role == UserRole.STUDENT
        return when (
            val result = apiClient.fetchGrades(
                webAppUrl = settings.webAppUrl,
                apiToken = settings.apiToken,
                sessionToken = session.sessionToken,
                schema = settings.schema,
                studentOnly = isStudent,
            )
        ) {
            is GasResult.Success -> {
                val records = result.data.first
                cacheDao.replaceAll(records.map { CachedGradeEntity.fromDomain(it) })
                preferences.updateLastSynced(formatCurrentTimestamp())
                GasResult.Success(records, result.message)
            }
            is GasResult.Error -> result
        }
    }

    suspend fun disconnectToLocal() {
        preferences.clearConnection()
    }

    suspend fun saveSchemaAndRecalculate(schema: GradeSchemaConfig) {
        preferences.saveSchema(schema)
        val existing = cacheDao.getAllNow()
        if (existing.isNotEmpty()) {
            val updated = existing.map { entity ->
                val newFinal = GradeHelper.computeFinalScore(
                    tugas = entity.tugas,
                    kuis = entity.kuis,
                    uts = entity.uts,
                    uas = entity.uas,
                    schema = schema,
                )
                val newGrade = GradeHelper.computeGradeLetter(newFinal, schema)
                entity.copy(
                    nilaiAkhir = newFinal,
                    grade = newGrade,
                    updatedAt = formatCurrentTimestamp(),
                )
            }
            cacheDao.insertAll(updated)
        }
    }

    suspend fun addGrade(
        settings: AppSettings,
        sessionToken: String,
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        kuis: Double,
        uts: Double,
        uas: Double,
    ): GasResult<StudentGrade> {
        if (!settings.isCloudMode) {
            val now = formatCurrentTimestamp()
            val finalScore = GradeHelper.computeFinalScore(tugas, kuis, uts, uas, settings.schema)
            val gradeLetter = GradeHelper.computeGradeLetter(finalScore, settings.schema)
            val nextIndex = cacheDao.maxRowIndex() + 1
            val item = StudentGrade(
                id = UUID.randomUUID().toString(),
                rowIndex = nextIndex,
                nim = nim.trim(),
                nama = nama.trim(),
                mataKuliah = mataKuliah.trim(),
                semester = semester.trim(),
                tugas = tugas,
                kuis = kuis,
                uts = uts,
                uas = uas,
                nilaiAkhir = finalScore,
                grade = gradeLetter,
                updatedAt = now,
            )
            cacheDao.insertAll(listOf(CachedGradeEntity.fromDomain(item)))
            preferences.updateLastSynced(now)
            return GasResult.Success(item, "Data nilai $nama berhasil ditambahkan.")
        }

        val result = apiClient.createGrade(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = sessionToken,
            nim = nim,
            nama = nama,
            mataKuliah = mataKuliah,
            semester = semester,
            tugas = tugas,
            kuis = kuis,
            uts = uts,
            uas = uas,
            schema = settings.schema,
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
        kuis: Double,
        uts: Double,
        uas: Double,
    ): GasResult<StudentGrade> {
        if (!settings.isCloudMode) {
            val now = formatCurrentTimestamp()
            val finalScore = GradeHelper.computeFinalScore(tugas, kuis, uts, uas, settings.schema)
            val gradeLetter = GradeHelper.computeGradeLetter(finalScore, settings.schema)
            val existing = cacheDao.getAllNow().find { it.remoteId == id || it.cacheKey == id }
            val item = StudentGrade(
                id = id,
                rowIndex = existing?.rowIndex ?: 2,
                nim = nim.trim(),
                nama = nama.trim(),
                mataKuliah = mataKuliah.trim(),
                semester = semester.trim(),
                tugas = tugas,
                kuis = kuis,
                uts = uts,
                uas = uas,
                nilaiAkhir = finalScore,
                grade = gradeLetter,
                updatedAt = now,
            )
            cacheDao.insertAll(listOf(CachedGradeEntity.fromDomain(item)))
            preferences.updateLastSynced(now)
            return GasResult.Success(item, "Data nilai $nama berhasil diperbarui.")
        }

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
            kuis = kuis,
            uts = uts,
            uas = uas,
            schema = settings.schema,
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
        if (!settings.isCloudMode) {
            cacheDao.deleteById(item.id)
            preferences.updateLastSynced(formatCurrentTimestamp())
            return GasResult.Success(Unit, "Data nilai ${item.nama} berhasil dihapus.")
        }

        val result = apiClient.deleteGrade(
            webAppUrl = settings.webAppUrl,
            apiToken = settings.apiToken,
            sessionToken = session.sessionToken,
            id = item.id,
        )
        if (result is GasResult.Success) {
            syncFromSheets(settings, session)
        }
        return result
    }

    private fun formatCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
        return formatter.format(Date())
    }
}
