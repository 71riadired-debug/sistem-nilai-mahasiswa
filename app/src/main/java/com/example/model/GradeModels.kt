package com.example.model

import java.util.Locale
import kotlin.math.roundToInt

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
    val uts: Double,
    val uas: Double,
    val nilaiAkhir: Double,
    val grade: String,
    val updatedAt: String = "",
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
        uts: Double,
        uas: Double,
        weights: GradeWeights = GradeWeights(),
    ): Double {
        val raw = (tugas * weights.tugas + uts * weights.uts + uas * weights.uas) / 100.0
        val clamped = raw.coerceIn(0.0, 100.0)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    fun computeGradeLetter(score: Double): String {
        return when {
            score >= 85.0 -> "A"
            score >= 70.0 -> "B"
            score >= 60.0 -> "C"
            score >= 50.0 -> "D"
            else -> "E"
        }
    }

    fun normalizeGradeGroup(rawGrade: String, fallbackScore: Double): String {
        val trimmed = rawGrade.trim().uppercase(Locale.ROOT)
        return when {
            trimmed.startsWith("A") -> "A"
            trimmed.startsWith("B") -> "B"
            trimmed.startsWith("C") -> "C"
            trimmed.startsWith("D") -> "D"
            trimmed.startsWith("E") -> "E"
            else -> computeGradeLetter(fallbackScore)
        }
    }

    fun isPassing(score: Double): Boolean = score >= 60.0

    fun formatScore(score: Double): String {
        return if (score % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", score)
        } else {
            String.format(Locale.US, "%.1f", score)
        }
    }

    fun computeStats(records: List<StudentGrade>): DashboardStats {
        if (records.isEmpty()) return DashboardStats()

        val total = records.size
        val average = records.map { it.nilaiAkhir }.average()
        val passCount = records.count { isPassing(it.nilaiAkhir) }
        val passRate = (passCount.toDouble() / total.toDouble()) * 100.0
        val highest = records.maxOf { it.nilaiAkhir }
        val lowest = records.minOf { it.nilaiAkhir }

        val counts = mutableMapOf("A" to 0, "B" to 0, "C" to 0, "D" to 0, "E" to 0)
        records.forEach { rec ->
            val group = normalizeGradeGroup(rec.grade, rec.nilaiAkhir)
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
                    passCount = list.count { isPassing(it.nilaiAkhir) },
                )
            }
            .sortedByDescending { it.averageScore }

        val topStudents = records
            .sortedByDescending { it.nilaiAkhir }
            .take(3)

        val attentionStudents = records
            .filter { !isPassing(it.nilaiAkhir) }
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

    fun toCsv(records: List<StudentGrade>): String {
        val sb = StringBuilder()
        sb.appendLine("NIM,Nama,MataKuliah,Semester,Tugas,UTS,UAS,NilaiAkhir,Grade,UpdatedAt")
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
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
