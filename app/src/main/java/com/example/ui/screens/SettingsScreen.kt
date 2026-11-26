package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SomitiConstants
import com.example.data.model.StaffUser
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchField
import com.example.ui.theme.BlueMember
import com.example.ui.theme.BlueMemberContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryContainer
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.RoseExpenseContainer
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryContainer
import com.example.ui.viewmodel.SomitiLedgerData
import com.example.util.BanglaFormatters

@Composable
fun SettingsScreen(
    ledger: SomitiLedgerData,
    userDisplayName: String,
    userEmail: String?,
    isOnline: Boolean,
    lastSyncTime: String,
    isAdmin: Boolean,
    onSwitchRole: (String) -> Unit,
    onSwitchOperator: (StaffUser?) -> Unit,
    onAddStaffUser: () -> Unit,
    onEditStaffUser: (StaffUser) -> Unit,
    onDeleteStaffUser: (StaffUser) -> Unit,
    onSaveSocietySettings: (
        displayName: String,
        societyName: String,
        societyAddress: String,
        societyPhone: String,
        defaultLoanProfitPercent: Double,
    ) -> Unit,
    onSyncNow: () -> Unit,
    onOpenBackup: () -> Unit,
    onSignOutClick: () -> Unit,
    onValidationError: (String) -> Unit,
) {
    val profile = ledger.profile
    val activeRole = profile?.activeRole ?: SomitiConstants.ROLE_ADMIN
    val activeOperatorId = profile?.activeOperatorId.orEmpty()
    val activeOperatorName = profile?.activeOperatorName?.ifBlank { null }
        ?: profile?.displayName?.ifBlank { userDisplayName }
        ?: userDisplayName

    var displayName by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var societyName by remember(profile?.societyName) {
        mutableStateOf(profile?.societyName?.ifBlank { SomitiConstants.SOCIETY_NAME } ?: SomitiConstants.SOCIETY_NAME)
    }
    var societyAddress by remember(profile?.societyAddress) {
        mutableStateOf(profile?.societyAddress.orEmpty())
    }
    var societyPhone by remember(profile?.societyPhone) {
        mutableStateOf(profile?.societyPhone.orEmpty())
    }
    var profitPercentText by remember(profile?.defaultLoanProfitPercent) {
        val rate = profile?.defaultLoanProfitPercent ?: 10.0
        mutableStateOf(if (rate % 1.0 == 0.0) rate.toLong().toString() else rate.toString())
    }

    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("সব") }

    val filteredUsers = remember(ledger.staffUsers, searchQuery, roleFilter) {
        val q = searchQuery.trim().lowercase()
        ledger.staffUsers.filter { u ->
            val matchQuery = q.isEmpty() ||
                u.fullName.lowercase().contains(q) ||
                u.identifier.lowercase().contains(q) ||
                u.phone.lowercase().contains(q) ||
                u.designation.lowercase().contains(q)
            val matchRole = when (roleFilter) {
                SomitiConstants.ROLE_ADMIN -> u.role == SomitiConstants.ROLE_ADMIN
                SomitiConstants.ROLE_COLLECTOR -> u.role == SomitiConstants.ROLE_COLLECTOR
                else -> true
            }
            matchQuery && matchRole
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Screen Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "সেটিংস ও ইউজার ব্যবস্থাপনা",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "নতুন ইউজার যোগ করুন, অপারেটর ও রোল পরিবর্তন এবং সমিতির তথ্য কনফিগার করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = EmeraldPrimary)
                    }
                }
            }
        }

        // 1. Account & Active Operator / Role Card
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
                            shape = CircleShape,
                            color = EmeraldPrimaryContainer,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "মূল অ্যাকাউন্ট: ${profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (activeOperatorId.isNotBlank()) BlueMemberContainer.copy(alpha = 0.6f)
                        else EmeraldPrimaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "বর্তমান সক্রিয় অপারেটর",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$activeOperatorName (${if (isAdmin) "অ্যাডমিন" else "মাঠকর্মী"})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeOperatorId.isNotBlank()) BlueMember else EmeraldPrimaryDark,
                                )
                            }
                            if (activeOperatorId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onSwitchOperator(null) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("switch_to_owner_button"),
                                ) {
                                    Text("মূল অ্যাকাউন্ট")
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "কার্যকরী রোল মোড পরিবর্তন",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = activeRole == SomitiConstants.ROLE_ADMIN,
                                onClick = { onSwitchRole(SomitiConstants.ROLE_ADMIN) },
                                label = { Text("অ্যাডমিন (Admin)") },
                                modifier = Modifier.testTag("settings_role_admin_chip"),
                            )
                            FilterChip(
                                selected = activeRole == SomitiConstants.ROLE_COLLECTOR,
                                onClick = { onSwitchRole(SomitiConstants.ROLE_COLLECTOR) },
                                label = { Text("মাঠকর্মী (Collector)") },
                                modifier = Modifier.testTag("settings_role_collector_chip"),
                            )
                        }
                    }
                }
            }
        }

        // 2. Add User & User Management Header Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TealSecondaryContainer,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = TealSecondary)
                                }
                            }
                            Column {
                                Text(
                                    text = "অ্যাড ইউজার (${BanglaFormatters.formatCount(ledger.staffUsers.size)})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "সমিতির অ্যাডমিন ও মাঠকর্মী অপারেটর যোগ ও পরিচালনা",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onAddStaffUser,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("add_staff_user_button"),
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন ইউজার যোগ করুন (Add User)")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "মাঠকর্মী মোডে নতুন ইউজার যোগ বা এডিট করা যায় না। পরিচালনা করতে উপরে অ্যাডমিন রোল নির্বাচন করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    if (ledger.staffUsers.isNotEmpty()) {
                        SearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "নাম, ইমেইল, মোবাইল বা পদবি খুঁজুন...",
                            testTag = "staff_search_input",
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = roleFilter == "সব",
                                onClick = { roleFilter = "সব" },
                                label = { Text("সব (${BanglaFormatters.formatCount(ledger.staffUsers.size)})") },
                            )
                            FilterChip(
                                selected = roleFilter == SomitiConstants.ROLE_ADMIN,
                                onClick = { roleFilter = SomitiConstants.ROLE_ADMIN },
                                label = { Text("অ্যাডমিন") },
                            )
                            FilterChip(
                                selected = roleFilter == SomitiConstants.ROLE_COLLECTOR,
                                onClick = { roleFilter = SomitiConstants.ROLE_COLLECTOR },
                                label = { Text("মাঠকর্মী") },
                            )
                        }
                    }
                }
            }
        }

        // User list items
        if (filteredUsers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.GroupAdd,
                    message = if (ledger.staffUsers.isEmpty()) {
                        "এখনো কোনো অতিরিক্ত ইউজার যোগ করা হয়নি।"
                    } else {
                        "খোঁজার সাথে মেলে এমন কোনো ইউজার পাওয়া যায়নি।"
                    },
                    actionLabel = if (isAdmin && ledger.staffUsers.isEmpty()) "নতুন ইউজার যোগ করুন" else null,
                    onActionClick = if (isAdmin && ledger.staffUsers.isEmpty()) onAddStaffUser else null,
                )
            }
        } else {
            items(filteredUsers, key = { it.id }) { staff ->
                StaffUserCard(
                    staff = staff,
                    isActiveOperator = activeOperatorId == staff.id,
                    isAdmin = isAdmin,
                    onActivate = { onSwitchOperator(staff) },
                    onEdit = { onEditStaffUser(staff) },
                    onDelete = { onDeleteStaffUser(staff) },
                )
            }
        }

        // 3. Society Settings Form Card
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
                            color = BlueMemberContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = BlueMember)
                            }
                        }
                        Column {
                            Text("সমিতি ও ঋণের সেটিংস", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "সমিতির নাম, ঠিকানা ও ডিফল্ট ঋণ মুনাফার হার নির্ধারণ করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        enabled = isAdmin,
                        label = { Text("প্রধান অপারেটরের নাম *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_display_name_input"),
                    )

                    OutlinedTextField(
                        value = societyName,
                        onValueChange = { societyName = it },
                        enabled = isAdmin,
                        label = { Text("সমিতির নাম *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_society_name_input"),
                    )

                    OutlinedTextField(
                        value = societyAddress,
                        onValueChange = { societyAddress = it },
                        enabled = isAdmin,
                        label = { Text("সমিতির ঠিকানা") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_address_input"),
                    )

                    OutlinedTextField(
                        value = societyPhone,
                        onValueChange = { societyPhone = it },
                        enabled = isAdmin,
                        label = { Text("সমিতির যোগাযোগ নম্বর") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_phone_input"),
                    )

                    OutlinedTextField(
                        value = profitPercentText,
                        onValueChange = { profitPercentText = it },
                        enabled = isAdmin,
                        label = { Text("ডিফল্ট ঋণের মুনাফা হার (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_profit_input"),
                    )

                    if (isAdmin) {
                        Button(
                            onClick = {
                                val safeDisplay = displayName.trim()
                                val safeSociety = societyName.trim()
                                val profit = profitPercentText.trim().toDoubleOrNull()
                                when {
                                    safeDisplay.isEmpty() -> onValidationError("প্রধান অপারেটরের নাম লিখুন।")
                                    safeSociety.isEmpty() -> onValidationError("সমিতির নাম লিখুন।")
                                    profit == null || profit < 0.0 || profit > 100.0 ->
                                        onValidationError("ঋণের মুনাফা হার ০ থেকে ১০০%-এর মধ্যে হতে হবে।")
                                    else -> onSaveSocietySettings(
                                        safeDisplay,
                                        safeSociety,
                                        societyAddress.trim(),
                                        societyPhone.trim(),
                                        profit,
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BlueMember),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("save_settings_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সেটিংস সংরক্ষণ করুন")
                        }
                    }
                }
            }
        }

        // 4. Sync, Backup & Logout Card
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
                    Text("ডেটা সিঙ্ক, ব্যাকআপ ও অ্যাকাউন্ট", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isOnline) {
                            "স্ট্যাটাস: অনলাইন ক্লাউড সিঙ্ক সক্রিয় • সর্বশেষ সিঙ্ক: $lastSyncTime"
                        } else {
                            "স্ট্যাটাস: অফলাইন ক্যাশ মোড • সর্বশেষ সিঙ্ক: $lastSyncTime"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSyncNow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("settings_sync_button"),
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সিঙ্ক করুন")
                        }
                        Button(
                            onClick = onOpenBackup,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_backup_from_settings_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ব্যাকআপ ও এক্সপোর্ট")
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOutClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseExpense),
                        border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_logout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google অ্যাকাউন্ট থেকে লগআউট")
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffUserCard(
    staff: StaffUser,
    isActiveOperator: Boolean,
    isAdmin: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isUserAdmin = staff.role == SomitiConstants.ROLE_ADMIN
    val isUserActive = staff.status == SomitiConstants.STATUS_ACTIVE
    val roleAccent = if (isUserAdmin) EmeraldPrimary else BlueMember
    val roleBg = if (isUserAdmin) EmeraldPrimaryContainer else BlueMemberContainer

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isActiveOperator) 1.6.dp else 1.dp,
            color = if (isActiveOperator) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
        modifier = Modifier.fillMaxWidth().testTag("staff_card_${staff.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(roleBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = staff.fullName.trim().take(1).ifEmpty { "U" },
                            style = MaterialTheme.typography.titleMedium,
                            color = roleAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = staff.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${staff.designation.ifBlank { if (isUserAdmin) "অ্যাডমিন" else "মাঠকর্মী" }} • ${staff.identifier}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = roleBg) {
                        Text(
                            text = if (isUserAdmin) "অ্যাডমিন" else "মাঠকর্মী",
                            style = MaterialTheme.typography.labelSmall,
                            color = roleAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUserActive) EmeraldPrimaryContainer else RoseExpenseContainer,
                    ) {
                        Text(
                            text = staff.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUserActive) EmeraldPrimaryDark else RoseExpense,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (staff.phone.isNotBlank() || staff.notes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (staff.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = staff.phone,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (staff.notes.isNotBlank()) {
                        Text(
                            text = staff.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isActiveOperator) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "সক্রিয় অপারেটর",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "সক্রিয় অপারেটর",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimaryDark,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onActivate,
                        enabled = isUserActive,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("activate_staff_${staff.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isUserActive) "অপারেটর হিসেবে চালু করুন" else "নিষ্ক্রিয়")
                    }
                }

                if (isAdmin) {
                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(48.dp).testTag("edit_staff_${staff.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "ইউজার এডিট করুন",
                                tint = BlueMember,
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(48.dp).testTag("delete_staff_${staff.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "ইউজার মুছে ফেলুন",
                                tint = RoseExpense,
                            )
                        }
                    }
                }
            }
        }
    }
}
