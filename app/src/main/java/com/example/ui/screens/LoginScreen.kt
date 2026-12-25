package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.UserRole
import com.example.ui.MainUiState
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.theme.GradeE
import com.example.ui.theme.GradeEContainer

@Composable
fun LoginScreen(
    uiState: MainUiState,
    onSelectRole: (UserRole) -> Unit,
    onLogin: (UserRole, String, String) -> Unit,
    onSetupFirstAdmin: (username: String, nama: String, password: String) -> Unit,
    onOpenSetup: () -> Unit,
    onRefreshStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var studentNim by remember { mutableStateOf("") }
    var studentPassword by remember { mutableStateOf("") }
    var showStudentPassword by remember { mutableStateOf(false) }

    var adminUsername by remember { mutableStateOf("") }
    var adminNama by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var showAdminPassword by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sheets_hero)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hero Banner & Brand
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_sheets_hero,
                        contentDescription = "Ilustrasi NilaiSheet",
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "NilaiSheet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ConnectionStatusBadge(state = uiState.connectionState)
                    }
                    Text(
                        text = "Portal Akademik & Manajemen Nilai Mahasiswa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Tabbed Login Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Segmented Tab Switcher (Mahasiswa / Admin)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            LoginRoleTabButton(
                                label = "Mahasiswa",
                                icon = Icons.Rounded.School,
                                selected = uiState.selectedLoginRole == UserRole.STUDENT,
                                onClick = { onSelectRole(UserRole.STUDENT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_login_student"),
                            )
                            LoginRoleTabButton(
                                label = "Admin",
                                icon = Icons.Rounded.AdminPanelSettings,
                                selected = uiState.selectedLoginRole == UserRole.ADMIN,
                                onClick = { onSelectRole(UserRole.ADMIN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_login_admin"),
                            )
                        }
                    }

                    // If not configured yet, guide user cleanly to Setup GAS
                    if (!uiState.settings.isConfigured) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Hubungkan Google Sheets Terlebih Dahulu",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Atur URL Web App Google Apps Script Anda untuk mengaktifkan login Mahasiswa dan Admin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.selectedLoginRole,
                        label = "login_role_content",
                    ) { role ->
                        when (role) {
                            UserRole.STUDENT -> Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Masuk Mahasiswa",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                OutlinedTextField(
                                    value = studentNim,
                                    onValueChange = { studentNim = it },
                                    label = { Text("NIM Mahasiswa") },
                                    placeholder = { Text("Contoh: 230101001") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_nim_input"),
                                )
                                OutlinedTextField(
                                    value = studentPassword,
                                    onValueChange = { studentPassword = it },
                                    label = { Text("Password") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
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
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_password_input"),
                                )
                                Text(
                                    text = "Anda hanya dapat melihat nilai mata kuliah milik NIM Anda sendiri. Hubungi Admin jika belum memiliki akun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { onLogin(UserRole.STUDENT, studentNim, studentPassword) },
                                    enabled = uiState.settings.isConfigured && !uiState.isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("student_login_button"),
                                ) {
                                    if (uiState.isAuthLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Text("Masuk sebagai Mahasiswa", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            UserRole.ADMIN -> {
                                val isFirstRunSetup = uiState.settings.isConfigured && uiState.adminConfigured == false
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (isFirstRunSetup) "Aktivasi Akun Admin Pertama" else "Masuk Admin",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        if (uiState.settings.isConfigured && !uiState.isCheckingAuthStatus) {
                                            IconButton(onClick = onRefreshStatus) {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    contentDescription = "Periksa status Admin",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (isFirstRunSetup) {
                                        Text(
                                            text = "Belum ada akun Admin pada spreadsheet ini. Buat username dan password Admin pertama Anda (tersimpan sebagai hash SHA-256 + salt di sheet Akun).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    OutlinedTextField(
                                        value = adminUsername,
                                        onValueChange = { adminUsername = it },
                                        label = { Text("Username Admin") },
                                        placeholder = { Text("Contoh: admin_prodi") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_username_input"),
                                    )

                                    if (isFirstRunSetup) {
                                        OutlinedTextField(
                                            value = adminNama,
                                            onValueChange = { adminNama = it },
                                            label = { Text("Nama Lengkap Admin") },
                                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_name_input"),
                                        )
                                    }

                                    OutlinedTextField(
                                        value = adminPassword,
                                        onValueChange = { adminPassword = it },
                                        label = { Text(if (isFirstRunSetup) "Password Baru (min. 6 karakter)" else "Password Admin") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showAdminPassword = !showAdminPassword }) {
                                                Icon(
                                                    imageVector = if (showAdminPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (showAdminPassword) "Sembunyikan password" else "Tampilkan password",
                                                )
                                            }
                                        },
                                        visualTransformation = if (showAdminPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_password_input"),
                                    )

                                    Button(
                                        onClick = {
                                            if (isFirstRunSetup) {
                                                onSetupFirstAdmin(adminUsername, adminNama, adminPassword)
                                            } else {
                                                onLogin(UserRole.ADMIN, adminUsername, adminPassword)
                                            }
                                        },
                                        enabled = uiState.settings.isConfigured && !uiState.isAuthLoading && !uiState.isCheckingAuthStatus,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_login_button"),
                                    ) {
                                        if (uiState.isAuthLoading || uiState.isCheckingAuthStatus) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Text(
                                                text = if (isFirstRunSetup) "Aktifkan & Masuk Admin" else "Masuk sebagai Admin",
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.authError != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = GradeEContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = GradeE,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = uiState.authError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GradeE,
                                )
                            }
                        }
                    }
                }
            }

            // Setup GAS Action Button
            OutlinedButton(
                onClick = onOpenSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("login_open_setup_button"),
            ) {
                Icon(Icons.Rounded.SettingsEthernet, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.settings.isConfigured) {
                        "Pengaturan URL & Skrip Apps Script"
                    } else {
                        "Atur URL Google Sheets & Skrip Code.gs"
                    },
                )
            }
        }
    }
}

@Composable
private fun LoginRoleTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
