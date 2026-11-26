package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SomitiConstants
import com.example.ui.theme.AmberLoan
import com.example.ui.theme.AmberLoanContainer
import com.example.ui.theme.BlueMember
import com.example.ui.theme.BlueMemberContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.RoseExpenseContainer

@Composable
fun BackupScreen(
    activeRole: String,
    isAdmin: Boolean,
    onSwitchRole: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetData: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "ব্যাকআপ, রিস্টোর ও এক্সপোর্ট",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "সমিতির ডেটা CSV (Excel/Sheets) বা JSON ফাইলে সংরক্ষণ ও রিস্টোর করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Role Switch Card (Admin / Collector mode)
        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimaryContainer,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = EmeraldPrimary)
                            }
                        }
                        Column {
                            Text("কার্যকরী রোল (ভূমিকা) নির্বাচন", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "অ্যাডমিন সব এডিট/ডিলিট/রিস্টোর করতে পারেন; মাঠকর্মী শুধু নতুন এন্ট্রি ও দেখা করতে পারেন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = activeRole == SomitiConstants.ROLE_ADMIN,
                            onClick = { onSwitchRole(SomitiConstants.ROLE_ADMIN) },
                            label = { Text("অ্যাডমিন (Admin)") },
                            modifier = Modifier.testTag("role_admin_chip"),
                        )
                        FilterChip(
                            selected = activeRole == SomitiConstants.ROLE_COLLECTOR,
                            onClick = { onSwitchRole(SomitiConstants.ROLE_COLLECTOR) },
                            label = { Text("মাঠকর্মী (Collector)") },
                            modifier = Modifier.testTag("role_collector_chip"),
                        )
                    }
                }
            }
        }

        item {
            BackupActionCard(
                title = "CSV এক্সপোর্ট (Excel / Google Sheets)",
                description = "সদস্য, আমানতকারী, জমা/খরচ, ঋণ ও কিস্তির সম্পূর্ণ বাংলা রিপোর্ট ডাউনলোড করুন",
                icon = Icons.Rounded.TableChart,
                accent = EmeraldPrimary,
                iconBg = EmeraldPrimaryContainer,
                buttonText = "CSV ফাইল সংরক্ষণ করুন",
                testTag = "export_csv_button",
                onClick = onExportCsv,
            )
        }

        item {
            BackupActionCard(
                title = "JSON সম্পূর্ণ ব্যাকআপ",
                description = "নিরাপদ JSON ব্যাকআপ ফাইল হিসেবে সংরক্ষণ করুন",
                icon = Icons.Rounded.Code,
                accent = BlueMember,
                iconBg = BlueMemberContainer,
                buttonText = "JSON ব্যাকআপ সংরক্ষণ করুন",
                testTag = "export_json_button",
                onClick = onExportJson,
            )
        }

        if (isAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberLoanContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AmberLoan)
                                }
                            }
                            Column {
                                Text("JSON ব্যাকআপ রিস্টোর", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "আগে সংরক্ষিত JSON ব্যাকআপ ফাইল থেকে ডেটা ফিরিয়ে আনুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("import_json_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON ফাইল নির্বাচন করুন")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoseExpenseContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = RoseExpense)
                                }
                            }
                            Column {
                                Text("সমিতির ডেটা রিসেট", style = MaterialTheme.typography.titleMedium, color = RoseExpense)
                                Text(
                                    text = "সমিতির সব হিসাব খালি করুন (আপনার Google অ্যাকাউন্ট বহাল থাকবে)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = onResetData,
                            colors = ButtonDefaults.buttonColors(containerColor = RoseExpense),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("reset_society_button"),
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ডেটা রিসেট করুন")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    iconBg: Color,
    buttonText: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconBg,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent)
                    }
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag(testTag),
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(buttonText)
            }
        }
    }
}
