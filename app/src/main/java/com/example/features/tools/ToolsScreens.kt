package com.example.features.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.navigation.BatteryRoute
import com.example.core.navigation.CyberToolsRoute
import com.example.core.navigation.DeviceInfoRoute
import com.example.core.navigation.EmergencyRoute
import com.example.core.navigation.NetworkRoute
import com.example.core.navigation.PhantomRoute
import com.example.core.navigation.SensorLabRoute
import com.example.core.navigation.StorageRoute
import com.example.core.navigation.SurvivalToolkitRoute
import com.example.core.navigation.UsageRoute
import com.example.features.PhantomViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatBytes
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ToolCatalogEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: String,
    val accent: Color,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun ToolsHubScreen(
    viewModel: PhantomViewModel,
    onNavigate: (PhantomRoute) -> Unit
) {
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val storage by viewModel.storageTelemetry.collectAsStateWithLifecycle()
    val network by viewModel.networkTelemetry.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val isMorse by viewModel.isSosMorseActive.collectAsStateWithLifecycle()
    val isWhistle by viewModel.isWhistleActive.collectAsStateWithLifecycle()
    val isTorch by viewModel.isSteadyTorchOn.collectAsStateWithLifecycle()
    val isCpr by viewModel.isCprMetronomeActive.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) { viewModel.refreshAllTelemetry() }

    val catalog = listOf(
        // Core & Advanced Diagnostics
        ToolCatalogEntry(
            id = "net",
            title = "Network & Wi-Fi Inspector",
            subtitle = if (network.wifiDetails.isWifiConnected) {
                "${network.wifiDetails.ssid} · ${network.wifiDetails.ipv4} · ${network.wifiDetails.bandLabel}"
            } else {
                "${network.transportLabel} · IP, DNS, Gateway, Ping & Speed"
            },
            badge = if (network.isConnected) "Online" else "Offline",
            category = "Network & Device",
            accent = CobaltPulse,
            icon = Icons.Default.Wifi,
            testTag = "tool_network",
            onClick = { onNavigate(NetworkRoute) }
        ),
        ToolCatalogEntry(
            id = "device",
            title = "Deep Device & Sensor Info",
            subtitle = "${hw.manufacturer} ${hw.model} · ${hw.cpuCores} Cores · ${hw.sensors.size} Sensors",
            badge = "API ${hw.apiLevel}",
            category = "Network & Device",
            accent = ElectricCyan,
            icon = Icons.Default.Devices,
            testTag = "tool_device_info",
            onClick = { onNavigate(DeviceInfoRoute) }
        ),
        ToolCatalogEntry(
            id = "usage",
            title = "Daily Screen Time Summary",
            subtitle = "Per-day usage, launch times, timeline & report export",
            badge = "Report",
            category = "Network & Device",
            accent = AmberWarning,
            icon = Icons.Default.QueryStats,
            testTag = "tool_usage",
            onClick = { onNavigate(UsageRoute) }
        ),
        ToolCatalogEntry(
            id = "battery",
            title = "Battery & Power Guardian",
            subtitle = "${battery.levelPercent}% · ${battery.temperatureCelsius}°C · ${battery.currentMa} mA",
            badge = battery.healthLabel,
            category = "Network & Device",
            accent = EmeraldShield,
            icon = Icons.Default.BatteryChargingFull,
            testTag = "tool_battery",
            onClick = { onNavigate(BatteryRoute) }
        ),
        ToolCatalogEntry(
            id = "storage",
            title = "Storage & Vault Analyzer",
            subtitle = "${formatBytes(storage.freeBytes)} free of ${formatBytes(storage.totalBytes)}",
            badge = "Vault ${formatBytes(storage.phantomVaultBytes)}",
            category = "Network & Device",
            accent = ElectricCyan,
            icon = Icons.Default.Storage,
            testTag = "tool_storage",
            onClick = { onNavigate(StorageRoute) }
        ),
        ToolCatalogEntry(
            id = "ping",
            title = "TCP Port & DNS Ping Diagnostic",
            subtitle = "Measure real socket latency to gateway, DNS, or host",
            badge = "Latency",
            category = "Network & Device",
            accent = CobaltPulse,
            icon = Icons.Default.NetworkCheck,
            testTag = "tool_ping",
            onClick = { onNavigate(NetworkRoute) }
        ),

        // Emergency & Survival Tools
        ToolCatalogEntry(
            id = "antitheft",
            title = "Anti-Theft Siren & Emergency SOS",
            subtitle = "High-decibel alarm, strobe flash & emergency dialers",
            badge = if (prefs.antiTheftArmed) "Armed" else "Standby",
            category = "Emergency",
            accent = CrimsonThreat,
            icon = Icons.Default.Sos,
            testTag = "tool_emergency",
            onClick = { onNavigate(EmergencyRoute) }
        ),
        ToolCatalogEntry(
            id = "cpr",
            title = "CPR 110 BPM Compression Metronome",
            subtitle = "AHA chest compression audio + haptic pacer",
            badge = if (isCpr) "PACING" else "110 BPM",
            category = "Emergency",
            accent = CrimsonThreat,
            icon = Icons.Default.Favorite,
            testTag = "tool_cpr",
            onClick = { onNavigate(SurvivalToolkitRoute) }
        ),
        ToolCatalogEntry(
            id = "firstaid",
            title = "Offline First-Aid Responder Guide",
            subtitle = "Severe bleeding, choking, burns & cardiac emergency steps",
            badge = "Offline",
            category = "Emergency",
            accent = EmeraldShield,
            icon = Icons.Default.MedicalServices,
            testTag = "tool_first_aid",
            onClick = { onNavigate(SurvivalToolkitRoute) }
        ),
        ToolCatalogEntry(
            id = "beacon",
            title = "Roadside Police / Amber Screen Beacon",
            subtitle = "Full-brightness flashing Red/Blue, Amber & Lantern modes",
            badge = "Signal",
            category = "Emergency",
            accent = AmberWarning,
            icon = Icons.Default.Warning,
            testTag = "tool_roadside_beacon",
            onClick = { onNavigate(SurvivalToolkitRoute) }
        ),
        ToolCatalogEntry(
            id = "morse",
            title = "Custom Morse Code Torch Blinker",
            subtitle = "Signal SOS or custom text on rear camera flashlight",
            badge = if (isMorse) "FLASHING" else "Morse",
            category = "Emergency",
            accent = AmberWarning,
            icon = Icons.Default.FlashlightOn,
            testTag = "tool_morse",
            onClick = { onNavigate(SurvivalToolkitRoute) }
        ),
        ToolCatalogEntry(
            id = "whistle",
            title = "Acoustic 3.15 kHz Rescue Whistle",
            subtitle = "Tap directly to emit high-penetration distress whistle",
            badge = if (isWhistle) "SOUNDING" else "Toggle",
            category = "Emergency",
            accent = CrimsonThreat,
            icon = Icons.Default.GraphicEq,
            testTag = "tool_whistle",
            onClick = { viewModel.toggleRescueWhistle() }
        ),
        ToolCatalogEntry(
            id = "checkin",
            title = "Dead-Man's Safety Check-In Timer",
            subtitle = "Auto-triggers Siren & SOS Beacon if timer is missed",
            badge = "Guard",
            category = "Emergency",
            accent = AmberWarning,
            icon = Icons.Default.Timer,
            testTag = "tool_checkin",
            onClick = { onNavigate(EmergencyRoute) }
        ),
        ToolCatalogEntry(
            id = "fakecall",
            title = "Fake Incoming Call Escape",
            subtitle = "Trigger realistic incoming call overlay to exit safely",
            badge = "Escape",
            category = "Emergency",
            accent = EmeraldShield,
            icon = Icons.Default.PhoneCallback,
            testTag = "tool_fake_call",
            onClick = { onNavigate(EmergencyRoute) }
        ),
        ToolCatalogEntry(
            id = "ice",
            title = "Medical & Blood Group ICE Card",
            subtitle = "Fullscreen high-contrast emergency responder profile",
            badge = "ICE ID",
            category = "Emergency",
            accent = CrimsonThreat,
            icon = Icons.Default.MedicalInformation,
            testTag = "tool_ice",
            onClick = { onNavigate(EmergencyRoute) }
        ),

        // Hardware Sensor Tools
        ToolCatalogEntry(
            id = "compass",
            title = "Tactical Compass & EMF Detector",
            subtitle = "Real azimuth bearing & magnetometer spy-coil spike detector",
            badge = "µT Live",
            category = "Sensors",
            accent = ElectricCyan,
            icon = Icons.Default.Explore,
            testTag = "tool_compass",
            onClick = { onNavigate(SensorLabRoute) }
        ),
        ToolCatalogEntry(
            id = "level",
            title = "2-Axis Bubble Level & Inclinometer",
            subtitle = "Precision pitch & roll tilt alignment from accelerometer",
            badge = "Level",
            category = "Sensors",
            accent = EmeraldShield,
            icon = Icons.Default.CompassCalibration,
            testTag = "tool_bubble_level",
            onClick = { onNavigate(SensorLabRoute) }
        ),
        ToolCatalogEntry(
            id = "lux",
            title = "Lux Light, Barometer & Seismograph",
            subtitle = "Live ambient lux, barometric altitude & vibration waveform",
            badge = "Sensors",
            category = "Sensors",
            accent = AmberWarning,
            icon = Icons.Default.LightMode,
            testTag = "tool_lux_seismograph",
            onClick = { onNavigate(SensorLabRoute) }
        ),
        ToolCatalogEntry(
            id = "torch",
            title = "Quick Hardware Flashlight Toggle",
            subtitle = "Instant rear LED torch ON/OFF without camera permission",
            badge = if (isTorch) "ON" else "OFF",
            category = "Emergency",
            accent = ElectricCyan,
            icon = Icons.Default.FlashlightOn,
            testTag = "tool_quick_torch",
            onClick = { viewModel.toggleSteadyTorch() }
        ),

        // Cyber & Security Utilities
        ToolCatalogEntry(
            id = "passgen",
            title = "Password Generator & Entropy Lab",
            subtitle = "SecureRandom generator + Shannon bits + save to Vault",
            badge = "Crypto",
            category = "Cyber Tools",
            accent = ElectricCyan,
            icon = Icons.Default.Password,
            testTag = "tool_pass_gen",
            onClick = { onNavigate(CyberToolsRoute) }
        ),
        ToolCatalogEntry(
            id = "hasher",
            title = "SHA-256 / SHA-512 File & Text Hasher",
            subtitle = "Verify APK or file integrity checksums completely offline",
            badge = "Verify",
            category = "Cyber Tools",
            accent = CobaltPulse,
            icon = Icons.Default.Fingerprint,
            testTag = "tool_file_hasher",
            onClick = { onNavigate(CyberToolsRoute) }
        ),
        ToolCatalogEntry(
            id = "linkqr",
            title = "Phishing URL & Wi-Fi QR Inspector",
            subtitle = "Detect homoglyphs/IP links offline & decode Wi-Fi QR tags",
            badge = "Audit",
            category = "Cyber Tools",
            accent = EmeraldShield,
            icon = Icons.Default.Link,
            testTag = "tool_link_qr",
            onClick = { onNavigate(CyberToolsRoute) }
        )
    )

    val filteredCatalog = remember(catalog, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        catalog.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val qOk = q.isEmpty() || item.title.lowercase().contains(q) || item.subtitle.lowercase().contains(q)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Tools & Emergency Lab", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "${catalog.size} Real Hardware, Survival, Network & Cyber Utilities",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${catalog.size} tools (Wi-Fi, CPR, Compass, SHA-256)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tools_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Emergency", "Network & Device", "Sensors", "Cyber Tools").forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filteredCatalog.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Speed,
                    title = "No Matching Tools",
                    description = "Try clearing the filter or searching another emergency or diagnostic tool."
                )
            }
        } else {
            items(filteredCatalog, key = { it.id }) { item ->
                ToolHubRowCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    badge = item.badge,
                    accent = item.accent,
                    icon = item.icon,
                    testTag = item.testTag,
                    onClick = item.onClick
                )
            }
        }
    }
}

