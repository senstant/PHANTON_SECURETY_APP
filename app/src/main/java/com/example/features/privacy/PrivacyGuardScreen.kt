package com.example.features.privacy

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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.features.PhantomViewModel
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun PrivacyGuardScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()

    val camCount = apps.count { it.hasCamera }
    val micCount = apps.count { it.hasMic }
    val locCount = apps.count { it.hasLocation }
    val bgLocCount = apps.count { it.hasBackgroundLocation }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Privacy Guard",
            subtitle = "PERMISSION DASHBOARD & SENSOR PRIVACY",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshAllTelemetry() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Audit", tint = ElectricCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Feature 12: Privacy Dashboard
            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                    Text("Privacy Dashboard", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Audited ${apps.size} launcher apps locally via PackageManager (no QUERY_ALL_PACKAGES).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(label = "$camCount Camera", color = ElectricCyan)
                        StatusPill(label = "$micCount Mic", color = AmberWarning)
                        StatusPill(label = "$locCount Location", color = EmeraldShield)
                    }
                }
            }

            // Feature 13: Camera Privacy
            item {
                PrivacyShortcutCard(
                    title = "Camera Privacy",
                    description = "$camCount installed launcher apps hold CAMERA permission.",
                    icon = Icons.Default.CameraAlt,
                    actionLabel = "Open System Privacy Controls",
                    testTag = "privacy_camera_btn",
                    onClick = { viewModel.telemetry.openPrivacySettings() }
                )
            }

            // Feature 14: Microphone Privacy
            item {
                PrivacyShortcutCard(
                    title = "Microphone Privacy",
                    description = "$micCount installed launcher apps hold RECORD_AUDIO permission.",
                    icon = Icons.Default.Mic,
                    actionLabel = "Open Mic Privacy Settings",
                    testTag = "privacy_mic_btn",
                    onClick = { viewModel.telemetry.openPrivacySettings() }
                )
            }

            // Feature 15: Location Privacy
            item {
                PrivacyShortcutCard(
                    title = "Location Privacy",
                    description = "$locCount apps access Location ($bgLocCount with Background Location).",
                    icon = Icons.Default.LocationOn,
                    actionLabel = "Open System Location Settings",
                    testTag = "privacy_location_btn",
                    onClick = { viewModel.telemetry.openLocationSettings() }
                )
            }

            // Feature 16: Notification Privacy
            item {
                PrivacyShortcutCard(
                    title = "Notification Privacy",
                    description = if (audit.notificationsGranted) {
                        "PHANTOM notifications set to VISIBILITY_PRIVATE on lock screen."
                    } else {
                        "Notification alerts disabled. Configure in Android Notification Settings."
                    },
                    icon = Icons.Default.Notifications,
                    actionLabel = "Configure Notification Privacy",
                    testTag = "privacy_notif_btn",
                    onClick = { viewModel.telemetry.openNotificationSettings() }
                )
            }

            item {
                Text(
                    text = "APP PERMISSION BREAKDOWN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(apps.filter { it.hasCamera || it.hasMic || it.hasLocation }, key = { it.packageName }) { app ->
                TacticalCard {
                    Text(app.appName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (app.hasCamera) StatusPill("Camera", ElectricCyan)
                        if (app.hasMic) StatusPill("Mic", AmberWarning)
                        if (app.hasLocation) StatusPill("Location", EmeraldShield)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyShortcutCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    TacticalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Icon(Icons.Default.OpenInNew, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(actionLabel)
        }
    }
}
