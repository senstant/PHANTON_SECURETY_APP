package com.example.features.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.navigation.AppSecurityRoute
import com.example.core.navigation.BackupRestoreRoute
import com.example.core.navigation.PhantomRoute
import com.example.features.PhantomViewModel
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun SettingsScreen(
    viewModel: PhantomViewModel,
    onNavigate: (PhantomRoute) -> Unit
) {
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()
    val securityConfig by viewModel.securityConfig.collectAsStateWithLifecycle()

    var showDeveloperInfo by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAllTelemetry()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Info Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Appearance · Security · Backup · Developer Info",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    IconButton(
                        onClick = { showDeveloperInfo = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_info_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Developer & App Info",
                            tint = ElectricCyan
                        )
                    }
                }
            }
        }

        // Dedicated Developer Info Card
        item {
            TacticalCard(
                onClick = { showDeveloperInfo = true },
                borderColor = ElectricCyan.copy(alpha = 0.45f),
                modifier = Modifier.testTag("settings_dev_info_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Info", tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Developer & App Information", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Created by MD NIROB SARKAR · Contact & Links",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(label = "Info", color = ElectricCyan)
                }
            }
        }

        // Theme & Haptics
        item {
            TacticalCard {
                Text("Interface Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK", "LIGHT", "SYSTEM").forEach { mode ->
                        FilterChip(
                            selected = settings.theme == mode,
                            onClick = { viewModel.updateSettings(settings.copy(theme = mode)) },
                            label = { Text(mode) },
                            modifier = Modifier.testTag("theme_chip_$mode")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tactile Haptic Feedback", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.haptics,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(haptics = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Lock Vault on Background", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.autoLockVaultOnBackground,
                        onCheckedChange = {
                            viewModel.updateSettings(settings.copy(autoLockVaultOnBackground = it))
                        }
                    )
                }
            }
        }

        // Quick Links to Security & Backup
        item {
            TacticalCard(onClick = { onNavigate(AppSecurityRoute) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PIN & Biometric Security", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (securityConfig.pinHash.isNotBlank()) "PIN configured locally" else "Tap to set Vault PIN",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (securityConfig.pinHash.isNotBlank()) "Armed" else "Setup",
                        color = if (securityConfig.pinHash.isNotBlank()) EmeraldShield else AmberWarning
                    )
                }
            }
        }

        item {
            TacticalCard(onClick = { onNavigate(BackupRestoreRoute) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local Backup & Restore (.phb)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Export encrypted archive before uninstalling PHANTOM",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(label = "Local", color = ElectricCyan)
                }
            }
        }

        // Permission Matrix
        item {
            TacticalCard {
                Text("Permission Matrix", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "PHANTOM requests permissions only when you enable the corresponding feature.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow("Call Screening Role", audit.callScreeningRoleHeld)
                PermissionRow("DND Policy Access", audit.dndPolicyAccessGranted)
                PermissionRow("Usage Stats Access", audit.usageStatsAccessGranted)
                PermissionRow("Security Notifications", audit.notificationsGranted)
                PermissionRow("Exact Alarm Schedule", audit.exactAlarmGranted)

                if (!audit.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_notif_perm_btn")
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enable Security Notifications")
                    }
                }

                if (!audit.exactAlarmGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.telemetry.openExactAlarmSettings() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Exact Schedule Alarms")
                    }
                }
            }
        }

        // Offline Architecture Summary
        item {
            TacticalCard(borderColor = EmeraldShield.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldShield)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("PHANTOM v1.0 · Zero-Cloud Guarantee", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "No Login · No Firebase · No Cloud Database · Core features work 100% offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showDeveloperInfo) {
        DeveloperInfoDialog(onDismiss = { showDeveloperInfo = false })
    }
}

@Composable
private fun DeveloperInfoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.phantom_logo_emblem),
                    contentDescription = "PHANTOM",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("PHANTOM v1.0", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Developer Information",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DevInfoRow(
                    icon = Icons.Default.Person,
                    label = "NAME",
                    value = "MD NIROB SARKAR",
                    onClick = { clipboard.setText(AnnotatedString("MD NIROB SARKAR")) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                DevInfoRow(
                    icon = Icons.Default.Phone,
                    label = "WHATSAPP",
                    value = "+8801908716502",
                    onClick = { openUrl("https://wa.me/8801908716502") }
                )
                DevInfoRow(
                    icon = Icons.Default.Public,
                    label = "FACEBOOK",
                    value = "facebook.com/mdnirob30k",
                    onClick = { openUrl("https://www.facebook.com/mdnirob30k") }
                )
                DevInfoRow(
                    icon = Icons.Default.Public,
                    label = "LINKEDIN",
                    value = "linkedin.com/in/mdnirobsarkar",
                    onClick = { openUrl("https://www.linkedin.com/in/mdnirobsarkar/") }
                )
                DevInfoRow(
                    icon = Icons.Default.Language,
                    label = "WEBSITE",
                    value = "mdnirobsarkar.netlify.app",
                    onClick = { openUrl("https://mdnirobsarkar.netlify.app/") }
                )
                DevInfoRow(
                    icon = Icons.Default.Code,
                    label = "GITHUB",
                    value = "github.com/MernStackExpert",
                    onClick = { openUrl("https://github.com/MernStackExpert") }
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                clipboard.setText(
                    AnnotatedString(
                        "NAME: MD NIROB SARKAR\n" +
                            "WHATSAPP: +8801908716502\n" +
                            "FACEBOOK: https://www.facebook.com/mdnirob30k\n" +
                            "LINKEDIN: https://www.linkedin.com/in/mdnirobsarkar/\n" +
                            "WEBSITE: https://mdnirobsarkar.netlify.app/\n" +
                            "GITHUB: https://github.com/MernStackExpert"
                    )
                )
            }) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy All")
            }
        }
    )
}

@Composable
private fun DevInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = CobaltPulse, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(Icons.Default.OpenInNew, contentDescription = "Open", tint = ElectricCyan, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun PermissionRow(name: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium)
        StatusPill(
            label = if (granted) "Granted" else "Optional",
            color = if (granted) EmeraldShield else AmberWarning
        )
    }
}