@Composable
private fun ToolHubRowCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    TacticalCard(
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.35f),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = accent)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(label = badge, color = accent)
        }
    }
}

// Feature 22: Battery Guardian
@Composable
fun BatteryScreen(viewModel: PhantomViewModel, onBack: () -> Unit) {
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val pulse by viewModel.livePulse.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshAllTelemetry() }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Battery Guardian",
            subtitle = "REAL-TIME BATTERYMANAGER TELEMETRY",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshAllTelemetry() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TacticalCard(borderColor = EmeraldShield.copy(alpha = 0.5f)) {
                    Text("${battery.levelPercent}%", style = MaterialTheme.typography.displayLarge, color = EmeraldShield)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (battery.levelPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldShield
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (battery.isCharging) "Charging via ${battery.plugSource}" else "Discharging on Battery",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            item {
                val estWatts = kotlin.math.abs((battery.voltageMv / 1000f) * (battery.currentMa / 1000f))
                TelemetryKvCard(
                    rows = listOf(
                        "Health" to battery.healthLabel,
                        "Temperature" to "${battery.temperatureCelsius} °C",
                        "Voltage" to "${battery.voltageMv} mV",
                        "Live Current" to "${battery.currentMa} mA",
                        "Est. Power Draw" to String.format(Locale.US, "%.2f W", estWatts),
                        "Thermal State" to pulse.thermalStatus,
                        "Chemistry" to battery.technology
                    )
                )
            }
        }
    }
}

