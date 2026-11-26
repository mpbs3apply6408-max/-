package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Installment
import com.example.data.model.Loan
import com.example.data.model.SomitiConstants
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchField
import com.example.ui.theme.AmberLoan
import com.example.ui.theme.AmberLoanContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.PurpleInstallment
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters
import kotlin.math.roundToInt

@Composable
fun LoansScreen(
    ledger: SomitiLedgerData,
    isAdmin: Boolean,
    onIssueLoan: () -> Unit,
    onCollectInstallment: (Loan?) -> Unit,
    onDeleteLoan: (Loan) -> Unit,
    onDeleteInstallment: (Installment) -> Unit,
) {
    var loanSearch by remember { mutableStateOf("") }
    var loanStatusFilter by remember { mutableStateOf("All") }
    var instSearch by remember { mutableStateOf("") }

    val filteredLoans = remember(ledger.loans, ledger.installments, loanSearch, loanStatusFilter, ledger.members) {
        val q = loanSearch.trim().lowercase()
        ledger.loans.filter { l ->
            val name = ledger.findPersonName(l.personId, l.personName).lowercase()
            val remaining = ledger.getLoanRemaining(l)
            val computedStatus = if (remaining <= 0.0) SomitiConstants.LOAN_PAID else SomitiConstants.LOAN_ONGOING
            val matchText = q.isEmpty() || name.contains(q) || l.id.lowercase().contains(q)
            val matchStatus = loanStatusFilter == "All" || computedStatus == loanStatusFilter
            matchText && matchStatus
        }
    }

    val filteredInstallments = remember(ledger.installments, instSearch, ledger.members) {
        val q = instSearch.trim().lowercase()
        ledger.installments.filter { i ->
            val name = ledger.findPersonName(i.personId, i.personName).lowercase()
            q.isEmpty() ||
                name.contains(q) ||
                i.loanId.lowercase().contains(q) ||
                i.createdByName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ঋণ প্রদান ও কিস্তি আদায়",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "সদস্যদের (ঋণগ্রহীতা) নতুন ঋণ দিন, অবশিষ্ট বকেয়া দেখুন এবং কিস্তি আদায় করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onIssueLoan,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberLoan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("issue_loan_button"),
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("নতুন ঋণ দিন")
                    }
                    Button(
                        onClick = { onCollectInstallment(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleInstallment),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("collect_installment_button"),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কিস্তি আদায়")
                    }
                }
            }
        }

        // Loan Search & Filter
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchField(
                        query = loanSearch,
                        onQueryChange = { loanSearch = it },
                        placeholder = "ঋণগ্রহীতা সদস্যের নাম বা ঋণ আইডি খুঁজুন...",
                        testTag = "loan_search_input",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to "সব ঋণ", SomitiConstants.LOAN_ONGOING to "চলমান", SomitiConstants.LOAN_PAID to "পরিশোধিত")
                            .forEach { (key, label) ->
                                FilterChip(
                                    selected = loanStatusFilter == key,
                                    onClick = { loanStatusFilter = key },
                                    label = { Text(label) },
                                )
                            }
                    }
                }
            }
        }

        if (filteredLoans.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Description,
                    message = "কোনো ঋণের রেকর্ড পাওয়া যায়নি।",
                )
            }
        } else {
            items(filteredLoans, key = { it.id }) { loan ->
                LoanCard(
                    loan = loan,
                    personName = ledger.findPersonName(loan.personId, loan.personName),
                    collected = ledger.getLoanCollected(loan.id),
                    remaining = ledger.getLoanRemaining(loan),
                    isAdmin = isAdmin,
                    onCollectClick = { onCollectInstallment(loan) },
                    onDeleteClick = { onDeleteLoan(loan) },
                )
            }
        }

        // Installments Subsection
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "আদায়কৃত কিস্তির তালিকা",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SearchField(
                query = instSearch,
                onQueryChange = { instSearch = it },
                placeholder = "সদস্যের নাম, ঋণ আইডি বা আদায়কারীর নাম খুঁজুন...",
                testTag = "installment_search_input",
            )
        }

        if (filteredInstallments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    message = "কোনো কিস্তি আদায়ের রেকর্ড পাওয়া যায়নি।",
                )
            }
        } else {
            items(filteredInstallments, key = { it.id }) { inst ->
                InstallmentCard(
                    installment = inst,
                    personName = ledger.findPersonName(inst.personId, inst.personName),
                    isAdmin = isAdmin,
                    onDeleteClick = { onDeleteInstallment(inst) },
                )
            }
        }
    }
}

@Composable
private fun LoanCard(
    loan: Loan,
    personName: String,
    collected: Double,
    remaining: Double,
    isAdmin: Boolean,
    onCollectClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val isPaid = remaining <= 0.0
    val progress = if (loan.totalPayable > 0.0) (collected / loan.totalPayable).toFloat().coerceIn(0f, 1f) else 0f
    val progressPct = (progress * 100f).roundToInt()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = personName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "তারিখ: ${loan.issueDate} • ${loan.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPaid) EmeraldPrimaryContainer else AmberLoanContainer,
                ) {
                    Text(
                        text = if (isPaid) "পরিশোধিত (Paid)" else "চলমান (Ongoing)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) EmeraldPrimary else AmberLoan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("মূল ঋণ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BanglaFormatters.formatMoney(loan.principal), style = MaterialTheme.typography.titleSmall)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("মোট পরিশোধযোগ্য", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BanglaFormatters.formatMoney(loan.totalPayable), style = MaterialTheme.typography.titleSmall)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("অবশিষ্ট বকেয়া", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = BanglaFormatters.formatMoney(remaining),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isPaid) EmeraldPrimary else RoseExpense,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "আদায়: ${BanglaFormatters.formatMoney(collected)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${BanglaFormatters.toBanglaDigits(progressPct.toString())}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isPaid) {
                    Button(
                        onClick = onCollectClick,
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleInstallment),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("কিস্তি আদায়", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (isAdmin) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDeleteClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseExpense),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "ডিলিট", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডিলিট", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallmentCard(
    installment: Installment,
    personName: String,
    isAdmin: Boolean,
    onDeleteClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(personName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "ঋণ: ${installment.loanId} • তারিখ: ${installment.date}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (installment.createdByName.isNotBlank()) {
                    Text(
                        text = "আদায়কারী: ${installment.createdByName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "+ ${BanglaFormatters.formatMoney(installment.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PurpleInstallment,
                )
                if (isAdmin) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onDeleteClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseExpense),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "ডিলিট", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডিলিট", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
