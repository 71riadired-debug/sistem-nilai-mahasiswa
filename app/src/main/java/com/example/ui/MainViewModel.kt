package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GradeRepository
import com.example.data.gas.GasResult
import com.example.data.gas.GoogleSheetsApiClient
import com.example.data.local.AppPreferences
import com.example.data.local.AppSettings
import com.example.data.local.GradeCacheDatabase
import com.example.model.AccountSummary
import com.example.model.AuthSession
import com.example.model.ConnectionState
import com.example.model.DashboardStats
import com.example.model.GradeHelper
import com.example.model.GradeSchemaConfig
import com.example.model.SortOption
import com.example.model.StorageMode
import com.example.model.StudentGrade
import com.example.model.UserRole
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    DASHBOARD,
    STUDENTS,
    STRUCTURE,
    SETUP,
}

data class GradeFormState(
    val editingId: String? = null,
    val nim: String = "",
    val nama: String = "",
    val mataKuliah: String = "",
    val semester: String = "",
    val tugas: String = "",
    val kuis: String = "",
    val uts: String = "",
    val uas: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
) {
    val isEditing: Boolean get() = !editingId.isNullOrBlank()
}

data class MainUiState(
    val currentTab: AppDestination = AppDestination.DASHBOARD,
    val settings: AppSettings = AppSettings(),
    val connectionState: ConnectionState = ConnectionState.LOCAL_ACTIVE,
    // Auth state (session token strictly held in memory)
    val session: AuthSession? = null,
    val selectedLoginRole: UserRole = UserRole.ADMIN,
    val adminConfigured: Boolean? = null,
    val isCheckingAuthStatus: Boolean = false,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val showPreLoginSetup: Boolean = false,
    val registeredStudents: List<AccountSummary> = emptyList(),
    val isSavingStudentAccount: Boolean = false,
    val studentAccountStatus: String? = null,
    val studentAccountIsError: Boolean = false,
    // Sync & data state
    val isSyncing: Boolean = false,
    val errorBanner: String? = null,
    val allGrades: List<StudentGrade> = emptyList(),
    // Dashboard filters
    val dashboardCourseFilter: String = FILTER_ALL,
    val dashboardSemesterFilter: String = FILTER_ALL,
    // Students list filters
    val searchQuery: String = "",
    val selectedGradeFilter: String = FILTER_ALL,
    val sortOption: SortOption = SortOption.UPDATED_DESC,
    // Modal states
    val formState: GradeFormState? = null,
    val pendingDelete: StudentGrade? = null,
    val isDeleting: Boolean = false,
    val isTestingConnection: Boolean = false,
    val setupStatusMessage: String? = null,
    val setupIsError: Boolean = false,
) {
    val availableCourses: List<String>
        get() = listOf(FILTER_ALL) + allGrades.map { it.mataKuliah.trim() }.filter { it.isNotBlank() }.distinct().sorted()

    val availableSemesters: List<String>
        get() = listOf(FILTER_ALL) + allGrades.map { it.semester.trim() }.filter { it.isNotBlank() }.distinct().sortedDescending()

    val dashboardFilteredGrades: List<StudentGrade>
        get() = allGrades.filter { item ->
            val matchCourse = dashboardCourseFilter == FILTER_ALL || item.mataKuliah.equals(dashboardCourseFilter, ignoreCase = true)
            val matchSemester = dashboardSemesterFilter == FILTER_ALL || item.semester.equals(dashboardSemesterFilter, ignoreCase = true)
            matchCourse && matchSemester
        }

    val dashboardStats: DashboardStats
        get() = GradeHelper.computeStats(dashboardFilteredGrades, settings.schema)

    val filteredStudentGrades: List<StudentGrade>
        get() {
            val q = searchQuery.trim().lowercase()
            val filtered = allGrades.filter { item ->
                val matchQuery = q.isEmpty() ||
                    item.nim.lowercase().contains(q) ||
                    item.nama.lowercase().contains(q) ||
                    item.mataKuliah.lowercase().contains(q) ||
                    item.semester.lowercase().contains(q)
                val group = GradeHelper.normalizeGradeGroup(item.grade, item.nilaiAkhir, settings.schema)
                val matchGrade = selectedGradeFilter == FILTER_ALL || group == selectedGradeFilter
                matchQuery && matchGrade
            }
            return when (sortOption) {
                SortOption.UPDATED_DESC -> filtered.sortedByDescending { it.rowIndex }
                SortOption.SCORE_DESC -> filtered.sortedByDescending { it.nilaiAkhir }
                SortOption.SCORE_ASC -> filtered.sortedBy { it.nilaiAkhir }
                SortOption.NAME_ASC -> filtered.sortedBy { it.nama.lowercase() }
                SortOption.NIM_ASC -> filtered.sortedBy { it.nim.lowercase() }
            }
        }

    companion object {
        const val FILTER_ALL = "Semua"
    }
}

