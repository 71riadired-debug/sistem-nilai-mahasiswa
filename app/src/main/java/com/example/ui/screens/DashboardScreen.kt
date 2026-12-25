package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.GradeHelper
import com.example.model.StudentGrade
import com.example.ui.MainUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.CourseAverageCard
import com.example.ui.components.GradeBadge
import com.example.ui.components.GradeDistributionCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GradeE
import com.example.ui.theme.GradeEContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateTealContainer
import com.example.ui.theme.SlateTealSecondary

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onSync: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenAddGrade: () -> Unit,
    onExportCsv: () -> Unit,
    onCourseFilterChange: (String) -> Unit,
    onSemesterFilterChange: (String) -> Unit,
    onEditStudent: (StudentGrade) -> Unit,
    onDismissError: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header Card
            item {
                DashboardHeaderCard(
                    uiState = uiState,
                    onSync = onSync,
                    onExportCsv = onExportCsv,
                    onOpenSetup = onOpenSetup,
                    onLogout = onLogout,
                )
            }

            // Optional error banner when offline cache or sync issue
            if (uiState.errorBanner != null) {
                item {
                    ErrorNoticeCard(
                        message = uiState.errorBanner,
                        onRetry = onSync,
                        onDismiss = onDismissError,
                    )
                }
            }

            when {
                !uiState.settings.isConfigured -> {
                    item {
                        UnconfiguredOnboardingCard(
                            onOpenSetup = onOpenSetup,
                        )
                    }
                    item {
                        SystemStructurePreviewCard(onOpenSetup = onOpenSetup)
                    }
                }

                uiState.allGrades.isEmpty() -> {
                    item {
                        EmptySheetCard(
                            isSyncing = uiState.isSyncing,
                            onAddFirst = onOpenAddGrade,
                            onSync = onSync,
                        )
                    }
                }

                else -> {
                    // Filters
                    if (uiState.availableCourses.size > 2 || uiState.availableSemesters.size > 2) {
                        item {
                            DashboardFiltersRow(
                                courses = uiState.availableCourses,
                                selectedCourse = uiState.dashboardCourseFilter,
                                onCourseSelected = onCourseFilterChange,
                                semesters = uiState.availableSemesters,
                                selectedSemester = uiState.dashboardSemesterFilter,
                                onSemesterSelected = onSemesterFilterChange,
                            )
                        }
                    }

                    // 2x2 KPI Grid
                    item {
                        val stats = uiState.dashboardStats
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                KpiStatCard(
                                    title = stringResource(R.string.kpi_total_students),
                                    value = stats.totalStudents.toString(),
                                    subtitle = "${stats.courseAverages.size} mata kuliah",
                                    icon = Icons.Rounded.Groups,
                                    accentColor = EmeraldPrimary,
                                    accentContainer = EmeraldContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiStatCard(
                                    title = stringResource(R.string.kpi_average_score),
                                    value = GradeHelper.formatScore(stats.averageScore),
                                    subtitle = "Grade rata-rata ${GradeHelper.computeGradeLetter(stats.averageScore, uiState.settings.schema)}",
                                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                    accentColor = SlateTealSecondary,
                                    accentContainer = SlateTealContainer,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                KpiStatCard(
                                    title = stringResource(R.string.kpi_pass_rate),
                                    value = "${stats.passRatePercent.toInt()}%",
                                    subtitle = "${stats.passCount}/${stats.totalStudents} lulus (≥${uiState.settings.schema.kkm})",
                                    icon = Icons.Rounded.CheckCircle,
                                    accentColor = EmeraldPrimary,
                                    accentContainer = EmeraldContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiStatCard(
                                    title = stringResource(R.string.kpi_highest_score),
                                    value = GradeHelper.formatScore(stats.highestScore),
                                    subtitle = "Terendah: ${GradeHelper.formatScore(stats.lowestScore)}",
                                    icon = Icons.Rounded.EmojiEvents,
                                    accentColor = AmberTertiary,
                                    accentContainer = AmberContainer,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Grade Distribution Chart
                    item {
                        val stats = uiState.dashboardStats
                        GradeDistributionCard(
                            buckets = stats.gradeBuckets,
                            totalCount = stats.totalStudents,
                        )
                    }

                    // Course Average Chart
                    if (uiState.dashboardStats.courseAverages.isNotEmpty()) {
                        item {
                            CourseAverageCard(courses = uiState.dashboardStats.courseAverages)
                        }
                    }

                    // Top 3 Students
                    if (uiState.dashboardStats.topStudents.isNotEmpty()) {
                        item {
                            HighlightStudentsCard(
                                title = stringResource(R.string.section_top_students),
                                icon = Icons.Rounded.EmojiEvents,
                                iconTint = AmberTertiary,
                                iconBg = AmberContainer,
                                students = uiState.dashboardStats.topStudents,
                                onEditStudent = onEditStudent,
                            )
                        }
                    }

                    // Attention Needed
                    if (uiState.dashboardStats.attentionStudents.isNotEmpty()) {
                        item {
                            HighlightStudentsCard(
                                title = "Perlu Perhatian (< ${uiState.settings.schema.kkm})",
                                icon = Icons.Rounded.WarningAmber,
                                iconTint = GradeE,
                                iconBg = GradeEContainer,
                                students = uiState.dashboardStats.attentionStudents,
                                onEditStudent = onEditStudent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeaderCard(
    uiState: MainUiState,
    onSync: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenSetup: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dashboard_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = uiState.session?.let { "Admin: ${it.nama}" } ?: stringResource(R.string.dashboard_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.allGrades.isNotEmpty()) {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("export_csv_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.cd_export_csv),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = if (uiState.settings.isConfigured) onSync else onOpenSetup,
                    enabled = !uiState.isSyncing,
                    modifier = Modifier.testTag("sync_dashboard_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.settings.isConfigured) Icons.Rounded.Refresh else Icons.Rounded.Link,
                        contentDescription = stringResource(R.string.cd_sync_button),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("admin_logout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Keluar akun Admin",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ConnectionStatusBadge(state = uiState.connectionState)
            if (uiState.settings.lastSyncedAt.isNotBlank()) {
                Text(
                    text = "Update: ${uiState.settings.lastSyncedAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (uiState.settings.isConfigured) {
                Text(
                    text = "Bobot ${uiState.settings.weights.tugas}/${uiState.settings.weights.uts}/${uiState.settings.weights.uas}%",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ErrorNoticeCard(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = GradeEContainer,
        border = BorderStroke(1.dp, GradeE.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = GradeE,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = GradeE,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Tutup", color = GradeE)
                }
                TextButton(onClick = onRetry) {
                    Text("Coba Lagi", fontWeight = FontWeight.Bold, color = GradeE)
                }
            }
        }
    }
}

@Composable
private fun UnconfiguredOnboardingCard(
    onOpenSetup: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sheets_hero)
    } else {
        null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_sheets_hero,
                contentDescription = stringResource(R.string.cd_hero_illustration),
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                contentScale = ContentScale.Crop,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.empty_dashboard_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.empty_dashboard_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onOpenSetup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_setup_cta"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_open_setup),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenSetup,
                        modifier = Modifier.testTag("view_script_cta"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Code.gs", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemStructurePreviewCard(onOpenSetup: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                title = "Arsitektur Data Sistem",
                trailing = {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            ArchitectureStepRow(
                number = "1",
                title = "Google Sheets (Sheet: Nilai)",
                detail = "Menyimpan kolom A–K: ID, NIM, Nama, MataKuliah, Semester, Tugas, UTS, UAS, NilaiAkhir, Grade, UpdatedAt.",
            )
            ArchitectureStepRow(
                number = "2",
                title = "Google Apps Script (Web App)",
                detail = "Menyediakan endpoint JSON REST (doGet & doPost) untuk baca, tambah, ubah, dan hapus baris secara aman.",
            )
            ArchitectureStepRow(
                number = "3",
                title = "Aplikasi NilaiSheet + Cache Room",
                detail = "Menarik statistik dashboard real-time, grafik distribusi grade, filter mata kuliah, serta ekspor CSV.",
            )
            TextButton(
                onClick = onOpenSetup,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Buka Panduan & Salin Code.gs →", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ArchitectureStepRow(
    number: String,
    title: String,
    detail: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptySheetCard(
    isSyncing: Boolean,
    onAddFirst: () -> Unit,
    onSync: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.empty_sheet_data_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.empty_sheet_data_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAddFirst, modifier = Modifier.testTag("add_first_grade_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Nilai")
                }
                OutlinedButton(onClick = onSync, enabled = !isSyncing) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Muat Ulang")
                }
            }
        }
    }
}

@Composable
private fun DashboardFiltersRow(
    courses: List<String>,
    selectedCourse: String,
    onCourseSelected: (String) -> Unit,
    semesters: List<String>,
    selectedSemester: String,
    onSemesterSelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (courses.size > 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                courses.forEach { course ->
                    FilterChip(
                        selected = course == selectedCourse,
                        onClick = { onCourseSelected(course) },
                        label = {
                            Text(
                                text = course,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }
        if (semesters.size > 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                semesters.forEach { semester ->
                    FilterChip(
                        selected = semester == selectedSemester,
                        onClick = { onSemesterSelected(semester) },
                        label = {
                            Text(
                                text = if (semester == MainUiState.FILTER_ALL) "Semua Sem." else semester,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightStudentsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    iconBg: androidx.compose.ui.graphics.Color,
    students: List<StudentGrade>,
    onEditStudent: (StudentGrade) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            students.forEachIndexed { index, student ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Surface(
                    onClick = { onEditStudent(student) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.nama,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${student.nim} · ${student.mataKuliah}",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = GradeHelper.formatScore(student.nilaiAkhir),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        GradeBadge(grade = student.grade, score = student.nilaiAkhir)
                    }
                }
            }
        }
    }
}
