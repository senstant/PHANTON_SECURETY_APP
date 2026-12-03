package com.example.features.tools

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.features.PhantomViewModel
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.log2

@Composable
fun CyberToolsScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    // Tab 0: Password Lab
    var passLength by remember { mutableFloatStateOf(16f) }
    var useSymbols by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var generatedPass by remember { mutableStateOf(generateSecurePassword(16, true, true)) }
    var vaultServiceName by remember { mutableStateOf("") }

    // Tab 1: File & Text SHA-256 Hasher
    var hashInputText by remember { mutableStateOf("") }
    var computedSha256 by remember { mutableStateOf("") }
    var computedSha512 by remember { mutableStateOf("") }
    var computedMd5 by remember { mutableStateOf("") }
    var hashSourceLabel by remember { mutableStateOf("No input hashed yet") }
    var expectedCompareHash by remember { mutableStateOf("") }

    val fileHashPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { targetUri ->
            scope.launch {
                val (sha256, sha512, md5) = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(targetUri)?.use { stream ->
                        val d256 = MessageDigest.getInstance("SHA-256")
                        val d512 = MessageDigest.getInstance("SHA-512")
                        val dMd5 = MessageDigest.getInstance("MD5")
                        val buf = ByteArray(8192)
                        while (true) {
                            val read = stream.read(buf)
                            if (read <= 0) break
                            d256.update(buf, 0, read)
                            d512.update(buf, 0, read)
                            dMd5.update(buf, 0, read)
                        }
                        Triple(
                            d256.digest().toHexStr(),
                            d512.digest().toHexStr(),
                            dMd5.digest().toHexStr()
                        )
                    } ?: Triple("Error", "Error", "Error")
                }
                computedSha256 = sha256
                computedSha512 = sha512
                computedMd5 = md5
                hashSourceLabel = targetUri.lastPathSegment ?: "Selected File"
            }
        }
    }

    // Tab 2: URL Phishing Analyzer & Wi-Fi QR Parser
    var urlInput by remember { mutableStateOf("") }
    var wifiQrInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Cyber Security Utilities",
            subtitle = "PASSWORD ENTROPY · SHA-256 · LINK & QR AUDIT",
            onBack = onBack
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Password Lab") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("SHA-256 Hash") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Link & QR") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    val entropyBits = estimateEntropyBits(generatedPass)
                    val strengthColor = when {
                        entropyBits >= 80.0 -> EmeraldShield
                        entropyBits >= 55.0 -> ElectricCyan
                        else -> AmberWarning
                    }
                    item {
                        TacticalCard(borderColor = strengthColor.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Password, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("SecureRandom Generator", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(label = "${entropyBits.toInt()} bits", color = strengthColor)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = generatedPass,
                                style = MaterialTheme.typography.headlineSmall,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (entropyBits / 128.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = strengthColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Length: ${passLength.toInt()} characters", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = passLength,
                                onValueChange = {
                                    passLength = it
                                    generatedPass = generateSecurePassword(it.toInt(), useDigits, useSymbols)
                                },
                                valueRange = 8f..32f
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = useDigits,
                                    onCheckedChange = {
                                        useDigits = it
                                        generatedPass = generateSecurePassword(passLength.toInt(), it, useSymbols)
                                    }
                                )
                                Text("Numbers", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.width(12.dp))
                                Checkbox(
                                    checked = useSymbols,
                                    onCheckedChange = {
                                        useSymbols = it
                                        generatedPass = generateSecurePassword(passLength.toInt(), useDigits, it)
                                    }
                                )
                                Text("Symbols", style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { generatedPass = generateSecurePassword(passLength.toInt(), useDigits, useSymbols) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Regenerate")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Generated Password", generatedPass))
                                        viewModel.notifySensitiveClipboardCopy()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard {
                            Text("Save Directly to Encrypted Vault", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = vaultServiceName,
                                onValueChange = { vaultServiceName = it },
                                label = { Text("Service / App Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                enabled = vaultServiceName.isNotBlank(),
                                onClick = {
                                    viewModel.savePasswordEntry(
                                        service = vaultServiceName.trim(),
                                        username = "Account",
                                        password = generatedPass,
                                        category = "Generated",
                                        notes = "Created with PHANTOM Password Lab"
                                    )
                                    vaultServiceName = ""
                                    viewModel.showStatusMessage("Password encrypted & saved in Vault")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Encrypt & Store in Vault")
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("File & Text Cryptographic Hasher", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { fileHashPicker.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_file_hash_btn")
                            ) {
                                Icon(Icons.Default.FileOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pick Any File to Compute Checksum")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = hashInputText,
                                onValueChange = { hashInputText = it },
                                label = { Text("Or enter text to hash...") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                enabled = hashInputText.isNotEmpty(),
                                onClick = {
                                    val bytes = hashInputText.toByteArray()
                                    computedSha256 = MessageDigest.getInstance("SHA-256").digest(bytes).toHexStr()
                                    computedSha512 = MessageDigest.getInstance("SHA-512").digest(bytes).toHexStr()
                                    computedMd5 = MessageDigest.getInstance("MD5").digest(bytes).toHexStr()
                                    hashSourceLabel = "Text Input (${bytes.size} bytes)"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Compute Text Hashes")
                            }
                        }
                    }

                    if (computedSha256.isNotEmpty()) {
                        item {
                            TacticalCard {
                                Text("Source: $hashSourceLabel", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                Spacer(modifier = Modifier.height(8.dp))
                                HashDisplayRow("SHA-256", computedSha256, context, viewModel)
                                Spacer(modifier = Modifier.height(8.dp))
                                HashDisplayRow("SHA-512", computedSha512, context, viewModel)
                                Spacer(modifier = Modifier.height(8.dp))
                                HashDisplayRow("MD5", computedMd5, context, viewModel)

                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = expectedCompareHash,
                                    onValueChange = { expectedCompareHash = it },
                                    label = { Text("Paste expected SHA-256 / MD5 to verify") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (expectedCompareHash.isNotBlank()) {
                                    val cleanExp = expectedCompareHash.trim().lowercase()
                                    val match = cleanExp == computedSha256 || cleanExp == computedSha512 || cleanExp == computedMd5
                                    Spacer(modifier = Modifier.height(8.dp))
                                    StatusPill(
                                        label = if (match) "CHECKSUM VERIFIED MATCH" else "HASH MISMATCH!",
                                        color = if (match) EmeraldShield else CrimsonThreat
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        val riskFindings = remember(urlInput) { inspectUrlOffline(urlInput) }
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Offline Phishing & Link Inspector", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                label = { Text("Paste suspicious URL to inspect offline") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (urlInput.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val safe = riskFindings.isEmpty()
                                StatusPill(
                                    label = if (safe) "NO OBVIOUS RED FLAGS" else "${riskFindings.size} RISK SIGNALS",
                                    color = if (safe) EmeraldShield else CrimsonThreat
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (safe) {
                                    Text("Uses HTTPS with standard domain formatting.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    riskFindings.forEach { flag ->
                                        Text("• $flag", style = MaterialTheme.typography.bodyMedium, color = AmberWarning)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard(borderColor = EmeraldShield.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = EmeraldShield)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Wi-Fi QR Code Payload Decoder", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = wifiQrInput,
                                onValueChange = { wifiQrInput = it },
                                label = { Text("Paste WIFI:S:...;T:WPA;P:...;; text") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (wifiQrInput.contains("WIFI:", ignoreCase = true)) {
                                val s = Regex("S:([^;]+)").find(wifiQrInput)?.groupValues?.getOrNull(1) ?: "Unknown"
                                val t = Regex("T:([^;]+)").find(wifiQrInput)?.groupValues?.getOrNull(1) ?: "WPA"
                                val p = Regex("P:([^;]+)").find(wifiQrInput)?.groupValues?.getOrNull(1) ?: ""
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("SSID: $s  ·  Security: $t", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                Text("Password: ${p.ifBlank { "(Open / None)" }}", style = MaterialTheme.typography.bodyLarge, color = EmeraldShield)
                                if (p.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { viewModel.saveWifiCredentialToVault(s, p) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Wi-Fi Password to Vault")
                                    }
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
private fun HashDisplayRow(
    label: String,
    hash: String,
    context: Context,
    viewModel: PhantomViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(hash, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText(label, hash))
            viewModel.showStatusMessage("$label copied")
        }) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = ElectricCyan)
        }
    }
}

private fun generateSecurePassword(len: Int, digits: Boolean, symbols: Boolean): String {
    val letters = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ"
    val nums = "23456789"
    val syms = "!@#$%^&*_-+=?"
    val pool = buildString {
        append(letters)
        if (digits) append(nums)
        if (symbols) append(syms)
    }
    val rng = SecureRandom()
    return (0 until len).map { pool[rng.nextInt(pool.length)] }.joinToString("")
}

private fun estimateEntropyBits(pwd: String): Double {
    if (pwd.isEmpty()) return 0.0
    var charset = 0
    if (pwd.any { it.isLowerCase() }) charset += 26
    if (pwd.any { it.isUpperCase() }) charset += 26
    if (pwd.any { it.isDigit() }) charset += 10
    if (pwd.any { !it.isLetterOrDigit() }) charset += 20
    return pwd.length * log2(charset.coerceAtLeast(1).toDouble())
}

private fun ByteArray.toHexStr(): String = joinToString("") { "%02x".format(it) }

private fun inspectUrlOffline(raw: String): List<String> {
    val clean = raw.trim()
    val flags = mutableListOf<String>()
    val parsed = runCatching { URI(if (clean.contains("://")) clean else "https://$clean") }.getOrNull()
    if (!clean.startsWith("https://", ignoreCase = true)) {
        flags.add("Does not use HTTPS encryption")
    }
    val host = parsed?.host?.lowercase().orEmpty()
    if (host.isEmpty()) flags.add("Malformed host domain")
    if (host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))) {
        flags.add("Uses raw IPv4 address instead of a verified domain")
    }
    if (host.contains("xn--")) {
        flags.add("Contains Punycode (xn--) homoglyph encoding — possible lookalike spoofing")
    }
    if (clean.contains("@")) {
        flags.add("Contains '@' credential/redirect trap before domain")
    }
    val shorteners = listOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "cutt.ly", "rb.gy", "is.gd")
    if (shorteners.any { host == it || host.endsWith(".$it") }) {
        flags.add("Masked short-link domain hides true destination")
    }
    if (host.count { it == '.' } >= 4) {
        flags.add("Excessive subdomains (${host.count { it == '.' } + 1} levels) common in phishing URLs")
    }
    return flags
}