sealed class UiEvent {
    data class ShowMessage(val text: String) : UiEvent()
    data class ShareCsv(val csvContent: String) : UiEvent()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GradeRepository by lazy {
        val db = GradeCacheDatabase.getInstance(application)
        GradeRepository(
            apiClient = GoogleSheetsApiClient(),
            cacheDao = db.gradeCacheDao(),
            accountDao = db.localAccountDao(),
            preferences = AppPreferences(application),
        )
    }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lastCheckedMode: StorageMode? = null

    init {
        viewModelScope.launch {
            combine(
                repository.settingsFlow,
                repository.cachedGradesFlow,
                repository.localStudentAccountsFlow,
            ) { settings, cached, studentAccounts ->
                Triple(settings, cached, studentAccounts)
            }.collect { (settings, cached, studentAccounts) ->
                _uiState.update { current ->
                    val nextConn = when {
                        settings.storageMode == StorageMode.LOCAL -> ConnectionState.LOCAL_ACTIVE
                        settings.webAppUrl.isBlank() -> ConnectionState.NOT_CONFIGURED
                        current.isSyncing -> ConnectionState.SYNCING
                        current.errorBanner != null && cached.isNotEmpty() -> ConnectionState.OFFLINE_CACHE
                        current.errorBanner != null -> ConnectionState.ERROR
                        else -> ConnectionState.CONNECTED
                    }
                    val visibleGrades = when (val s = current.session) {
                        null -> emptyList()
                        else -> if (s.role == UserRole.STUDENT && settings.storageMode == StorageMode.LOCAL) {
                            cached.filter { it.nim.equals(s.username, ignoreCase = true) }
                        } else {
                            cached
                        }
                    }
                    current.copy(
                        settings = settings,
                        allGrades = visibleGrades,
                        registeredStudents = studentAccounts,
                        connectionState = nextConn,
                    )
                }

                if (lastCheckedMode != settings.storageMode) {
                    lastCheckedMode = settings.storageMode
                    refreshAuthStatus()
                }
            }
        }
    }

    fun selectLoginRole(role: UserRole) {
        _uiState.update { it.copy(selectedLoginRole = role, authError = null) }
    }

    fun openPreLoginSetup() {
        _uiState.update { it.copy(showPreLoginSetup = true, setupStatusMessage = null) }
    }

    fun closePreLoginSetup() {
        _uiState.update { it.copy(showPreLoginSetup = false) }
        refreshAuthStatus()
    }

