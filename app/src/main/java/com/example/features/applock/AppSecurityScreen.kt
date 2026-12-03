package com.example.features.applock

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.security.BiometricAuthManager
import com.example.core.security.BiometricStatus
import com.example.features.PhantomViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.PinLockScreen
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun AppSecurityScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val securityConfig by viewModel.securityConfig.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val lockedApps by viewModel.lockedApps.collectAsStateWithLifecycle()
    val events by viewModel.securityEvents.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val biometricStatus = remember(context) { BiometricAuthManager.checkStatus(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showPinCreator by remember { mutableStateOf(false) }

    if (showPinCreator) {
        PinLockScreen(
            isCreatingNewPin = true,
            biometricAvailable = biometricStatus == BiometricStatus.AVAILABLE,
            errorMessage = pinError,
            hapticsEnabled = appSettings.haptics,
            onSubmitPin = { newPin ->
                viewModel.setupOrUpdatePin(newPin, securityConfig.biometricEnabled)
                showPinCreator = false
            },
            onCancel = { showPinCreator = false }
        )
        return
    }

    val lockedPkgSet = remember(lockedApps) { lockedApps.map { it.packageName }.toSet() }
    var appQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, appQuery) {
        val q = appQuery.trim().lowercase()
        if (q.isEmpty()) installedApps else installedApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    var logQuery by remember { mutableStateOf("") }
    val filteredEvents = remember(events, logQuery) {
        val q = logQuery.trim().lowercase()
        if (q.isEmpty()) events else events.filter {
            it.title.lowercase().contains(q) || it.details.lowercase().contains(q) || it.eventType.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "App Security & Lock",
            subtitle = "PIN · BIOMETRIC · APP REGISTRY · INTRUDER LOG",
            onBack = onBack
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("PIN & Bio") },
                modifier = Modifier.testTag("tab_pin_bio")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("App Lock (${lockedApps.size})") },
                modifier = Modifier.testTag("tab_app_lock")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Intruder Log") },
                modifier = Modifier.testTag("tab_intruder_log")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                // Features 7 & 8: Fingerprint Lock + PIN Protection
                0 -> {
                    item {
                        TacticalCard(
                            borderColor = if (securityConfig.pinHash.isNotBlank()) EmeraldShield.copy(alpha = 0.5f) else AmberWarning.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Local PIN Protection", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (securityConfig.pinHash.isNotBlank()) {
                                            "Salted PBKDF2-HMAC-SHA256 hash stored locally"
                                        } else {
                                            "No PIN set yet. Create one to lock Vault & Notes."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = if (securityConfig.pinHash.isNotBlank()) "Armed" else "Unset",
                                    color = if (securityConfig.pinHash.isNotBlank()) EmeraldShield else AmberWarning
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showPinCreator = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("setup_pin_btn")
                                ) {
                                    Text(if (securityConfig.pinHash.isNotBlank()) "Change PIN" else "Create PIN")
                                }
                                if (securityConfig.pinHash.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { viewModel.removePin() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonThreat)
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Fingerprint / Biometric Lock", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = when (biometricStatus) {
                                                BiometricStatus.AVAILABLE -> "Hardware biometrics ready"
                                                BiometricStatus.NOT_ENROLLED -> "Enroll fingerprint in Android Settings"
                                                else -> "Biometric hardware unavailable"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = securityConfig.biometricEnabled,
                                    enabled = biometricStatus == BiometricStatus.AVAILABLE,
                                    onCheckedChange = { viewModel.setBiometricEnabled(it) },
                                    modifier = Modifier.testTag("biometric_toggle")
                                )
                            }

                            if (biometricStatus == BiometricStatus.AVAILABLE) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val act = context as? FragmentActivity
                                        if (act != null) {
                                            BiometricAuthManager.authenticate(
                                                activity = act,
                                                onSuccess = { viewModel.unlockWithBiometricSuccess() },
                                                onError = { }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Test BiometricPrompt Now")
                                }
                            }
                        }
                    }
                }

                // Feature 5: App Lock Registry (Play-compliant, transparent experimental note per PDF)
                1 -> {
                    item {
                        TacticalCard(borderColor = AmberWarning.copy(alpha = 0.45f)) {
                            Text(
                                text = "PHANTOM Vault & Sensitive Screens use native PIN + Biometric Lock. External App Lock registry stores your protected app list locally without invasive Accessibility overlays (Play Policy compliant).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            placeholder = { Text("Search installed apps...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                            trailingIcon = {
                                if (appQuery.isNotEmpty()) {
                                    IconButton(onClick = { appQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (filteredApps.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.PhoneLocked,
                                title = "No Matching Apps",
                                description = "Installed launcher apps will appear here for protection tagging."
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val isLocked = lockedPkgSet.contains(app.packageName)
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.appName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isLocked,
                                        onCheckedChange = {
                                            viewModel.toggleAppLock(app.packageName, app.appName, isLocked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Feature 6: Intruder Log / Local Security Event History
                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredEvents.size} Local Security Events",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (events.isNotEmpty()) {
                                IconButton(onClick = { viewModel.clearSecurityEvents() }) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Log", tint = CrimsonThreat)
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = logQuery,
                            onValueChange = { logQuery = it },
                            placeholder = { Text("Filter security events...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                            trailingIcon = {
                                if (logQuery.isNotEmpty()) {
                                    IconButton(onClick = { logQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (filteredEvents.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.History,
                                title = "Clean Security Log",
                                description = "Failed PIN attempts, blocked calls, vault unlocks, and backup actions are recorded here."
                            )
                        }
                    } else {
                        items(filteredEvents, key = { it.id }) { ev ->
                            val sevColor = when (ev.severity) {
                                "CRITICAL" -> CrimsonThreat
                                "WARNING" -> AmberWarning
                                else -> ElectricCyan
                            }
                            TacticalCard(borderColor = sevColor.copy(alpha = 0.35f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusPill(label = ev.eventType, color = sevColor)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ev.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(formatTimestamp(ev.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
