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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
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
import com.example.data.model.Depositor
import com.example.data.model.SomitiConstants
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchField
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryContainer
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters

@Composable
fun DepositorsScreen(
    ledger: SomitiLedgerData,
    isAdmin: Boolean,
    onAddDepositor: () -> Unit,
    onEditDepositor: (Depositor) -> Unit,
    onDeleteDepositor: (Depositor) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }

    val filtered = remember(ledger.depositors, search, statusFilter) {
        val q = search.trim().lowercase()
        ledger.depositors.filter { d ->
            val matchText = q.isEmpty() ||
                d.name.lowercase().contains(q) ||
                d.managementRole.lowercase().contains(q) ||
                d.phone.lowercase().contains(q) ||
                d.address.lowercase().contains(q) ||
                d.id.lowercase().contains(q)
            val matchStatus = statusFilter == "All" || d.status == statusFilter
            matchText && matchStatus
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
                        text = "আমানতকারী তালিকা (পরিচালক)",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "আমানতকারীরা তহবিলে আমানত দেন এবং সমিতি পরিচালনা করেন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAddDepositor,
                    colors = ButtonDefaults.buttonColors(containerColor = TealSecondary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_depositor_button"),
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন আমানতকারী")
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
                        placeholder = "আমানতকারীর নাম, পদবি, মোবাইল বা আইডি খুঁজুন...",
                        testTag = "depositor_search_input",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to "সব", SomitiConstants.STATUS_ACTIVE to "সক্রিয়", SomitiConstants.STATUS_INACTIVE to "নিষ্ক্রিয়")
                            .forEach { (key, label) ->
                                FilterChip(
                                    selected = statusFilter == key,
                                    onClick = { statusFilter = key },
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
                    icon = Icons.Rounded.Badge,
                    message = "কোনো আমানতকারী / পরিচালক পাওয়া যায়নি।",
                    actionLabel = "নতুন আমানতকারী যোগ করুন",
                    onActionClick = onAddDepositor,
                )
            }
        } else {
            items(filtered, key = { it.id }) { depositor ->
                val netFund = ledger.getDepositorNetFund(depositor)
                DepositorCard(
                    depositor = depositor,
                    netFund = netFund,
                    isAdmin = isAdmin,
                    onEdit = { onEditDepositor(depositor) },
                    onDelete = { onDeleteDepositor(depositor) },
                )
            }
        }
    }
}

@Composable
private fun DepositorCard(
    depositor: Depositor,
    netFund: Double,
    isAdmin: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val active = depositor.status == SomitiConstants.STATUS_ACTIVE
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = depositor.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) EmeraldPrimaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = depositor.status,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TealSecondaryContainer,
                    ) {
                        Text(
                            text = depositor.managementRole,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TealSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${depositor.phone} • ${depositor.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = depositor.address.ifBlank { "ঠিকানা উল্লেখ নেই" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "শুরুর তারিখ: ${depositor.startDate} • শুরুর আমানত: ${BanglaFormatters.formatMoney(depositor.initialDeposit)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TealSecondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "আমানত ও পরিচালন হিসাব স্থিতি",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = BanglaFormatters.formatMoney(netFund),
                        style = MaterialTheme.typography.titleMedium,
                        color = TealSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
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
