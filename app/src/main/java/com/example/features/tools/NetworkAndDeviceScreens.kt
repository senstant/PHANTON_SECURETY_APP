package com.example.features.tools

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import java.util.Locale

// Feature 24 (Upgraded): Advanced Network & Full Wi-Fi Inspector
@Composable
fun NetworkScreen(viewModel: PhantomViewModel, onBack: () -> Unit) {
    val net by viewModel.networkTelemetry.collectAsStateWithLifecycle()
    val livePulse by viewModel.livePulse.collectAsStateWithLifecycle()
    val passwordEntries by viewModel.passwordEntries.collectAsStateWithLifecycle()
    val pingResult by viewModel.pingResult.collectAsStateWithLifecycle()
    val isPinging by viewModel.isPinging.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val wifi = net.wifiDetails
    var showSavedPass by remember { mutableStateOf(false) }
    var showSaveWifiDialog by remember { mutableStateOf(false) }
    var pingHost by remember { mutableStateOf("1.1.1.1") }
    var pingPort by remember { mutableStateOf("443") }

    val locPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshAllTelemetry()
    }

    LaunchedEffect(Unit) { viewModel.refreshAllTelemetry() }

    val matchedWifiEntry = remember(passwordEntries, wifi.ssid) {
        passwordEntries.firstOrNull {
            it.category.equals("Wi-Fi", ignoreCase = true) &&
                it.service.equals(wifi.ssid, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Network & Wi-Fi Inspector",
            subtitle = "REAL-TIME LINK · IP · RF CHANNEL · PING",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshAllTelemetry() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ElectricCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Throughput Banner
            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("LIVE NETWORK THROUGHPUT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "↓ ${formatRateNet(livePulse.rxBytesPerSec)}   ↑ ${formatRateNet(livePulse.txBytesPerSec)}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        StatusPill(
                            label = if (net.isConnected) net.transportLabel else "Offline",
                            color = if (net.isConnected) EmeraldShield else CrimsonThreat
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Session Total: ↓ ${formatBytes(net.totalRxBytes)} · ↑ ${formatBytes(net.totalTxBytes)} (Mobile: ↓ ${formatBytes(net.mobileRxBytes)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Location Prompt for Wi-Fi SSID / BSSID if connected & not granted
            if (wifi.isWifiConnected && !wifi.hasLocationPermission) {
                item {
                    TacticalCard(borderColor = AmberWarning.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = AmberWarning)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Unlock Real Wi-Fi SSID & Router MAC", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Android OS hides Wi-Fi SSID & BSSID unless Precise Location is granted to the inspector.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                locPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_wifi_location_btn")
                        ) {
                            Text("Grant Permission to Reveal SSID & BSSID")
                        }
                    }
                }
            }

            // 3. Full Wi-Fi Radio, IP & Security Details
            item {
                TacticalCard(borderColor = CobaltPulse.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Wi-Fi Radio & IP Details", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(
                            label = if (wifi.isWifiConnected) "${wifi.signalQuality} (${wifi.rssiDbm} dBm)" else if (wifi.wifiEnabled) "Wi-Fi Idle" else "Wi-Fi Off",
                            color = if (wifi.isWifiConnected) EmeraldShield else AmberWarning
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    val wifiRows = listOf(
                        "Wi-Fi Radio" to if (wifi.wifiEnabled) "Enabled" else "Disabled",
                        "SSID (Network Name)" to wifi.ssid,
                        "BSSID (Router MAC)" to wifi.bssid,
                        "Security Protocol" to wifi.securityType,
                        "Wi-Fi Standard" to wifi.wifiStandard,
                        "Band & Channel" to if (wifi.frequencyMhz > 0) "${wifi.bandLabel} · Ch ${wifi.channelNumber} (${wifi.frequencyMhz} MHz)" else "N/A",
                        "Link Speed (Tx / Rx)" to if (wifi.isWifiConnected) "${wifi.txLinkSpeedMbps} / ${wifi.rxLinkSpeedMbps} Mbps" else "N/A",
                        "IPv4 Address" to "${wifi.ipv4}${if (wifi.subnetPrefix != "N/A") wifi.subnetPrefix else ""}",
                        "Default Gateway" to wifi.gateway,
                        "DHCP Server" to wifi.dhcpServer,
                        "DNS Servers" to if (wifi.dnsServers.isEmpty()) "N/A" else wifi.dnsServers.joinToString(", "),
                        "Interface & MTU" to "${wifi.interfaceName} (MTU ${wifi.mtu})",
                        "Private DNS (DoT)" to if (wifi.isPrivateDnsActive) wifi.privateDnsServerName.ifBlank { "Active" } else "Automatic / Off",
                        "Hardware Bands" to "5 GHz: ${if (wifi.supports5Ghz) "Yes" else "No"} · 6 GHz: ${if (wifi.supports6Ghz) "Yes" else "No"}"
                    )
                    wifiRows.forEachIndexed { idx, (k, v) ->
                        NetKvRow(k, v)
                        if (idx < wifiRows.lastIndex) Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // 4. Wi-Fi Password & System Share Policy Transparency + Encrypted Vault Match
            item {
                TacticalCard(borderColor = AmberWarning.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wi-Fi Password & Credential Access", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (matchedWifiEntry != null) {
                        Text(
                            text = "Saved in PHANTOM Encrypted Vault for \"${wifi.ssid}\":",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldShield
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showSavedPass) matchedWifiEntry.password else "•".repeat(matchedWifiEntry.password.length.coerceIn(8, 16)),
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                            Row {
                                IconButton(onClick = { showSavedPass = !showSavedPass }) {
                                    Icon(
                                        imageVector = if (showSavedPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Wi-Fi Password", matchedWifiEntry.password))
                                    viewModel.showStatusMessage("Wi-Fi password copied to clipboard")
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy password", tint = ElectricCyan)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Android OS Sandbox Rule: Android 10+ locks system saved Wi-Fi passwords behind hardware/root security. You can view the system password via Android Wi-Fi Share or store/decode your Wi-Fi password locally inside PHANTOM's AES-256 Vault.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.telemetry.openWifiSettings() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Android Wi-Fi")
                        }
                        Button(
                            onClick = { showSaveWifiDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_wifi_pass_btn")
                        ) {
                            Text(if (matchedWifiEntry != null) "Update Pass" else "Save / Parse QR")
                        }
                    }
                }
            }

            // 5. Connection Capabilities
            item {
                TacticalCard {
                    Text("Transport & Security Capabilities", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    NetKvRow("Active Transport", net.transportLabel)
                    Spacer(modifier = Modifier.height(8.dp))
                    NetKvRow("VPN Tunnel", if (net.isVpnActive) "Active (Protected)" else "Direct (No VPN)")
                    Spacer(modifier = Modifier.height(8.dp))
                    NetKvRow("Validated Internet", if (net.isValidated) "Verified" else "No Internet")
                    Spacer(modifier = Modifier.height(8.dp))
                    NetKvRow("Captive Portal", if (net.isCaptivePortal) "Login Portal Detected" else "None")
                    Spacer(modifier = Modifier.height(8.dp))
                    NetKvRow("Metered Network", if (net.isMetered) "Yes" else "No")
                    Spacer(modifier = Modifier.height(8.dp))
                    NetKvRow("Reported Capacity", "↓ ${net.downBandwidthKbps} kbps · ↑ ${net.upBandwidthKbps} kbps")
                }
            }

            // 6. Live TCP Ping & DNS Latency Diagnostics
            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Live TCP Ping & DNS Diagnostic", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "1.1.1.1" to "443",
                            "8.8.8.8" to "53",
                            (wifi.gateway.takeIf { it != "N/A" } ?: "192.168.1.1") to "80"
                        ).forEach { (h, p) ->
                            FilterChip(
                                selected = pingHost == h && pingPort == p,
                                onClick = {
                                    pingHost = h
                                    pingPort = p
                                },
                                label = { Text("$h:$p") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pingHost,
                            onValueChange = { pingHost = it },
                            label = { Text("Host / IP") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = pingPort,
                            onValueChange = { pingPort = it.filter(Char::isDigit) },
                            label = { Text("Port") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        enabled = !isPinging,
                        onClick = { viewModel.runPingDiagnostic(pingHost, pingPort.toIntOrNull() ?: 443) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ping_btn")
                    ) {
                        Text(if (isPinging) "Probing Socket..." else "Run Live Latency Test")
                    }
                    pingResult?.let { res ->
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusPill(
                            label = if (res.reachable) "REACHABLE · ${res.latencyMs} ms (${res.resolvedIp})" else "UNREACHABLE · ${res.error ?: "Timeout"}",
                            color = if (res.reachable) EmeraldShield else CrimsonThreat
                        )
                    }
                }
            }

            // 7. All Network Interfaces & IPv6
            item {
                TacticalCard {
                    Text("Active OS Network Interfaces", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (net.localIpAddresses.isEmpty()) {
                        Text("No active non-loopback interfaces", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        net.localIpAddresses.forEach { ip ->
                            Text(ip, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                    }
                    if (wifi.ipv6List.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Wi-Fi IPv6 Addresses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        wifi.ipv6List.forEach { v6 ->
                            Text(v6, style = MaterialTheme.typography.labelSmall, color = CobaltPulse)
                        }
                    }
                }
            }
        }
    }

    if (showSaveWifiDialog) {
        var ssidInput by remember { mutableStateOf(if (wifi.isWifiConnected && !wifi.ssid.startsWith("Hidden")) wifi.ssid else "") }
        var passOrQr by remember { mutableStateOf(matchedWifiEntry?.password ?: "") }

        AlertDialog(
            onDismissRequest = { showSaveWifiDialog = false },
            title = { Text("Save Wi-Fi Password / Parse QR") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter password OR paste a Wi-Fi QR string (e.g. WIFI:S:Name;T:WPA;P:Secret;;). Stored AES-256 encrypted locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = ssidInput,
                        onValueChange = { ssidInput = it },
                        label = { Text("Wi-Fi SSID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passOrQr,
                        onValueChange = { input ->
                            if (input.startsWith("WIFI:", ignoreCase = true)) {
                                val parsedS = Regex("S:([^;]+)").find(input)?.groupValues?.getOrNull(1)
                                val parsedP = Regex("P:([^;]+)").find(input)?.groupValues?.getOrNull(1)
                                if (!parsedS.isNullOrBlank()) ssidInput = parsedS
                                passOrQr = parsedP ?: input
                            } else {
                                passOrQr = input
                            }
                        },
                        label = { Text("Password or WIFI: QR text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = ssidInput.isNotBlank() && passOrQr.isNotBlank(),
                    onClick = {
                        viewModel.saveWifiCredentialToVault(ssidInput.trim(), passOrQr)
                        showSaveWifiDialog = false
                    }
                ) { Text("Encrypt & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveWifiDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// Feature 26 (Upgraded): Deep Hardware, CPU, Memory, Display & Sensors Diagnostics
@Composable
fun DeviceInfoScreen(viewModel: PhantomViewModel, onBack: () -> Unit) {
    val hw by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val pulse by viewModel.livePulse.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var sensorQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.refreshAllTelemetry() }

    val filteredSensors = remember(hw.sensors, sensorQuery) {
        val q = sensorQuery.trim().lowercase()
        if (q.isEmpty()) hw.sensors
        else hw.sensors.filter {
            it.name.lowercase().contains(q) ||
                it.vendor.lowercase().contains(q) ||
                it.typeLabel.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Deep Device Diagnostics",
            subtitle = "${hw.manufacturer} ${hw.model} · API ${hw.apiLevel}",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.refreshAllTelemetry() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ElectricCyan)
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("System") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("CPU & RAM") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Display") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Sensors (${hw.sensors.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Devices, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hardware & Build Identity", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val rows = listOf(
                                "Manufacturer / Brand" to "${hw.manufacturer} / ${hw.brand}",
                                "Model & Codename" to "${hw.model} (${hw.deviceCodename})",
                                "SoC / Platform" to hw.socInfo,
                                "Board / Hardware" to "${hw.board} / ${hw.hardware}",
                                "Android OS" to "Android ${hw.androidVersion} (SDK ${hw.apiLevel})",
                                "Security Patch" to hw.securityPatch,
                                "Kernel Version" to hw.kernelVersion,
                                "Bootloader" to hw.bootloader,
                                "Build ID" to hw.buildId,
                                "System Uptime" to formatUptimeLong(pulse.uptimeMillis),
                                "Hardware Keystore" to if (hw.keystoreHardwareReady) "Active (TEE / StrongBox)" else "Software Fallback"
                            )
                            rows.forEachIndexed { idx, (k, v) ->
                                NetKvRow(k, v)
                                if (idx < rows.lastIndex) Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                    item {
                        TacticalCard {
                            Text("Build Fingerprint", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(hw.fingerprint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                1 -> {
                    item {
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Memory, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Live RAM & Heap", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(label = "${pulse.ramPercent}% Used", color = if (pulse.ramPercent > 85) AmberWarning else EmeraldShield)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (pulse.ramPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NetKvRow("Total Physical RAM", formatBytes(hw.totalRamBytes))
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("Live Available RAM", formatBytes(pulse.ramTotalBytes - pulse.ramUsedBytes))
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("Low Memory Threshold", formatBytes(hw.lowMemThresholdBytes))
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("ART Java Heap", "${formatBytes(hw.javaHeapUsedBytes)} / ${formatBytes(hw.javaHeapMaxBytes)}")
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("Native C/C++ Heap", formatBytes(hw.nativeHeapBytes))
                        }
                    }
                    item {
                        TacticalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("CPU Architecture & Live Clocks", style = MaterialTheme.typography.titleMedium)
                                StatusPill(label = pulse.thermalStatus, color = AmberWarning)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NetKvRow("ABIs", hw.supportedAbis)
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("Logical Cores", "${hw.cpuCores} Cores")
                            Spacer(modifier = Modifier.height(6.dp))
                            NetKvRow("Governor", hw.cpuGovernor)
                            Spacer(modifier = Modifier.height(10.dp))
                            hw.cpuFreqsPerCore.forEachIndexed { idx, line ->
                                val liveMhz = pulse.activeCpuFreqsMhz.getOrElse(idx) { 0 }
                                Text(
                                    text = if (liveMhz > 0) "Core $idx: $liveMhz MHz (Live)" else line,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        TacticalCard {
                            Text("Display & Camera Hardware", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            val rows = listOf(
                                "Screen Resolution" to hw.screenDimensions,
                                "Active Refresh Rate" to "${hw.refreshRateHz.toInt()} Hz",
                                "Supported Refresh Rates" to hw.supportedRefreshRates,
                                "HDR Display Support" to if (hw.isHdrSupported) "Supported" else "Standard Dynamic Range",
                                "Wide Color Gamut" to if (hw.isWideColorGamut) "DCI-P3 / Wide" else "sRGB",
                                "Camera Modules" to "${hw.cameraCount} Physical/Logical Sensors",
                                "Hardware Torch Flash" to if (hw.hasRearFlash) "Available" else "Not Detected"
                            )
                            rows.forEachIndexed { idx, (k, v) ->
                                NetKvRow(k, v)
                                if (idx < rows.lastIndex) Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }

                else -> {
                    item {
                        OutlinedTextField(
                            value = sensorQuery,
                            onValueChange = { sensorQuery = it },
                            placeholder = { Text("Search ${hw.sensors.size} hardware sensors...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
                            trailingIcon = {
                                if (sensorQuery.isNotEmpty()) {
                                    IconButton(onClick = { sensorQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (filteredSensors.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Sensors,
                                title = "No Matching Sensors",
                                description = "Try searching Accelerometer, Gyroscope, Magnetometer, or Light."
                            )
                        }
                    } else {
                        items(filteredSensors) { s ->
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${s.vendor} · ${s.typeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(label = String.format(Locale.US, "%.2f mA", s.powerMa), color = ElectricCyan)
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
private fun NetKvRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.44f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.56f)
        )
    }
}

private fun formatRateNet(bytesPerSec: Long): String {
    if (bytesPerSec < 1024L) return "$bytesPerSec B/s"
    val kb = bytesPerSec / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB/s", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB/s", mb)
}

private fun formatUptimeLong(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    val d = sec / 86400L
    val h = (sec % 86400L) / 3600L
    val m = (sec % 3600L) / 60L
    val s = sec % 60L
    return if (d > 0) "${d}d ${h}h ${m}m" else String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
