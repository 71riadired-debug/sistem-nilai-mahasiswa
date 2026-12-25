package com.example.model

import java.util.Locale
import kotlin.math.roundToInt

enum class StorageMode(val label: String) {
    LOCAL("Database Lokal"),
    GOOGLE_SHEETS("Google Sheets"),
}

data class GradeSchemaConfig(
    val labelTugas: String = "Tugas",
    val weightTugas: Int = 30,
    val labelKuis: String = "Kuis / Prak",
    val weightKuis: Int = 0,
    val labelUts: String = "UTS",
    val weightUts: Int = 30,
    val labelUas: String = "UAS",
    val weightUas: Int = 40,
    val minA: Int = 85,
    val minB: Int = 70,
    val minC: Int = 60,
    val minD: Int = 50,
    val kkm: Int = 60,
) {
    val totalWeight: Int get() = weightTugas + weightKuis + weightUts + weightUas

    val isWeightValid: Boolean
        get() = totalWeight == 100 &&
            weightTugas >= 0 && weightKuis >= 0 && weightUts >= 0 && weightUas >= 0

    val isThresholdsValid: Boolean
        get() = minA in 1..100 &&
            minB in 1 until minA &&
            minC in 1 until minB &&
            minD in 1 until minC &&
            kkm in 1..100

    val isValid: Boolean get() = isWeightValid && isThresholdsValid

    fun toLegacyWeights(): GradeWeights = GradeWeights(
        tugas = weightTugas,
        uts = weightUts,
        uas = weightUas,
    )

    fun summaryWeights(): String = if (weightKuis > 0) {
        "$weightTugas/$weightKuis/$weightUts/$weightUas%"
    } else {
        "$weightTugas/$weightUts/$weightUas%"
    }
}

data class GradeWeights(
    val tugas: Int = 30,
    val uts: Int = 30,
    val uas: Int = 40,
) {
    val total: Int get() = tugas + uts + uas
    val isValid: Boolean get() = total == 100 && tugas >= 0 && uts >= 0 && uas >= 0
}

data class StudentGrade(
    val id: String = "",
    val rowIndex: Int = 0,
    val nim: String,
    val nama: String,
    val mataKuliah: String,
    val semester: String,
    val tugas: Double,
    val kuis: Double = 0.0,
    val uts: Double,
    val uas: Double,
    val nilaiAkhir: Double,
    val grade: String,
    val updatedAt: String = "",
)

data class AccountSummary(
    val username: String,
    val nama: String,
    val role: UserRole,
    val updatedAt: String,
)

data class GradeBucket(
    val letter: String,
    val count: Int,
    val ratio: Float,
)

data class CourseAverage(
    val courseName: String,
    val averageScore: Double,
    val studentCount: Int,
    val passCount: Int,
)

data class DashboardStats(
    val totalStudents: Int = 0,
    val averageScore: Double = 0.0,
    val passRatePercent: Double = 0.0,
    val passCount: Int = 0,
    val highestScore: Double = 0.0,
    val lowestScore: Double = 0.0,
    val gradeBuckets: List<GradeBucket> = emptyList(),
    val courseAverages: List<CourseAverage> = emptyList(),
    val topStudents: List<StudentGrade> = emptyList(),
    val attentionStudents: List<StudentGrade> = emptyList(),
)

enum class SortOption(val label: String) {
    UPDATED_DESC("Terbaru"),
    SCORE_DESC("Nilai Tertinggi"),
    SCORE_ASC("Nilai Terendah"),
    NAME_ASC("Nama A–Z"),
    NIM_ASC("NIM"),
}

enum class ConnectionState {
    LOCAL_ACTIVE,
    NOT_CONFIGURED,
    CONNECTED,
    SYNCING,
    OFFLINE_CACHE,
    ERROR,
}

enum class UserRole(val apiValue: String) {
    ADMIN("ADMIN"),
    STUDENT("STUDENT"),
}

data class AuthSession(
    val sessionToken: String,
    val username: String,
    val nama: String,
    val role: UserRole,
)

object GradeHelper {

    val GRADE_ORDER = listOf("A", "B", "C", "D", "E")

