package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GradeHelper
import com.example.model.StudentGrade
import com.example.ui.MainUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.GradeBadge
import com.example.ui.components.GradeDistributionCard
import com.example.ui.components.KpiStatCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GradeA
import com.example.ui.theme.GradeAContainer
import com.example.ui.theme.GradeE
import com.example.ui.theme.GradeEContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateTealContainer
import com.example.ui.theme.SlateTealSecondary

@Composable
fun StudentPortalScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val session = uiState.session
    val stats = uiState.dashboardStats

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("student_portal_lazy_column"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Greeting Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Portal Nilai Mahasiswa",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${session?.nama.orEmpty()} · ${session?.username.orEmpty()}",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onRefresh,
                                enabled = !uiState.isSyncing,
                                modifier = Modifier.testTag("student_refresh_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Muat ulang nilai",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = onLogout,
                                modifier = Modifier.testTag("student_logout_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Keluar akun",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ConnectionStatusBadge(state = uiState.connectionState)
                        if (uiState.settings.lastSyncedAt.isNotBlank()) {
                            Text(
                                text = "Update: ${uiState.settings.lastSyncedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (uiState.allGrades.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Belum Ada Nilai Tercatat",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (uiState.settings.isCloudMode) {
                                    "Nilai mata kuliah untuk NIM ${session?.username.orEmpty()} belum tersedia di Google Sheets."
                                } else {
                                    "Nilai mata kuliah untuk NIM ${session?.username.orEmpty()} belum ditambahkan oleh Admin."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                // Personal KPI Summary
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiStatCard(
                                title = "Mata Kuliah",
                                value = stats.totalStudents.toString(),
                                subtitle = "Transkrip terdaftar",
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                accentColor = EmeraldPrimary,
                                accentContainer = EmeraldContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiStatCard(
                                title = "Rata-rata",
                                value = GradeHelper.formatScore(stats.averageScore),
                                subtitle = "Grade ${GradeHelper.computeGradeLetter(stats.averageScore, uiState.settings.schema)}",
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
                                title = "Lulus",
                                value = "${stats.passCount}/${stats.totalStudents}",
                                subtitle = "Kelulusan ${stats.passRatePercent.toInt()}%",
                                icon = Icons.Rounded.CheckCircle,
                                accentColor = EmeraldPrimary,
                                accentContainer = EmeraldContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiStatCard(
                                title = "Tertinggi",
                                value = GradeHelper.formatScore(stats.highestScore),
                                subtitle = "Terendah ${GradeHelper.formatScore(stats.lowestScore)}",
                                icon = Icons.Rounded.EmojiEvents,
                                accentColor = AmberTertiary,
                                accentContainer = AmberContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item {
                    GradeDistributionCard(
                        buckets = stats.gradeBuckets,
                        totalCount = stats.totalStudents,
                    )
                }

                item {
                    Text(
                        text = "Rincian Transkrip Nilai",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                items(
                    items = uiState.allGrades.sortedBy { it.mataKuliah.lowercase() },
                    key = { "${it.id}_${it.rowIndex}_${it.mataKuliah}" },
                ) { grade ->
                    StudentReadOnlyGradeCard(
                        grade = grade,
                        schema = uiState.settings.schema,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentReadOnlyGradeCard(
    grade: StudentGrade,
    schema: com.example.model.GradeSchemaConfig,
) {
    val passed = GradeHelper.isPassing(grade.nilaiAkhir, schema.kkm)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = grade.mataKuliah,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = grade.semester.ifBlank { "Semester Umum" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = GradeHelper.formatScore(grade.nilaiAkhir),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                    )
                    GradeBadge(grade = grade.grade, score = grade.nilaiAkhir)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${schema.labelTugas} ${GradeHelper.formatScore(grade.tugas)}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (schema.weightKuis > 0) {
                        Text(
                            text = "${schema.labelKuis} ${GradeHelper.formatScore(grade.kuis)}",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${schema.labelUts} ${GradeHelper.formatScore(grade.uts)}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${schema.labelUas} ${GradeHelper.formatScore(grade.uas)}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (passed) GradeAContainer else GradeEContainer,
                ) {
                    Text(
                        text = if (passed) "Lulus" else "Perbaikan",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (passed) GradeA else GradeE,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
