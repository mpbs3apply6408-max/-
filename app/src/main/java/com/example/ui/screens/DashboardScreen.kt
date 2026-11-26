package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberLoan
import com.example.ui.theme.AmberLoanContainer
import com.example.ui.theme.BlueMember
import com.example.ui.theme.BlueMemberContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.PurpleInstallment
import com.example.ui.theme.PurpleInstallmentContainer
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.RoseExpenseContainer
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryContainer
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters

@Composable
fun DashboardScreen(
    ledger: SomitiLedgerData,
    lastSyncTime: String,
    onAddMemberClick: () -> Unit,
    onAddDepositorClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onIssueLoanClick: () -> Unit,
    onCollectInstallmentClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
) {
    val summary = ledger.summary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Title & Date Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ড্যাশবোর্ড ও আর্থিক সারসংক্ষেপ",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "ভর্তি ফিসহ মোট আমানত, বকেয়া ঋণ বিয়োগের পর নিট তহবিল ও কিস্তি আদায়",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        text = BanglaFormatters.todayBanglaDisplay(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Role Structure Clarity Strip
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 600.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RoleClarityCard(
                            title = "সদস্য (শুধুমাত্র ঋণগ্রহীতা সদস্য)",
                            description = "সদস্যরা সমিতি থেকে ঋণ নেন ও কিস্তি পরিশোধ করেন। নতুন সদস্য যোগ করলে তাঁর ভর্তি ফি মোট আমানতের সাথে যুক্ত হয়।",
                            icon = Icons.Rounded.Payments,
                            accent = BlueMember,
                            container = BlueMemberContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                        )
                        RoleClarityCard(
                            title = "আমানতকারী (পরিচালক ও আমানতকারী)",
                            description = "আমানতকারীরা তহবিলে আমানত দেন এবং সমিতির কার্যক্রম ও হিসাব পরিচালনা করেন।",
                            icon = Icons.Rounded.Badge,
                            accent = TealSecondary,
                            container = TealSecondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RoleClarityCard(
                            title = "সদস্য (শুধুমাত্র ঋণগ্রহীতা সদস্য)",
                            description = "সদস্যরা সমিতি থেকে ঋণ নেন ও কিস্তি পরিশোধ করেন। নতুন সদস্যের ভর্তি ফি মোট আমানতের সাথে যুক্ত হয়।",
                            icon = Icons.Rounded.Payments,
                            accent = BlueMember,
                            container = BlueMemberContainer.copy(alpha = 0.55f),
                        )
                        RoleClarityCard(
                            title = "আমানতকারী (পরিচালক ও আমানতকারী)",
                            description = "আমানতকারীরা তহবিলে আমানত দেন এবং সমিতির কার্যক্রম ও হিসাব পরিচালনা করেন।",
                            icon = Icons.Rounded.Badge,
                            accent = TealSecondary,
                            container = TealSecondaryContainer.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }

        // 6 KPI Cards Grid
        item {
            val kpis = listOf(
                KpiItem(
                    label = "সদস্য (ঋণগ্রহীতা)",
                    value = BanglaFormatters.formatCount(summary.totalMembers),
                    subtitle = "ভর্তি ফি: ${BanglaFormatters.formatMoney(summary.totalAdmissionFees)}",
                    icon = Icons.Rounded.Groups,
                    accent = BlueMember,
                ),
                KpiItem(
                    label = "আমানতকারী (পরিচালক)",
                    value = BanglaFormatters.formatCount(summary.totalDepositors),
                    subtitle = "শুরুর আমানত: ${BanglaFormatters.formatMoney(summary.totalInitialDeposits)}",
                    icon = Icons.Rounded.Badge,
                    accent = TealSecondary,
                ),
                KpiItem(
                    label = "মোট আমানত (ভর্তি ফিসহ)",
                    value = BanglaFormatters.formatMoney(summary.totalDepositsWithAdmissionFee),
                    subtitle = "ভর্তি ফি + শুরুর আমানত + জমা − খরচ",
                    icon = Icons.Rounded.Savings,
                    accent = EmeraldPrimary,
                ),
                KpiItem(
                    label = "মোট খরচ",
                    value = BanglaFormatters.formatMoney(summary.totalKhoroch),
                    subtitle = "৮ খাতের খরচসহ মোট খরচ",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accent = RoseExpense,
                ),
                KpiItem(
                    label = "মোট বকেয়া ঋণ",
                    value = BanglaFormatters.formatMoney(summary.totalDueLoans),
                    subtitle = "মোট ঋণ − আদায়কৃত কিস্তি",
                    icon = Icons.Rounded.Description,
                    accent = AmberLoan,
                ),
                KpiItem(
                    label = "মোট কিস্তি আদায়",
                    value = BanglaFormatters.formatMoney(summary.totalInstallmentsCollected),
                    subtitle = "সদস্যদের কিস্তি আদায়",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    accent = PurpleInstallment,
                ),
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 720.dp) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    kpis.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { item ->
                                KpiCard(item = item, modifier = Modifier.weight(1f))
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Net Funds Summary Gradient Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(EmeraldPrimary, EmeraldPrimaryDark, TealSecondary)
                        )
                    )
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "নিট তহবিল / নিট স্থিতি (মোট আমানত − বকেয়া ঋণ)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = BanglaFormatters.formatMoney(summary.netFundsAfterLoan),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                    Text(
                        text = "মোট আমানত (${BanglaFormatters.formatMoney(summary.totalDepositsWithAdmissionFee)}) − বকেয়া ঋণ (${BanglaFormatters.formatMoney(summary.totalDueLoans)}) = ${BanglaFormatters.formatMoney(summary.netFundsAfterLoan)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD1FAE5),
                    )
                    Text(
                        text = "সর্বশেষ সিঙ্ক: $lastSyncTime • অফলাইন ক্যাশ সক্রিয়",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        // Quick Actions Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "দ্রুত কার্যক্রম",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    val actions = listOf(
                        QuickActionItem("নতুন সদস্য (ঋণগ্রহীতা)", Icons.Rounded.PersonAdd, BlueMember, BlueMemberContainer, "qa_add_member", onAddMemberClick),
                        QuickActionItem("নতুন আমানতকারী (পরিচালক)", Icons.Rounded.Badge, TealSecondary, TealSecondaryContainer, "qa_add_depositor", onAddDepositorClick),
                        QuickActionItem("জমা / খরচ এন্ট্রি", Icons.Rounded.CurrencyExchange, EmeraldPrimary, EmeraldPrimaryContainer, "qa_add_txn", onAddTransactionClick),
                        QuickActionItem("সদস্যকে ঋণ প্রদান", Icons.Rounded.Payments, AmberLoan, AmberLoanContainer, "qa_issue_loan", onIssueLoanClick),
                        QuickActionItem("কিস্তি আদায়", Icons.AutoMirrored.Rounded.ReceiptLong, PurpleInstallment, PurpleInstallmentContainer, "qa_collect_inst", onCollectInstallmentClick),
                        QuickActionItem("সেটিংস ও অ্যাড ইউজার", Icons.Rounded.Settings, EmeraldPrimary, EmeraldPrimaryContainer, "qa_settings", onOpenSettingsClick),
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cols = if (maxWidth >= 600.dp) 3 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            actions.chunked(cols).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    row.forEach { action ->
                                        QuickActionButton(action, modifier = Modifier.weight(1f))
                                    }
                                    repeat(cols - row.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleClarityCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class KpiItem(
    val label: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
private fun KpiCard(item: KpiItem, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.titleLarge,
                color = item.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionButton(item: QuickActionItem, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = item.bg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, item.tint.copy(alpha = 0.25f)),
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.testTag),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = item.tint,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = item.tint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
