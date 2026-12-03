package com.example.features.vault

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.VaultItemEntity
import com.example.core.security.BiometricAuthManager
import com.example.core.security.BiometricStatus
import com.example.features.PhantomViewModel
import com.example.ui.components.ClipboardWarningBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.PinLockScreen
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import java.security.SecureRandom

@Composable
fun VaultScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val securityConfig by viewModel.securityConfig.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val notes by viewModel.secureNotes.collectAsStateWithLifecycle()
    val passwords by viewModel.passwordEntries.collectAsStateWithLifecycle()
    val clipboardWarning by viewModel.clipboardWarningVisible.collectAsStateWithLifecycle()
    val previewPair by viewModel.vaultPreviewBytes.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val biometricReady = remember(context) {
        BiometricAuthManager.checkStatus(context) == BiometricStatus.AVAILABLE
    }

    // If PIN is configured and vault is locked, show PIN/Biometric gate
    val pinRequired = securityConfig.pinHash.isNotBlank()
    if (pinRequired && !isUnlocked) {
        LaunchedEffect(securityConfig.biometricEnabled, biometricReady) {
            if (securityConfig.biometricEnabled && biometricReady) {
                val act = context as? FragmentActivity
                if (act != null) {
                    BiometricAuthManager.authenticate(
                        activity = act,
                        onSuccess = { viewModel.unlockWithBiometricSuccess() },
                        onError = { }
                    )
                }
            }
        }

        PinLockScreen(
            isCreatingNewPin = false,
            biometricAvailable = securityConfig.biometricEnabled && biometricReady,
            errorMessage = pinError,
            hapticsEnabled = appSettings.haptics,
            onSubmitPin = { entered -> viewModel.verifyPinAndUnlock(entered) },
            onRequestBiometric = {
                val act = context as? FragmentActivity
                if (act != null) {
                    BiometricAuthManager.authenticate(
                        activity = act,
                        onSuccess = { viewModel.unlockWithBiometricSuccess() },
                        onError = { }
                    )
                }
            },
            onCancel = onBack
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var pendingExportItem by remember { mutableStateOf<VaultItemEntity?>(null) }

    val filteredVaultItems = remember(vaultItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) vaultItems else vaultItems.filter { it.filename.lowercase().contains(q) }
    }
    val filteredNotes = remember(notes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) notes else notes.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }
    val filteredPasswords = remember(passwords, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) passwords else passwords.filter {
            it.service.lowercase().contains(q) || it.username.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    // Zero-permission Photo Picker for private media import
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.importFileToVault(it) }
    }

    // Zero-permission SAF Document Picker for any file import
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importFileToVault(it) }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val item = pendingExportItem
        if (uri != null && item != null) {
            viewModel.exportVaultItem(item, uri)
        }
        pendingExportItem = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Encrypted Vault",
            subtitle = "AES-256-GCM · ANDROID KEYSTORE",
            onBack = onBack,
            actions = {
                if (pinRequired) {
                    IconButton(onClick = { viewModel.lockVaultManually() }) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock Vault", tint = ElectricCyan)
                    }
                }
            }
        )

        ClipboardWarningBanner(
            visible = clipboardWarning,
            onDismiss = { viewModel.dismissClipboardWarning() }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Files (${vaultItems.size})") },
                modifier = Modifier.testTag("tab_vault_files")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Notes (${notes.size})") },
                modifier = Modifier.testTag("tab_secure_notes")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Passwords (${passwords.size})") },
                modifier = Modifier.testTag("tab_password_vault")
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search vault files, notes, passwords...") },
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("vault_search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                // Feature 9: Private Vault
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_import_photo_btn")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Photo")
                            }
                            OutlinedButton(
                                onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_import_file_btn")
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add File")
                            }
                        }
                    }

                    if (filteredVaultItems.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Lock,
                                title = if (vaultItems.isEmpty()) "Private Vault is Empty" else "No Matching Files",
                                description = "Imported photos and documents are encrypted with AES-256-GCM inside app-private storage."
                            )
                        }
                    } else {
                        items(filteredVaultItems, key = { it.id }) { item ->
                            TacticalCard(onClick = { viewModel.openVaultPreview(item) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Description, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.filename, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${formatBytes(item.sizeBytes)} · ${formatTimestamp(item.createdAt)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = {
                                        pendingExportItem = item
                                        exportFileLauncher.launch(item.filename)
                                    }) {
                                        Text("Export")
                                    }
                                    IconButton(onClick = { viewModel.deleteVaultItem(item) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                                    }
                                }
                            }
                        }
                    }
                }

                // Feature 10: Secure Notes
                1 -> {
                    item {
                        Button(
                            onClick = { showNoteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_secure_note_btn")
                        ) {
                            Icon(Icons.Default.NoteAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("New Encrypted Note")
                        }
                    }

                    if (filteredNotes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.NoteAdd,
                                title = if (notes.isEmpty()) "No Secure Notes" else "No Matching Notes",
                                description = "Write recovery phrases, PINs, or private memos encrypted with Android Keystore."
                            )
                        }
                    } else {
                        items(filteredNotes, key = { it.id }) { note ->
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(note.content))
                                        viewModel.notifySensitiveClipboardCopy()
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Note", tint = ElectricCyan)
                                    }
                                    IconButton(onClick = { viewModel.deleteSecureNote(note.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Note", tint = CrimsonThreat)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(note.content, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    formatTimestamp(note.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Feature 11: Password Vault
                else -> {
                    item {
                        Button(
                            onClick = { showPasswordDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_password_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Store Encrypted Credential")
                        }
                    }

                    if (filteredPasswords.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Key,
                                title = if (passwords.isEmpty()) "Password Vault Empty" else "No Matching Passwords",
                                description = "Credentials are encrypted offline with AES-256-GCM. Never synced to any server."
                            )
                        }
                    } else {
                        items(filteredPasswords, key = { it.id }) { entry ->
                            var revealed by remember { mutableStateOf(false) }
                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(entry.service, style = MaterialTheme.typography.titleMedium)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            StatusPill(label = entry.category, color = CobaltPulse)
                                        }
                                        Text(
                                            entry.username,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { revealed = !revealed }) {
                                        Icon(
                                            imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle visibility"
                                        )
                                    }
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(entry.password))
                                        viewModel.notifySensitiveClipboardCopy()
                                    }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy password", tint = ElectricCyan)
                                    }
                                    IconButton(onClick = { viewModel.deletePasswordEntry(entry.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (revealed) entry.password else "••••••••••••",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = if (revealed) EmeraldShield else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (entry.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(entry.notes, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Decrypted Vault File Preview Dialog
    previewPair?.let { (item, bytes) ->
        AlertDialog(
            onDismissRequest = { viewModel.closeVaultPreview() },
            title = { Text(item.filename) },
            text = {
                val bitmap = remember(bytes) {
                    if (item.mimeType.startsWith("image/")) {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    } else null
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = item.filename,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    )
                } else if (item.mimeType.startsWith("text/") || item.filename.endsWith(".txt") || item.filename.endsWith(".json")) {
                    Text(String(bytes, Charsets.UTF_8).take(2000))
                } else {
                    Text("Decrypted ${formatBytes(bytes.size.toLong())} (${item.mimeType}). Use Export to save a copy.")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeVaultPreview() }) { Text("Close") }
            }
        )
    }

    if (showNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("New Encrypted Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Secret Content") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveSecureNote(title = title, content = body)
                    showNoteDialog = false
                }) { Text("Encrypt & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPasswordDialog) {
        var service by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("General") }
        var notesText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Add Password Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = service,
                        onValueChange = { service = it },
                        label = { Text("Service / App") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username / Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(onClick = { password = generateStrongPassword() }) {
                            Text("Gen")
                        }
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = service.isNotBlank() && password.isNotBlank(),
                    onClick = {
                        viewModel.savePasswordEntry(
                            service = service,
                            username = username,
                            password = password,
                            category = category,
                            notes = notesText
                        )
                        showPasswordDialog = false
                    }
                ) { Text("Encrypt & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun generateStrongPassword(length: Int = 16): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#\$%^&*"
    val rnd = SecureRandom()
    return buildString(length) {
        repeat(length) { append(chars[rnd.nextInt(chars.length)]) }
    }
}