// Feature 23: Storage Analyzer
@Composable
fun StorageScreen(viewModel: PhantomViewModel, onBack: () -> Unit) {
    val storage by viewModel.storageTelemetry.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshAllTelemetry() }

    val usedRatio = if (storage.totalBytes > 0) (storage.usedBytes.toFloat() / storage.totalBytes).coerceIn(0f, 1f) else 0f

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Storage Analyzer",
            subtitle = "INTERNAL & VAULT STORAGE BREAKDOWN",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshAllTelemetry() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                    Text(
                        text = "${formatBytes(storage.freeBytes)} Available",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { usedRatio },
                        modifier = Modifier.fillMaxWidth(),
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "${formatBytes(storage.usedBytes)} used of ${formatBytes(storage.totalBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                TelemetryKvCard(
                    rows = listOf(
                        "Encrypted Vault Files" to formatBytes(storage.phantomVaultBytes),
                        "Local Room Database" to formatBytes(storage.phantomDbBytes),
                        "App Cache" to formatBytes(storage.phantomCacheBytes)
                    )
                )
            }
            item {
                Button(
                    onClick = { viewModel.clearAppCache() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_cache_btn")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear PHANTOM App Cache")
                }
            }
        }
    }
}

// Feature 25: Daily Summary & App Usage Monitor
@Composable
fun UsageScreen(viewModel: PhantomViewModel, onBack: () -> Unit) {
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()
    val summary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val dayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
    val network by viewModel.networkTelemetry.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val downloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let { viewModel.downloadDailySummary(it) }
    }

    LaunchedEffect(Unit) { viewModel.refreshUsageStats() }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }
    val totalMins = summary.totalScreenTimeMillis / 60_000L
    val totalHrs = totalMins / 60L
    val remMins = totalMins % 60L

    val filteredApps = remember(summary.topApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) summary.topApps
        else summary.topApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    val filteredSessions = remember(summary.timelineSessions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) summary.timelineSessions
        else summary.timelineSessions.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Daily Usage Summary",
            subtitle = "SCREEN TIME · APP TIMELINE · REPORT",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshUsageStats() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ElectricCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Today", 1 to "Yesterday", 2 to "2 Days Ago").forEach { (offset, label) ->
                        FilterChip(
                            selected = dayOffset == offset,
                            onClick = { viewModel.selectSummaryDay(offset) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("usage_day_$offset")
                        )
                    }
                }
            }

            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = dateFmt.format(Date(summary.dateMillis)),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Text(
                                text = "${totalHrs}h ${remMins}m",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total Daily Screen Time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusPill(
                                label = "${summary.totalLaunches} Launches",
                                color = CobaltPulse
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusPill(
                                label = summary.mostActiveHour?.let {
                                    "Peak ${String.format(Locale.US, "%02d:00", it)}"
                                } ?: "No Peak",
                                color = EmeraldShield
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (viewModel.checkInternetForSummaryDownload()) {
                                val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                    .format(Date(summary.dateMillis))
                                downloadLauncher.launch("phantom-summary-$dateTag.txt")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_daily_summary_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (network.isConnected && network.isValidated) {
                                "Download Daily Summary Report"
                            } else {
                                "Download Summary (Internet Required)"
                            }
                        )
                    }
                    if (!network.isConnected || !network.isValidated) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Offline detected: Connect to Wi-Fi or Cellular internet to download the daily report.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning
                        )
                    }
                }
            }

            if (!audit.usageStatsAccessGranted) {
                item {
                    TacticalCard(borderColor = AmberWarning.copy(alpha = 0.5f)) {
                        Text("Usage Access Required", style = MaterialTheme.typography.titleMedium, color = AmberWarning)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Grant Usage Access in Android Settings so PHANTOM can measure daily screen time, launch counts, and exact app open/close timestamps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { viewModel.telemetry.openUsageAccessSettings() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_usage_access_btn")
                        ) {
                            Text("Open Usage Access Settings")
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps or timestamps...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("usage_search_input")
                    )
                }

                item {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Apps (${filteredApps.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("When Used (${filteredSessions.size})") }
                        )
                    }
                }

                if (selectedTab == 0) {
                    if (filteredApps.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.QueryStats,
                                title = "No App Usage Recorded",
                                description = "Use apps normally and tap refresh to view per-app duration and launch times."
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { item ->
                            val mins = item.totalForegroundMillis / 60_000L
                            val secs = (item.totalForegroundMillis / 1000L) % 60L
                            val ratio = if (summary.totalScreenTimeMillis > 0L) {
                                (item.totalForegroundMillis.toFloat() / summary.totalScreenTimeMillis).coerceIn(0f, 1f)
                            } else 0f
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.appName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Launches: ${item.launchCount} · First: ${timeFmt.format(Date(item.firstUsedTime))} · Last: ${timeFmt.format(Date(item.lastTimeUsed))}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(label = "${mins}m ${secs}s", color = ElectricCyan)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = ElectricCyan
                                )
                            }
                        }
                    }
                } else {
                    if (filteredSessions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Schedule,
                                title = "No Session Timeline Yet",
                                description = "Exact app open & close sessions appear here as you use your device."
                            )
                        }
                    } else {
                        items(filteredSessions, key = { "${it.packageName}_${it.startTime}" }) { sess ->
                            val mins = sess.durationMillis / 60_000L
                            val secs = (sess.durationMillis / 1000L) % 60L
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sess.appName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${timeFmt.format(Date(sess.startTime))} → ${timeFmt.format(Date(sess.endTime))}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                    StatusPill(label = "${mins}m ${secs}s", color = EmeraldShield)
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
private fun TelemetryKvCard(rows: List<Pair<String, String>>) {
    TacticalCard {
        rows.forEachIndexed { idx, (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(12.dp))
                Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            if (idx < rows.lastIndex) {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
