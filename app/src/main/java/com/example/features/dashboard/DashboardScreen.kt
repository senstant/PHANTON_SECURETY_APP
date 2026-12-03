package com.example.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.navigation.AppSecurityRoute
import com.example.core.navigation.AutomationRoute
import com.example.core.navigation.BackupRestoreRoute
import com.example.core.navigation.BatteryRoute
import com.example.core.navigation.CallShieldRoute
import com.example.core.navigation.CyberToolsRoute
import com.example.core.navigation.DeviceInfoRoute
import com.example.core.navigation.EmergencyRoute
import com.example.core.navigation.NetworkRoute
import com.example.core.navigation.PhantomRoute
import com.example.core.navigation.PrivacyGuardRoute
import com.example.core.navigation.SensorLabRoute
import com.example.core.navigation.SettingsRoute
import com.example.core.navigation.StorageRoute
import com.example.core.navigation.SurvivalToolkitRoute
import com.example.core.navigation.ToolsRoute
import com.example.core.navigation.UsageRoute
import com.example.core.navigation.VaultRoute
import com.example.features.PhantomViewModel
import com.example.ui.components.FeatureGridItemCard
import com.example.ui.components.SecurityScoreGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import java.util.Locale

private data class SearchableFeatureItem(
    val title: String,
    val keywords: String,
    val category: String,
    val icon: ImageVector,
    val route: PhantomRoute
)

private val AllSearchableFeatures = listOf(
    SearchableFeatureItem("Daily Usage Summary", "screen time report download app usage when used", "Analytics", Icons.Default.QueryStats, UsageRoute),
    SearchableFeatureItem("Advanced Network & Wi-Fi Inspector", "wifi ssid bssid ip gateway dns channel standard password ping speed", "Network", Icons.Default.Wifi, NetworkRoute),
    SearchableFeatureItem("Deep Device & Sensor Info", "hardware cpu ram cores thermal display refresh rate sensors keystore", "Hardware", Icons.Default.Devices, DeviceInfoRoute),
    SearchableFeatureItem("CPR 110 BPM & First-Aid Guide", "cpr metronome first aid roadside strobe morse flashlight beacon", "Emergency", Icons.Default.Favorite, SurvivalToolkitRoute),
    SearchableFeatureItem("Emergency SOS, Whistle & ICE", "anti-theft siren morse sos whistle fake call medical ice blood check-in", "Emergency", Icons.Default.Sos, EmergencyRoute),
    SearchableFeatureItem("Compass, EMF & Bubble Level", "compass magnetometer spy camera emf bubble level lux light barometer seismograph", "Sensors", Icons.Default.Explore, SensorLabRoute),
    SearchableFeatureItem("Password Lab, SHA-256 & Link Guard", "password generator entropy sha256 file hash phishing url wifi qr", "Cyber Tools", Icons.Default.Password, CyberToolsRoute),
    SearchableFeatureItem("Smart Call Shield", "call screening block spam unknown numbers blacklist whitelist", "Call Protection", Icons.Default.Call, CallShieldRoute),
    SearchableFeatureItem("PIN & Biometric Lock", "fingerprint pin security intruder log app lock", "Security", Icons.Default.PhoneLocked, AppSecurityRoute),
    SearchableFeatureItem("Private Encrypted Vault", "files photos secure notes password vault aes", "Vault", Icons.Default.Lock, VaultRoute),
    SearchableFeatureItem("Privacy Guard", "camera microphone location notification permission audit", "Privacy", Icons.Default.PrivacyTip, PrivacyGuardRoute),
    SearchableFeatureItem("Focus & Automation", "study sleep work mode auto silent dnd scheduler", "Automation", Icons.Default.Alarm, AutomationRoute),
    SearchableFeatureItem("Battery Guardian", "battery health temperature voltage current ma charging", "Utilities", Icons.Default.BatteryChargingFull, BatteryRoute),
    SearchableFeatureItem("Storage Analyzer", "storage free space cache vault size", "Utilities", Icons.Default.Storage, StorageRoute),
    SearchableFeatureItem("All 18+ Tools Hub", "tools emergency utilities diagnostics sensors", "Hub", Icons.Default.Speed, ToolsRoute),
    SearchableFeatureItem("Local Backup & Restore", "export import phb snapshot checksum recovery", "Backup", Icons.Default.Backup, BackupRestoreRoute),
    SearchableFeatureItem("Settings & Developer Info", "theme haptics permissions developer md nirob sarkar info", "System", Icons.Default.Settings, SettingsRoute)
)

