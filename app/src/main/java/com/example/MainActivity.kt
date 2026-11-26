package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.Depositor
import com.example.data.model.Loan
import com.example.data.model.Member
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import com.example.data.model.StaffUser
import com.example.data.repository.SomitiRepository
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DepositorEditorDialog
import com.example.ui.components.InlineBanner
import com.example.ui.components.InstallmentCollectDialog
import com.example.ui.components.LoanIssueDialog
import com.example.ui.components.MemberEditorDialog
import com.example.ui.components.SomitiTopHeader
import com.example.ui.components.StaffUserEditorDialog
import com.example.ui.components.TransactionEditorDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DepositorsScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.SomitiTheme
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.ui.viewmodel.SomitiViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SomitiTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("dashboard", "ড্যাশবোর্ড", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    MEMBERS("members", "সদস্য", Icons.Rounded.Groups, Icons.Outlined.Groups),
    DEPOSITORS("depositors", "আমানতকারী", Icons.Rounded.Badge, Icons.Outlined.Badge),
    TRANSACTIONS("transactions", "জমা/খরচ", Icons.Rounded.CurrencyExchange, Icons.Outlined.CurrencyExchange),
    LOANS("loans", "ঋণ ও কিস্তি", Icons.Rounded.Payments, Icons.Outlined.Payments),
    BACKUP("backup", "ব্যাকআপ", Icons.Rounded.FileDownload, Icons.Outlined.FileDownload),
    SETTINGS("settings", "সেটিংস", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

private data class PendingConfirm(
    val title: String,
    val message: String,
    val onConfirm: () -> Unit,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SomitiTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            MainSomitiWorkspace(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: user.email ?: "সমিতি অ্যাডমিন",
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun MainSomitiWorkspace(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SomitiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = SomitiRepository(app)
                val netFlow = SomitiRepository.observeNetworkConnectivity(app)
                SomitiViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    networkFlow = netFlow,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val lastSyncTime by viewModel.lastSyncTime.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SomitiTab.DASHBOARD) }
    BackHandler(enabled = currentTab != SomitiTab.DASHBOARD) {
        currentTab = SomitiTab.DASHBOARD
    }

    // Modal state
    var showMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }

    var showDepositorDialog by remember { mutableStateOf(false) }
    var editingDepositor by remember { mutableStateOf<Depositor?>(null) }

    var showTxnDialog by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<SocietyTransaction?>(null) }

    var showLoanDialog by remember { mutableStateOf(false) }
    var preselectedLoanMemberId by remember { mutableStateOf<String?>(null) }

    var showInstallmentDialog by remember { mutableStateOf(false) }
    var preselectedInstLoanId by remember { mutableStateOf<String?>(null) }

    var showStaffUserDialog by remember { mutableStateOf(false) }
    var editingStaffUser by remember { mutableStateOf<StaffUser?>(null) }

    var pendingConfirm by remember { mutableStateOf<PendingConfirm?>(null) }

    // Pending export payloads for SAF CreateDocument launchers
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingJsonContent by remember { mutableStateOf<String?>(null) }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.showBanner(
                    if (ok) "CSV এক্সপোর্ট ফাইল সফলভাবে সংরক্ষিত হয়েছে।" else "CSV ফাইল সংরক্ষণ করা যায়নি।",
                    isError = !ok,
                )
            }
        }
    }

    val jsonCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingJsonContent
        pendingJsonContent = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.showBanner(
                    if (ok) "JSON ব্যাকআপ ফাইল সফলভাবে সংরক্ষিত হয়েছে।" else "JSON ফাইল সংরক্ষণ করা যায়নি।",
                    isError = !ok,
                )
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    viewModel.importJsonBackup(raw)
                } else {
                    viewModel.showBanner("JSON ফাইল পড়া যায়নি।", isError = true)
                }
            }
        }
    }

    val currentLedger = (uiState as? UiState.Success)?.data
    val activeRole = currentLedger?.profile?.activeRole ?: SomitiConstants.ROLE_ADMIN
    val isAdmin = activeRole == SomitiConstants.ROLE_ADMIN
    val societyTitle = currentLedger?.profile?.societyName?.ifBlank { SomitiConstants.SOCIETY_NAME }
        ?: SomitiConstants.SOCIETY_NAME
    val operatorName = currentLedger?.profile?.activeOperatorName?.ifBlank { null }
        ?: currentLedger?.profile?.displayName?.ifBlank { userDisplayName }
        ?: userDisplayName

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                SomitiTopHeader(
                    societyName = societyTitle,
                    operatorName = operatorName,
                    activeRole = activeRole,
                    isOnline = isOnline,
                    isSyncing = isSyncing,
                    onSyncClick = { viewModel.syncNow() },
                    onSettingsClick = { currentTab = SomitiTab.SETTINGS },
                    onBackupClick = { currentTab = SomitiTab.BACKUP },
                    onSignOutClick = {
                        pendingConfirm = PendingConfirm(
                            title = "লগআউট নিশ্চিত করুন",
                            message = "আপনি কি আপনার Google অ্যাকাউন্ট থেকে লগআউট করতে চান?",
                            onConfirm = { signOut(credentialManager, scope) },
                        )
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    val mobileTabs = listOf(
                        SomitiTab.DASHBOARD,
                        SomitiTab.MEMBERS,
                        SomitiTab.DEPOSITORS,
                        SomitiTab.TRANSACTIONS,
                        SomitiTab.LOANS,
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        mobileTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}"),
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SomitiTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1000.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            InlineBanner(banner = banner, onDismiss = { viewModel.dismissBanner() })
                        }

                        when (val state = uiState) {
                            UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "সমিতির হিসাব লোড হচ্ছে...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        Button(onClick = { viewModel.syncNow() }) {
                                            Text("আবার চেষ্টা করুন")
                                        }
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val ledger = state.data
                                when (currentTab) {
                                    SomitiTab.DASHBOARD -> DashboardScreen(
                                        ledger = ledger,
                                        lastSyncTime = lastSyncTime,
                                        onAddMemberClick = {
                                            editingMember = null
                                            showMemberDialog = true
                                        },
                                        onAddDepositorClick = {
                                            editingDepositor = null
                                            showDepositorDialog = true
                                        },
                                        onAddTransactionClick = {
                                            openTransactionModalOrWarn(ledger, viewModel) {
                                                editingTxn = null
                                                showTxnDialog = true
                                            }
                                        },
                                        onIssueLoanClick = {
                                            openLoanModalOrWarn(ledger, null, viewModel) { memberId ->
                                                preselectedLoanMemberId = memberId
                                                showLoanDialog = true
                                            }
                                        },
                                        onCollectInstallmentClick = {
                                            openInstallmentModalOrWarn(ledger, null, viewModel) { loanId ->
                                                preselectedInstLoanId = loanId
                                                showInstallmentDialog = true
                                            }
                                        },
                                        onOpenSettingsClick = { currentTab = SomitiTab.SETTINGS },
                                    )

                                    SomitiTab.MEMBERS -> MembersScreen(
                                        ledger = ledger,
                                        isAdmin = isAdmin,
                                        onAddMember = {
                                            editingMember = null
                                            showMemberDialog = true
                                        },
                                        onEditMember = { m ->
                                            editingMember = m
                                            showMemberDialog = true
                                        },
                                        onDeleteMember = { m ->
                                            pendingConfirm = PendingConfirm(
                                                title = "সদস্য মুছে ফেলা",
                                                message = "আপনি কি সদস্য ${m.name}-এর তথ্য মুছে ফেলতে চান?",
                                                onConfirm = { viewModel.deleteMember(m.id) },
                                            )
                                        },
                                        onIssueLoanToMember = { m ->
                                            preselectedLoanMemberId = m.id
                                            showLoanDialog = true
                                        },
                                    )

                                    SomitiTab.DEPOSITORS -> DepositorsScreen(
                                        ledger = ledger,
                                        isAdmin = isAdmin,
                                        onAddDepositor = {
                                            editingDepositor = null
                                            showDepositorDialog = true
                                        },
                                        onEditDepositor = { d ->
                                            editingDepositor = d
                                            showDepositorDialog = true
                                        },
                                        onDeleteDepositor = { d ->
                                            pendingConfirm = PendingConfirm(
                                                title = "আমানতকারী মুছে ফেলা",
                                                message = "আপনি কি আমানতকারী / পরিচালক ${d.name}-এর তথ্য মুছে ফেলতে চান?",
                                                onConfirm = { viewModel.deleteDepositor(d.id) },
                                            )
                                        },
                                    )

                                    SomitiTab.TRANSACTIONS -> TransactionsScreen(
                                        ledger = ledger,
                                        isAdmin = isAdmin,
                                        onAddTransaction = {
                                            openTransactionModalOrWarn(ledger, viewModel) {
                                                editingTxn = null
                                                showTxnDialog = true
                                            }
                                        },
                                        onEditTransaction = { t ->
                                            editingTxn = t
                                            showTxnDialog = true
                                        },
                                        onDeleteTransaction = { t ->
                                            pendingConfirm = PendingConfirm(
                                                title = "লেনদেন ডিলিট",
                                                message = "আপনি কি এই লেনদেনটি স্থায়ীভাবে মুছে ফেলতে চান?",
                                                onConfirm = { viewModel.deleteTransaction(t.id) },
                                            )
                                        },
                                    )

                                    SomitiTab.LOANS -> LoansScreen(
                                        ledger = ledger,
                                        isAdmin = isAdmin,
                                        onIssueLoan = {
                                            openLoanModalOrWarn(ledger, null, viewModel) { memberId ->
                                                preselectedLoanMemberId = memberId
                                                showLoanDialog = true
                                            }
                                        },
                                        onCollectInstallment = { loan ->
                                            openInstallmentModalOrWarn(ledger, loan?.id, viewModel) { loanId ->
                                                preselectedInstLoanId = loanId
                                                showInstallmentDialog = true
                                            }
                                        },
                                        onDeleteLoan = { loan ->
                                            pendingConfirm = PendingConfirm(
                                                title = "ঋণ ডিলিট",
                                                message = "আপনি কি এই ঋণটি (${loan.id}) এবং এর সাথে যুক্ত কিস্তিগুলো মুছে ফেলতে চান?",
                                                onConfirm = { viewModel.deleteLoan(loan.id, ledger) },
                                            )
                                        },
                                        onDeleteInstallment = { inst ->
                                            pendingConfirm = PendingConfirm(
                                                title = "কিস্তি ডিলিট",
                                                message = "আপনি কি এই কিস্তির এন্ট্রিটি মুছে ফেলতে চান?",
                                                onConfirm = { viewModel.deleteInstallment(inst, ledger) },
                                            )
                                        },
                                    )

                                    SomitiTab.BACKUP -> BackupScreen(
                                        activeRole = activeRole,
                                        isAdmin = isAdmin,
                                        onSwitchRole = { role -> viewModel.toggleRole(role) },
                                        onExportCsv = {
                                            pendingCsvContent = BanglaFormatters.buildCsvReport(
                                                summary = ledger.summary,
                                                members = ledger.members,
                                                depositors = ledger.depositors,
                                                transactions = ledger.transactions,
                                                loans = ledger.loans,
                                                installments = ledger.installments,
                                                depositorFundLookup = { d -> ledger.getDepositorNetFund(d) },
                                                memberDueLookup = { id -> ledger.getMemberRemainingLoan(id) },
                                                loanDueLookup = { l -> ledger.getLoanRemaining(l) },
                                                personNameLookup = { id, fb -> ledger.findPersonName(id, fb) },
                                            )
                                            csvCreateLauncher.launch("somobay_somiti_report_${BanglaFormatters.todayIsoDate()}.csv")
                                        },
                                        onExportJson = {
                                            pendingJsonContent = BanglaFormatters.buildJsonBackup(
                                                members = ledger.members,
                                                depositors = ledger.depositors,
                                                transactions = ledger.transactions,
                                                loans = ledger.loans,
                                                installments = ledger.installments,
                                            )
                                            jsonCreateLauncher.launch("somobay_somiti_backup_${BanglaFormatters.todayIsoDate()}.json")
                                        },
                                        onImportJson = {
                                            jsonRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                                        },
                                        onResetData = {
                                            pendingConfirm = PendingConfirm(
                                                title = "সমিতির ডেটা রিসেট",
                                                message = "আপনি কি সব সদস্য, আমানতকারী, লেনদেন, ঋণ ও কিস্তির রেকর্ড মুছে ফেলতে চান? আপনার Google অ্যাকাউন্ট বহাল থাকবে।",
                                                onConfirm = { viewModel.resetSocietyData(ledger) },
                                            )
                                        },
                                    )

                                    SomitiTab.SETTINGS -> SettingsScreen(
                                        ledger = ledger,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        isOnline = isOnline,
                                        lastSyncTime = lastSyncTime,
                                        isAdmin = isAdmin,
                                        onSwitchRole = { role -> viewModel.toggleRole(role) },
                                        onSwitchOperator = { staff -> viewModel.switchActiveOperator(staff) },
                                        onAddStaffUser = {
                                            editingStaffUser = null
                                            showStaffUserDialog = true
                                        },
                                        onEditStaffUser = { staff ->
                                            editingStaffUser = staff
                                            showStaffUserDialog = true
                                        },
                                        onDeleteStaffUser = { staff ->
                                            pendingConfirm = PendingConfirm(
                                                title = "ইউজার মুছে ফেলা",
                                                message = "আপনি কি ইউজার \"${staff.fullName}\"-কে তালিকা থেকে মুছে ফেলতে চান?",
                                                onConfirm = {
                                                    viewModel.deleteStaffUser(
                                                        staff,
                                                        ledger.profile?.activeOperatorId.orEmpty(),
                                                    )
                                                },
                                            )
                                        },
                                        onSaveSocietySettings = { displayName, societyName, address, phone, profit ->
                                            viewModel.updateSocietySettings(
                                                displayName = displayName,
                                                societyName = societyName,
                                                societyAddress = address,
                                                societyPhone = phone,
                                                defaultLoanProfitPercent = profit,
                                            )
                                        },
                                        onSyncNow = { viewModel.syncNow() },
                                        onOpenBackup = { currentTab = SomitiTab.BACKUP },
                                        onSignOutClick = {
                                            pendingConfirm = PendingConfirm(
                                                title = "লগআউট নিশ্চিত করুন",
                                                message = "আপনি কি আপনার Google অ্যাকাউন্ট থেকে লগআউট করতে চান?",
                                                onConfirm = { signOut(credentialManager, scope) },
                                            )
                                        },
                                        onValidationError = { msg -> viewModel.showBanner(msg, isError = true) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== DIALOGS ====================
    if (showMemberDialog) {
        MemberEditorDialog(
            editingMember = editingMember,
            onSave = { name, phone, joinDate, address, fee, status ->
                viewModel.saveMember(
                    editId = editingMember?.id,
                    name = name,
                    phone = phone,
                    joinDate = joinDate,
                    address = address,
                    admissionFee = fee,
                    status = status,
                    ledger = currentLedger,
                    onDone = {
                        showMemberDialog = false
                        editingMember = null
                    },
                )
            },
            onDismiss = {
                showMemberDialog = false
                editingMember = null
            },
        )
    }

    if (showDepositorDialog) {
        DepositorEditorDialog(
            editingDepositor = editingDepositor,
            onSave = { name, role, phone, startDate, address, initialDeposit, status ->
                viewModel.saveDepositor(
                    editId = editingDepositor?.id,
                    name = name,
                    managementRole = role,
                    phone = phone,
                    startDate = startDate,
                    address = address,
                    initialDeposit = initialDeposit,
                    status = status,
                    ledger = currentLedger,
                    onDone = {
                        showDepositorDialog = false
                        editingDepositor = null
                    },
                )
            },
            onDismiss = {
                showDepositorDialog = false
                editingDepositor = null
            },
        )
    }

    if (showTxnDialog && currentLedger != null) {
        TransactionEditorDialog(
            ledger = currentLedger,
            editingTxn = editingTxn,
            defaultType = SomitiConstants.TXN_JOMA,
            onSave = { personId, personName, personKind, type, expenseCategory, date, amount, note ->
                viewModel.saveTransaction(
                    editId = editingTxn?.id,
                    personId = personId,
                    personName = personName,
                    personKind = personKind,
                    type = type,
                    expenseCategory = expenseCategory,
                    date = date,
                    amount = amount,
                    note = note,
                    ledger = currentLedger,
                    onDone = {
                        showTxnDialog = false
                        editingTxn = null
                    },
                )
            },
            onDismiss = {
                showTxnDialog = false
                editingTxn = null
            },
        )
    }

    if (showLoanDialog && currentLedger != null) {
        LoanIssueDialog(
            members = currentLedger.members,
            preselectedMemberId = preselectedLoanMemberId,
            defaultProfitPercent = currentLedger.profile?.defaultLoanProfitPercent ?: 10.0,
            onSave = { memberId, memberName, issueDate, principal, totalPayable ->
                viewModel.createLoan(
                    memberId = memberId,
                    memberName = memberName,
                    issueDate = issueDate,
                    principal = principal,
                    totalPayable = totalPayable,
                    ledger = currentLedger,
                    onDone = {
                        showLoanDialog = false
                        preselectedLoanMemberId = null
                    },
                )
            },
            onDismiss = {
                showLoanDialog = false
                preselectedLoanMemberId = null
            },
        )
    }

    if (showInstallmentDialog && currentLedger != null) {
        val ongoingLoans = currentLedger.loans.filter { currentLedger.getLoanRemaining(it) > 0.0 }
        InstallmentCollectDialog(
            ledger = currentLedger,
            ongoingLoans = ongoingLoans,
            preselectedLoanId = preselectedInstLoanId,
            onSave = { loan, amount, date ->
                viewModel.collectInstallment(
                    loan = loan,
                    amount = amount,
                    date = date,
                    ledger = currentLedger,
                    onDone = {
                        showInstallmentDialog = false
                        preselectedInstLoanId = null
                    },
                )
            },
            onDismiss = {
                showInstallmentDialog = false
                preselectedInstLoanId = null
            },
        )
    }

    if (showStaffUserDialog) {
        StaffUserEditorDialog(
            editingUser = editingStaffUser,
            onSave = { fullName, identifier, phone, designation, role, status, notes ->
                viewModel.saveStaffUser(
                    editId = editingStaffUser?.id,
                    fullName = fullName,
                    identifier = identifier,
                    phone = phone,
                    designation = designation,
                    role = role,
                    status = status,
                    notes = notes,
                    ledger = currentLedger,
                    onDone = {
                        showStaffUserDialog = false
                        editingStaffUser = null
                    },
                )
            },
            onDismiss = {
                showStaffUserDialog = false
                editingStaffUser = null
            },
        )
    }

    val confirm = pendingConfirm
    if (confirm != null) {
        ConfirmActionDialog(
            title = confirm.title,
            message = confirm.message,
            onConfirm = confirm.onConfirm,
            onDismiss = { pendingConfirm = null },
        )
    }
}

private fun openTransactionModalOrWarn(
    ledger: SomitiLedgerData,
    viewModel: SomitiViewModel,
    onReady: () -> Unit,
) {
    if (ledger.members.isEmpty() && ledger.depositors.isEmpty()) {
        viewModel.showBanner(
            "জমা বা খরচ এন্ট্রি করার আগে অন্তত একজন আমানতকারী বা সদস্য যোগ করুন।",
            isError = true,
        )
    } else {
        onReady()
    }
}

private fun openLoanModalOrWarn(
    ledger: SomitiLedgerData,
    preselectedMemberId: String?,
    viewModel: SomitiViewModel,
    onReady: (String?) -> Unit,
) {
    if (ledger.members.isEmpty()) {
        viewModel.showBanner(
            "ঋণ দেওয়ার আগে অন্তত একজন সদস্য (ঋণগ্রহীতা) যোগ করুন।",
            isError = true,
        )
    } else {
        onReady(preselectedMemberId)
    }
}

private fun openInstallmentModalOrWarn(
    ledger: SomitiLedgerData,
    preselectedLoanId: String?,
    viewModel: SomitiViewModel,
    onReady: (String?) -> Unit,
) {
    val hasOngoing = ledger.loans.any { ledger.getLoanRemaining(it) > 0.0 }
    if (!hasOngoing) {
        viewModel.showBanner("বর্তমানে কোনো চলমান (Ongoing) ঋণ নেই।", isError = true)
    } else {
        onReady(preselectedLoanId)
    }
}
