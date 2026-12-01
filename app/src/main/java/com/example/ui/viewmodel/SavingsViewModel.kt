package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsTransaction
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.repository.SavingsRepository
import com.example.util.formatDayLabel
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DailyCashflowPoint(
    val label: String,
    val depositTotal: Long,
    val withdrawTotal: Long
)

data class ClassSummary(
    val className: String,
    val studentCount: Int,
    val totalBalance: Long,
    val schoolClass: SchoolClass? = null
)

data class DashboardOverview(
    val profile: UserProfile?,
    val classes: List<SchoolClass>,
    val students: List<Student>,
    val transactions: List<SavingsTransaction>,
    val totalBalance: Long,
    val totalDeposited: Long,
    val totalWithdrawn: Long,
    val activeStudentsCount: Int,
    val classSummaries: List<ClassSummary>,
    val weeklyCashflow: List<DailyCashflowPoint>,
    val topSavers: List<Student>
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class OpenReceipt(val transaction: SavingsTransaction) : UiEvent
}

class SavingsViewModel(
    private val repository: SavingsRepository,
    private val currentUserId: String,
    initialDisplayName: String = "Petugas Tabungan",
    initialSchoolName: String = ""
) : ViewModel() {

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    val studentSearchQuery = MutableStateFlow("")
    val selectedClassFilter = MutableStateFlow("SEMUA")
    val selectedStatusFilter = MutableStateFlow("SEMUA")

    val txSearchQuery = MutableStateFlow("")
    val selectedTxTypeFilter = MutableStateFlow("SEMUA")

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.ensureUserProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName,
                    schoolName = initialSchoolName
                )
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> emit(handleStreamError("profile", error)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val classesState: StateFlow<UiState<List<SchoolClass>>> =
        repository.observeClasses(currentUserId)
            .map<List<SchoolClass>, UiState<List<SchoolClass>>> { UiState.Success(it) }
            .catch { error -> emit(handleStreamError("classes", error)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(currentUserId)
            .map<List<Student>, UiState<List<Student>>> { UiState.Success(it) }
            .catch { error -> emit(handleStreamError("students", error)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val transactionsState: StateFlow<UiState<List<SavingsTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<SavingsTransaction>, UiState<List<SavingsTransaction>>> { UiState.Success(it) }
            .catch { error -> emit(handleStreamError("transactions", error)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val overviewState: StateFlow<UiState<DashboardOverview>> = combine(
        profileState,
        classesState,
        studentsState,
        transactionsState
    ) { profState, clsState, stuState, txState ->
        val firstError = listOf(profState, clsState, stuState, txState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (firstError != null) {
            return@combine firstError
        }
        val anyLoading = listOf(stuState, txState, clsState).any { it is UiState.Loading }
        if (anyLoading) {
            return@combine UiState.Loading
        }

        val profile = (profState as? UiState.Success)?.data
        val classes = (clsState as? UiState.Success)?.data.orEmpty()
        val students = (stuState as? UiState.Success)?.data.orEmpty()
        val transactions = (txState as? UiState.Success)?.data.orEmpty()

        val classMapByName = classes.associateBy { it.name.trim().lowercase() }
        val studentsByClass = students.groupBy { it.className.ifBlank { "Tanpa Kelas" } }
        val allClassNames = (classes.map { it.name } + studentsByClass.keys)
            .distinctBy { it.trim().lowercase() }
            .sortedBy { it.lowercase() }

        val classSummaries = allClassNames.map { clsName ->
            val matchedStudents = studentsByClass.entries
                .filter { it.key.trim().equals(clsName.trim(), ignoreCase = true) }
                .flatMap { it.value }
            ClassSummary(
                className = clsName,
                studentCount = matchedStudents.size,
                totalBalance = matchedStudents.sumOf { it.balance },
                schoolClass = classMapByName[clsName.trim().lowercase()]
            )
        }

        val weeklyCashflow = computeWeeklyCashflow(transactions)
        val topSavers = students
            .filter { it.balance > 0L }
            .sortedByDescending { it.balance }
            .take(5)

        UiState.Success(
            DashboardOverview(
                profile = profile,
                classes = classes,
                students = students,
                transactions = transactions,
                totalBalance = students.sumOf { it.balance },
                totalDeposited = students.sumOf { it.totalDeposited },
                totalWithdrawn = students.sumOf { it.totalWithdrawn },
                activeStudentsCount = students.count { it.studentStatus == StudentStatus.AKTIF },
                classSummaries = classSummaries,
                weeklyCashflow = weeklyCashflow,
                topSavers = topSavers
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val filteredStudents: StateFlow<List<Student>> = combine(
        studentsState,
        studentSearchQuery,
        selectedClassFilter,
        selectedStatusFilter
    ) { state, query, classFilter, statusFilter ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        filterStudents(
            students = list,
            query = query,
            classFilter = classFilter,
            statusFilter = statusFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val filteredTransactions: StateFlow<List<SavingsTransaction>> = combine(
        transactionsState,
        txSearchQuery,
        selectedTxTypeFilter
    ) { state, query, typeFilter ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        val q = query.trim().lowercase()
        list.filter { tx ->
            val matchesQuery = q.isEmpty() ||
                tx.studentName.lowercase().contains(q) ||
                tx.studentNis.lowercase().contains(q) ||
                tx.className.lowercase().contains(q) ||
                tx.note.lowercase().contains(q)
            val matchesType = typeFilter == "SEMUA" ||
                tx.type.equals(typeFilter, ignoreCase = true)
            matchesQuery && matchesType
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private fun handleStreamError(tag: String, error: Throwable): UiState.Error {
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing $tag", error)
        return UiState.Error(unwrapErrorMessage(error, "Gagal memuat data $tag"))
    }

    private fun unwrapErrorMessage(error: Throwable, fallback: String): String =
        error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback

    private fun computeWeeklyCashflow(transactions: List<SavingsTransaction>): List<DailyCashflowPoint> {
        val cal = Calendar.getInstance()
        val buckets = (6 downTo 0).map { daysAgo ->
            val c = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = c.timeInMillis
            val endMs = startMs + 86_400_000L
            Triple(formatDayLabel(Date(startMs)), startMs, endMs)
        }

        return buckets.map { (label, startMs, endMs) ->
            val dayTxs = transactions.filter { tx ->
                val ms = tx.createdAt ?: tx.updatedAt ?: System.currentTimeMillis()
                ms in startMs until endMs
            }
            DailyCashflowPoint(
                label = label,
                depositTotal = dayTxs.filter { it.transactionType == TransactionType.SETOR }.sumOf { it.amount },
                withdrawTotal = dayTxs.filter { it.transactionType == TransactionType.TARIK }.sumOf { it.amount }
            )
        }
    }

    fun updateSchoolProfile(displayName: String, schoolName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.updateSchoolProfile(currentUserId, displayName, schoolName)
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(UiEvent.ShowMessage("Profil sekolah berhasil diperbarui"))
                onDone()
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal memperbarui profil"), true))
            }
        }
    }

    fun saveSchoolClass(
        classId: String?,
        name: String,
        homeroomTeacher: String,
        description: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.saveSchoolClass(
                userId = currentUserId,
                classId = classId,
                name = name,
                homeroomTeacher = homeroomTeacher,
                description = description
            )
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(
                    UiEvent.ShowMessage(
                        if (classId.isNullOrBlank()) "Kelas berhasil ditambahkan" else "Data kelas diperbarui"
                    )
                )
                onDone()
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal menyimpan kelas"), true))
            }
        }
    }

    fun deleteSchoolClass(classId: String) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.deleteSchoolClass(currentUserId, classId)
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(UiEvent.ShowMessage("Kelas berhasil dihapus"))
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal menghapus kelas"), true))
            }
        }
    }

    fun saveStudent(
        studentId: String?,
        nis: String,
        fullName: String,
        classId: String,
        className: String,
        guardianName: String,
        guardianPhone: String,
        targetAmount: Long,
        status: StudentStatus,
        initialBalance: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.saveStudent(
                userId = currentUserId,
                studentId = studentId,
                nis = nis,
                fullName = fullName,
                classId = classId,
                className = className,
                guardianName = guardianName,
                guardianPhone = guardianPhone,
                targetAmount = targetAmount,
                status = status,
                initialBalance = initialBalance
            )
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(
                    UiEvent.ShowMessage(
                        if (studentId.isNullOrBlank()) "Siswa baru berhasil didaftarkan" else "Data siswa diperbarui"
                    )
                )
                onDone()
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal menyimpan data siswa"), true))
            }
        }
    }

    fun deleteStudent(studentId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.deleteStudent(currentUserId, studentId)
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(UiEvent.ShowMessage("Data siswa dan riwayatnya telah dihapus"))
                onDone()
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal menghapus siswa"), true))
            }
        }
    }

    fun recordTransaction(
        studentId: String,
        type: TransactionType,
        amount: Long,
        paymentMethod: PaymentMethod,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.recordTransaction(
                userId = currentUserId,
                studentId = studentId,
                type = type,
                amount = amount,
                paymentMethod = paymentMethod,
                note = note
            )
            _isActionLoading.value = false
            result.onSuccess { tx ->
                val label = if (type == TransactionType.SETOR) "Setoran berhasil dicatat" else "Penarikan berhasil dicatat"
                _events.emit(UiEvent.ShowMessage(label))
                onDone()
                _events.emit(UiEvent.OpenReceipt(tx))
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal mencatat transaksi"), true))
            }
        }
    }

    fun reverseAndDeleteTransaction(
        transaction: SavingsTransaction,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = repository.reverseAndDeleteTransaction(currentUserId, transaction)
            _isActionLoading.value = false
            result.onSuccess {
                _events.emit(UiEvent.ShowMessage("Transaksi dibatalkan & saldo dikembalikan"))
                onDone()
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(unwrapErrorMessage(err, "Gagal membatalkan transaksi"), true))
            }
        }
    }

    private companion object {
        const val TAG = "SavingsViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

internal fun filterStudents(
    students: List<Student>,
    query: String,
    classFilter: String = "SEMUA",
    statusFilter: String = "SEMUA"
): List<Student> {
    val q = query.trim().lowercase()
    return students.filter { s ->
        val matchesQuery = q.isEmpty() ||
            s.fullName.lowercase().contains(q) ||
            s.nis.lowercase().contains(q) ||
            s.id.lowercase().contains(q) ||
            s.guardianName.lowercase().contains(q)
        val matchesClass = classFilter == "SEMUA" ||
            s.className.equals(classFilter, ignoreCase = true)
        val matchesStatus = statusFilter == "SEMUA" ||
            s.status.equals(statusFilter, ignoreCase = true)
        matchesQuery && matchesClass && matchesStatus
    }
}

internal fun filterAndSortStudentTransactions(
    transactions: List<SavingsTransaction>,
    studentId: String,
    typeFilter: TransactionType? = null,
    newestFirst: Boolean = true
): List<SavingsTransaction> {
    val filtered = transactions.filter { tx ->
        tx.studentId == studentId && (typeFilter == null || tx.transactionType == typeFilter)
    }
    return if (newestFirst) {
        filtered.sortedByDescending { txTimestampMillis(it) }
    } else {
        filtered.sortedBy { txTimestampMillis(it) }
    }
}

private fun txTimestampMillis(tx: SavingsTransaction): Long {
    return tx.createdAt ?: tx.updatedAt ?: 0L
}
