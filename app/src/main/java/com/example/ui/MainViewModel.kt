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
import com.example.model.ConnectionState
import com.example.model.DashboardStats
import com.example.model.GradeHelper
import com.example.model.GradeWeights
import com.example.model.SortOption
import com.example.model.StudentGrade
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
    SETUP,
}

data class GradeFormState(
    val editingId: String? = null,
    val nim: String = "",
    val nama: String = "",
    val mataKuliah: String = "",
    val semester: String = "",
    val tugas: String = "",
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
    val connectionState: ConnectionState = ConnectionState.NOT_CONFIGURED,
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
        get() = GradeHelper.computeStats(dashboardFilteredGrades)

    val filteredStudentGrades: List<StudentGrade>
        get() {
            val q = searchQuery.trim().lowercase()
            val filtered = allGrades.filter { item ->
                val matchQuery = q.isEmpty() ||
                    item.nim.lowercase().contains(q) ||
                    item.nama.lowercase().contains(q) ||
                    item.mataKuliah.lowercase().contains(q) ||
                    item.semester.lowercase().contains(q)
                val group = GradeHelper.normalizeGradeGroup(item.grade, item.nilaiAkhir)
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
            preferences = AppPreferences(application),
        )
    }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var hasAutoSynced = false

    init {
        viewModelScope.launch {
            combine(
                repository.settingsFlow,
                repository.cachedGradesFlow,
            ) { settings, cached -> settings to cached }
                .collect { (settings, cached) ->
                    _uiState.update { current ->
                        val nextConn = when {
                            !settings.isConfigured -> ConnectionState.NOT_CONFIGURED
                            current.isSyncing -> ConnectionState.SYNCING
                            current.connectionState == ConnectionState.CONNECTED -> ConnectionState.CONNECTED
                            current.errorBanner != null && cached.isNotEmpty() -> ConnectionState.OFFLINE_CACHE
                            current.errorBanner != null -> ConnectionState.ERROR
                            cached.isNotEmpty() -> ConnectionState.OFFLINE_CACHE
                            else -> ConnectionState.CONNECTED
                        }
                        current.copy(
                            settings = settings,
                            allGrades = cached,
                            connectionState = nextConn,
                        )
                    }

                    if (!hasAutoSynced && settings.isConfigured) {
                        hasAutoSynced = true
                        syncData(silent = true)
                    }
                }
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
            val settings = repository.settingsFlow.first()
            if (!settings.isConfigured) {
                if (!silent) {
                    _events.emit(UiEvent.ShowMessage("Silakan atur URL Web App Google Apps Script terlebih dahulu."))
                    _uiState.update { it.copy(currentTab = AppDestination.SETUP) }
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isSyncing = true,
                    connectionState = ConnectionState.SYNCING,
                    errorBanner = null,
                )
            }

            when (val result = repository.syncFromSheets(settings.webAppUrl, settings.apiToken)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            connectionState = ConnectionState.CONNECTED,
                            errorBanner = null,
                        )
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage("Sinkronisasi berhasil (${result.data.size} data)."))
                    }
                }
                is GasResult.Error -> {
                    _uiState.update { current ->
                        current.copy(
                            isSyncing = false,
                            errorBanner = result.message,
                            connectionState = if (current.allGrades.isNotEmpty()) {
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
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionState = ConnectionState.CONNECTED,
                            errorBanner = null,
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
            repository.disconnect()
            hasAutoSynced = false
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.NOT_CONFIGURED,
                    errorBanner = null,
                    setupStatusMessage = "Koneksi diputuskan & cache lokal dibersihkan.",
                    setupIsError = false,
                    dashboardCourseFilter = MainUiState.FILTER_ALL,
                    dashboardSemesterFilter = MainUiState.FILTER_ALL,
                )
            }
            _events.emit(UiEvent.ShowMessage("Koneksi Google Sheets diputuskan."))
        }
    }

    fun saveWeights(tugas: Int, uts: Int, uas: Int) {
        val weights = GradeWeights(tugas = tugas, uts = uts, uas = uas)
        if (!weights.isValid) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Total bobot Tugas + UTS + UAS harus tepat 100%."))
            }
            return
        }
        viewModelScope.launch {
            repository.saveWeights(weights)
            _events.emit(UiEvent.ShowMessage("Bobot penilaian (${tugas}/${uts}/${uas}%) disimpan."))
        }
    }

    fun openAddForm() {
        val state = _uiState.value
        if (!state.settings.isConfigured) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Hubungkan Google Apps Script terlebih dahulu untuk menambah data."))
                _uiState.update { it.copy(currentTab = AppDestination.SETUP) }
            }
            return
        }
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
        _uiState.update {
            it.copy(
                formState = GradeFormState(
                    editingId = item.id,
                    nim = item.nim,
                    nama = item.nama,
                    mataKuliah = item.mataKuliah,
                    semester = item.semester,
                    tugas = GradeHelper.formatScore(item.tugas),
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
        val form = current.formState ?: return
        val nim = form.nim.trim()
        val nama = form.nama.trim()
        val mk = form.mataKuliah.trim()
        val sem = form.semester.trim()
        val tugas = form.tugas.replace(',', '.').toDoubleOrNull()
        val uts = form.uts.replace(',', '.').toDoubleOrNull()
        val uas = form.uas.replace(',', '.').toDoubleOrNull()

        val validationError = when {
            nim.isBlank() -> "NIM wajib diisi."
            nama.isBlank() -> "Nama mahasiswa wajib diisi."
            mk.isBlank() -> "Mata kuliah wajib diisi."
            tugas == null || tugas !in 0.0..100.0 -> "Nilai Tugas harus angka antara 0 hingga 100."
            uts == null || uts !in 0.0..100.0 -> "Nilai UTS harus angka antara 0 hingga 100."
            uas == null || uas !in 0.0..100.0 -> "Nilai UAS harus angka antara 0 hingga 100."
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
                    id = form.editingId.orEmpty(),
                    nim = nim,
                    nama = nama,
                    mataKuliah = mk,
                    semester = sem,
                    tugas = tugas!!,
                    uts = uts!!,
                    uas = uas!!,
                )
            } else {
                repository.addGrade(
                    settings = current.settings,
                    nim = nim,
                    nama = nama,
                    mataKuliah = mk,
                    semester = sem,
                    tugas = tugas!!,
                    uts = uts!!,
                    uas = uas!!,
                )
            }

            when (result) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            formState = null,
                            connectionState = ConnectionState.CONNECTED,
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
        _uiState.update { it.copy(pendingDelete = item) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val current = _uiState.value
        val item = current.pendingDelete ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            when (val result = repository.deleteGrade(current.settings, item)) {
                is GasResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingDelete = null,
                            isDeleting = false,
                            connectionState = ConnectionState.CONNECTED,
                        )
                    }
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
        val records = _uiState.value.allGrades
        if (records.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Belum ada data nilai untuk diekspor."))
            }
            return
        }
        viewModelScope.launch {
            _events.emit(UiEvent.ShareCsv(GradeHelper.toCsv(records)))
        }
    }
}
