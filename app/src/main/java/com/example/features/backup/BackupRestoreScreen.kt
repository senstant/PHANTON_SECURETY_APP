package com.example.features.backup

import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.features.PhantomViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun BackupRestoreScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val history by viewModel.backupHistory.collectAsStateWithLifecycle()
    val uiState by viewModel.backupUiState.collectAsStateWithLifecycle()

    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        pendingExportUri = uri
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        pendingRestoreUri = uri
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Local Backup & Restore",
            subtitle = "SAF ENCRYPTED .PHB CONTAINER · NO CLOUD",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Security Notice (PDF Section 6 & 7)
            item {
                TacticalCard(borderColor = AmberWarning.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Zero-Recovery Password Policy", style = MaterialTheme.typography.titleMedium, color = AmberWarning)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Backups are encrypted with AES-256-GCM + SHA-256 integrity checks using your password. If you forget the backup password, recovery is impossible.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.isBusy) {
                item {
                    TacticalCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Processing encrypted .phb container...", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            uiState.lastResult?.let { res ->
                item {
                    val accent = if (res.success) EmeraldShield else CrimsonThreat
                    TacticalCard(borderColor = accent) {
                        Text(
                            text = if (res.success) "Operation Succeeded" else "Operation Failed",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(res.message, style = MaterialTheme.typography.bodyMedium)
                        if (res.checksum.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "SHA-256: ${res.checksum.take(24)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            // Feature 29: Local Backup Export
            item {
                TacticalCard {
                    Text("Export Local Backup (.phb)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Pick a folder in Shared Storage or SD Card via Android Storage Access Framework. Survives app uninstall.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { exportLauncher.launch("phantom-backup.phb") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_phb_btn")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose Location & Export .phb")
                    }
                }
            }

            // Feature 30: Restore Manager
            item {
                TacticalCard {
                    Text("Restore Manager", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Verifies SHA-256 checksum & backup version, automatically saves a local Recovery Snapshot, then restores all Vault & rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_phb_btn")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select .phb Backup to Restore")
                    }

                    if (prefs.hasRecoverySnapshot) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { viewModel.rollbackRecoverySnapshot() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rollback to Pre-Restore Snapshot")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "BACKUP HISTORY (${history.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (history.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.History,
                        title = "No Backups Yet",
                        description = "Export your first encrypted .phb backup to protect your local data."
                    )
                }
            } else {
                items(history, key = { it.id }) { item ->
                    TacticalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.filename, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.itemCount} records · ${formatTimestamp(item.timestamp)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = item.status,
                                color = if (item.status == "FAILED") CrimsonThreat else EmeraldShield
                            )
                        }
                    }
                }
            }
        }
    }

    pendingExportUri?.let { uri ->
        BackupPasswordDialog(
            title = "Encrypt .phb Backup",
            subtitle = "Choose a strong password (min 6 chars). If forgotten, this backup cannot be recovered.",
            confirmLabel = "Encrypt & Export",
            onDismiss = { pendingExportUri = null },
            onConfirm = { pwd ->
                viewModel.exportBackup(uri, pwd, "phantom-backup.phb")
                pendingExportUri = null
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        BackupPasswordDialog(
            title = "Decrypt & Restore .phb",
            subtitle = "Enter the encryption password for this backup archive.",
            confirmLabel = "Verify & Restore",
            onDismiss = { pendingRestoreUri = null },
            onConfirm = { pwd ->
                viewModel.restoreBackup(uri, pwd, "restored-backup.phb")
                pendingRestoreUri = null
            }
        )
    }
}

@Composable
private fun BackupPasswordDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Backup Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = password.length >= 6,
                onClick = { onConfirm(password) }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