@Composable
fun DashboardScreen(
    viewModel: PhantomViewModel,
    onNavigate: (PhantomRoute) -> Unit
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val securityConfig by viewModel.securityConfig.collectAsStateWithLifecycle()
    val privacyAudit by viewModel.privacyAudit.collectAsStateWithLifecycle()
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val storage by viewModel.storageTelemetry.collectAsStateWithLifecycle()
    val network by viewModel.networkTelemetry.collectAsStateWithLifecycle()
    val livePulse by viewModel.livePulse.collectAsStateWithLifecycle()
    val blockedNumbers by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val secureNotes by viewModel.secureNotes.collectAsStateWithLifecycle()
    val passwordEntries by viewModel.passwordEntries.collectAsStateWithLifecycle()
    val securityEvents by viewModel.securityEvents.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val isSirenSounding by viewModel.isSirenSounding.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }

    val matchingFeatures = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else AllSearchableFeatures.filter {
            it.title.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    val score = listOf(
        if (prefs.callShieldEnabled) 20 else 0,
        if (securityConfig.pinHash.isNotBlank()) 25 else 0,
        if (securityConfig.biometricEnabled) 15 else 0,
        if (privacyAudit.keystoreReady) 20 else 0,
        if (prefs.lastBackupTimestamp > 0L) 20 else 0
    ).sum()

    val showBackupReminder = prefs.lastBackupTimestamp == 0L &&
        (System.currentTimeMillis() - prefs.backupReminderDismissedAt > 86_400_000L)

    val totalScreenMins = dailySummary.totalScreenTimeMillis / 60_000L
    val screenHrs = totalScreenMins / 60L
    val screenRemMins = totalScreenMins % 60L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // PHANTOM Header Banner with new cybernetic shield logo
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PHANTOM",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "COMMAND & DEVICE TELEMETRY",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(label = "REAL-TIME · ZERO-CLOUD", color = EmeraldShield)
                    }
                    Surface(
                        shape = CircleShape,
                        color = ElectricCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.55f))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.phantom_logo_emblem),
                            contentDescription = "PHANTOM Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // Global Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Wi-Fi, CPU, Compass, CPR, SOS, Hash...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = ElectricCyan)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_search_input")
            )
        }

        // Global Search Results
        if (searchQuery.isNotBlank()) {
            if (matchingFeatures.isEmpty()) {
                item {
                    TacticalCard {
                        Text(
                            text = "No matching PHANTOM feature found for \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(matchingFeatures, key = { it.title }) { item ->
                    TacticalCard(
                        onClick = {
                            searchQuery = ""
                            onNavigate(item.route)
                        },
                        borderColor = ElectricCyan.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(item.icon, contentDescription = item.title, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    item.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = "Open", color = ElectricCyan)
                        }
                    }
                }
            }
        }

        // LIVE REAL-TIME SYSTEM PULSE CONSOLE (Updates every 1s from actual Android hardware)
        item {
            TacticalCard(
                borderColor = ElectricCyan.copy(alpha = 0.55f),
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("live_pulse_console")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Live Hardware Pulse",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LIVE DEVICE PULSE", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(
                        label = "LIVE 1s · ${formatUptimeShort(livePulse.uptimeMillis)}",
                        color = EmeraldShield
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Real-time RAM Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RAM Load (${livePulse.ramPercent}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatBytes(livePulse.ramUsedBytes)} / ${formatBytes(livePulse.ramTotalBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (livePulse.ramPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (livePulse.ramPercent > 85) AmberWarning else ElectricCyan
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3-Column Live Hardware & Speed Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NetworkRoute) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("NET SPEED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "↓ ${formatRate(livePulse.rxBytesPerSec)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldShield,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "↑ ${formatRate(livePulse.txBytesPerSec)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(DeviceInfoRoute) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("CPU & THERM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (livePulse.avgCpuFreqMhz > 0) "${livePulse.cpuCores}C · ${livePulse.avgCpuFreqMhz}MHz" else "${livePulse.cpuCores} Cores",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = livePulse.thermalStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(BatteryRoute) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("POWER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${livePulse.batteryPercent}% · ${livePulse.batteryTempC}°C",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWarning,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${livePulse.batteryCurrentMa} mA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quick Jump Chips for High-Level Modules
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { onNavigate(NetworkRoute) },
                        label = {
                            Text(
                                if (network.wifiDetails.isWifiConnected) "Wi-Fi: ${network.wifiDetails.ssid}" else "Wi-Fi / IP"
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { onNavigate(SurvivalToolkitRoute) },
                        label = { Text("CPR & Strobe") },
                        leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { onNavigate(SensorLabRoute) },
                        label = { Text("Compass & EMF") },
                        leadingIcon = { Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { onNavigate(CyberToolsRoute) },
                        label = { Text("Hash & Pass Lab") },
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Security Score Gauge
        item {
            SecurityScoreGauge(
                scorePercent = score,
                statusLabel = if (score >= 70) "PROTECTED" else "HARDEN SETUP",
                subtitle = buildString {
                    append("Local AES-256-GCM Keystore ready")
                    if (securityConfig.pinHash.isBlank()) append(" · Set a PIN for Vault lock")
                }
            )
        }

        // Daily Screen Time & Usage Summary Hero Card
        item {
            TacticalCard(
                onClick = { onNavigate(UsageRoute) },
                borderColor = CobaltPulse.copy(alpha = 0.5f),
                modifier = Modifier.testTag("dash_daily_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.QueryStats,
                            contentDescription = "Daily Summary",
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Daily Screen Time Summary", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (privacyAudit.usageStatsAccessGranted) {
                                    "Today: ${screenHrs}h ${screenRemMins}m · ${dailySummary.totalLaunches} launches"
                                } else {
                                    "Tap to grant Usage Access & generate daily timeline"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(label = "Report", color = ElectricCyan)
                }
            }
        }

        // Uninstall / External Backup Mandate Reminder
        item {
            AnimatedVisibility(visible = showBackupReminder) {
                TacticalCard(
                    borderColor = AmberWarning.copy(alpha = 0.55f),
                    containerColor = AmberWarning.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = "Local Backup Recommended",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberWarning
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "PHANTOM stores data strictly on this device. Export an encrypted .phb backup to Shared Storage so uninstalling never deletes your Vault.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onNavigate(BackupRestoreRoute) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarning),
                            modifier = Modifier.testTag("dashboard_create_backup_btn")
                        ) {
                            Text("Create .phb Backup", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        OutlinedButton(onClick = { viewModel.dismissBackupReminder() }) {
                            Text("Later")
                        }
                    }
                }
            }
        }

        // Active Siren Banner if Anti-Theft triggered
        if (isSirenSounding) {
            item {
                TacticalCard(
                    borderColor = CrimsonThreat,
                    containerColor = CrimsonThreat.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ANTI-THEFT SIREN ACTIVE",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrimsonThreat,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap Disarm to silence local alarm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Button(
                            onClick = { viewModel.disarmAntiTheftSiren() },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonThreat)
                        ) {
                            Text("Disarm")
                        }
                    }
                }
            }
        }

        // Core Security Grid
        item {
            Text(
                text = "CORE PROTECTION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureGridItemCard(
                    title = "Call Shield",
                    statusText = if (prefs.callShieldEnabled) "${blockedNumbers.size} Blocked" else "Paused",
                    icon = Icons.Default.Call,
                    accentColor = if (prefs.callShieldEnabled) EmeraldShield else AmberWarning,
                    testTag = "dash_call_shield",
                    onClick = { onNavigate(CallShieldRoute) },
                    modifier = Modifier.weight(1f)
                )
                FeatureGridItemCard(
                    title = "App Security",
                    statusText = if (securityConfig.pinHash.isNotBlank()) "PIN Armed" else "Setup PIN",
                    icon = Icons.Default.PhoneLocked,
                    accentColor = if (securityConfig.pinHash.isNotBlank()) ElectricCyan else AmberWarning,
                    testTag = "dash_app_security",
                    onClick = { onNavigate(AppSecurityRoute) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val vaultCount = vaultItems.size + secureNotes.size + passwordEntries.size
                FeatureGridItemCard(
                    title = "Private Vault",
                    statusText = "$vaultCount Encrypted",
                    icon = Icons.Default.Lock,
                    accentColor = CobaltPulse,
                    testTag = "dash_private_vault",
                    onClick = { onNavigate(VaultRoute) },
                    modifier = Modifier.weight(1f)
                )
                FeatureGridItemCard(
                    title = "Privacy Guard",
                    statusText = "5 Audits",
                    icon = Icons.Default.PrivacyTip,
                    accentColor = ElectricCyan,
                    testTag = "dash_privacy_guard",
                    onClick = { onNavigate(PrivacyGuardRoute) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureGridItemCard(
                    title = "Survival & CPR",
                    statusText = "4 Rescue Tools",
                    icon = Icons.Default.Favorite,
                    accentColor = CrimsonThreat,
                    testTag = "dash_survival_tools",
                    onClick = { onNavigate(SurvivalToolkitRoute) },
                    modifier = Modifier.weight(1f)
                )
                FeatureGridItemCard(
                    title = "Emergency SOS",
                    statusText = if (prefs.antiTheftArmed) "Armed" else "6 Tools",
                    icon = Icons.Default.Sos,
                    accentColor = if (prefs.antiTheftArmed) CrimsonThreat else AmberWarning,
                    testTag = "dash_emergency",
                    onClick = { onNavigate(EmergencyRoute) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Local Backup Card
        item {
            TacticalCard(
                onClick = { onNavigate(BackupRestoreRoute) },
                modifier = Modifier.testTag("dash_local_backup"),
                borderColor = ElectricCyan.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Backup,
                        contentDescription = "Local Backup",
                        tint = ElectricCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Local Backup (.phb)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Last backup: ${formatTimestamp(prefs.lastBackupTimestamp)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (prefs.lastBackupTimestamp > 0L) "Ready" else "Export",
                        color = if (prefs.lastBackupTimestamp > 0L) EmeraldShield else AmberWarning
                    )
                }
            }
        }

        // Live Device Telemetry Strip
        item {
            Text(
                text = "DEEP DIAGNOSTICS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TacticalCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_battery_card"),
                    onClick = { onNavigate(BatteryRoute) }
                ) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = "Battery", tint = EmeraldShield)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${battery.levelPercent}%", style = MaterialTheme.typography.titleLarge)
                    Text(battery.plugSource, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TacticalCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_storage_card"),
                    onClick = { onNavigate(StorageRoute) }
                ) {
                    Icon(Icons.Default.Storage, contentDescription = "Storage", tint = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(formatBytes(storage.freeBytes), style = MaterialTheme.typography.titleLarge)
                    Text("Free Storage", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TacticalCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_network_card"),
                    onClick = { onNavigate(NetworkRoute) }
                ) {
                    Icon(Icons.Default.NetworkCheck, contentDescription = "Network", tint = CobaltPulse)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(network.transportLabel, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (network.isVpnActive) "VPN Active" else if (network.isConnected) "Online" else "Offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Recent Security Events Preview
        item {
            TacticalCard(
                onClick = { onNavigate(AppSecurityRoute) },
                modifier = Modifier.testTag("dash_recent_events")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = "Security Log", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Recent Security Events", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${securityEvents.size} logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val topEvents = securityEvents.take(3)
                if (topEvents.isEmpty()) {
                    Text(
                        text = "No security incidents recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    topEvents.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ev.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatTimestamp(ev.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRate(bytesPerSec: Long): String {
    if (bytesPerSec < 1024L) return "$bytesPerSec B/s"
    val kb = bytesPerSec / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB/s", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB/s", mb)
}

private fun formatUptimeShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    return "${hrs}h ${mins}m"
}