    fun computeFinalScore(
        tugas: Double,
        kuis: Double = 0.0,
        uts: Double,
        uas: Double,
        schema: GradeSchemaConfig = GradeSchemaConfig(),
    ): Double {
        val raw = (
            tugas * schema.weightTugas +
                kuis * schema.weightKuis +
                uts * schema.weightUts +
                uas * schema.weightUas
            ) / 100.0
        val clamped = raw.coerceIn(0.0, 100.0)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    fun computeFinalScore(
        tugas: Double,
        uts: Double,
        uas: Double,
        weights: GradeWeights = GradeWeights(),
    ): Double {
        val raw = (tugas * weights.tugas + uts * weights.uts + uas * weights.uas) / 100.0
        val clamped = raw.coerceIn(0.0, 100.0)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    fun computeGradeLetter(score: Double, schema: GradeSchemaConfig = GradeSchemaConfig()): String {
        return when {
            score >= schema.minA -> "A"
            score >= schema.minB -> "B"
            score >= schema.minC -> "C"
            score >= schema.minD -> "D"
            else -> "E"
        }
    }

    fun normalizeGradeGroup(rawGrade: String, fallbackScore: Double, schema: GradeSchemaConfig = GradeSchemaConfig()): String {
        val trimmed = rawGrade.trim().uppercase(Locale.ROOT)
        return when {
            trimmed.startsWith("A") -> "A"
            trimmed.startsWith("B") -> "B"
            trimmed.startsWith("C") -> "C"
            trimmed.startsWith("D") -> "D"
            trimmed.startsWith("E") -> "E"
            else -> computeGradeLetter(fallbackScore, schema)
        }
    }

    fun isPassing(score: Double, kkm: Int = 60): Boolean = score >= kkm

    fun formatScore(score: Double): String {
        return if (score % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", score)
        } else {
            String.format(Locale.US, "%.1f", score)
        }
    }

    fun computeStats(records: List<StudentGrade>, schema: GradeSchemaConfig = GradeSchemaConfig()): DashboardStats {
        if (records.isEmpty()) return DashboardStats()

        val total = records.size
        val average = records.map { it.nilaiAkhir }.average()
        val passCount = records.count { isPassing(it.nilaiAkhir, schema.kkm) }
        val passRate = (passCount.toDouble() / total.toDouble()) * 100.0
        val highest = records.maxOf { it.nilaiAkhir }
        val lowest = records.minOf { it.nilaiAkhir }

        val counts = mutableMapOf("A" to 0, "B" to 0, "C" to 0, "D" to 0, "E" to 0)
        records.forEach { rec ->
            val group = normalizeGradeGroup(rec.grade, rec.nilaiAkhir, schema)
            counts[group] = (counts[group] ?: 0) + 1
        }
        val buckets = GRADE_ORDER.map { letter ->
            val count = counts[letter] ?: 0
            GradeBucket(
                letter = letter,
                count = count,
                ratio = if (total > 0) count.toFloat() / total.toFloat() else 0f,
            )
        }

        val courseAverages = records
            .groupBy { it.mataKuliah.ifBlank { "Umum" } }
            .map { (course, list) ->
                CourseAverage(
                    courseName = course,
                    averageScore = list.map { it.nilaiAkhir }.average(),
                    studentCount = list.size,
                    passCount = list.count { isPassing(it.nilaiAkhir, schema.kkm) },
                )
            }
            .sortedByDescending { it.averageScore }

        val topStudents = records
            .sortedByDescending { it.nilaiAkhir }
            .take(3)

        val attentionStudents = records
            .filter { !isPassing(it.nilaiAkhir, schema.kkm) }
            .sortedBy { it.nilaiAkhir }
            .take(5)

        return DashboardStats(
            totalStudents = total,
            averageScore = average,
            passRatePercent = passRate,
            passCount = passCount,
            highestScore = highest,
            lowestScore = lowest,
            gradeBuckets = buckets,
            courseAverages = courseAverages,
            topStudents = topStudents,
            attentionStudents = attentionStudents,
        )
    }

    fun toCsv(records: List<StudentGrade>, schema: GradeSchemaConfig = GradeSchemaConfig()): String {
        val sb = StringBuilder()
        if (schema.weightKuis > 0) {
            sb.appendLine("NIM,Nama,MataKuliah,Semester,${escapeCsv(schema.labelTugas)},${escapeCsv(schema.labelKuis)},${escapeCsv(schema.labelUts)},${escapeCsv(schema.labelUas)},NilaiAkhir,Grade,UpdatedAt")
            records.forEach { r ->
                sb.append(escapeCsv(r.nim)).append(',')
                    .append(escapeCsv(r.nama)).append(',')
                    .append(escapeCsv(r.mataKuliah)).append(',')
                    .append(escapeCsv(r.semester)).append(',')
                    .append(formatScore(r.tugas)).append(',')
                    .append(formatScore(r.kuis)).append(',')
                    .append(formatScore(r.uts)).append(',')
                    .append(formatScore(r.uas)).append(',')
                    .append(formatScore(r.nilaiAkhir)).append(',')
                    .append(escapeCsv(r.grade)).append(',')
                    .append(escapeCsv(r.updatedAt))
                    .appendLine()
            }
        } else {
            sb.appendLine("NIM,Nama,MataKuliah,Semester,${escapeCsv(schema.labelTugas)},${escapeCsv(schema.labelUts)},${escapeCsv(schema.labelUas)},NilaiAkhir,Grade,UpdatedAt")
            records.forEach { r ->
                sb.append(escapeCsv(r.nim)).append(',')
                    .append(escapeCsv(r.nama)).append(',')
                    .append(escapeCsv(r.mataKuliah)).append(',')
                    .append(escapeCsv(r.semester)).append(',')
                    .append(formatScore(r.tugas)).append(',')
                    .append(formatScore(r.uts)).append(',')
                    .append(formatScore(r.uas)).append(',')
                    .append(formatScore(r.nilaiAkhir)).append(',')
                    .append(escapeCsv(r.grade)).append(',')
                    .append(escapeCsv(r.updatedAt))
                    .appendLine()
            }
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
