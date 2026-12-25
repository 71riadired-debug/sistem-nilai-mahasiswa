package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Grading
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GradeSchemaConfig
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GradeA
import com.example.ui.theme.GradeAContainer
import com.example.ui.theme.GradeE
import com.example.ui.theme.GradeEContainer
import com.example.ui.theme.JetBrainsMono

@Composable
fun StructureScreen(
    uiState: MainUiState,
    onSaveSchema: (GradeSchemaConfig) -> Unit,
    onUpsertStudentAccount: (nim: String, nama: String, password: String) -> Unit,
    onDeleteStudentAccount: (nim: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val schema = uiState.settings.schema

    var labelTugas by remember { mutableStateOf(schema.labelTugas) }
    var weightTugas by remember { mutableStateOf(schema.weightTugas.toString()) }
    var labelKuis by remember { mutableStateOf(schema.labelKuis) }
    var weightKuis by remember { mutableStateOf(schema.weightKuis.toString()) }
    var labelUts by remember { mutableStateOf(schema.labelUts) }
    var weightUts by remember { mutableStateOf(schema.weightUts.toString()) }
    var labelUas by remember { mutableStateOf(schema.labelUas) }
    var weightUas by remember { mutableStateOf(schema.weightUas.toString()) }

    var minA by remember { mutableStateOf(schema.minA.toString()) }
    var minB by remember { mutableStateOf(schema.minB.toString()) }
    var minC by remember { mutableStateOf(schema.minC.toString()) }
    var minD by remember { mutableStateOf(schema.minD.toString()) }
    var kkm by remember { mutableStateOf(schema.kkm.toString()) }

    var studentNim by remember { mutableStateOf("") }
    var studentNama by remember { mutableStateOf("") }
    var studentPassword by remember { mutableStateOf("") }
    var showStudentPassword by remember { mutableStateOf(false) }

    LaunchedEffect(schema) {
        labelTugas = schema.labelTugas
        weightTugas = schema.weightTugas.toString()
        labelKuis = schema.labelKuis
        weightKuis = schema.weightKuis.toString()
        labelUts = schema.labelUts
        weightUts = schema.weightUts.toString()
        labelUas = schema.labelUas
        weightUas = schema.weightUas.toString()
        minA = schema.minA.toString()
        minB = schema.minB.toString()
        minC = schema.minC.toString()
        minD = schema.minD.toString()
        kkm = schema.kkm.toString()
    }

    val draft = GradeSchemaConfig(
        labelTugas = labelTugas,
        weightTugas = weightTugas.toIntOrNull() ?: 0,
        labelKuis = labelKuis,
        weightKuis = weightKuis.toIntOrNull() ?: 0,
        labelUts = labelUts,
        weightUts = weightUts.toIntOrNull() ?: 0,
        labelUas = labelUas,
        weightUas = weightUas.toIntOrNull() ?: 0,
        minA = minA.toIntOrNull() ?: 0,
        minB = minB.toIntOrNull() ?: 0,
        minC = minC.toIntOrNull() ?: 0,
        minD = minD.toIntOrNull() ?: 0,
        kkm = kkm.toIntOrNull() ?: 0,
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("structure_lazy_column"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Struktur Penilaian Custom",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Ubah nama komponen, bobot (total 100%), batas grade A–E, KKM, dan akun login Mahasiswa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Custom Score Components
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
                            title = "Komponen & Bobot Nilai",
                            trailing = {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )

                        // Quick Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = draft.weightTugas == 30 && draft.weightKuis == 0 && draft.weightUts == 30 && draft.weightUas == 40,
                                onClick = {
                                    weightTugas = "30"; weightKuis = "0"; weightUts = "30"; weightUas = "40"
                                },
                                label = { Text("30/30/40", maxLines = 1) },
                            )
                            FilterChip(
                                selected = draft.weightTugas == 20 && draft.weightKuis == 20 && draft.weightUts == 25 && draft.weightUas == 35,
                                onClick = {
                                    weightTugas = "20"; weightKuis = "20"; weightUts = "25"; weightUas = "35"
                                },
                                label = { Text("4 Komp.", maxLines = 1) },
                            )
                            FilterChip(
                                selected = draft.weightTugas == 40 && draft.weightKuis == 20 && draft.weightUts == 20 && draft.weightUas == 20,
                                onClick = {
                                    weightTugas = "40"; weightKuis = "20"; weightUts = "20"; weightUas = "20"
                                },
                                label = { Text("Proyek", maxLines = 1) },
                            )
                        }

                        ComponentEditorRow(
                            indexLabel = "1",
                            nameValue = labelTugas,
                            onNameChange = { labelTugas = it },
                            weightValue = weightTugas,
                            onWeightChange = { weightTugas = it.filter(Char::isDigit).take(3) },
                        )
                        ComponentEditorRow(
                            indexLabel = "2",
                            nameValue = labelKuis,
                            onNameChange = { labelKuis = it },
                            weightValue = weightKuis,
                            onWeightChange = { weightKuis = it.filter(Char::isDigit).take(3) },
                            helper = "Isi 0% jika tidak dipakai",
                        )
                        ComponentEditorRow(
                            indexLabel = "3",
                            nameValue = labelUts,
                            onNameChange = { labelUts = it },
                            weightValue = weightUts,
                            onWeightChange = { weightUts = it.filter(Char::isDigit).take(3) },
                        )
                        ComponentEditorRow(
                            indexLabel = "4",
                            nameValue = labelUas,
                            onNameChange = { labelUas = it },
                            weightValue = weightUas,
                            onWeightChange = { weightUas = it.filter(Char::isDigit).take(3) },
                        )

                        Text(
                            text = "Total Bobot: ${draft.totalWeight}% ${if (draft.isWeightValid) "✓" else "(harus tepat 100%)"}",
                            fontFamily = JetBrainsMono,
                            fontSize = 12.sp,
                            color = if (draft.isWeightValid) GradeA else GradeE,
                        )
                    }
                }
            }

            // Custom Grade Scale & KKM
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
                            title = "Batas Konversi Grade & KKM",
                            trailing = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Grading,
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
                                value = minA,
                                onValueChange = { minA = it.filter(Char::isDigit).take(3) },
                                label = { Text("Min A") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = minB,
                                onValueChange = { minB = it.filter(Char::isDigit).take(3) },
                                label = { Text("Min B") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = minC,
                                onValueChange = { minC = it.filter(Char::isDigit).take(3) },
                                label = { Text("Min C") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = minD,
                                onValueChange = { minD = it.filter(Char::isDigit).take(3) },
                                label = { Text("Min D") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = kkm,
                            onValueChange = { kkm = it.filter(Char::isDigit).take(3) },
                            label = { Text("Batas Lulus (KKM)") },
                            supportingText = { Text("Nilai di bawah $kkm otomatis berstatus Perbaikan") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (!draft.isThresholdsValid) {
                            Text(
                                text = "Urutan harus A > B > C > D > 0 dan KKM antara 1–100.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GradeE,
                            )
                        }

                        Button(
                            onClick = { onSaveSchema(draft) },
                            enabled = draft.isValid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_custom_schema_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan Struktur & Hitung Ulang Nilai", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Student Accounts Management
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
                            title = "Akun Login Mahasiswa",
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
                            text = if (uiState.settings.isCloudMode) {
                                "Akun disimpan aman (hash SHA-256 + salt) ke tab sheet \"Akun\" di Google Sheets."
                            } else {
                                "Akun disimpan aman (hash SHA-256 + salt) di perangkat. Mahasiswa bisa langsung login dari tab Mahasiswa."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = studentNim,
                            onValueChange = { studentNim = it },
                            label = { Text("NIM Mahasiswa") },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("structure_student_nim_input"),
                        )
                        OutlinedTextField(
                            value = studentNama,
                            onValueChange = { studentNama = it },
                            label = { Text("Nama Mahasiswa") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("structure_student_name_input"),
                        )
                        OutlinedTextField(
                            value = studentPassword,
                            onValueChange = { studentPassword = it },
                            label = { Text("Password (min. 6 karakter)") },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showStudentPassword = !showStudentPassword }) {
                                    Icon(
                                        imageVector = if (showStudentPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showStudentPassword) "Sembunyikan password" else "Tampilkan password",
                                    )
                                }
                            },
                            visualTransformation = if (showStudentPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("structure_student_password_input"),
                        )

                        if (uiState.studentAccountStatus != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = if (uiState.studentAccountIsError) GradeEContainer else GradeAContainer,
                            ) {
                                Text(
                                    text = uiState.studentAccountStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.studentAccountIsError) GradeE else GradeA,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onUpsertStudentAccount(studentNim, studentNama, studentPassword)
                                studentPassword = ""
                            },
                            enabled = !uiState.isSavingStudentAccount && studentNim.isNotBlank() && studentNama.isNotBlank() && studentPassword.length >= 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("structure_save_student_button"),
                        ) {
                            if (uiState.isSavingStudentAccount) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text("Simpan / Reset Akun Mahasiswa")
                            }
                        }

                        if (!uiState.settings.isCloudMode && uiState.registeredStudents.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Akun Mahasiswa Terdaftar (${uiState.registeredStudents.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            uiState.registeredStudents.forEach { acc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc.nama,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = acc.username,
                                            fontFamily = JetBrainsMono,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteStudentAccount(acc.username) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus akun ${acc.username}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComponentEditorRow(
    indexLabel: String,
    nameValue: String,
    onNameChange: (String) -> Unit,
    weightValue: String,
    onWeightChange: (String) -> Unit,
    helper: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        OutlinedTextField(
            value = nameValue,
            onValueChange = onNameChange,
            label = { Text("Komponen $indexLabel") },
            supportingText = helper?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.weight(1.7f),
        )
        OutlinedTextField(
            value = weightValue,
            onValueChange = onWeightChange,
            label = { Text("Bobot %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.9f),
        )
    }
}
