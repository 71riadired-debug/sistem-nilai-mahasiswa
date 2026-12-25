package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.UserRole
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeleteConfirmDialog
import com.example.ui.screens.GradeFormDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.StructureScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.NilaiSheetTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NilaiSheetTheme {
                NilaiSheetApp()
            }
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavItemSpec(
        destination = AppDestination.DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard",
    ),
    NavItemSpec(
        destination = AppDestination.STUDENTS,
        label = "Data Nilai",
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_students",
    ),
    NavItemSpec(
        destination = AppDestination.STRUCTURE,
        label = "Struktur",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_structure",
    ),
    NavItemSpec(
        destination = AppDestination.SETUP,
        label = "Sheets",
        selectedIcon = Icons.Rounded.SettingsEthernet,
        unselectedIcon = Icons.Outlined.SettingsEthernet,
        testTag = "nav_setup",
    ),
)

@Composable
fun NilaiSheetApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is UiEvent.ShareCsv -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "Rekap_Nilai_Mahasiswa.csv")
                        putExtra(Intent.EXTRA_TEXT, event.csvContent)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan / Ekspor CSV"))
                }
            }
        }
    }

    val session = uiState.session

    // Unauthenticated flow: Login tabs (Admin / Mahasiswa) or Pre-login Setup / Mode Switch
    if (session == null) {
        BackHandler(enabled = uiState.showPreLoginSetup) {
            viewModel.closePreLoginSetup()
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            if (uiState.showPreLoginSetup) {
                SetupScreen(
                    uiState = uiState,
                    onTestAndSave = viewModel::testAndSaveConnection,
                    onDisconnect = viewModel::disconnectSheets,
                    onSwitchToLocal = viewModel::switchToLocalMode,
                    onUpsertStudentAccount = viewModel::upsertStudentAccount,
                    onShowMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onBackToLogin = viewModel::closePreLoginSetup,
                    modifier = Modifier.padding(innerPadding),
                )
            } else {
                LoginScreen(
                    uiState = uiState,
                    onSelectRole = viewModel::selectLoginRole,
                    onLogin = viewModel::login,
                    onSetupFirstAdmin = viewModel::setupFirstAdmin,
                    onOpenSetup = viewModel::openPreLoginSetup,
                    onRefreshStatus = viewModel::refreshAuthStatus,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
        return
    }

    // Authenticated Student flow: dedicated read-only personal grade portal
    if (session.role == UserRole.STUDENT) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            StudentPortalScreen(
                uiState = uiState,
                onRefresh = { viewModel.syncData(silent = false) },
                onLogout = viewModel::logout,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    // Authenticated Admin flow: full 4-tab management workspace
    BackHandler(enabled = uiState.currentTab != AppDestination.DASHBOARD) {
        viewModel.selectTab(AppDestination.DASHBOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (uiState.currentTab == AppDestination.DASHBOARD || uiState.currentTab == AppDestination.STUDENTS) {
                    FloatingActionButton(
                        onClick = { viewModel.openAddForm() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_grade"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add),
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentTab == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentTab == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = uiState.currentTab,
                        label = "tab_crossfade",
                    ) { destination ->
                        when (destination) {
                            AppDestination.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onSync = { viewModel.syncData(silent = false) },
                                onOpenSetup = { viewModel.selectTab(AppDestination.SETUP) },
                                onOpenAddGrade = { viewModel.openAddForm() },
                                onExportCsv = { viewModel.exportCsv() },
                                onCourseFilterChange = viewModel::setDashboardCourseFilter,
                                onSemesterFilterChange = viewModel::setDashboardSemesterFilter,
                                onEditStudent = viewModel::openEditForm,
                                onDismissError = viewModel::dismissErrorBanner,
                                onLogout = viewModel::logout,
                            )

                            AppDestination.STUDENTS -> StudentsScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::setSearchQuery,
                                onGradeFilterChange = viewModel::setGradeFilter,
                                onSortChange = viewModel::setSortOption,
                                onAddClick = { viewModel.openAddForm() },
                                onEditClick = viewModel::openEditForm,
                                onDeleteClick = viewModel::requestDelete,
                                onOpenSetup = { viewModel.selectTab(AppDestination.SETUP) },
                            )

                            AppDestination.STRUCTURE -> StructureScreen(
                                uiState = uiState,
                                onSaveSchema = viewModel::saveCustomSchema,
                                onUpsertStudentAccount = viewModel::upsertStudentAccount,
                                onDeleteStudentAccount = viewModel::deleteLocalStudentAccount,
                            )

                            AppDestination.SETUP -> SetupScreen(
                                uiState = uiState,
                                onTestAndSave = viewModel::testAndSaveConnection,
                                onDisconnect = viewModel::disconnectSheets,
                                onSwitchToLocal = viewModel::switchToLocalMode,
                                onUpsertStudentAccount = viewModel::upsertStudentAccount,
                                onShowMessage = { msg ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Modal Dialog (Admin only)
    uiState.formState?.let { form ->
        GradeFormDialog(
            form = form,
            schema = uiState.settings.schema,
            onUpdate = viewModel::updateForm,
            onDismiss = viewModel::closeForm,
            onSubmit = viewModel::submitForm,
        )
    }

    // Delete Confirmation Dialog (Admin only)
    uiState.pendingDelete?.let { student ->
        DeleteConfirmDialog(
            student = student,
            isDeleting = uiState.isDeleting,
            onDismiss = viewModel::cancelDelete,
            onConfirm = viewModel::confirmDelete,
        )
    }
}
