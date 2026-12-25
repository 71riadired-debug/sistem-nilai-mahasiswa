package com.example.data.gas

import com.example.model.AuthSession
import com.example.model.GradeHelper
import com.example.model.GradeSchemaConfig
import com.example.model.StudentGrade
import com.example.model.UserRole
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GasRecordDto(
    val id: String? = null,
    val rowIndex: Int? = null,
    val nim: String? = null,
    val nama: String? = null,
    val mataKuliah: String? = null,
    val semester: String? = null,
    val tugas: Double? = null,
    val kuis: Double? = null,
    val uts: Double? = null,
    val uas: Double? = null,
    val nilaiAkhir: Double? = null,
    val grade: String? = null,
    val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GasListResponse(
    val status: String? = null,
    val message: String? = null,
    val data: List<GasRecordDto>? = null,
    val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GasAuthStatusResponse(
    val status: String? = null,
    val message: String? = null,
    val adminConfigured: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class GasSessionDto(
    val sessionToken: String? = null,
    val username: String? = null,
    val nama: String? = null,
    val role: String? = null,
)

@JsonClass(generateAdapter = true)
data class GasAuthResponse(
    val status: String? = null,
    val message: String? = null,
    val session: GasSessionDto? = null,
)

@JsonClass(generateAdapter = true)
data class GasMutationResponse(
    val status: String? = null,
    val message: String? = null,
    val record: GasRecordDto? = null,
)

@JsonClass(generateAdapter = true)
data class GasPostRequest(
    val action: String,
    val token: String = "",
    val sessionToken: String = "",
    val role: String? = null,
    val username: String? = null,
    val password: String? = null,
    val id: String? = null,
    val nim: String? = null,
    val nama: String? = null,
    val mataKuliah: String? = null,
    val semester: String? = null,
    val tugas: Double? = null,
    val kuis: Double? = null,
    val uts: Double? = null,
    val uas: Double? = null,
    val wTugas: Int? = null,
    val wKuis: Int? = null,
    val wUts: Int? = null,
    val wUas: Int? = null,
    val minA: Int? = null,
    val minB: Int? = null,
    val minC: Int? = null,
    val minD: Int? = null,
)

sealed class GasResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : GasResult<T>()
    data class Error(val message: String) : GasResult<Nothing>()
}

class GoogleSheetsApiClient {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listAdapter = moshi.adapter(GasListResponse::class.java)
    private val authStatusAdapter = moshi.adapter(GasAuthStatusResponse::class.java)
    private val authRespAdapter = moshi.adapter(GasAuthResponse::class.java)
    private val mutationRespAdapter = moshi.adapter(GasMutationResponse::class.java)
    private val postReqAdapter = moshi.adapter(GasPostRequest::class.java)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val plainJsonMediaType = "text/plain; charset=utf-8".toMediaType()

    fun isValidGasUrl(url: String): Boolean {
        val trimmed = url.trim()
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        return parsed.scheme == "https" &&
            (parsed.host.equals("script.google.com", ignoreCase = true) ||
                parsed.host.equals("script.googleusercontent.com", ignoreCase = true)) &&
            trimmed.contains("/macros/")
    }

    suspend fun fetchAuthStatus(
        webAppUrl: String,
        apiToken: String,
    ): GasResult<Boolean> = withContext(Dispatchers.IO) {
        val baseUrl = webAppUrl.trim().toHttpUrlOrNull()
            ?: return@withContext GasResult.Error("Format URL Web App tidak valid.")

        val urlBuilder = baseUrl.newBuilder()
            .addQueryParameter("action", "auth_status")
        if (apiToken.isNotBlank()) {
            urlBuilder.addQueryParameter("token", apiToken.trim())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = authStatusAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons status autentikasi tidak dikenali.")
            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Gagal memeriksa status autentikasi.")
            }
            GasResult.Success(
                data = parsed.adminConfigured ?: false,
                message = parsed.message.orEmpty(),
            )
        }
    }

    suspend fun setupFirstAdmin(
        webAppUrl: String,
        apiToken: String,
        username: String,
        nama: String,
        password: String,
    ): GasResult<AuthSession> = withContext(Dispatchers.IO) {
        val payload = GasPostRequest(
            action = "setup_admin",
            token = apiToken.trim(),
            username = username.trim(),
            nama = nama.trim(),
            password = password,
        )
        postAuth(webAppUrl, payload, "Akun Admin berhasil diaktifkan.")
    }

    suspend fun login(
        webAppUrl: String,
        apiToken: String,
        role: UserRole,
        username: String,
        password: String,
    ): GasResult<AuthSession> = withContext(Dispatchers.IO) {
        val payload = GasPostRequest(
            action = "login",
            token = apiToken.trim(),
            role = role.apiValue,
            username = username.trim(),
            password = password,
        )
        postAuth(webAppUrl, payload, "Login berhasil.")
    }

    suspend fun logout(
        webAppUrl: String,
        apiToken: String,
        sessionToken: String,
    ): GasResult<Unit> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Success(Unit)
        }
        val json = postReqAdapter.toJson(
            GasPostRequest(
                action = "logout",
                token = apiToken.trim(),
                sessionToken = sessionToken,
            ),
        )
        val request = Request.Builder()
            .url(trimmedUrl)
            .post(json.toRequestBody(plainJsonMediaType))
            .header("Accept", "application/json")
            .build()
        executeSafely(request) {
            GasResult.Success(Unit, "Berhasil keluar.")
        }
    }

    suspend fun upsertStudentAccount(
        webAppUrl: String,
        apiToken: String,
        sessionToken: String,
        nim: String,
        nama: String,
        password: String,
    ): GasResult<Unit> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }
        val json = postReqAdapter.toJson(
            GasPostRequest(
                action = "upsert_student_account",
                token = apiToken.trim(),
                sessionToken = sessionToken,
                nim = nim.trim(),
                nama = nama.trim(),
                password = password,
            ),
        )
        val request = Request.Builder()
            .url(trimmedUrl)
            .post(json.toRequestBody(plainJsonMediaType))
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = mutationRespAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons JSON dari Apps Script tidak dikenali.")
            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Gagal menyimpan akun mahasiswa.")
            }
            GasResult.Success(Unit, parsed.message ?: "Akun mahasiswa berhasil disimpan.")
        }
    }

    suspend fun fetchGrades(
        webAppUrl: String,
        apiToken: String,
        sessionToken: String,
        schema: GradeSchemaConfig,
        studentOnly: Boolean = false,
    ): GasResult<Pair<List<StudentGrade>, String>> = withContext(Dispatchers.IO) {
        val baseUrl = webAppUrl.trim().toHttpUrlOrNull()
            ?: return@withContext GasResult.Error("Format URL Web App tidak valid.")

        val urlBuilder = baseUrl.newBuilder()
            .addQueryParameter("action", if (studentOnly) "my_grades" else "list")
            .addQueryParameter("sessionToken", sessionToken)
        if (apiToken.isNotBlank()) {
            urlBuilder.addQueryParameter("token", apiToken.trim())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = listAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons JSON dari Apps Script kosong atau tidak dikenali.")

            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Terjadi kesalahan di Apps Script.")
            }

            val items = parsed.data.orEmpty().mapIndexed { index, dto ->
                dto.toDomain(fallbackIndex = index + 2, schema = schema)
            }
            GasResult.Success(
                data = items to parsed.updatedAt.orEmpty(),
                message = parsed.message ?: "Sinkronisasi berhasil.",
            )
        }
    }

    suspend fun createGrade(
        webAppUrl: String,
        apiToken: String,
        sessionToken: String,
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        kuis: Double,
        uts: Double,
        uas: Double,
        schema: GradeSchemaConfig,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val payload = GasPostRequest(
            action = "create",
            token = apiToken.trim(),
            sessionToken = sessionToken,
            nim = nim.trim(),
            nama = nama.trim(),
            mataKuliah = mataKuliah.trim(),
            semester = semester.trim(),
            tugas = tugas,
            kuis = kuis,
            uts = uts,
            uas = uas,
            wTugas = schema.weightTugas,
            wKuis = schema.weightKuis,
            wUts = schema.weightUts,
            wUas = schema.weightUas,
            minA = schema.minA,
            minB = schema.minB,
            minC = schema.minC,
            minD = schema.minD,
        )
        postMutation(webAppUrl, payload, schema, fallbackMessage = "Data nilai berhasil ditambahkan.")
    }

    suspend fun updateGrade(
        webAppUrl: String,
        apiToken: String,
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
        schema: GradeSchemaConfig,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val payload = GasPostRequest(
            action = "update",
            token = apiToken.trim(),
            sessionToken = sessionToken,
            id = id,
            nim = nim.trim(),
            nama = nama.trim(),
            mataKuliah = mataKuliah.trim(),
            semester = semester.trim(),
            tugas = tugas,
            kuis = kuis,
            uts = uts,
            uas = uas,
            wTugas = schema.weightTugas,
            wKuis = schema.weightKuis,
            wUts = schema.weightUts,
            wUas = schema.weightUas,
            minA = schema.minA,
            minB = schema.minB,
            minC = schema.minC,
            minD = schema.minD,
        )
        postMutation(webAppUrl, payload, schema, fallbackMessage = "Data nilai berhasil diperbarui.")
    }

    suspend fun deleteGrade(
        webAppUrl: String,
        apiToken: String,
        sessionToken: String,
        id: String,
    ): GasResult<Unit> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }

        val json = postReqAdapter.toJson(
            GasPostRequest(
                action = "delete",
                token = apiToken.trim(),
                sessionToken = sessionToken,
                id = id,
            ),
        )
        val request = Request.Builder()
            .url(trimmedUrl)
            .post(json.toRequestBody(plainJsonMediaType))
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = mutationRespAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons JSON dari Apps Script tidak dikenali.")
            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Gagal menghapus data di Google Sheets.")
            }
            GasResult.Success(Unit, parsed.message ?: "Data nilai berhasil dihapus.")
        }
    }

    private suspend fun postAuth(
        webAppUrl: String,
        payload: GasPostRequest,
        fallbackMessage: String,
    ): GasResult<AuthSession> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }
        val json = postReqAdapter.toJson(payload)
        val request = Request.Builder()
            .url(trimmedUrl)
            .post(json.toRequestBody(plainJsonMediaType))
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = authRespAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons login dari Apps Script tidak dikenali.")
            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Autentikasi gagal.")
            }
            val dto = parsed.session
            val token = dto?.sessionToken.orEmpty()
            if (token.isBlank()) {
                return@executeSafely GasResult.Error(
                    "Pastikan Code.gs di Google Apps Script sudah diperbarui ke versi terbaru.",
                )
            }
            val role = if (dto?.role.equals("ADMIN", ignoreCase = true)) UserRole.ADMIN else UserRole.STUDENT
            GasResult.Success(
                data = AuthSession(
                    sessionToken = token,
                    username = dto?.username.orEmpty(),
                    nama = dto?.nama.orEmpty().ifBlank { dto?.username.orEmpty() },
                    role = role,
                ),
                message = parsed.message ?: fallbackMessage,
            )
        }
    }

    private suspend fun postMutation(
        webAppUrl: String,
        payload: GasPostRequest,
        schema: GradeSchemaConfig,
        fallbackMessage: String,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }

        val json = postReqAdapter.toJson(payload)
        val request = Request.Builder()
            .url(trimmedUrl)
            .post(json.toRequestBody(plainJsonMediaType))
            .header("Accept", "application/json")
            .build()

        executeSafely(request) { body ->
            val parsed = mutationRespAdapter.fromJson(body)
                ?: return@executeSafely GasResult.Error("Respons JSON dari Apps Script tidak dikenali.")
            if (parsed.status?.equals("error", ignoreCase = true) == true) {
                return@executeSafely GasResult.Error(parsed.message ?: "Gagal menyimpan data ke Google Sheets.")
            }
            val recordDto = parsed.record
                ?: return@executeSafely GasResult.Error("Apps Script tidak mengembalikan data record terbaru.")
            GasResult.Success(
                data = recordDto.toDomain(fallbackIndex = recordDto.rowIndex ?: 0, schema = schema),
                message = parsed.message ?: fallbackMessage,
            )
        }
    }

    private fun <T> executeSafely(
        request: Request,
        parser: (String) -> GasResult<T>,
    ): GasResult<T> {
        return try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return GasResult.Error(
                        "HTTP ${response.code}: Gagal menghubungi Apps Script. Pastikan URL berakhiran /exec dan akses disetel ke \"Siapa saja\".",
                    )
                }
                val trimmed = rawBody.trimStart()
                if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
                    return GasResult.Error(
                        "Apps Script mengembalikan halaman HTML, bukan JSON. Pastikan akses deployment disetel ke \"Siapa saja (Anyone)\" dan gunakan URL /exec.",
                    )
                }
                parser(rawBody)
            }
        } catch (e: IOException) {
            GasResult.Error("Tidak dapat terhubung ke internet atau server Google (${e.localizedMessage ?: "jaringan error"}). Periksa koneksi Anda.")
        } catch (e: Exception) {
            GasResult.Error("Gagal memproses respons: ${e.localizedMessage ?: "kesalahan tidak dikenal"}.")
        }
    }

    private fun GasRecordDto.toDomain(fallbackIndex: Int, schema: GradeSchemaConfig): StudentGrade {
        val safeTugas = tugas ?: 0.0
        val safeKuis = kuis ?: 0.0
        val safeUts = uts ?: 0.0
        val safeUas = uas ?: 0.0
        val safeFinal = nilaiAkhir ?: GradeHelper.computeFinalScore(safeTugas, safeKuis, safeUts, safeUas, schema)
        val safeGrade = grade?.takeIf { it.isNotBlank() } ?: GradeHelper.computeGradeLetter(safeFinal, schema)
        return StudentGrade(
            id = id.orEmpty(),
            rowIndex = rowIndex ?: fallbackIndex,
            nim = nim.orEmpty(),
            nama = nama.orEmpty(),
            mataKuliah = mataKuliah.orEmpty(),
            semester = semester.orEmpty(),
            tugas = safeTugas,
            kuis = safeKuis,
            uts = safeUts,
            uas = safeUas,
            nilaiAkhir = safeFinal,
            grade = safeGrade,
            updatedAt = updatedAt.orEmpty(),
        )
    }
}