    fun switchToLocalMode() {
        viewModelScope.launch {
            repository.switchToLocalMode()
            lastCheckedMode = StorageMode.LOCAL
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.LOCAL_ACTIVE,
                    errorBanner = null,
                    authError = null,
                    setupStatusMessage = "Beralih ke Mode Database Lokal (tersimpan di perangkat).",
                    setupIsError = false,
                )
            }
            refreshAuthStatus()
            _events.emit(UiEvent.ShowMessage("Mode Database Lokal aktif."))
        }
    }

    fun refreshAuthStatus() {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            _uiState.update { it.copy(isCheckingAuthStatus = true) }
            when (val result = repository.checkAuthStatus(settings)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCheckingAuthStatus = false,
                            adminConfigured = result.data,
                            connectionState = if (settings.isCloudMode) ConnectionState.CONNECTED else ConnectionState.LOCAL_ACTIVE,
                            authError = null,
                        )
                    }
                }
                is GasResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingAuthStatus = false,
                            connectionState = ConnectionState.ERROR,
                            authError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun setupFirstAdmin(username: String, nama: String, password: String) {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            if (username.trim().length < 3) {
                _uiState.update { it.copy(authError = "Username Admin minimal 3 karakter.") }
                return@launch
            }
            if (password.length < 6) {
                _uiState.update { it.copy(authError = "Password Admin minimal 6 karakter.") }
                return@launch
            }
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            when (val result = repository.setupFirstAdmin(settings, username, nama.ifBlank { username }, password)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            session = result.data,
                            adminConfigured = true,
                            currentTab = AppDestination.DASHBOARD,
                            authError = null,
                            showPreLoginSetup = false,
                        )
                    }
                    syncData(silent = true)
                    _events.tryEmit(UiEvent.ShowMessage("Akun Admin aktif! Selamat datang, ${result.data.nama}."))
                }
                is GasResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun login(role: UserRole, username: String, password: String) {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            if (username.isBlank() || password.isBlank()) {
                _uiState.update {
                    it.copy(
                        authError = if (role == UserRole.ADMIN) {
                            "Username dan password Admin wajib diisi."
                        } else {
                            "NIM dan password mahasiswa wajib diisi."
                        },
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            when (val result = repository.login(settings, role, username, password)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            session = result.data,
                            currentTab = AppDestination.DASHBOARD,
                            authError = null,
                            showPreLoginSetup = false,
                        )
                    }
                    syncData(silent = true)
                    _events.tryEmit(UiEvent.ShowMessage("Selamat datang, ${result.data.nama}!"))
                }
                is GasResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val current = _uiState.value
            val session = current.session ?: return@launch
            repository.logout(current.settings, session.sessionToken)
            _uiState.update {
                it.copy(
                    session = null,
                    allGrades = emptyList(),
                    currentTab = AppDestination.DASHBOARD,
                    errorBanner = null,
                    formState = null,
                    pendingDelete = null,
                    studentAccountStatus = null,
                    searchQuery = "",
                    selectedGradeFilter = MainUiState.FILTER_ALL,
                    dashboardCourseFilter = MainUiState.FILTER_ALL,
                    dashboardSemesterFilter = MainUiState.FILTER_ALL,
                )
            }
            _events.tryEmit(UiEvent.ShowMessage("Anda telah keluar dari akun."))
        }
    }

    fun upsertStudentAccount(nim: String, nama: String, password: String) {
        viewModelScope.launch {
            val current = _uiState.value
            val session = current.session ?: return@launch
            if (session.role != UserRole.ADMIN) return@launch
            if (nim.isBlank() || nama.isBlank()) {
                _uiState.update {
                    it.copy(
                        studentAccountStatus = "NIM dan nama mahasiswa wajib diisi.",
                        studentAccountIsError = true,
                    )
                }
                return@launch
            }
            if (password.length < 6) {
                _uiState.update {
                    it.copy(
                        studentAccountStatus = "Password minimal 6 karakter.",
                        studentAccountIsError = true,
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isSavingStudentAccount = true, studentAccountStatus = null) }
            when (val result = repository.upsertStudentAccount(current.settings, session.sessionToken, nim, nama, password)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingStudentAccount = false,
                            studentAccountStatus = result.message,
                            studentAccountIsError = false,
                        )
                    }
                    _events.emit(UiEvent.ShowMessage(result.message))
                }
                is GasResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingStudentAccount = false,
                            studentAccountStatus = result.message,
                            studentAccountIsError = true,
                        )
                    }
                }
            }
        }
    }

    fun deleteLocalStudentAccount(nim: String) {
        viewModelScope.launch {
            repository.deleteLocalStudentAccount(nim)
            _events.emit(UiEvent.ShowMessage("Akun mahasiswa $nim dihapus."))
        }
    }

    fun saveCustomSchema(schema: GradeSchemaConfig) {
        if (!schema.isWeightValid) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Total bobot komponen harus tepat 100%."))
            }
            return
        }
        if (!schema.isThresholdsValid) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Pastikan urutan batas grade: A > B > C > D > 0 dan KKM 1–100."))
            }
            return
        }
        viewModelScope.launch {
            repository.saveSchemaAndRecalculate(schema)
            _events.emit(UiEvent.ShowMessage("Struktur penilaian custom disimpan & seluruh nilai dihitung ulang."))
        }
    }

    fun selectTab(destination: AppDestination) {
        _uiState.update { it.copy(currentTab = destination) }
    }

    fun setDashboardCourseFilter(course: String) {
        _uiState.update { it.copy(dashboardCourseFilter = course) }
    }

    fun setDashboardSemesterFilter(semester: String) {
        _uiState.update { it.copy(dashboardSemesterFilter = semester) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setGradeFilter(grade: String) {
        _uiState.update { it.copy(selectedGradeFilter = grade) }
    }

    fun setSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun dismissErrorBanner() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun syncData(silent: Boolean = false) {
        viewModelScope.launch {
            val current = _uiState.value
            val settings = repository.settingsFlow.first()
            val session = current.session ?: return@launch

            if (settings.isCloudMode) {
                _uiState.update {
                    it.copy(
                        isSyncing = true,
                        connectionState = ConnectionState.SYNCING,
                        errorBanner = null,
                    )
                }
            }

            when (val result = repository.syncFromSheets(settings, session)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            allGrades = result.data,
                            connectionState = if (settings.isCloudMode) ConnectionState.CONNECTED else ConnectionState.LOCAL_ACTIVE,
                            errorBanner = null,
                        )
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage(result.message))
                    }
                }
                is GasResult.Error -> {
                    if (result.message.contains("Sesi tidak valid", ignoreCase = true)) {
                        _events.emit(UiEvent.ShowMessage(result.message))
                        logout()
                        return@launch
                    }
                    _uiState.update { state ->
                        state.copy(
                            isSyncing = false,
                            errorBanner = result.message,
                            connectionState = if (state.allGrades.isNotEmpty()) {
                                ConnectionState.OFFLINE_CACHE
                            } else {
                                ConnectionState.ERROR
                            },
                        )
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage(result.message))
                    }
                }
            }
        }
    }

    fun testAndSaveConnection(url: String, token: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingConnection = true,
                    setupStatusMessage = null,
                    setupIsError = false,
                )
            }

            when (val result = repository.testAndSaveConnection(url, token)) {
                is GasResult.Success -> {
                    lastCheckedMode = StorageMode.GOOGLE_SHEETS
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionState = ConnectionState.CONNECTED,
                            adminConfigured = result.data,
                            errorBanner = null,
                            authError = null,
                            setupStatusMessage = result.message,
                            setupIsError = false,
                        )
                    }
                    _events.emit(UiEvent.ShowMessage(result.message))
                }
                is GasResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            setupStatusMessage = result.message,
                            setupIsError = true,
                        )
                    }
                }
            }
        }
    }

    fun disconnectSheets() {
        viewModelScope.launch {
            repository.disconnectToLocal()
            lastCheckedMode = StorageMode.LOCAL
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.LOCAL_ACTIVE,
                    errorBanner = null,
                    authError = null,
                    setupStatusMessage = "Koneksi Google Sheets diputuskan. Aplikasi kembali ke Mode Database Lokal.",
                    setupIsError = false,
                )
            }
            refreshAuthStatus()
            _events.emit(UiEvent.ShowMessage("Beralih ke Mode Database Lokal."))
        }
    }

    fun openAddForm() {
        val state = _uiState.value
        if (state.session?.role != UserRole.ADMIN) return
        val defaultSemester = state.allGrades.firstOrNull()?.semester.orEmpty()
        val defaultCourse = state.allGrades.firstOrNull()?.mataKuliah.orEmpty()
        _uiState.update {
            it.copy(
                formState = GradeFormState(
                    mataKuliah = defaultCourse,
                    semester = defaultSemester,
                ),
            )
        }
    }

    fun openEditForm(item: StudentGrade) {
        if (_uiState.value.session?.role != UserRole.ADMIN) return
        _uiState.update {
            it.copy(
                formState = GradeFormState(
                    editingId = item.id,
                    nim = item.nim,
                    nama = item.nama,
                    mataKuliah = item.mataKuliah,
                    semester = item.semester,
                    tugas = GradeHelper.formatScore(item.tugas),
                    kuis = GradeHelper.formatScore(item.kuis),
                    uts = GradeHelper.formatScore(item.uts),
                    uas = GradeHelper.formatScore(item.uas),
                ),
            )
        }
    }

    fun updateForm(transform: (GradeFormState) -> GradeFormState) {
        _uiState.update { current ->
            val form = current.formState ?: return@update current
            current.copy(formState = transform(form).copy(errorMessage = null))
        }
    }

    fun closeForm() {
        _uiState.update { it.copy(formState = null) }
    }

    fun submitForm() {
        val current = _uiState.value
        val session = current.session ?: return
        if (session.role != UserRole.ADMIN) return
        val form = current.formState ?: return
        val schema = current.settings.schema

        val nim = form.nim.trim()
        val nama = form.nama.trim()
        val mk = form.mataKuliah.trim()
        val sem = form.semester.trim()
        val tugas = form.tugas.replace(',', '.').toDoubleOrNull()
        val kuis = if (schema.weightKuis > 0) form.kuis.replace(',', '.').toDoubleOrNull() else 0.0
        val uts = form.uts.replace(',', '.').toDoubleOrNull()
        val uas = form.uas.replace(',', '.').toDoubleOrNull()

        val validationError = when {
            nim.isBlank() -> "NIM wajib diisi."
            nama.isBlank() -> "Nama mahasiswa wajib diisi."
            mk.isBlank() -> "Mata kuliah wajib diisi."
            tugas == null || tugas !in 0.0..100.0 -> "Nilai ${schema.labelTugas} harus 0–100."
            kuis == null || kuis !in 0.0..100.0 -> "Nilai ${schema.labelKuis} harus 0–100."
            uts == null || uts !in 0.0..100.0 -> "Nilai ${schema.labelUts} harus 0–100."
            uas == null || uas !in 0.0..100.0 -> "Nilai ${schema.labelUas} harus 0–100."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(formState = form.copy(errorMessage = validationError)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(formState = form.copy(isSubmitting = true, errorMessage = null)) }
            val result = if (form.isEditing) {
                repository.updateGrade(
                    settings = current.settings,
                    sessionToken = session.sessionToken,
                    id = form.editingId.orEmpty(),
                    nim = nim,
                    nama = nama,
                    mataKuliah = mk,
                    semester = sem,
                    tugas = tugas!!,
                    kuis = kuis!!,
                    uts = uts!!,
                    uas = uas!!,
                )
            } else {
                repository.addGrade(
                    settings = current.settings,
                    sessionToken = session.sessionToken,
                    nim = nim,
                    nama = nama,
                    mataKuliah = mk,
                    semester = sem,
                    tugas = tugas!!,
                    kuis = kuis!!,
                    uts = uts!!,
                    uas = uas!!,
                )
            }

            when (result) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            formState = null,
                            errorBanner = null,
                        )
                    }
                    _events.emit(UiEvent.ShowMessage(result.message))
                }
                is GasResult.Error -> {
                    _uiState.update {
                        it.copy(formState = form.copy(isSubmitting = false, errorMessage = result.message))
                    }
                }
            }
        }
    }

    fun requestDelete(item: StudentGrade) {
        if (_uiState.value.session?.role != UserRole.ADMIN) return
        _uiState.update { it.copy(pendingDelete = item) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val current = _uiState.value
        val session = current.session ?: return
        val item = current.pendingDelete ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            when (val result = repository.deleteGrade(current.settings, session, item)) {
                is GasResult.Success -> {
                    _uiState.update { it.copy(pendingDelete = null, isDeleting = false) }
                    _events.emit(UiEvent.ShowMessage("Data nilai ${item.nama} berhasil dihapus."))
                }
                is GasResult.Error -> {
                    _uiState.update { it.copy(isDeleting = false, pendingDelete = null) }
                    _events.emit(UiEvent.ShowMessage(result.message))
                }
            }
        }
    }

    fun exportCsv() {
        val state = _uiState.value
        if (state.allGrades.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Belum ada data nilai untuk diekspor."))
            }
            return
        }
        viewModelScope.launch {
            _events.emit(UiEvent.ShareCsv(GradeHelper.toCsv(state.allGrades, state.settings.schema)))
        }
    }
}
