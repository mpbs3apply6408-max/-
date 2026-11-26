package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchField
import com.example.ui.theme.AmberLoan
import com.example.ui.theme.AmberLoanContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.RoseExpenseContainer
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters

@Composable
fun TransactionsScreen(
    ledger: SomitiLedgerData,
    isAdmin: Boolean,
    onAddTransaction: () -> Unit,
    onEditTransaction: (SocietyTransaction) -> Unit,
    onDeleteTransaction: (SocietyTransaction) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }

    val filtered = remember(ledger.transactions, search, typeFilter, ledger.members, ledger.depositors) {
        val q = search.trim().lowercase()
        ledger.transactions.filter { t ->
            val displayName = ledger.findPersonName(t.personId, t.personName).lowercase()
            val matchText = q.isEmpty() ||
                displayName.contains(q) ||
                t.id.lowercase().contains(q) ||
                t.note.lowercase().contains(q) ||
                t.expenseCategory.lowercase().contains(q)
            val matchType = typeFilter == "All" || t.type == typeFilter
            matchText && matchType
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "জমা ও খরচ",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "একক ‘জমা/খরচ’ ঘর, ধরন (‘জমা’ / ‘খরচ’) এবং ‘খরচ’ হলে ৮টি নির্ধারিত খাত",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAddTransaction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_txn_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নতুন এন্ট্রি")
                }
            }
        }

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
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = "নাম, লেনদেন আইডি, খরচের খাত বা মন্তব্য খুঁজুন...",
                        testTag = "txn_search_input",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to "সব লেনদেন", SomitiConstants.TXN_JOMA to "জমা", SomitiConstants.TXN_KHOROCH to "খরচ")
                            .forEach { (key, label) ->
                                FilterChip(
                                    selected = typeFilter == key,
                                    onClick = { typeFilter = key },
                                    label = { Text(label) },
                                )
                            }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CurrencyExchange,
                    message = "কোনো জমা বা খরচের লেনদেন পাওয়া যায়নি।",
                    actionLabel = "নতুন জমা / খরচ যোগ করুন",
                    onActionClick = onAddTransaction,
                )
            }
        } else {
            items(filtered, key = { it.id }) { txn ->
                TransactionCard(
                    txn = txn,
                    personName = ledger.findPersonName(txn.personId, txn.personName),
                    isAdmin = isAdmin,
                    onEdit = { onEditTransaction(txn) },
                    onDelete = { onDeleteTransaction(txn) },
                )
            }
        }
    }
}

@Composable
private fun TransactionCard(
    txn: SocietyTransaction,
    personName: String,
    isAdmin: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isJoma = txn.type == SomitiConstants.TXN_JOMA
    val kindLabel = if (txn.personKind == SomitiConstants.KIND_DEPOSITOR) "আমানতকারী (পরিচালক)" else "সদস্য (ঋণগ্রহীতা)"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = personName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isJoma) EmeraldPrimaryContainer else RoseExpenseContainer,
                        ) {
                            Text(
                                text = txn.type,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isJoma) EmeraldPrimary else RoseExpense,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (!isJoma && txn.expenseCategory.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AmberLoanContainer,
                            ) {
                                Text(
                                    text = "খাত: ${txn.expenseCategory}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberLoan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isJoma) "+" else "−"} ${BanglaFormatters.formatMoney(txn.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isJoma) EmeraldPrimary else RoseExpense,
                    )
                    Text(
                        text = "জমা/খরচ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "$kindLabel • তারিখ: ${txn.date} • ${txn.id}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (txn.note.isNotBlank()) {
                Text(
                    text = "মন্তব্য: ${txn.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (txn.createdByName.isNotBlank()) {
                Text(
                    text = "সংগ্রহকারী: ${txn.createdByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isAdmin) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "এডিট", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("এডিট", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDelete,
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
