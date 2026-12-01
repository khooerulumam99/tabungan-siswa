package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.AiTargetContext
import com.example.ai.configureAppCheck
import com.example.auth.LocalSessionManager
import com.example.auth.LocalUserSession
import com.example.auth.NameAuthScreen
import com.example.auth.SessionState
import com.example.data.local.TabunganDatabase
import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.data.model.TransactionType
import com.example.data.repository.SavingsRepository
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ManageClassesDialog
import com.example.ui.components.ProfileSettingsDialog
import com.example.ui.components.StudentFormDialog
import com.example.ui.components.StudentTransactionsModal
import com.example.ui.components.TransactionFormDialog
import com.example.ui.components.TransactionReceiptDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.TabunganSiswaTheme
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.DashboardOverview
import com.example.ui.viewmodel.SavingsViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.filterAndSortStudentTransactions
import com.example.util.buildRecapSummaryText
import com.example.util.buildReceiptText
import com.example.util.generateCsvReport
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val STUDENTS = "students"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val STUDENT_DETAIL = "student_detail/{studentId}"

    fun studentDetail(studentId: String) = "student_detail/$studentId"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(Routes.DASHBOARD, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
    NavTab(Routes.STUDENTS, "Siswa", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_students"),
    NavTab(Routes.TRANSACTIONS, "Mutasi", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    NavTab(Routes.REPORTS, "Laporan", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            TabunganSiswaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val sessionManager = remember(context) { LocalSessionManager(context.applicationContext) }
    val repository = remember(context) { SavingsRepository(context.applicationContext) }

    val sessionState by sessionManager.sessionState.collectAsStateWithLifecycle(initialValue = SessionState.Loading)
    val savedProfiles by repository.observeAllProfiles().collectAsStateWithLifecycle(initialValue = emptyList())

    when (val state = sessionState) {
        SessionState.Loading -> {
            LoadingStateView(message = "Memeriksa sesi masuk...")
        }
        SessionState.Unauthenticated -> {
            NameAuthScreen(
                savedProfiles = savedProfiles,
                onSignInWithName = { displayName, schoolName, existingUserId ->
                    val session = sessionManager.signInWithName(
                        displayName = displayName,
                        schoolName = schoolName,
                        existingUserId = existingUserId
                    )
                    repository.ensureUserProfile(
                        userId = session.userId,
                        displayName = session.displayName,
                        schoolName = session.schoolName
                    )
                }
            )
        }
        is SessionState.Authenticated -> {
            val session = state.session
            key(session.userId) {
                AuthenticatedTabunganApp(
                    session = session,
                    sessionManager = sessionManager
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedTabunganApp(
    session: LocalUserSession,
    sessionManager: LocalSessionManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: SavingsViewModel = viewModel(
        key = session.userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                SavingsViewModel(
                    repository = SavingsRepository(TabunganDatabase.getInstance(app)),
                    currentUserId = session.userId,
                    initialDisplayName = session.displayName,
                    initialSchoolName = session.schoolName
                )
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val overviewState by viewModel.overviewState.collectAsStateWithLifecycle()
    val filteredStudents by viewModel.filteredStudents.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val isActionLoading by viewModel.isActionLoading.collectAsStateWithLifecycle()

    val studentQuery by viewModel.studentSearchQuery.collectAsStateWithLifecycle()
    val selectedClassFilter by viewModel.selectedClassFilter.collectAsStateWithLifecycle()
    val selectedStatusFilter by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val txQuery by viewModel.txSearchQuery.collectAsStateWithLifecycle()
    val selectedTxTypeFilter by viewModel.selectedTxTypeFilter.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Modal Dialog States
    var showTxDialog by remember { mutableStateOf(false) }
    var txDialogStudentId by remember { mutableStateOf<String?>(null) }
    var txDialogInitialType by remember { mutableStateOf(TransactionType.SETOR) }

    var showStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    var showClassesDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var transactionsModalStudentId by remember { mutableStateOf<String?>(null) }
    var receiptTransaction by remember { mutableStateOf<SavingsTransaction?>(null) }
    var aiTargetContext by remember { mutableStateOf<AiTargetContext?>(null) }

    // CSV Export Launcher (zero storage permission)
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && csv != null) {
            scope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Laporan CSV berhasil disimpan")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Gagal menyimpan CSV: ${e.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.OpenReceipt -> receiptTransaction = event.transaction
            }
        }
    }

    fun openTransactionModal(studentId: String? = null, type: TransactionType = TransactionType.SETOR) {
        val students = (overviewState as? UiState.Success)?.data?.students.orEmpty()
        if (students.isEmpty()) {
            scope.launch {
                snackbarHostState.showSnackbar("Tambahkan siswa terlebih dahulu sebelum mencatat transaksi.")
            }
            editingStudent = null
            showStudentDialog = true
            return
        }
        txDialogStudentId = studentId
        txDialogInitialType = type
        showTxDialog = true
    }

    fun shareText(title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    val isMainTab = mainTabs.any { it.route == currentRoute }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isMainTab && !useNavRail) {
                    NavigationBar {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isMainTab && overviewState is UiState.Success) {
                    when (currentRoute) {
                        Routes.DASHBOARD, Routes.TRANSACTIONS -> {
                            ExtendedFloatingActionButton(
                                onClick = { openTransactionModal(null, TransactionType.SETOR) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.testTag("fab_new_transaction")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Catat Transaksi")
                            }
                        }
                        Routes.STUDENTS -> {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingStudent = null
                                    showStudentDialog = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.testTag("fab_add_student")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tambah Siswa")
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isMainTab && useNavRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (val state = overviewState) {
                    is UiState.Loading -> LoadingStateView()
                    is UiState.Error -> ErrorStateView(message = state.message)
                    is UiState.Success -> {
                        val overview: DashboardOverview = state.data
                        NavHost(
                            navController = navController,
                            startDestination = Routes.DASHBOARD,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(Routes.DASHBOARD) {
                                DashboardScreen(
                                    overview = overview,
                                    onDepositClick = { openTransactionModal(null, TransactionType.SETOR) },
                                    onWithdrawClick = { openTransactionModal(null, TransactionType.TARIK) },
                                    onAddStudentClick = {
                                        editingStudent = null
                                        showStudentDialog = true
                                    },
                                    onManageClassesClick = { showClassesDialog = true },
                                    onOpenSettingsClick = { showSettingsDialog = true },
                                    onOpenAiAssistantClick = {
                                        aiViewModel.reset()
                                        aiTargetContext = AiTargetContext.SchoolOverview(overview)
                                    },
                                    onViewAllStudents = {
                                        navController.navigate(Routes.STUDENTS) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onViewAllTransactions = {
                                        navController.navigate(Routes.TRANSACTIONS) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onStudentClick = { st ->
                                        navController.navigate(Routes.studentDetail(st.id))
                                    },
                                    onTransactionClick = { tx -> receiptTransaction = tx }
                                )
                            }

                            composable(Routes.STUDENTS) {
                                StudentsScreen(
                                    allStudentsCount = overview.students.size,
                                    filteredStudents = filteredStudents,
                                    availableClasses = overview.classSummaries.map { it.className },
                                    searchQuery = studentQuery,
                                    selectedClassFilter = selectedClassFilter,
                                    selectedStatusFilter = selectedStatusFilter,
                                    onSearchChange = { viewModel.studentSearchQuery.value = it },
                                    onClassFilterChange = { viewModel.selectedClassFilter.value = it },
                                    onStatusFilterChange = { viewModel.selectedStatusFilter.value = it },
                                    onManageClassesClick = { showClassesDialog = true },
                                    onAddStudentClick = {
                                        editingStudent = null
                                        showStudentDialog = true
                                    },
                                    onStudentClick = { st ->
                                        navController.navigate(Routes.studentDetail(st.id))
                                    },
                                    onStudentTransactionsClick = { st ->
                                        transactionsModalStudentId = st.id
                                    },
                                    onQuickDeposit = { st -> openTransactionModal(st.id, TransactionType.SETOR) },
                                    onQuickWithdraw = { st -> openTransactionModal(st.id, TransactionType.TARIK) }
                                )
                            }

                            composable(Routes.TRANSACTIONS) {
                                TransactionsScreen(
                                    allTransactionsCount = overview.transactions.size,
                                    filteredTransactions = filteredTransactions,
                                    searchQuery = txQuery,
                                    selectedTypeFilter = selectedTxTypeFilter,
                                    onSearchChange = { viewModel.txSearchQuery.value = it },
                                    onTypeFilterChange = { viewModel.selectedTxTypeFilter.value = it },
                                    onNewTransactionClick = { openTransactionModal(null, TransactionType.SETOR) },
                                    onTransactionClick = { tx -> receiptTransaction = tx }
                                )
                            }

                            composable(Routes.REPORTS) {
                                ReportsScreen(
                                    overview = overview,
                                    onExportCsvClick = {
                                        pendingCsvContent = generateCsvReport(
                                            students = overview.students,
                                            transactions = overview.transactions
                                        )
                                        csvLauncher.launch("laporan_tabungan_siswa.csv")
                                    },
                                    onShareSummaryClick = {
                                        val recap = buildRecapSummaryText(
                                            schoolName = overview.profile?.schoolName.orEmpty(),
                                            students = overview.students,
                                            totalBalance = overview.totalBalance,
                                            totalDeposited = overview.totalDeposited,
                                            totalWithdrawn = overview.totalWithdrawn
                                        )
                                        shareText("Rekap Tabungan Siswa", recap)
                                    },
                                    onOpenSettingsClick = { showSettingsDialog = true },
                                    onOpenAiAssistantClick = {
                                        aiViewModel.reset()
                                        aiTargetContext = AiTargetContext.SchoolOverview(overview)
                                    },
                                    onStudentClick = { st ->
                                        navController.navigate(Routes.studentDetail(st.id))
                                    }
                                )
                            }

                            composable(
                                route = Routes.STUDENT_DETAIL,
                                arguments = listOf(navArgument("studentId") { type = NavType.StringType })
                            ) { entry ->
                                val studentId = entry.arguments?.getString("studentId").orEmpty()
                                val student = overview.students.firstOrNull { it.id == studentId }
                                val studentTxs = filterAndSortStudentTransactions(
                                    transactions = overview.transactions,
                                    studentId = studentId
                                )
                                StudentDetailScreen(
                                    student = student,
                                    transactions = studentTxs,
                                    onBack = { navController.popBackStack() },
                                    onDepositClick = { st -> openTransactionModal(st.id, TransactionType.SETOR) },
                                    onWithdrawClick = { st -> openTransactionModal(st.id, TransactionType.TARIK) },
                                    onEditClick = { st ->
                                        editingStudent = st
                                        showStudentDialog = true
                                    },
                                    onDeleteStudent = { st ->
                                        viewModel.deleteStudent(st.id) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onOpenAiAssistantClick = { st ->
                                        aiViewModel.reset()
                                        aiTargetContext = AiTargetContext.StudentFocus(
                                            student = st,
                                            transactions = studentTxs,
                                            schoolName = overview.profile?.schoolName.orEmpty()
                                        )
                                    },
                                    onTransactionClick = { tx -> receiptTransaction = tx }
                                )
                            }
                        }

                        // Modals
                        if (showTxDialog) {
                            TransactionFormDialog(
                                students = overview.students,
                                initialStudentId = txDialogStudentId,
                                initialType = txDialogInitialType,
                                isLoading = isActionLoading,
                                onDismiss = { showTxDialog = false },
                                onSubmit = { studentId, type, amount, method, note ->
                                    viewModel.recordTransaction(
                                        studentId = studentId,
                                        type = type,
                                        amount = amount,
                                        paymentMethod = method,
                                        note = note,
                                        onDone = { showTxDialog = false }
                                    )
                                }
                            )
                        }

                        if (showStudentDialog) {
                            StudentFormDialog(
                                classes = overview.classes,
                                existingStudent = editingStudent,
                                isLoading = isActionLoading,
                                onDismiss = { showStudentDialog = false },
                                onSubmit = { id, nis, fullName, classId, className, guardian, phone, target, status, initBalance ->
                                    viewModel.saveStudent(
                                        studentId = id,
                                        nis = nis,
                                        fullName = fullName,
                                        classId = classId,
                                        className = className,
                                        guardianName = guardian,
                                        guardianPhone = phone,
                                        targetAmount = target,
                                        status = status,
                                        initialBalance = initBalance,
                                        onDone = { showStudentDialog = false }
                                    )
                                }
                            )
                        }

                        if (showClassesDialog) {
                            ManageClassesDialog(
                                classes = overview.classes,
                                students = overview.students,
                                isLoading = isActionLoading,
                                onDismiss = { showClassesDialog = false },
                                onSaveClass = { id, name, teacher, desc, onDone ->
                                    viewModel.saveSchoolClass(id, name, teacher, desc, onDone)
                                },
                                onDeleteClass = { id -> viewModel.deleteSchoolClass(id) }
                            )
                        }

                        if (showSettingsDialog) {
                            ProfileSettingsDialog(
                                profile = overview.profile,
                                activeUserName = session.displayName,
                                isLoading = isActionLoading,
                                onDismiss = { showSettingsDialog = false },
                                onSaveProfile = { displayName, schoolName ->
                                    viewModel.updateSchoolProfile(displayName, schoolName) {
                                        scope.launch {
                                            sessionManager.updateSessionName(displayName, schoolName)
                                        }
                                        showSettingsDialog = false
                                    }
                                },
                                onSignOut = {
                                    showSettingsDialog = false
                                    scope.launch {
                                        sessionManager.signOut()
                                    }
                                }
                            )
                        }

                        transactionsModalStudentId?.let { modalStudentId ->
                            overview.students.firstOrNull { it.id == modalStudentId }?.let { modalStudent ->
                                StudentTransactionsModal(
                                    student = modalStudent,
                                    allTransactions = overview.transactions,
                                    onDismiss = { transactionsModalStudentId = null },
                                    onTransactionClick = { tx -> receiptTransaction = tx },
                                    onOpenStudentDetail = { st ->
                                        navController.navigate(Routes.studentDetail(st.id))
                                    },
                                    onAddTransactionClick = { st ->
                                        openTransactionModal(st.id, TransactionType.SETOR)
                                    }
                                )
                            }
                        }

                        receiptTransaction?.let { tx ->
                            TransactionReceiptDialog(
                                transaction = tx,
                                schoolName = overview.profile?.schoolName.orEmpty(),
                                isLoading = isActionLoading,
                                onDismiss = { receiptTransaction = null },
                                onShareReceipt = {
                                    val text = buildReceiptText(overview.profile?.schoolName.orEmpty(), tx)
                                    shareText("Bukti Transaksi ${tx.studentName}", text)
                                },
                                onReverseTransaction = {
                                    viewModel.reverseAndDeleteTransaction(tx) {
                                        receiptTransaction = null
                                    }
                                }
                            )
                        }

                        aiTargetContext?.let { target ->
                            AiAssistantSheet(
                                targetContext = target,
                                uiState = aiUiState,
                                onAskPrompt = { instruction, label ->
                                    aiViewModel.askAi(
                                        targetContext = target,
                                        instruction = instruction,
                                        promptLabel = label
                                    )
                                },
                                onRetry = { aiViewModel.retryLast() },
                                onShareResult = { title, text -> shareText(title, text) },
                                onCopiedNotice = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Hasil analisis AI disalin ke papan klip")
                                    }
                                },
                                onDismiss = {
                                    aiViewModel.reset()
                                    aiTargetContext = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
