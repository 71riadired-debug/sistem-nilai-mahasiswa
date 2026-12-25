package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class EndToEndFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun adminAndStudentFullFlowWorks() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Aktivasi Akun Admin Pertama").fetchSemanticsNodes().isNotEmpty()
        }

        // Open pre-login setup and return
        composeRule.onNodeWithTag("login_open_setup_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setup_back_to_login_button").performClick()
        composeRule.waitForIdle()

        // Claim first Admin account
        composeRule.onNodeWithTag("admin_username_input").performScrollTo().performTextInput("admin1")
        composeRule.onNodeWithTag("admin_name_input").performScrollTo().performTextInput("Admin Utama")
        composeRule.onNodeWithTag("admin_password_input").performScrollTo().performTextInput("secret123")
        composeRule.onNodeWithTag("admin_login_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ringkasan Nilai").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate across all 4 Admin tabs
        composeRule.onNodeWithTag("nav_students").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fab_add_grade").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("form_nim_input").performTextInput("230101001")
        composeRule.onNodeWithTag("form_name_input").performTextInput("Budi Santoso")
        composeRule.onNodeWithTag("form_course_input").performTextInput("Algoritma")
        composeRule.onNodeWithTag("form_semester_input").performTextInput("2025 Ganjil")
        composeRule.onNodeWithTag("form_tugas_input").performTextInput("85")
        composeRule.onNodeWithTag("form_uts_input").performTextInput("80")
        composeRule.onNodeWithTag("form_uas_input").performTextInput("90")
        composeRule.onNodeWithTag("form_submit_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Budi Santoso").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Struktur tab & save student account
        composeRule.onNodeWithTag("nav_structure").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("structure_lazy_column")
            .performScrollToNode(hasTestTag("structure_student_nim_input"))
        composeRule.onNodeWithTag("structure_student_nim_input").performTextInput("230101001")
        composeRule.onNodeWithTag("structure_lazy_column")
            .performScrollToNode(hasTestTag("structure_student_name_input"))
        composeRule.onNodeWithTag("structure_student_name_input").performTextInput("Budi Santoso")
        composeRule.onNodeWithTag("structure_lazy_column")
            .performScrollToNode(hasTestTag("structure_student_password_input"))
        composeRule.onNodeWithTag("structure_student_password_input").performTextInput("budi123")
        composeRule.onNodeWithTag("structure_lazy_column")
            .performScrollToNode(hasTestTag("structure_save_student_button"))
        composeRule.onNodeWithTag("structure_save_student_button")
            .assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Akun Mahasiswa Terdaftar (1)").fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithText("Akun login mahasiswa 230101001 berhasil disimpan.").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (t: Throwable) {
            throw AssertionError(composeRule.onRoot().printToString(), t)
        }

        // Switch to Sheets tab
        composeRule.onNodeWithTag("nav_setup").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mode Database Aktif").assertIsDisplayed()

        // Go back to Dashboard & logout
        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_logout_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Masuk Admin").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to Student tab and sign in
        composeRule.onNodeWithTag("tab_login_student").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("student_nim_input").performScrollTo().performTextInput("230101001")
        composeRule.onNodeWithTag("student_password_input").performScrollTo().performTextInput("budi123")
        composeRule.onNodeWithTag("student_login_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Portal Nilai Mahasiswa").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Mata Kuliah").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("student_portal_lazy_column")
            .performScrollToNode(hasText("Algoritma"))
        composeRule.onNodeWithText("Algoritma").assertIsDisplayed()
    }
}
