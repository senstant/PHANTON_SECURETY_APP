package com.example.features.callshield

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.features.PhantomViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun CallShieldScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()
    val blocked by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val allowed by viewModel.allowedNumbers.collectAsStateWithLifecycle()
    val callRules by viewModel.callRules.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshAllTelemetry()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Smart Call Shield",
            subtitle = "CALLSCREENINGSERVICE · LOCAL LOOKUP",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Feature 1: Smart Call Shield & Role Manager
            item {
                TacticalCard(
                    borderColor = if (audit.callScreeningRoleHeld) EmeraldShield.copy(alpha = 0.5f) else AmberWarning.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Call Screening Engine", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (audit.callScreeningRoleHeld) {
                                    "PHANTOM holds Android Call Screening Role"
                                } else {
                                    "Grant Call Screening Role to intercept spam calls"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.callShieldEnabled,
                            onCheckedChange = { viewModel.setCallShieldEnabled(it) },
                            modifier = Modifier.testTag("call_shield_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Block Hidden / Private Numbers", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.blockUnknownCallers,
                            onCheckedChange = { viewModel.setBlockUnknownCallers(it) },
                            modifier = Modifier.testTag("block_unknown_toggle")
                        )
                    }

                    if (!audit.callScreeningRoleHeld) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.telemetry.createCallScreeningRoleIntent()?.let { intent ->
                                    roleLauncher.launch(intent)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_call_role_btn")
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable System Call Screening Role")
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusPill(label = "RoleManager.ROLE_CALL_SCREENING Active", color = EmeraldShield)
                    }
                }
            }

            // Tabs: Blacklist, Whitelist, Call Schedule
            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Blacklist (${blocked.size})") },
                        modifier = Modifier.testTag("tab_blacklist")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Whitelist (${allowed.size})") },
                        modifier = Modifier.testTag("tab_whitelist")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Schedule (${callRules.size})") },
                        modifier = Modifier.testTag("tab_call_schedule")
                    )
                }
            }

            item {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_shield_add_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when (selectedTab) {
                            0 -> "Add Number to Blacklist"
                            1 -> "Add VIP to Whitelist"
                            else -> "Create Call Protection Schedule"
                        }
                    )
                }
            }

            when (selectedTab) {
                // Feature 2: Blacklist Manager
                0 -> {
                    if (blocked.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Block,
                                title = "Blacklist Empty",
                                description = "Blocked numbers are instantly rejected offline by PhantomCallScreeningService."
                            )
                        }
                    } else {
                        items(blocked, key = { it.id }) { item ->
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            item.number,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrimsonThreat
                                        )
                                    }
                                    Switch(
                                        checked = item.enabled,
                                        onCheckedChange = { viewModel.toggleBlockedNumber(item) }
                                    )
                                    IconButton(onClick = { viewModel.removeBlockedNumber(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                                    }
                                }
                            }
                        }
                    }
                }

                // Feature 3: Whitelist Manager
                1 -> {
                    if (allowed.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.CheckCircle,
                                title = "No VIP Whitelist Contacts",
                                description = "Whitelisted numbers bypass Call Schedule quiet hours and block rules."
                            )
                        }
                    } else {
                        items(allowed, key = { it.id }) { item ->
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            item.number,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldShield
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removeAllowedNumber(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                                    }
                                }
                            }
                        }
                    }
                }

                // Feature 4: Call Schedule
                else -> {
                    if (callRules.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Schedule,
                                title = "No Call Schedules",
                                description = "Silence non-whitelisted calls automatically during sleep or study windows."
                            )
                        }
                    } else {
                        items(callRules, key = { it.id }) { rule ->
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${rule.startTime} → ${rule.endTime}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                    Switch(
                                        checked = rule.enabled,
                                        onCheckedChange = { viewModel.toggleCallRule(rule) }
                                    )
                                    IconButton(onClick = { viewModel.deleteCallRule(rule.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var field1 by remember { mutableStateOf("") }
        var field2 by remember { mutableStateOf("") }
        var startTime by remember { mutableStateOf("22:00") }
        var endTime by remember { mutableStateOf("07:00") }
        var blockUnknown by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    when (selectedTab) {
                        0 -> "Block Phone Number"
                        1 -> "Allow VIP Contact"
                        else -> "Scheduled Call Protection"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedTab < 2) {
                        OutlinedTextField(
                            value = field1,
                            onValueChange = { field1 = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = field2,
                            onValueChange = { field2 = it },
                            label = { Text("Label (e.g. Spam, Family)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = field1,
                            onValueChange = { field1 = it },
                            label = { Text("Schedule Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = blockUnknown, onCheckedChange = { blockUnknown = it })
                            Text("Reject private/hidden callers")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (selectedTab) {
                        0 -> viewModel.addBlockedNumber(field1, field2)
                        1 -> viewModel.addAllowedNumber(field1, field2)
                        else -> viewModel.addCallRule(field1, startTime, endTime, blockUnknown)
                    }
                    showAddDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
