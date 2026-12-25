package com.example.data.gas

import com.example.model.GradeHelper
import com.example.model.GradeWeights
import com.example.model.StudentGrade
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
data class GasMutationResponse(
    val status: String? = null,
    val message: String? = null,
    val record: GasRecordDto? = null,
)

@JsonClass(generateAdapter = true)
data class GasMutationRequest(
    val action: String,
    val token: String = "",
    val id: String? = null,
    val nim: String? = null,
    val nama: String? = null,
    val mataKuliah: String? = null,
    val semester: String? = null,
    val tugas: Double? = null,
    val uts: Double? = null,
    val uas: Double? = null,
    val wTugas: Int? = null,
    val wUts: Int? = null,
    val wUas: Int? = null,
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
    private val mutationRespAdapter = moshi.adapter(GasMutationResponse::class.java)
    private val mutationReqAdapter = moshi.adapter(GasMutationRequest::class.java)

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

    suspend fun fetchGrades(
        webAppUrl: String,
        apiToken: String,
    ): GasResult<Pair<List<StudentGrade>, String>> = withContext(Dispatchers.IO) {
        val baseUrl = webAppUrl.trim().toHttpUrlOrNull()
            ?: return@withContext GasResult.Error("Format URL Web App tidak valid.")

        val urlBuilder = baseUrl.newBuilder()
            .addQueryParameter("action", "list")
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
                dto.toDomain(fallbackIndex = index + 2)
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
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        uts: Double,
        uas: Double,
        weights: GradeWeights,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val payload = GasMutationRequest(
            action = "create",
            token = apiToken.trim(),
            nim = nim.trim(),
            nama = nama.trim(),
            mataKuliah = mataKuliah.trim(),
            semester = semester.trim(),
            tugas = tugas,
            uts = uts,
            uas = uas,
            wTugas = weights.tugas,
            wUts = weights.uts,
            wUas = weights.uas,
        )
        postMutation(webAppUrl, payload, fallbackMessage = "Data nilai berhasil ditambahkan.")
    }

    suspend fun updateGrade(
        webAppUrl: String,
        apiToken: String,
        id: String,
        nim: String,
        nama: String,
        mataKuliah: String,
        semester: String,
        tugas: Double,
        uts: Double,
        uas: Double,
        weights: GradeWeights,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val payload = GasMutationRequest(
            action = "update",
            token = apiToken.trim(),
            id = id,
            nim = nim.trim(),
            nama = nama.trim(),
            mataKuliah = mataKuliah.trim(),
            semester = semester.trim(),
            tugas = tugas,
            uts = uts,
            uas = uas,
            wTugas = weights.tugas,
            wUts = weights.uts,
            wUas = weights.uas,
        )
        postMutation(webAppUrl, payload, fallbackMessage = "Data nilai berhasil diperbarui.")
    }

    suspend fun deleteGrade(
        webAppUrl: String,
        apiToken: String,
        id: String,
    ): GasResult<Unit> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }

        val json = mutationReqAdapter.toJson(
            GasMutationRequest(
                action = "delete",
                token = apiToken.trim(),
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

    private suspend fun postMutation(
        webAppUrl: String,
        payload: GasMutationRequest,
        fallbackMessage: String,
    ): GasResult<StudentGrade> = withContext(Dispatchers.IO) {
        val trimmedUrl = webAppUrl.trim()
        if (trimmedUrl.toHttpUrlOrNull() == null) {
            return@withContext GasResult.Error("Format URL Web App tidak valid.")
        }

        val json = mutationReqAdapter.toJson(payload)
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
                data = recordDto.toDomain(fallbackIndex = recordDto.rowIndex ?: 0),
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

    private fun GasRecordDto.toDomain(fallbackIndex: Int): StudentGrade {
        val safeTugas = tugas ?: 0.0
        val safeUts = uts ?: 0.0
        val safeUas = uas ?: 0.0
        val safeFinal = nilaiAkhir ?: GradeHelper.computeFinalScore(safeTugas, safeUts, safeUas)
        val safeGrade = grade?.takeIf { it.isNotBlank() } ?: GradeHelper.computeGradeLetter(safeFinal)
        return StudentGrade(
            id = id.orEmpty(),
            rowIndex = rowIndex ?: fallbackIndex,
            nim = nim.orEmpty(),
            nama = nama.orEmpty(),
            mataKuliah = mataKuliah.orEmpty(),
            semester = semester.orEmpty(),
            tugas = safeTugas,
            uts = safeUts,
            uas = safeUas,
            nilaiAkhir = safeFinal,
            grade = safeGrade,
            updatedAt = updatedAt.orEmpty(),
        )
    }
}
