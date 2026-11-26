package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Depositor
import com.example.data.model.Loan
import com.example.data.model.Member
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import com.example.data.model.StaffUser
import com.example.ui.theme.AmberLoan
import com.example.ui.theme.BlueMember
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PurpleInstallment
import com.example.ui.theme.TealSecondary
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters
import kotlin.math.roundToLong

@Composable
fun MemberEditorDialog(
    editingMember: Member?,
    onSave: (name: String, phone: String, joinDate: String, address: String, admissionFee: Double, status: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(editingMember) { mutableStateOf(editingMember?.name.orEmpty()) }
    var phone by remember(editingMember) { mutableStateOf(editingMember?.phone.orEmpty()) }
    var joinDate by remember(editingMember) { mutableStateOf(editingMember?.joinDate?.ifBlank { BanglaFormatters.todayIsoDate() } ?: BanglaFormatters.todayIsoDate()) }
    var address by remember(editingMember) { mutableStateOf(editingMember?.address.orEmpty()) }
    var admissionFeeText by remember(editingMember) {
        mutableStateOf(
            if (editingMember != null) {
                val v = editingMember.admissionFee
                if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
            } else "0"
        )
    }
    var status by remember(editingMember) { mutableStateOf(editingMember?.status ?: SomitiConstants.STATUS_ACTIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (editingMember == null) "নতুন সদস্য যোগ করুন (ঋণগ্রহীতা)" else "সদস্যের তথ্য আপডেট করুন",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "সদস্যরা সমিতি থেকে ঋণ নেবেন ও কিস্তি পরিশোধ করবেন",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueMember,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("সদস্যের পুরো নাম *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("member_name_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("member_phone_input"),
                )

                OutlinedTextField(
                    value = joinDate,
                    onValueChange = { joinDate = it },
                    label = { Text("যোগদানের তারিখ (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("member_date_input"),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("ঠিকানা *") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("member_address_input"),
                )

                OutlinedTextField(
                    value = admissionFeeText,
                    onValueChange = { admissionFeeText = it },
                    label = { Text("ভর্তি ফি (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("member_fee_input"),
                )

                Text(
                    text = "সদস্যের ভর্তি ফি স্বয়ংক্রিয়ভাবে সমিতির মোট আমানতের সাথে যুক্ত হবে।",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueMember,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SomitiConstants.STATUS_ACTIVE, SomitiConstants.STATUS_INACTIVE).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedPhone = phone.trim()
                    val trimmedAddr = address.trim()
                    val fee = admissionFeeText.trim().toDoubleOrNull() ?: 0.0
                    when {
                        trimmedName.isEmpty() -> validationError = "অনুগ্রহ করে সদস্যের পুরো নাম লিখুন।"
                        trimmedPhone.isEmpty() -> validationError = "অনুগ্রহ করে মোবাইল নম্বর লিখুন।"
                        trimmedAddr.isEmpty() -> validationError = "অনুগ্রহ করে ঠিকানা লিখুন।"
                        fee < 0.0 -> validationError = "ভর্তি ফি ঋণাত্মক হতে পারবে না।"
                        else -> onSave(trimmedName, trimmedPhone, joinDate.trim(), trimmedAddr, fee, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BlueMember),
                modifier = Modifier.testTag("save_member_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
fun DepositorEditorDialog(
    editingDepositor: Depositor?,
    onSave: (name: String, managementRole: String, phone: String, startDate: String, address: String, initialDeposit: Double, status: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(editingDepositor) { mutableStateOf(editingDepositor?.name.orEmpty()) }
    var managementRole by remember(editingDepositor) { mutableStateOf(editingDepositor?.managementRole ?: "পরিচালক ও আমানতকারী") }
    var phone by remember(editingDepositor) { mutableStateOf(editingDepositor?.phone.orEmpty()) }
    var startDate by remember(editingDepositor) { mutableStateOf(editingDepositor?.startDate?.ifBlank { BanglaFormatters.todayIsoDate() } ?: BanglaFormatters.todayIsoDate()) }
    var address by remember(editingDepositor) { mutableStateOf(editingDepositor?.address.orEmpty()) }
    var initialDepositText by remember(editingDepositor) { mutableStateOf("0") }
    var status by remember(editingDepositor) { mutableStateOf(editingDepositor?.status ?: SomitiConstants.STATUS_ACTIVE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (editingDepositor == null) "নতুন আমানতকারী যোগ করুন (পরিচালক)" else "আমানতকারী / পরিচালকের তথ্য আপডেট",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "আমানতকারীরা তহবিলে আমানত দেন এবং সমিতি পরিচালনা করেন",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealSecondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("আমানতকারী / পরিচালকের পুরো নাম *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("depositor_name_input"),
                )

                OutlinedTextField(
                    value = managementRole,
                    onValueChange = { managementRole = it },
                    label = { Text("পরিচালনা / দায়িত্বের ভূমিকা *") },
                    placeholder = { Text("সভাপতি, সম্পাদক, কোষাধ্যক্ষ বা পরিচালক") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("depositor_role_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("depositor_phone_input"),
                )

                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("শুরুর তারিখ (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("depositor_date_input"),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("ঠিকানা *") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("depositor_address_input"),
                )

                if (editingDepositor == null) {
                    OutlinedTextField(
                        value = initialDepositText,
                        onValueChange = { initialDepositText = it },
                        label = { Text("শুরুর আমানত (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("depositor_initial_input"),
                    )
                    Text(
                        text = "শুরুর আমানত ০-এর বেশি হলে স্বয়ংক্রিয়ভাবে মোট আমানত তহবিলে একটি ‘জমা’ এন্ট্রি যুক্ত হবে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SomitiConstants.STATUS_ACTIVE, SomitiConstants.STATUS_INACTIVE).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedRole = managementRole.trim().ifBlank { "পরিচালক ও আমানতকারী" }
                    val trimmedPhone = phone.trim()
                    val trimmedAddr = address.trim()
                    val deposit = initialDepositText.trim().toDoubleOrNull() ?: 0.0
                    when {
                        trimmedName.isEmpty() -> validationError = "অনুগ্রহ করে আমানতকারী / পরিচালকের নাম লিখুন।"
                        trimmedPhone.isEmpty() -> validationError = "অনুগ্রহ করে মোবাইল নম্বর লিখুন।"
                        trimmedAddr.isEmpty() -> validationError = "অনুগ্রহ করে ঠিকানা লিখুন।"
                        deposit < 0.0 -> validationError = "শুরুর আমানত ঋণাত্মক হতে পারবে না।"
                        else -> onSave(trimmedName, trimmedRole, trimmedPhone, startDate.trim(), trimmedAddr, deposit, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealSecondary),
                modifier = Modifier.testTag("save_depositor_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
fun TransactionEditorDialog(
    ledger: SomitiLedgerData,
    editingTxn: SocietyTransaction?,
    defaultType: String,
    onSave: (personId: String, personName: String, personKind: String, type: String, expenseCategory: String, date: String, amount: Double, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialKind = editingTxn?.personKind ?: if (ledger.depositors.isNotEmpty()) SomitiConstants.KIND_DEPOSITOR else SomitiConstants.KIND_MEMBER
    var personKind by remember(editingTxn) { mutableStateOf(initialKind) }
    val people = if (personKind == SomitiConstants.KIND_DEPOSITOR) {
        ledger.depositors.map { Triple(it.id, it.name, it.phone) }
    } else {
        ledger.members.map { Triple(it.id, it.name, it.phone) }
    }

    var selectedPersonId by remember(editingTxn, personKind) {
        mutableStateOf(
            if (editingTxn != null && people.any { it.first == editingTxn.personId }) editingTxn.personId
            else people.firstOrNull()?.first.orEmpty()
        )
    }
    var txnType by remember(editingTxn) { mutableStateOf(editingTxn?.type ?: defaultType) }
    var expenseCategory by remember(editingTxn) {
        mutableStateOf(
            editingTxn?.expenseCategory?.ifBlank { SomitiConstants.EXPENSE_CATEGORIES.first() }
                ?: SomitiConstants.EXPENSE_CATEGORIES.first()
        )
    }
    var date by remember(editingTxn) { mutableStateOf(editingTxn?.date?.ifBlank { BanglaFormatters.todayIsoDate() } ?: BanglaFormatters.todayIsoDate()) }
    var amountText by remember(editingTxn) {
        mutableStateOf(
            if (editingTxn != null) {
                val v = editingTxn.amount
                if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
            } else ""
        )
    }
    var note by remember(editingTxn) { mutableStateOf(editingTxn?.note.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingTxn == null) "নতুন জমা / খরচ" else "জমা / খরচ আপডেট করুন",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                Text(
                    text = "সংশ্লিষ্ট বিভাগ / ব্যক্তি ধরন *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = personKind == SomitiConstants.KIND_DEPOSITOR,
                        onClick = {
                            personKind = SomitiConstants.KIND_DEPOSITOR
                            selectedPersonId = ledger.depositors.firstOrNull()?.id.orEmpty()
                        },
                        label = { Text("আমানতকারী") },
                    )
                    FilterChip(
                        selected = personKind == SomitiConstants.KIND_MEMBER,
                        onClick = {
                            personKind = SomitiConstants.KIND_MEMBER
                            selectedPersonId = ledger.members.firstOrNull()?.id.orEmpty()
                        },
                        label = { Text("সদস্য (ঋণগ্রহীতা)") },
                    )
                }

                // Person Selector Dropdown
                DropdownPickerField(
                    label = "আমানতকারী বা সদস্য নির্বাচন করুন *",
                    selectedText = people.firstOrNull { it.first == selectedPersonId }
                        ?.let { "${it.second} (${it.third})" }
                        ?: "-- কোনো ব্যক্তি নেই --",
                    items = people.map { it.first to "${it.second} (${it.third})" },
                    onSelect = { selectedPersonId = it },
                )

                // Balance hint
                if (selectedPersonId.isNotBlank()) {
                    val hint = if (personKind == SomitiConstants.KIND_DEPOSITOR) {
                        ledger.depositors.firstOrNull { it.id == selectedPersonId }
                            ?.let { "বর্তমান আমানত স্থিতি: ${BanglaFormatters.formatMoney(ledger.getDepositorNetFund(it))}" }
                    } else {
                        ledger.members.firstOrNull { it.id == selectedPersonId }
                            ?.let { "ভর্তি ফি: ${BanglaFormatters.formatMoney(it.admissionFee)} • বকেয়া ঋণ: ${BanglaFormatters.formatMoney(ledger.getMemberRemainingLoan(it.id))}" }
                    }
                    if (!hint.isNullOrBlank()) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = "লেনদেনের ধরন *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SomitiConstants.TXN_JOMA, SomitiConstants.TXN_KHOROCH).forEach { t ->
                        FilterChip(
                            selected = txnType == t,
                            onClick = { txnType = t },
                            label = { Text(t) },
                        )
                    }
                }

                if (txnType == SomitiConstants.TXN_KHOROCH) {
                    DropdownPickerField(
                        label = "খরচের খাত *",
                        selectedText = expenseCategory,
                        items = SomitiConstants.EXPENSE_CATEGORIES.map { it to it },
                        onSelect = { expenseCategory = it },
                    )
                }

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("তারিখ (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("txn_date_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("জমা/খরচ (৳) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("txn_amount_input"),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("মন্তব্য (ঐচ্ছিক)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("txn_note_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                    val chosenPerson = people.firstOrNull { it.first == selectedPersonId }
                    when {
                        chosenPerson == null -> validationError = "অনুগ্রহ করে একজন আমানতকারী বা সদস্য নির্বাচন করুন।"
                        txnType == SomitiConstants.TXN_KHOROCH && expenseCategory.isBlank() ->
                            validationError = "অনুগ্রহ করে খরচের খাত নির্বাচন করুন।"
                        amt <= 0.0 -> validationError = "জমা/খরচ ঘরের পরিমাণ ০-এর বেশি হতে হবে।"
                        else -> onSave(
                            chosenPerson.first,
                            chosenPerson.second,
                            personKind,
                            txnType,
                            if (txnType == SomitiConstants.TXN_KHOROCH) expenseCategory else "",
                            date.trim(),
                            amt,
                            note.trim(),
                        )
                    }
                },
                modifier = Modifier.testTag("save_txn_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
fun LoanIssueDialog(
    members: List<Member>,
    preselectedMemberId: String?,
    defaultProfitPercent: Double = 10.0,
    onSave: (memberId: String, memberName: String, issueDate: String, principal: Double, totalPayable: Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMemberId by remember(preselectedMemberId, members) {
        mutableStateOf(
            preselectedMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty()
        )
    }
    var issueDate by remember { mutableStateOf(BanglaFormatters.todayIsoDate()) }
    var principalText by remember { mutableStateOf("") }
    var totalPayableText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val profitFactor = 1.0 + (defaultProfitPercent.coerceIn(0.0, 100.0) / 100.0)
    val profitLabel = if (defaultProfitPercent % 1.0 == 0.0) {
        BanglaFormatters.toBanglaDigits(defaultProfitPercent.toLong().toString())
    } else {
        BanglaFormatters.toBanglaDigits(defaultProfitPercent.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("নতুন ঋণ প্রদান (সদস্য)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "শুধুমাত্র ঋণগ্রহীতা সদস্যদের জন্য ঋণ প্রদান করা হয়",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberLoan,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                DropdownPickerField(
                    label = "ঋণগ্রহীতা সদস্য নির্বাচন করুন *",
                    selectedText = members.firstOrNull { it.id == selectedMemberId }
                        ?.let { "${it.name} (সদস্য • ${it.phone})" }
                        ?: "-- কোনো সদস্য নেই --",
                    items = members.map { it.id to "${it.name} (${it.phone})" },
                    onSelect = { selectedMemberId = it },
                )

                OutlinedTextField(
                    value = issueDate,
                    onValueChange = { issueDate = it },
                    label = { Text("ঋণ প্রদানের তারিখ (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("loan_date_input"),
                )

                OutlinedTextField(
                    value = principalText,
                    onValueChange = { raw ->
                        principalText = raw
                        val p = raw.trim().toDoubleOrNull()
                        if (p != null && p > 0.0) {
                            totalPayableText = (p * profitFactor).roundToLong().toString()
                        }
                    },
                    label = { Text("মূল ঋণ (৳) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("loan_principal_input"),
                )

                OutlinedTextField(
                    value = totalPayableText,
                    onValueChange = { totalPayableText = it },
                    label = { Text("মোট পরিশোধযোগ্য (৳) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("loan_payable_input"),
                )

                Text(
                    text = "মূল ঋণ দিলে $profitLabel% মুনাফা ধরে মোট পরিশোধযোগ্য টাকা স্বয়ংক্রিয়ভাবে হিসাব হয় (প্রয়োজনে বদলাতে পারেন)।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val member = members.firstOrNull { it.id == selectedMemberId }
                    val principal = principalText.trim().toDoubleOrNull() ?: 0.0
                    val payable = totalPayableText.trim().toDoubleOrNull() ?: 0.0
                    when {
                        member == null -> validationError = "ঋণগ্রহীতা সদস্য নির্বাচন করুন।"
                        principal <= 0.0 || payable < principal ->
                            validationError = "সঠিক মূল ঋণ এবং মোট পরিশোধযোগ্য টাকা দিন।"
                        else -> onSave(member.id, member.name, issueDate.trim(), principal, payable)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberLoan),
                modifier = Modifier.testTag("save_loan_button"),
            ) {
                Text("ঋণ সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
fun InstallmentCollectDialog(
    ledger: SomitiLedgerData,
    ongoingLoans: List<Loan>,
    preselectedLoanId: String?,
    onSave: (loan: Loan, amount: Double, date: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedLoanId by remember(preselectedLoanId, ongoingLoans) {
        mutableStateOf(
            preselectedLoanId?.takeIf { id -> ongoingLoans.any { it.id == id } }
                ?: ongoingLoans.firstOrNull()?.id.orEmpty()
        )
    }
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(BanglaFormatters.todayIsoDate()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedLoan = ongoingLoans.firstOrNull { it.id == selectedLoanId }
    val remaining = selectedLoan?.let { ledger.getLoanRemaining(it) } ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("কিস্তি আদায় করুন", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                DropdownPickerField(
                    label = "চলমান ঋণ নির্বাচন করুন *",
                    selectedText = selectedLoan?.let {
                        val name = ledger.findPersonName(it.personId, it.personName)
                        "$name (${it.id}) — বকেয়া: ${BanglaFormatters.formatMoney(remaining)}"
                    } ?: "-- কোনো চলমান ঋণ নেই --",
                    items = ongoingLoans.map { l ->
                        val name = ledger.findPersonName(l.personId, l.personName)
                        val due = ledger.getLoanRemaining(l)
                        l.id to "$name (${l.id}) — বকেয়া: ${BanglaFormatters.formatMoney(due)}"
                    },
                    onSelect = { selectedLoanId = it },
                )

                if (selectedLoan != null) {
                    Text(
                        text = "অবশিষ্ট বকেয়া: ${BanglaFormatters.formatMoney(remaining)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("কিস্তির টাকা (৳) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("installment_amount_input"),
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("আদায়ের তারিখ (YYYY-MM-DD) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("installment_date_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull() ?: 0.0
                    when {
                        selectedLoan == null -> validationError = "অনুগ্রহ করে একটি চলমান ঋণ নির্বাচন করুন।"
                        amt <= 0.0 -> validationError = "কিস্তির পরিমাণ ০-এর বেশি হতে হবে।"
                        amt > remaining + 0.001 -> validationError =
                            "কিস্তির টাকা অবশিষ্ট বকেয়ার (${BanglaFormatters.formatMoney(remaining)}) চেয়ে বেশি হতে পারবে না।"
                        else -> onSave(selectedLoan, amt, date.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleInstallment),
                modifier = Modifier.testTag("save_installment_button"),
            ) {
                Text("কিস্তি জমা দিন")
            }
        },
    )
}

@Composable
private fun DropdownPickerField(
    label: String,
    selectedText: String,
    items: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { if (items.isNotEmpty()) expanded = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "তালিকা খুলুন",
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                items.forEach { (id, text) ->
                    DropdownMenuItem(
                        text = { Text(text, style = MaterialTheme.typography.bodySmall) },
                        onClick = {
                            onSelect(id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun StaffUserEditorDialog(
    editingUser: StaffUser?,
    onSave: (
        fullName: String,
        identifier: String,
        phone: String,
        designation: String,
        role: String,
        status: String,
        notes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var fullName by remember(editingUser) { mutableStateOf(editingUser?.fullName.orEmpty()) }
    var identifier by remember(editingUser) { mutableStateOf(editingUser?.identifier.orEmpty()) }
    var phone by remember(editingUser) { mutableStateOf(editingUser?.phone.orEmpty()) }
    var designation by remember(editingUser) {
        mutableStateOf(editingUser?.designation?.ifBlank { "মাঠকর্মী" } ?: "মাঠকর্মী")
    }
    var role by remember(editingUser) { mutableStateOf(editingUser?.role ?: SomitiConstants.ROLE_COLLECTOR) }
    var status by remember(editingUser) { mutableStateOf(editingUser?.status ?: SomitiConstants.STATUS_ACTIVE) }
    var notes by remember(editingUser) { mutableStateOf(editingUser?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (editingUser == null) "নতুন ইউজার যোগ করুন (অ্যাড ইউজার)" else "ইউজারের তথ্য আপডেট করুন",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "সমিতির অ্যাডমিন বা মাঠকর্মী অপারেটর যোগ ও পরিচালনা করুন",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBanner(validationError!!)
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("ইউজারের পুরো নাম *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("staff_name_input"),
                )

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("ইমেইল বা ইউজার আইডি *") },
                    placeholder = { Text("যেমন: karim@somiti.com বা 01710000000") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("staff_identifier_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("staff_phone_input"),
                )

                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it },
                    label = { Text("পদবি / দায়িত্ব") },
                    placeholder = { Text("মাঠকর্মী, হিসাবরক্ষক, ম্যানেজার") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("staff_designation_input"),
                )

                Text(
                    text = "ইউজারের রোল *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == SomitiConstants.ROLE_ADMIN,
                        onClick = { role = SomitiConstants.ROLE_ADMIN },
                        label = { Text("অ্যাডমিন (Admin)") },
                        modifier = Modifier.testTag("staff_role_admin_chip"),
                    )
                    FilterChip(
                        selected = role == SomitiConstants.ROLE_COLLECTOR,
                        onClick = { role = SomitiConstants.ROLE_COLLECTOR },
                        label = { Text("মাঠকর্মী (Collector)") },
                        modifier = Modifier.testTag("staff_role_collector_chip"),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SomitiConstants.STATUS_ACTIVE, SomitiConstants.STATUS_INACTIVE).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) },
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("মন্তব্য / এলাকা (ঐচ্ছিক)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("staff_notes_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = fullName.trim()
                    val safeIdentifier = identifier.trim()
                    when {
                        safeName.isEmpty() -> validationError = "অনুগ্রহ করে ইউজারের পুরো নাম লিখুন।"
                        safeIdentifier.isEmpty() -> validationError = "অনুগ্রহ করে ইমেইল বা ইউজার আইডি লিখুন।"
                        else -> onSave(
                            safeName,
                            safeIdentifier,
                            phone.trim(),
                            designation.trim().ifBlank { if (role == SomitiConstants.ROLE_ADMIN) "অ্যাডমিন" else "মাঠকর্মী" },
                            role,
                            status,
                            notes.trim(),
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("save_staff_user_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
private fun ValidationErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(10.dp),
        )
    }
}
