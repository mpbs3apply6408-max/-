package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyErrorMessage
import com.example.data.model.Depositor
import com.example.data.model.Installment
import com.example.data.model.Loan
import com.example.data.model.Member
import com.example.data.model.SocietySummary
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import com.example.data.model.StaffUser
import com.example.data.model.UserProfile
import com.example.data.repository.SomitiRepository
import com.example.util.BanglaFormatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.max

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SomitiLedgerData(
    val profile: UserProfile? = null,
    val staffUsers: List<StaffUser> = emptyList(),
    val members: List<Member> = emptyList(),
    val depositors: List<Depositor> = emptyList(),
    val transactions: List<SocietyTransaction> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val installments: List<Installment> = emptyList(),
    val summary: SocietySummary = SocietySummary(),
) {
    fun findPersonName(personId: String, fallback: String = "অজানা ব্যক্তি"): String {
        members.firstOrNull { it.id == personId }?.let { return it.name }
        depositors.firstOrNull { it.id == personId }?.let { return it.name }
        return fallback.ifBlank { "অজানা ব্যক্তি" }
    }

    fun getDepositorNetFund(depositor: Depositor): Double {
        val hasInitialTxn = transactions.any {
            it.personId == depositor.id && it.type == SomitiConstants.TXN_JOMA && it.initialDepositEntry
        }
        val fallbackInitial = if (hasInitialTxn) 0.0 else depositor.initialDeposit
        val joma = transactions
            .filter { it.personId == depositor.id && it.type == SomitiConstants.TXN_JOMA }
            .sumOf { it.amount }
        val khoroch = transactions
            .filter { it.personId == depositor.id && it.type == SomitiConstants.TXN_KHOROCH }
            .sumOf { it.amount }
        return fallbackInitial + joma - khoroch
    }

    fun getLoanCollected(loanId: String): Double {
        return installments.filter { it.loanId == loanId }.sumOf { it.amount }
    }

    fun getLoanRemaining(loan: Loan): Double {
        return max(0.0, loan.totalPayable - getLoanCollected(loan.id))
    }

    fun getMemberRemainingLoan(memberId: String): Double {
        return loans.filter { it.personId == memberId }.sumOf { getLoanRemaining(it) }
    }

    fun getMemberLoanCount(memberId: String): Int {
        return loans.count { it.personId == memberId }
    }
}

data class BannerMessage(
    val text: String,
    val isError: Boolean = false,
)

