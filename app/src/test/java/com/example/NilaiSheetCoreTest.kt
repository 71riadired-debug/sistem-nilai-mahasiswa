package com.example

import com.example.data.local.PasswordHasher
import com.example.model.GradeHelper
import com.example.model.GradeSchemaConfig
import com.example.model.StudentGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NilaiSheetCoreTest {

    @Test
    fun customSchemaCalculatesWeightedScoreAndGrade() {
        val schema = GradeSchemaConfig(
            labelTugas = "Tugas",
            weightTugas = 20,
            labelKuis = "Praktikum",
            weightKuis = 20,
            labelUts = "UTS",
            weightUts = 25,
            labelUas = "UAS",
            weightUas = 35,
            minA = 80,
            minB = 68,
            minC = 55,
            minD = 45,
            kkm = 65,
        )
        assertTrue(schema.isValid)
        val score = GradeHelper.computeFinalScore(
            tugas = 80.0,
            kuis = 90.0,
            uts = 76.0,
            uas = 82.0,
            schema = schema,
        )
        // 16 + 18 + 19 + 28.7 = 81.7
        assertEquals(81.7, score, 0.01)
        assertEquals("A", GradeHelper.computeGradeLetter(score, schema))
        assertTrue(GradeHelper.isPassing(score, schema.kkm))
        assertFalse(GradeHelper.isPassing(60.0, schema.kkm))
    }

    @Test
    fun passwordHasherUsesSaltAndConstantTimeVerify() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Secret123!", salt)
        assertTrue(PasswordHasher.verifyPassword("Secret123!", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", salt, hash))
    }

    @Test
    fun csvExportUsesCustomComponentHeaders() {
        val schema = GradeSchemaConfig(
            labelTugas = "Tugas Harian",
            weightTugas = 20,
            labelKuis = "Praktikum",
            weightKuis = 20,
            labelUts = "UTS",
            weightUts = 25,
            labelUas = "UAS",
            weightUas = 35,
        )
        val records = listOf(
            StudentGrade(
                id = "1",
                nim = "230101001",
                nama = "Rina",
                mataKuliah = "Basis Data",
                semester = "2025/2026 Ganjil",
                tugas = 85.0,
                kuis = 90.0,
                uts = 80.0,
                uas = 88.0,
                nilaiAkhir = 85.8,
                grade = "A",
            ),
        )
        val csv = GradeHelper.toCsv(records, schema)
        assertTrue(csv.startsWith("NIM,Nama,MataKuliah,Semester,Tugas Harian,Praktikum,UTS,UAS,NilaiAkhir,Grade,UpdatedAt"))
    }
}
