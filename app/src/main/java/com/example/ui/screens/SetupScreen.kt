package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.gas.AppsScriptBlueprint
import com.example.model.UserRole
import com.example.ui.MainUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CodeEditorBg
import com.example.ui.theme.CodeEditorHeader
import com.example.ui.theme.CodeEditorMuted
import com.example.ui.theme.CodeEditorText
import com.example.ui.theme.GradeA
import com.example.ui.theme.GradeAContainer
import com.example.ui.theme.GradeE
import com.example.ui.theme.GradeEContainer
import com.example.ui.theme.JetBrainsMono

@Composable
fun SetupScreen(
    uiState: MainUiState,
    onTestAndSave: (url: String, token: String) -> Unit,
    onDisconnect: () -> Unit,
    onSaveWeights: (tugas: Int, uts: Int, uas: Int) -> Unit,
    onUpsertStudentAccount: (nim: String, nama: String, password: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBackToLogin: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var urlInput by remember { mutableStateOf(uiState.settings.webAppUrl) }
    var tokenInput by remember { mutableStateOf(uiState.settings.apiToken) }
    var showToken by remember { mutableStateOf(false) }

    var tugasWeight by remember { mutableStateOf(uiState.settings.weights.tugas.toString()) }
    var utsWeight by remember { mutableStateOf(uiState.settings.weights.uts.toString()) }
    var uasWeight by remember { mutableStateOf(uiState.settings.weights.uas.toString()) }

    LaunchedEffect(uiState.settings.webAppUrl, uiState.settings.apiToken) {
        if (urlInput.isBlank() && uiState.settings.webAppUrl.isNotBlank()) {
            urlInput = uiState.settings.webAppUrl
        }
        if (tokenInput.isBlank() && uiState.settings.apiToken.isNotBlank()) {
            tokenInput = uiState.settings.apiToken
        }
    }

    LaunchedEffect(uiState.settings.weights) {
        tugasWeight = uiState.settings.weights.tugas.toString()
        utsWeight = uiState.settings.weights.uts.toString()
        uasWeight = uiState.settings.weights.uas.toString()
    }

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
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (onBackToLogin != null) {
                                IconButton(
                                    onClick = onBackToLogin,
                                    modifier = Modifier.testTag("setup_back_to_login_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Kembali ke Login",
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.setup_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        ConnectionStatusBadge(state = uiState.connectionState)
                    }
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Student Account Management (Admin only)
            if (uiState.session?.role == UserRole.ADMIN) {
                item {
                    StudentAccountManagerCard(
                        isSaving = uiState.isSavingStudentAccount,
                        statusMessage = uiState.studentAccountStatus,
                        isError = uiState.studentAccountIsError,
                        onSaveAccount = onUpsertStudentAccount,
                    )
                }
            }

            // Connection Form Card
            item {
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
                            title = "Koneksi Web App Apps Script",
                            trailing = {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text(stringResource(R.string.setup_url_label)) },
                            placeholder = { Text(stringResource(R.string.setup_url_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_url_input"),
                        )
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            label = { Text(stringResource(R.string.setup_token_label)) },
                            placeholder = { Text(stringResource(R.string.setup_token_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showToken) "Sembunyikan token" else "Tampilkan token",
                                    )
                                }
                            },
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_token_input"),
                        )

                        if (uiState.setupStatusMessage != null) {
                            val bg = if (uiState.setupIsError) GradeEContainer else GradeAContainer
                            val fg = if (uiState.setupIsError) GradeE else GradeA
                            val icon = if (uiState.setupIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = uiState.setupStatusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fg,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onTestAndSave(urlInput, tokenInput) },
                                enabled = !uiState.isTestingConnection && urlInput.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_save_test_button"),
                            ) {
                                if (uiState.isTestingConnection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menguji…")
                                } else {
                                    Text(stringResource(R.string.setup_test_save))
                                }
                            }
                            if (uiState.settings.isConfigured) {
                                OutlinedButton(
                                    onClick = {
                                        urlInput = ""
                                        tokenInput = ""
                                        onDisconnect()
                                    },
                                    modifier = Modifier.testTag("setup_disconnect_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.LinkOff,
                                        contentDescription = stringResource(R.string.setup_disconnect),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Weights Configuration Card
            item {
                val wt = tugasWeight.toIntOrNull() ?: 0
                val wu = utsWeight.toIntOrNull() ?: 0
                val wa = uasWeight.toIntOrNull() ?: 0
                val sum = wt + wu + wa
                val isValidSum = sum == 100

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
                            title = stringResource(R.string.setup_weights_title),
                            trailing = {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = tugasWeight,
                                onValueChange = { tugasWeight = it.filter(Char::isDigit).take(3) },
                                label = { Text("Tugas %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = utsWeight,
                                onValueChange = { utsWeight = it.filter(Char::isDigit).take(3) },
                                label = { Text("UTS %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = uasWeight,
                                onValueChange = { uasWeight = it.filter(Char::isDigit).take(3) },
                                label = { Text("UAS %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total: $sum% ${if (isValidSum) "✓" else "(harus 100%)"}",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = if (isValidSum) GradeA else GradeE,
                            )
                            TextButton(
                                onClick = { onSaveWeights(wt, wu, wa) },
                                enabled = isValidSum,
                                modifier = Modifier.testTag("save_weights_button"),
                            ) {
                                Text("Simpan Bobot", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Ready-to-use Google Sheets Template Card
            item {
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
                        SectionHeader(
                            title = "Template Google Sheets",
                            trailing = {
                                Icon(
                                    Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        Text(
                            text = "Pilih cara tercepat: salin header ke sel A1 Google Sheets, ekspor file CSV, atau jalankan fungsi setupTemplate() di Code.gs untuk membuat tab \"Nilai\" & \"Dashboard\" otomatis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(AppsScriptBlueprint.templateHeaderTsv))
                                    onShowMessage("Template header disalin — tempel (Ctrl+V) di sel A1 Google Sheets")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_sheet_template_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salin Header", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_SUBJECT, "Template_Nilai_Mahasiswa.csv")
                                        putExtra(Intent.EXTRA_TEXT, AppsScriptBlueprint.templateHeaderCsv)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Template CSV"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_sheet_template_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bagikan CSV", maxLines = 1)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Rumus Otomatis (jika mengisi nilai langsung di Sheets):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FormulaCopyRow(
                            label = "Sel I2 · NilaiAkhir",
                            formula = AppsScriptBlueprint.formulaNilaiAkhir,
                            onCopy = {
                                clipboard.setText(AnnotatedString(AppsScriptBlueprint.formulaNilaiAkhir))
                                onShowMessage("Rumus NilaiAkhir (I2) disalin")
                            },
                        )
                        FormulaCopyRow(
                            label = "Sel J2 · Grade",
                            formula = AppsScriptBlueprint.formulaGrade,
                            onCopy = {
                                clipboard.setText(AnnotatedString(AppsScriptBlueprint.formulaGrade))
                                onShowMessage("Rumus Grade (J2) disalin")
                            },
                        )
                    }
                }
            }

            // Schema Preview Card
            item {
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
                        SectionHeader(
                            title = stringResource(R.string.setup_schema_title),
                            trailing = {
                                Icon(
                                    Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        Text(
                            text = "Nama tab sheet: Nilai (dibuat otomatis oleh Code.gs jika belum ada)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppsScriptBlueprint.schemaColumns.forEachIndexed { index, spec ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = spec.col,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = spec.header,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = spec.type,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = spec.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Deployment Steps Card
            item {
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
                        SectionHeader(title = stringResource(R.string.setup_guide_title))
                        AppsScriptBlueprint.deploymentSteps.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = step.stepNumber.toString(),
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = step.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Code.gs Viewer Card
            item {
                val copiedMessage = stringResource(R.string.msg_script_copied)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = CodeEditorBg,
                    border = BorderStroke(1.dp, CodeEditorHeader),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CodeEditorHeader)
                                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = CodeEditorText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column {
                                    Text(
                                        text = "Code.gs",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = CodeEditorText,
                                    )
                                    Text(
                                        text = "Google Apps Script REST API",
                                        fontSize = 10.sp,
                                        color = CodeEditorMuted,
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(AppsScriptBlueprint.codeGsSource))
                                        onShowMessage(copiedMessage)
                                    },
                                    modifier = Modifier.testTag("copy_script_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_script),
                                        tint = CodeEditorText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Code.gs - NilaiSheet Apps Script")
                                            putExtra(Intent.EXTRA_TEXT, AppsScriptBlueprint.codeGsSource)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Code.gs"))
                                    },
                                    modifier = Modifier.testTag("share_script_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.cd_share_script),
                                        tint = CodeEditorText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        ) {
                            Text(
                                text = AppsScriptBlueprint.codeGsSource,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = CodeEditorText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormulaCopyRow(
    label: String,
    formula: String,
    onCopy: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formula,
                    fontFamily = JetBrainsMono,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun StudentAccountManagerCard(
    isSaving: Boolean,
    statusMessage: String?,
    isError: Boolean,
    onSaveAccount: (nim: String, nama: String, password: String) -> Unit,
) {
    var nim by remember { mutableStateOf("") }
    var nama by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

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
            SectionHeader(
                title = "Buat / Reset Akun Login Mahasiswa",
                trailing = {
                    Icon(
                        Icons.Rounded.ManageAccounts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            Text(
                text = "Akun disimpan ke tab sheet \"Akun\" menggunakan hash SHA-256 + salt. Jika NIM sudah terdaftar, password akan diperbarui.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = nim,
                onValueChange = { nim = it },
                label = { Text("NIM Mahasiswa") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_student_nim_input"),
            )
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Mahasiswa") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_student_name_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (min. 6 karakter)") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password",
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_student_password_input"),
            )

            if (statusMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = if (isError) GradeEContainer else GradeAContainer,
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) GradeE else GradeA,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Button(
                onClick = {
                    onSaveAccount(nim, nama, password)
                    password = ""
                },
                enabled = !isSaving && nim.isNotBlank() && nama.isNotBlank() && password.length >= 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_student_account_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("Simpan Akun Mahasiswa")
                }
            }
        }
    }
}


