package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.database.AllowedNumberEntity
import com.example.core.database.AppSettingsEntity
import com.example.core.database.AutomationRuleEntity
import com.example.core.database.BackupHistoryEntity
import com.example.core.database.BlockedNumberEntity
import com.example.core.database.CallRuleEntity
import com.example.core.database.EmergencyContactEntity
import com.example.core.database.LockedAppEntity
import com.example.core.database.MedicalIceEntity
import com.example.core.database.PasswordEntryEntity
import com.example.core.database.PhantomDatabase
import com.example.core.database.SecureNoteEntity
import com.example.core.database.SecurityConfigEntity
import com.example.core.database.SecurityEventEntity
import com.example.core.database.VaultItemEntity
import com.example.core.datastore.PhantomPrefState
import com.example.core.datastore.PhantomPreferences
import com.example.core.security.KeystoreCryptoEngine
import com.example.data.backup.BackupResult
import com.example.data.backup.LocalBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

data class DecryptedNoteView(
    val id: Int,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class DecryptedPasswordView(
    val id: Int,
    val service: String,
    val username: String,
    val password: String,
    val category: String,
    val notes: String,
    val updatedAt: Long
)

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Invalid(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
    data object NotConfigured : PinVerifyResult
}

class PhantomRepository(
    private val context: Context,
    private val db: PhantomDatabase,
    private val prefs: PhantomPreferences,
    private val backupManager: LocalBackupManager
) {
    private val vaultDir: File
        get() = File(context.filesDir, "vault").apply { mkdirs() }

    val appSettings: Flow<AppSettingsEntity> = db.appSettingsDao().observeSettings()
        .map { it ?: AppSettingsEntity() }

    val securityConfig: Flow<SecurityConfigEntity> = db.securityConfigDao().observeConfig()
        .map { it ?: SecurityConfigEntity() }

    val preferences: Flow<PhantomPrefState> = prefs.stateFlow
    val blockedNumbers: Flow<List<BlockedNumberEntity>> = db.blockedNumberDao().observeAll()
    val allowedNumbers: Flow<List<AllowedNumberEntity>> = db.allowedNumberDao().observeAll()
    val callRules: Flow<List<CallRuleEntity>> = db.callRuleDao().observeAll()
    val lockedApps: Flow<List<LockedAppEntity>> = db.lockedAppDao().observeAll()
    val securityEvents: Flow<List<SecurityEventEntity>> = db.securityEventDao().observeAll()
    val vaultItems: Flow<List<VaultItemEntity>> = db.vaultItemDao().observeAll()
    val automationRules: Flow<List<AutomationRuleEntity>> = db.automationRuleDao().observeAll()
    val backupHistory: Flow<List<BackupHistoryEntity>> = db.backupHistoryDao().observeAll()
    val emergencyContacts: Flow<List<EmergencyContactEntity>> = db.emergencyContactDao().observeAll()
    val medicalIce: Flow<MedicalIceEntity> = db.medicalIceDao().observeIce().map { it ?: MedicalIceEntity() }

    val secureNotes: Flow<List<DecryptedNoteView>> = db.secureNoteDao().observeAll().map { list ->
        list.map { entity ->
            val content = KeystoreCryptoEngine.decryptText(entity.encryptedContent)
                .getOrElse { "[Encrypted with invalidated key]" }
            DecryptedNoteView(
                id = entity.id,
                title = entity.title,
                content = content,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }
    }

    val passwordEntries: Flow<List<DecryptedPasswordView>> = db.passwordEntryDao().observeAll().map { list ->
        list.map { entity ->
            val password = KeystoreCryptoEngine.decryptText(entity.encryptedPassword)
                .getOrElse { "••••••••" }
            DecryptedPasswordView(
                id = entity.id,
                service = entity.service,
                username = entryUsernameOrEmpty(entity.username),
                password = password,
                category = entity.category,
                notes = entity.notes,
                updatedAt = entity.updatedAt
            )
        }
    }

    private fun entryUsernameOrEmpty(username: String) = username

    suspend fun ensureDefaultsInitialized() {
        if (db.appSettingsDao().getSettings() == null) {
            db.appSettingsDao().upsert(AppSettingsEntity())
        }
        if (db.securityConfigDao().getConfig() == null) {
            db.securityConfigDao().upsert(SecurityConfigEntity())
        }
    }

    // --- App Settings ---
    suspend fun updateAppSettings(settings: AppSettingsEntity) {
        db.appSettingsDao().upsert(settings)
    }

    // --- PIN & Biometrics ---
    suspend fun setPin(pin: String, biometricEnabled: Boolean) {
        val (hash, salt) = KeystoreCryptoEngine.hashPin(pin.toCharArray())
        db.securityConfigDao().upsert(
            SecurityConfigEntity(
                id = 1,
                pinHash = hash,
                pinSalt = salt,
                biometricEnabled = biometricEnabled,
                failedAttempts = 0,
                lockoutUntilMillis = 0L
            )
        )
        logEvent("SECURITY", "PIN Protection Updated", "Salted PBKDF2 PIN configured locally", "INFO")
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        val current = db.securityConfigDao().getConfig() ?: SecurityConfigEntity()
        db.securityConfigDao().upsert(current.copy(biometricEnabled = enabled))
        logEvent(
            "SECURITY",
            if (enabled) "Biometric Lock Enabled" else "Biometric Lock Disabled",
            "Fingerprint authentication setting updated",
            "INFO"
        )
    }

    suspend fun verifyPin(pin: String): PinVerifyResult {
        val config = db.securityConfigDao().getConfig() ?: return PinVerifyResult.NotConfigured
        if (config.pinHash.isBlank()) return PinVerifyResult.NotConfigured

        val now = System.currentTimeMillis()
        if (config.lockoutUntilMillis > now) {
            val remainingSec = ((config.lockoutUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return PinVerifyResult.LockedOut(remainingSec)
        }

        val ok = KeystoreCryptoEngine.verifyPin(pin.toCharArray(), config.pinHash, config.pinSalt)
        return if (ok) {
            db.securityConfigDao().upsert(config.copy(failedAttempts = 0, lockoutUntilMillis = 0L))
            logEvent("VAULT_ACCESS", "Security Unlock", "Local PIN verification succeeded", "INFO")
            PinVerifyResult.Success
        } else {
            val attempts = config.failedAttempts + 1
            val maxAttempts = 5
            val lockoutUntil = if (attempts >= maxAttempts) now + 30_000L else 0L
            db.securityConfigDao().upsert(
                config.copy(
                    failedAttempts = if (attempts >= maxAttempts) 0 else attempts,
                    lockoutUntilMillis = lockoutUntil
                )
            )
            logEvent(
                "PIN_FAIL",
                "Failed PIN Attempt ($attempts/$maxAttempts)",
                if (lockoutUntil > 0L) "30-second security lockout triggered" else "Incorrect PIN entered",
                if (lockoutUntil > 0L) "CRITICAL" else "WARNING"
            )
            if (lockoutUntil > 0L) {
                PinVerifyResult.LockedOut(30L)
            } else {
                PinVerifyResult.Invalid(maxAttempts - attempts)
            }
        }
    }

    suspend fun clearPin() {
        val current = db.securityConfigDao().getConfig() ?: SecurityConfigEntity()
        db.securityConfigDao().upsert(
            current.copy(pinHash = "", pinSalt = "", failedAttempts = 0, lockoutUntilMillis = 0L)
        )
        logEvent("SECURITY", "PIN Protection Removed", "Local PIN lock disabled by user", "WARNING")
    }

    // --- Call Shield ---
    suspend fun setCallShieldEnabled(enabled: Boolean) {
        prefs.setCallShieldEnabled(enabled)
        logEvent("CALL_SHIELD", if (enabled) "Call Shield Armed" else "Call Shield Paused", "Incoming call screening updated", "INFO")
    }

    suspend fun setBlockUnknownCallers(enabled: Boolean) {
        prefs.setBlockUnknownCallers(enabled)
    }

    suspend fun addBlockedNumber(number: String, label: String) {
        db.blockedNumberDao().insert(BlockedNumberEntity(number = number.trim(), label = label.trim().ifBlank { "Blocked" }))
        logEvent("CALL_SHIELD", "Number Blacklisted", "$label (${number.trim()}) added to Blacklist", "INFO")
    }

    suspend fun toggleBlockedNumber(item: BlockedNumberEntity) {
        db.blockedNumberDao().update(item.copy(enabled = !item.enabled))
    }

    suspend fun removeBlockedNumber(id: Int) {
        db.blockedNumberDao().deleteById(id)
    }

    suspend fun addAllowedNumber(number: String, label: String) {
        db.allowedNumberDao().insert(AllowedNumberEntity(number = number.trim(), label = label.trim().ifBlank { "VIP Contact" }))
        logEvent("CALL_SHIELD", "Whitelist Added", "$label (${number.trim()}) added to Whitelist", "INFO")
    }

    suspend fun removeAllowedNumber(id: Int) {
        db.allowedNumberDao().deleteById(id)
    }

    suspend fun addCallRule(label: String, startTime: String, endTime: String, blockUnknown: Boolean) {
        db.callRuleDao().insert(
            CallRuleEntity(label = label.ifBlank { "Quiet Hours" }, startTime = startTime, endTime = endTime, blockUnknown = blockUnknown)
        )
        logEvent("CALL_SHIELD", "Call Schedule Added", "$label ($startTime - $endTime)", "INFO")
    }

    suspend fun toggleCallRule(rule: CallRuleEntity) {
        db.callRuleDao().update(rule.copy(enabled = !rule.enabled))
    }

    suspend fun deleteCallRule(id: Int) {
        db.callRuleDao().deleteById(id)
    }

    // --- App Lock ---
    suspend fun toggleAppLock(packageName: String, appName: String, currentlyLocked: Boolean) {
        if (currentlyLocked) {
            db.lockedAppDao().deleteByPackage(packageName)
        } else {
            db.lockedAppDao().insert(LockedAppEntity(packageName = packageName, appName = appName, enabled = true))
        }
    }

    // --- Intruder / Security Log ---
    suspend fun logEvent(type: String, title: String, details: String, severity: String = "INFO") {
        db.securityEventDao().insert(
            SecurityEventEntity(eventType = type, title = title, details = details, severity = severity)
        )
    }

    suspend fun clearSecurityEvents() {
        db.securityEventDao().clearAll()
    }

    // --- Private Vault ---
    suspend fun importFileToVault(uri: Uri): Result<VaultItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "vault_file_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx) ?: displayName
                    }
                }
            }
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to read selected file")
            val encryptedBytes = KeystoreCryptoEngine.encryptBytes(rawBytes)
            val destFile = File(vaultDir, "v_${System.currentTimeMillis()}.enc")
            destFile.writeBytes(encryptedBytes)

            val entity = VaultItemEntity(
                filename = displayName,
                mimeType = mimeType,
                encryptedPath = destFile.absolutePath,
                sizeBytes = rawBytes.size.toLong()
            )
            db.vaultItemDao().insert(entity)
            logEvent("VAULT_ACCESS", "File Encrypted in Vault", "$displayName (${rawBytes.size} bytes)", "INFO")
            entity
        }
    }

    suspend fun decryptVaultFile(item: VaultItemEntity): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(item.encryptedPath)
            require(file.exists()) { "Vault file missing on storage" }
            KeystoreCryptoEngine.decryptBytes(file.readBytes()).getOrThrow()
        }
    }

    suspend fun exportVaultItemToUri(item: VaultItemEntity, targetUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val plain = decryptVaultFile(item).getOrThrow()
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(plain)
                out.flush()
            } ?: error("Unable to open output stream")
        }
    }

    suspend fun deleteVaultItem(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        File(item.encryptedPath).delete()
        db.vaultItemDao().deleteById(item.id)
        logEvent("VAULT_ACCESS", "Vault File Deleted", item.filename, "WARNING")
    }

    // --- Secure Notes ---
    suspend fun saveSecureNote(id: Int = 0, title: String, plainContent: String) {
        val now = System.currentTimeMillis()
        val encrypted = KeystoreCryptoEngine.encryptText(plainContent)
        if (id == 0) {
            db.secureNoteDao().insert(
                SecureNoteEntity(title = title.ifBlank { "Untitled Note" }, encryptedContent = encrypted, createdAt = now, updatedAt = now)
            )
        } else {
            db.secureNoteDao().update(
                SecureNoteEntity(id = id, title = title.ifBlank { "Untitled Note" }, encryptedContent = encrypted, createdAt = now, updatedAt = now)
            )
        }
    }

    suspend fun deleteSecureNote(id: Int) {
        db.secureNoteDao().deleteById(id)
    }

    // --- Password Vault ---
    suspend fun savePasswordEntry(
        id: Int = 0,
        service: String,
        username: String,
        plainPassword: String,
        category: String,
        notes: String
    ) {
        val encrypted = KeystoreCryptoEngine.encryptText(plainPassword)
        val entry = PasswordEntryEntity(
            id = id,
            service = service.trim(),
            username = username.trim(),
            encryptedPassword = encrypted,
            category = category.trim().ifBlank { "General" },
            notes = notes.trim(),
            updatedAt = System.currentTimeMillis()
        )
        if (id == 0) db.passwordEntryDao().insert(entry) else db.passwordEntryDao().update(entry)
    }

    suspend fun deletePasswordEntry(id: Int) {
        db.passwordEntryDao().deleteById(id)
    }

    // --- Focus & Automation ---
    suspend fun setActiveFocusMode(mode: String) {
        prefs.setActiveFocusMode(mode)
        logEvent("AUTOMATION", "Focus Profile: $mode", "Active profile switched to $mode", "INFO")
    }

    suspend fun addAutomationRule(mode: String, label: String, startTime: String, endTime: String, enableDnd: Boolean) {
        db.automationRuleDao().insert(
            AutomationRuleEntity(mode = mode, label = label.ifBlank { "$mode Schedule" }, startTime = startTime, endTime = endTime, enableDnd = enableDnd)
        )
        logEvent("AUTOMATION", "Automation Rule Saved", "$label ($startTime - $endTime)", "INFO")
    }

    suspend fun toggleAutomationRule(rule: AutomationRuleEntity) {
        db.automationRuleDao().update(rule.copy(enabled = !rule.enabled))
    }

    suspend fun deleteAutomationRule(id: Int) {
        db.automationRuleDao().deleteById(id)
    }

    // --- Emergency & Anti-Theft ---
    suspend fun setAntiTheftArmed(armed: Boolean) {
        prefs.setAntiTheftArmed(armed)
        logEvent("ANTI_THEFT", if (armed) "Anti-Theft Alarm Armed" else "Anti-Theft Disarmed", "Local siren guard state changed", if (armed) "WARNING" else "INFO")
    }

    suspend fun addEmergencyContact(name: String, phone: String, relation: String, isPrimary: Boolean) {
        db.emergencyContactDao().insert(
            EmergencyContactEntity(name = name.trim(), phoneNumber = phone.trim(), relation = relation.trim().ifBlank { "Trusted" }, isPrimary = isPrimary)
        )
    }

    suspend fun deleteEmergencyContact(id: Int) {
        db.emergencyContactDao().deleteById(id)
    }

    suspend fun saveMedicalIce(ice: MedicalIceEntity) {
        db.medicalIceDao().upsert(ice.copy(id = 1))
        logEvent("SECURITY", "Medical ICE Card Updated", "Offline emergency medical profile saved", "INFO")
    }

    suspend fun exportDailySummaryTextToUri(uri: Uri, reportContent: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(reportContent.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Unable to write summary report")
                logEvent("SECURITY", "Daily Usage Summary Downloaded", "Exported daily screen-time & activity report", "INFO")
            }
        }

    // --- Backup & Restore ---
    suspend fun exportBackup(uri: Uri, password: String, filename: String): BackupResult {
        return backupManager.exportBackupToUri(uri, password, filename)
    }

    suspend fun restoreBackup(uri: Uri, password: String, filename: String): BackupResult {
        return backupManager.restoreFromUri(uri, password, filename)
    }

    suspend fun rollbackRecoverySnapshot(): BackupResult {
        return backupManager.restoreFromRecoverySnapshot()
    }

    suspend fun dismissBackupReminder() {
        prefs.dismissBackupReminder(System.currentTimeMillis())
    }
}
