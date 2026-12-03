package com.example.features.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun AutomationScreen(viewModel: PhantomViewModel) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val rules by viewModel.automationRules.collectAsStateWithLifecycle()
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()

    var showAddRuleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Focus & Automation", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Study · Sleep · Work · Auto Silent DND · Smart Scheduler",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // DND Policy Permission Card
        item {
            TacticalCard(
                borderColor = if (audit.dndPolicyAccessGranted) EmeraldShield.copy(alpha = 0.45f) else AmberWarning.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("System DND Control", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (audit.dndPolicyAccessGranted) {
                                "Notification Policy access granted for Auto Silent & Focus profiles"
                            } else {
                                "Grant Do Not Disturb access so profiles automatically silence alerts"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (audit.dndPolicyAccessGranted) "Granted" else "Required",
                        color = if (audit.dndPolicyAccessGranted) EmeraldShield else AmberWarning
                    )
                }
                if (!audit.dndPolicyAccessGranted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.telemetry.openDndPolicySettings() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_dnd_btn")
                    ) {
                        Text("Grant DND Access in Settings")
                    }
                }
            }
        }

        // Features 17-20: Study, Sleep, Work, Auto Silent Profiles
        item {
            Text(
                text = "FOCUS PROFILES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusProfileTile(
                    mode = "STUDY",
                    title = "Study Mode",
                    subtitle = "Priority DND",
                    icon = Icons.Default.MenuBook,
                    active = prefs.activeFocusMode == "STUDY",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                    onToggle = {
                        viewModel.activateFocusMode(if (prefs.activeFocusMode == "STUDY") "NONE" else "STUDY")
                    }
                )
                FocusProfileTile(
                    mode = "SLEEP",
                    title = "Sleep Mode",
                    subtitle = "Alarms Only",
                    icon = Icons.Default.Bedtime,
                    active = prefs.activeFocusMode == "SLEEP",
                    accent = CobaltPulse,
                    modifier = Modifier.weight(1f),
                    onToggle = {
                        viewModel.activateFocusMode(if (prefs.activeFocusMode == "SLEEP") "NONE" else "SLEEP")
                    }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusProfileTile(
                    mode = "WORK",
                    title = "Work Mode",
                    subtitle = "VIP Calls Only",
                    icon = Icons.Default.Work,
                    active = prefs.activeFocusMode == "WORK",
                    accent = EmeraldShield,
                    modifier = Modifier.weight(1f),
                    onToggle = {
                        viewModel.activateFocusMode(if (prefs.activeFocusMode == "WORK") "NONE" else "WORK")
                    }
                )
                FocusProfileTile(
                    mode = "AUTO_SILENT",
                    title = "Auto Silent",
                    subtitle = "Full Quiet",
                    icon = Icons.Default.DoNotDisturbOn,
                    active = prefs.activeFocusMode == "AUTO_SILENT",
                    accent = AmberWarning,
                    modifier = Modifier.weight(1f),
                    onToggle = {
                        viewModel.activateFocusMode(if (prefs.activeFocusMode == "AUTO_SILENT") "NONE" else "AUTO_SILENT")
                    }
                )
            }
        }

        // Feature 21: Smart Scheduler
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SMART SCHEDULER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showAddRuleDialog = true },
                    modifier = Modifier.testTag("add_automation_rule_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Rule")
                }
            }
        }

        if (rules.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Schedule,
                    title = "No Time-Based Rules",
                    description = "Schedule Study, Sleep, Work, or Auto Silent profiles using AlarmManager."
                )
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                TacticalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(rule.label, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(label = rule.mode, color = ElectricCyan)
                            }
                            Text(
                                text = "${rule.startTime} → ${rule.endTime} · ${if (rule.enableDnd) "DND Enabled" else "Profile Only"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { viewModel.toggleAutomationRule(rule) }
                        )
                        IconButton(onClick = { viewModel.deleteAutomationRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Rule", tint = CrimsonThreat)
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        var mode by remember { mutableStateOf("STUDY") }
        var label by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("21:00") }
        var end by remember { mutableStateOf("23:00") }
        var enableDnd by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            title = { Text("Create Smart Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STUDY", "SLEEP", "WORK").forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = { mode = m },
                                label = { Text(m) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Rule Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text("End HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = enableDnd, onCheckedChange = { enableDnd = it })
                        Text("Engage System DND")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addAutomationRule(mode, label, start, end, enableDnd)
                    showAddRuleDialog = false
                }) { Text("Schedule") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FocusProfileTile(
    mode: String,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    TacticalCard(
        modifier = modifier.testTag("focus_tile_$mode"),
        onClick = onToggle,
        borderColor = if (active) accent else accent.copy(alpha = 0.25f),
        containerColor = if (active) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = accent)
            StatusPill(label = if (active) "Active" else "Off", color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