class SomitiViewModel(
    private val repository: SomitiRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    networkFlow: Flow<Boolean>,
) : ViewModel() {

    private companion object {
        const val TAG = "SomitiVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _banner = MutableStateFlow<BannerMessage?>(null)
    val banner: StateFlow<BannerMessage?> = _banner.asStateFlow()

    private val _lastSyncTime = MutableStateFlow(BanglaFormatters.currentTimeBangla())
    val lastSyncTime: StateFlow<String> = _lastSyncTime.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = true,
        )

    private val baseDataFlow = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeMembers(currentUserId),
        repository.observeDepositors(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observeLoans(currentUserId),
    ) { profile, members, depositors, transactions, loans ->
        TempFive(profile, members, depositors, transactions, loans)
    }

    val uiState: StateFlow<UiState<SomitiLedgerData>> = combine(
        baseDataFlow,
        repository.observeInstallments(currentUserId),
        repository.observeStaffUsers(currentUserId),
    ) { base, installments, staffUsers ->
        val summary = computeSummary(
            members = base.members,
            depositors = base.depositors,
            transactions = base.transactions,
            loans = base.loans,
            installments = installments,
        )
        SomitiLedgerData(
            profile = base.profile,
            staffUsers = staffUsers,
            members = base.members,
            depositors = base.depositors,
            transactions = base.transactions,
            loans = base.loans,
            installments = installments,
            summary = summary,
        )
    }
        .map<SomitiLedgerData, UiState<SomitiLedgerData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cooperative ledger", rootError)
            emit(UiState.Error(friendlyErrorMessage(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName, userEmail)
        }
    }

    private data class TempFive(
        val profile: UserProfile?,
        val members: List<Member>,
        val depositors: List<Depositor>,
        val transactions: List<SocietyTransaction>,
        val loans: List<Loan>,
    )

    private fun computeSummary(
        members: List<Member>,
        depositors: List<Depositor>,
        transactions: List<SocietyTransaction>,
        loans: List<Loan>,
        installments: List<Installment>,
    ): SocietySummary {
        val totalAdmissionFees = members.sumOf { it.admissionFee }
        val totalInitialDeposits = depositors.sumOf { it.initialDeposit }
        val totalJoma = transactions.filter { it.type == SomitiConstants.TXN_JOMA }.sumOf { it.amount }
        val totalKhoroch = transactions.filter { it.type == SomitiConstants.TXN_KHOROCH }.sumOf { it.amount }

        val missingInitials = depositors.sumOf { dep ->
            val hasInitialTxn = transactions.any {
                it.personId == dep.id && it.type == SomitiConstants.TXN_JOMA && it.initialDepositEntry
            }
            if (hasInitialTxn) 0.0 else dep.initialDeposit
        }

        val totalDepositsWithAdmissionFee = totalAdmissionFees + missingInitials + totalJoma - totalKhoroch
        val totalDueLoans = loans.sumOf { loan ->
            val collected = installments.filter { it.loanId == loan.id }.sumOf { it.amount }
            max(0.0, loan.totalPayable - collected)
        }
        val netFundsAfterLoan = totalDepositsWithAdmissionFee - totalDueLoans
        val totalInstallmentsCollected = installments.sumOf { it.amount }

        return SocietySummary(
            totalMembers = members.size,
            totalDepositors = depositors.size,
            totalAdmissionFees = totalAdmissionFees,
            totalInitialDeposits = totalInitialDeposits,
            totalJoma = totalJoma,
            totalKhoroch = totalKhoroch,
            totalDepositsWithAdmissionFee = totalDepositsWithAdmissionFee,
            totalDueLoans = totalDueLoans,
            netFundsAfterLoan = netFundsAfterLoan,
            totalInstallmentsCollected = totalInstallmentsCollected,
        )
    }

    fun showBanner(text: String, isError: Boolean = false) {
        _banner.value = BannerMessage(text = text, isError = isError)
    }

    fun dismissBanner() {
        _banner.value = null
    }

    private fun operatorName(ledger: SomitiLedgerData?): String {
        val activeOp = ledger?.profile?.activeOperatorName?.trim().orEmpty()
        if (activeOp.isNotEmpty()) return activeOp
        return ledger?.profile?.displayName?.ifBlank { userDisplayName }
            ?: userDisplayName.ifBlank { "অ্যাডমিন" }
    }

    fun toggleRole(targetRole: String) {
        viewModelScope.launch {
            val res = repository.updateActiveRole(targetRole)
            if (res.isSuccess) {
                val label = if (targetRole == SomitiConstants.ROLE_ADMIN) "অ্যাডমিন" else "মাঠকর্মী"
                showBanner("রোল পরিবর্তন করে '$label' মোড চালু করা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun updateSocietySettings(
        displayName: String,
        societyName: String,
        societyAddress: String,
        societyPhone: String,
        defaultLoanProfitPercent: Double,
    ) {
        viewModelScope.launch {
            val res = repository.updateSocietySettings(
                displayName = displayName,
                societyName = societyName,
                societyAddress = societyAddress,
                societyPhone = societyPhone,
                defaultLoanProfitPercent = defaultLoanProfitPercent,
            )
            if (res.isSuccess) {
                showBanner("সমিতির সেটিংস সফলভাবে সংরক্ষণ করা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun switchActiveOperator(staffUser: StaffUser?) {
        viewModelScope.launch {
            val operatorId = staffUser?.id.orEmpty()
            val operatorName = staffUser?.fullName.orEmpty()
            val role = staffUser?.role ?: SomitiConstants.ROLE_ADMIN
            val res = repository.switchActiveOperator(
                operatorId = operatorId,
                operatorName = operatorName,
                role = role,
            )
            if (res.isSuccess) {
                val label = if (staffUser == null) {
                    "মূল Google অ্যাকাউন্ট (অ্যাডমিন) সক্রিয় করা হয়েছে।"
                } else {
                    val roleBn = if (role == SomitiConstants.ROLE_ADMIN) "অ্যাডমিন" else "মাঠকর্মী"
                    "অপারেটর \"${staffUser.fullName}\" ($roleBn) হিসেবে চালু করা হয়েছে।"
                }
                showBanner(label)
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun saveStaffUser(
        editId: String?,
        fullName: String,
        identifier: String,
        phone: String,
        designation: String,
        role: String,
        status: String,
        notes: String,
        ledger: SomitiLedgerData?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveStaffUser(
                editId = editId,
                fullName = fullName,
                identifier = identifier,
                phone = phone,
                designation = designation,
                role = role,
                status = status,
                notes = notes,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                val msg = if (editId.isNullOrBlank()) {
                    "নতুন ইউজার \"$fullName\" সফলভাবে যোগ করা হয়েছে।"
                } else {
                    "ইউজার $fullName-এর তথ্য আপডেট করা হয়েছে।"
                }
                showBanner(msg)
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteStaffUser(staffUser: StaffUser, currentActiveOperatorId: String) {
        viewModelScope.launch {
            val res = repository.deleteStaffUser(staffUser.id)
            if (res.isSuccess) {
                if (currentActiveOperatorId == staffUser.id) {
                    repository.switchActiveOperator("", "", SomitiConstants.ROLE_ADMIN)
                }
                showBanner("ইউজার \"${staffUser.fullName}\" মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _isSyncing.value = true
            if (isOnline.value) {
                repository.syncPendingWrites()
            }
            _lastSyncTime.value = BanglaFormatters.currentTimeBangla()
            _isSyncing.value = false
            val msg = if (isOnline.value) {
                "অনলাইন ক্লাউড ও অফলাইন ক্যাশ সফলভাবে সিঙ্ক হয়েছে।"
            } else {
                "অফলাইন মোড: সকল পরিবর্তন ফোনে সংরক্ষিত আছে; অনলাইন হলে স্বয়ংক্রিয় সিঙ্ক হবে।"
            }
            showBanner(msg)
        }
    }

    fun saveMember(
        editId: String?,
        name: String,
        phone: String,
        joinDate: String,
        address: String,
        admissionFee: Double,
        status: String,
        ledger: SomitiLedgerData?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveMember(
                editId = editId,
                name = name,
                phone = phone,
                joinDate = joinDate,
                address = address,
                admissionFee = admissionFee,
                status = status,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                val msg = if (editId.isNullOrBlank()) {
                    "নতুন ঋণগ্রহীতা সদস্য \"$name\" যোগ করা হয়েছে (ভর্তি ফি ${BanglaFormatters.formatMoney(admissionFee)} আমানতে যুক্ত হয়েছে)।"
                } else {
                    "সদস্য $name-এর তথ্য আপডেট করা হয়েছে।"
                }
                showBanner(msg)
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteMember(memberId: String) {
        viewModelScope.launch {
            val res = repository.deleteMember(memberId)
            if (res.isSuccess) {
                showBanner("সদস্যের তথ্য মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun saveDepositor(
        editId: String?,
        name: String,
        managementRole: String,
        phone: String,
        startDate: String,
        address: String,
        initialDeposit: Double,
        status: String,
        ledger: SomitiLedgerData?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveDepositor(
                editId = editId,
                name = name,
                managementRole = managementRole,
                phone = phone,
                startDate = startDate,
                address = address,
                initialDeposit = initialDeposit,
                status = status,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                val msg = if (editId.isNullOrBlank()) {
                    "নতুন আমানতকারী / পরিচালক \"$name\" সফলভাবে যোগ করা হয়েছে।"
                } else {
                    "আমানতকারী / পরিচালক $name-এর তথ্য আপডেট করা হয়েছে।"
                }
                showBanner(msg)
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteDepositor(depositorId: String) {
        viewModelScope.launch {
            val res = repository.deleteDepositor(depositorId)
            if (res.isSuccess) {
                showBanner("আমানতকারী / পরিচালকের তথ্য মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun saveTransaction(
        editId: String?,
        personId: String,
        personName: String,
        personKind: String,
        type: String,
        expenseCategory: String,
        date: String,
        amount: Double,
        note: String,
        ledger: SomitiLedgerData?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveTransaction(
                editId = editId,
                personId = personId,
                personName = personName,
                personKind = personKind,
                type = type,
                expenseCategory = expenseCategory,
                date = date,
                amount = amount,
                note = note,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                val catSuffix = if (type == SomitiConstants.TXN_KHOROCH && expenseCategory.isNotBlank()) " [$expenseCategory]" else ""
                val msg = if (editId.isNullOrBlank()) {
                    "$type$catSuffix (${BanglaFormatters.formatMoney(amount)}) সফলভাবে সংরক্ষিত হয়েছে।"
                } else {
                    "জমা / খরচ লেনদেন আপডেট করা হয়েছে।"
                }
                showBanner(msg)
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteTransaction(txnId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(txnId)
            if (res.isSuccess) {
                showBanner("লেনদেনটি মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun createLoan(
        memberId: String,
        memberName: String,
        issueDate: String,
        principal: Double,
        totalPayable: Double,
        ledger: SomitiLedgerData?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.createLoan(
                memberId = memberId,
                memberName = memberName,
                issueDate = issueDate,
                principal = principal,
                totalPayable = totalPayable,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                showBanner("সদস্য $memberName-কে ${BanglaFormatters.formatMoney(principal)} ঋণ প্রদান করা হয়েছে।")
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteLoan(loanId: String, ledger: SomitiLedgerData) {
        viewModelScope.launch {
            val associatedIds = ledger.installments.filter { it.loanId == loanId }.map { it.id }
            val res = repository.deleteLoan(loanId, associatedIds)
            if (res.isSuccess) {
                showBanner("ঋণ এবং সংশ্লিষ্ট কিস্তিগুলো মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun collectInstallment(
        loan: Loan,
        amount: Double,
        date: String,
        ledger: SomitiLedgerData,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val remaining = ledger.getLoanRemaining(loan)
            val res = repository.collectInstallment(
                loan = loan,
                currentRemainingDue = remaining,
                amount = amount,
                date = date,
                createdByName = operatorName(ledger),
            )
            if (res.isSuccess) {
                val displayName = ledger.findPersonName(loan.personId, loan.personName)
                showBanner("$displayName-এর ${BanglaFormatters.formatMoney(amount)} কিস্তি আদায় হয়েছে।")
                onDone()
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun deleteInstallment(installment: Installment, ledger: SomitiLedgerData) {
        viewModelScope.launch {
            val loan = ledger.loans.firstOrNull { it.id == installment.loanId }
            val remainingAfterDelete = if (loan != null) {
                val collectedWithoutThis = ledger.installments
                    .filter { it.loanId == loan.id && it.id != installment.id }
                    .sumOf { it.amount }
                max(0.0, loan.totalPayable - collectedWithoutThis)
            } else {
                0.0
            }
            val res = repository.deleteInstallment(installment, loan, remainingAfterDelete)
            if (res.isSuccess) {
                showBanner("কিস্তির এন্ট্রি মুছে ফেলা হয়েছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            try {
                val parsed = BanglaFormatters.parseJsonBackup(rawJson)
                val res = repository.importJsonBackup(parsed)
                if (res.isSuccess) {
                    showBanner("JSON ব্যাকআপ সফলভাবে রিস্টোর হয়েছে।")
                } else {
                    showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
                }
            } catch (e: Exception) {
                showBanner("সঠিক JSON ব্যাকআপ ফাইল নয়: ${e.localizedMessage ?: ""}", isError = true)
            }
        }
    }

    fun resetSocietyData(ledger: SomitiLedgerData) {
        viewModelScope.launch {
            val res = repository.resetSocietyLedger(
                memberIds = ledger.members.map { it.id },
                depositorIds = ledger.depositors.map { it.id },
                txnIds = ledger.transactions.map { it.id },
                loanIds = ledger.loans.map { it.id },
                installmentIds = ledger.installments.map { it.id },
            )
            if (res.isSuccess) {
                showBanner("সমিতির সব হিসাব খালি করা হয়েছে। আপনার সাইন-ইন অ্যাকাউন্ট বহাল আছে।")
            } else {
                showBanner(friendlyErrorMessage(res.exceptionOrNull()!!), isError = true)
            }
        }
    }
}
