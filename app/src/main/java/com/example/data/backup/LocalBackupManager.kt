package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.core.database.AppSettingsEntity
import com.example.core.database.BackupHistoryEntity
import com.example.core.database.PasswordEntryEntity
import com.example.core.database.PhantomDatabase
import com.example.core.database.SecureNoteEntity
import com.example.core.database.SecurityEventEntity
import com.example.core.database.VaultItemEntity
import com.example.core.datastore.PhantomPreferences
import com.example.core.security.KeystoreCryptoEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class BackupResult(
    val success: Boolean,
    val message: String,
    val itemCount: Int = 0,
    val checksum: String = ""
)

class LocalBackupManager(
    private val context: Context,
    private val db: PhantomDatabase,
    private val prefs: PhantomPreferences
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val vaultDir: File
        get() = File(context.filesDir, "vault").apply { mkdirs() }

    private val recoverySnapshotFile: File
        get() = File(context.filesDir, "recovery_snapshot.phb")

    suspend fun exportBackupToUri(
        targetUri: Uri,
        password: String,
        filenameLabel: String = "phantom-backup.phb"
    ): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            require(password.length >= 6) { "Backup password must be at least 6 characters" }
            val containerBytes = buildEncryptedContainer(password)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(containerBytes.encryptedBytes)
                out.flush()
            } ?: error("Unable to open destination file")

            val now = System.currentTimeMillis()
            prefs.setLastBackupTimestamp(now)
            db.backupHistoryDao().insert(
                BackupHistoryEntity(
                    filename = filenameLabel,
                    timestamp = now,
                    status = "EXPORTED",
                    itemCount = containerBytes.itemCount,
                    checksum = containerBytes.checksum
                )
            )
            db.securityEventDao().insert(
                SecurityEventEntity(
                    eventType = "BACKUP",
                    title = "Local Backup Exported",
                    details = "Encrypted .phb container exported (${containerBytes.itemCount} items)",
                    severity = "INFO",
                    timestamp = now
                )
            )
            BackupResult(
                success = true,
                message = "Backup exported & encrypted (${containerBytes.itemCount} records)",
                itemCount = containerBytes.itemCount,
                checksum = containerBytes.checksum
            )
        }.getOrElse { err ->
            BackupResult(success = false, message = err.message ?: "Backup export failed")
        }
    }

    suspend fun restoreFromUri(
        sourceUri: Uri,
        password: String,
        filenameLabel: String = "imported-backup.phb"
    ): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            require(password.isNotBlank()) { "Enter your backup encryption password" }
            val encryptedArchive = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Unable to read selected backup file")

            val decryptedCompressed = KeystoreCryptoEngine.decryptWithPassword(encryptedArchive, password)
                .getOrElse { error("Incorrect password or corrupted .phb archive") }

            val jsonBytes = gunzip(decryptedCompressed)
            val container = json.decodeFromString<PhantomBackupContainer>(
                String(jsonBytes, Charsets.UTF_8)
            )

            // Verify backup format version & SHA-256 integrity checksum
            require(container.manifest.formatVersion <= 1) {
                "Unsupported backup version v${container.manifest.formatVersion}"
            }
            val databaseJsonBytes = json.encodeToString(container.database).toByteArray(Charsets.UTF_8)
            val actualChecksum = KeystoreCryptoEngine.sha256Hex(databaseJsonBytes)
            require(actualChecksum == container.manifest.checksumSha256) {
                "Checksum mismatch: archive integrity check failed"
            }

            // Create pre-restore Recovery Snapshot using internal recovery key
            createRecoverySnapshot()

            // Restore Room tables & re-encrypt notes/passwords/vault under local device Keystore key
            applyContainerRestore(container)

            val now = System.currentTimeMillis()
            db.backupHistoryDao().insert(
                BackupHistoryEntity(
                    filename = filenameLabel,
                    timestamp = now,
                    status = "RESTORED",
                    itemCount = container.manifest.itemCount,
                    checksum = container.manifest.checksumSha256
                )
            )
            db.securityEventDao().insert(
                SecurityEventEntity(
                    eventType = "BACKUP",
                    title = "Backup Restored",
                    details = "Verified & restored ${container.manifest.itemCount} records from $filenameLabel",
                    severity = "WARNING",
                    timestamp = now
                )
            )
            BackupResult(
                success = true,
                message = "Restored ${container.manifest.itemCount} records (Recovery snapshot saved)",
                itemCount = container.manifest.itemCount,
                checksum = container.manifest.checksumSha256
            )
        }.getOrElse { err ->
            BackupResult(success = false, message = err.message ?: "Restore failed")
        }
    }

    suspend fun restoreFromRecoverySnapshot(): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            require(recoverySnapshotFile.exists()) { "No local recovery snapshot found" }
            val encryptedPayload = recoverySnapshotFile.readBytes()
            val compressed = KeystoreCryptoEngine.decryptBytes(encryptedPayload).getOrThrow()
            val container = json.decodeFromString<PhantomBackupContainer>(
                String(gunzip(compressed), Charsets.UTF_8)
            )
            applyContainerRestore(container)
            db.backupHistoryDao().insert(
                BackupHistoryEntity(
                    filename = "recovery_snapshot.phb",
                    timestamp = System.currentTimeMillis(),
                    status = "SNAPSHOT",
                    itemCount = container.manifest.itemCount,
                    checksum = container.manifest.checksumSha256
                )
            )
            BackupResult(
                success = true,
                message = "Rolled back to pre-restore Recovery Snapshot",
                itemCount = container.manifest.itemCount,
                checksum = container.manifest.checksumSha256
            )
        }.getOrElse { err ->
            BackupResult(success = false, message = err.message ?: "Snapshot rollback failed")
        }
    }

    private suspend fun createRecoverySnapshot() {
        val container = buildContainerObject()
        val rawJson = json.encodeToString(container).toByteArray(Charsets.UTF_8)
        val compressed = gzip(rawJson)
        val encrypted = KeystoreCryptoEngine.encryptBytes(compressed)
        recoverySnapshotFile.writeBytes(encrypted)
        prefs.setHasRecoverySnapshot(true)
    }

    private suspend fun applyContainerRestore(container: PhantomBackupContainer) {
        val dump = container.database
        db.appSettingsDao().upsert(container.settings.appSettings)
        prefs.setCallShieldEnabled(container.settings.callShieldEnabled)
        prefs.setBlockUnknownCallers(container.settings.blockUnknownCallers)
        prefs.setActiveFocusMode(container.settings.activeFocusMode)

        dump.securityConfig?.let { db.securityConfigDao().upsert(it) }

        db.blockedNumberDao().deleteAll()
        dump.blockedNumbers.forEach { db.blockedNumberDao().insert(it.copy(id = 0)) }

        db.allowedNumberDao().deleteAll()
        dump.allowedNumbers.forEach { db.allowedNumberDao().insert(it.copy(id = 0)) }

        db.callRuleDao().deleteAll()
        dump.callRules.forEach { db.callRuleDao().insert(it.copy(id = 0)) }

        db.lockedAppDao().deleteAll()
        dump.lockedApps.forEach { db.lockedAppDao().insert(it.copy(id = 0)) }

        db.automationRuleDao().deleteAll()
        dump.automationRules.forEach { db.automationRuleDao().insert(it.copy(id = 0)) }

        db.emergencyContactDao().deleteAll()
        dump.emergencyContacts.forEach { db.emergencyContactDao().insert(it.copy(id = 0)) }

        db.secureNoteDao().deleteAll()
        dump.notes.forEach { note ->
            db.secureNoteDao().insert(
                SecureNoteEntity(
                    title = note.title,
                    encryptedContent = KeystoreCryptoEngine.encryptText(note.plainContent),
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt
                )
            )
        }

        db.passwordEntryDao().deleteAll()
        dump.passwords.forEach { pwd ->
            db.passwordEntryDao().insert(
                PasswordEntryEntity(
                    service = pwd.service,
                    username = pwd.username,
                    encryptedPassword = KeystoreCryptoEngine.encryptText(pwd.plainPassword),
                    category = pwd.category,
                    notes = pwd.notes,
                    updatedAt = pwd.updatedAt
                )
            )
        }

        // Restore Vault files cleanly under local Keystore encryption
        db.vaultItemDao().deleteAll()
        vaultDir.listFiles()?.forEach { it.delete() }
        dump.vaultFiles.forEachIndexed { idx, filePayload ->
            val plainBytes = Base64.decode(filePayload.contentBase64, Base64.NO_WRAP)
            val encrypted = KeystoreCryptoEngine.encryptBytes(plainBytes)
            val destFile = File(vaultDir, "vault_${System.currentTimeMillis()}_$idx.bin")
            destFile.writeBytes(encrypted)
            db.vaultItemDao().insert(
                VaultItemEntity(
                    filename = filePayload.filename,
                    mimeType = filePayload.mimeType,
                    encryptedPath = destFile.absolutePath,
                    sizeBytes = plainBytes.size.toLong(),
                    createdAt = filePayload.createdAt
                )
            )
        }
    }

    private data class BuiltArchive(
        val encryptedBytes: ByteArray,
        val itemCount: Int,
        val checksum: String
    )

    private suspend fun buildEncryptedContainer(password: String): BuiltArchive {
        val container = buildContainerObject()
        val jsonBytes = json.encodeToString(container).toByteArray(Charsets.UTF_8)
        val compressed = gzip(jsonBytes)
        val encrypted = KeystoreCryptoEngine.encryptWithPassword(compressed, password)
        return BuiltArchive(
            encryptedBytes = encrypted,
            itemCount = container.manifest.itemCount,
            checksum = container.manifest.checksumSha256
        )
    }

    private suspend fun buildContainerObject(): PhantomBackupContainer {
        val appSettings = db.appSettingsDao().getSettings() ?: AppSettingsEntity()
        val prefState = prefs.getSnapshot()
        val securityConfig = db.securityConfigDao().getConfig()
        val blocked = db.blockedNumberDao().getAllOnce()
        val allowed = db.allowedNumberDao().getAllOnce()
        val callRules = db.callRuleDao().getAllOnce()
        val lockedApps = db.lockedAppDao().getAllOnce()
        val events = db.securityEventDao().getAllOnce()
        val automations = db.automationRuleDao().getAllOnce()
        val emergency = db.emergencyContactDao().getAllOnce()

        val decryptedNotes = db.secureNoteDao().getAllOnce().mapNotNull { note ->
            KeystoreCryptoEngine.decryptText(note.encryptedContent).getOrNull()?.let { plain ->
                DecryptedBackupNote(
                    title = note.title,
                    plainContent = plain,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt
                )
            }
        }

        val decryptedPasswords = db.passwordEntryDao().getAllOnce().mapNotNull { entry ->
            KeystoreCryptoEngine.decryptText(entry.encryptedPassword).getOrNull()?.let { plain ->
                DecryptedBackupPassword(
                    service = entry.service,
                    username = entry.username,
                    plainPassword = plain,
                    category = entry.category,
                    notes = entry.notes,
                    updatedAt = entry.updatedAt
                )
            }
        }

        val vaultPayloads = db.vaultItemDao().getAllOnce().mapNotNull { item ->
            val file = File(item.encryptedPath)
            if (file.exists()) {
                KeystoreCryptoEngine.decryptBytes(file.readBytes()).getOrNull()?.let { plainBytes ->
                    BackupVaultFilePayload(
                        filename = item.filename,
                        mimeType = item.mimeType,
                        sizeBytes = item.sizeBytes,
                        createdAt = item.createdAt,
                        contentBase64 = Base64.encodeToString(plainBytes, Base64.NO_WRAP)
                    )
                }
            } else null
        }

        val dump = BackupDatabaseDump(
            securityConfig = securityConfig,
            blockedNumbers = blocked,
            allowedNumbers = allowed,
            callRules = callRules,
            lockedApps = lockedApps,
            securityEvents = events,
            automationRules = automations,
            emergencyContacts = emergency,
            notes = decryptedNotes,
            passwords = decryptedPasswords,
            vaultFiles = vaultPayloads
        )

        val itemCount = blocked.size + allowed.size + callRules.size + lockedApps.size +
            automations.size + emergency.size + decryptedNotes.size +
            decryptedPasswords.size + vaultPayloads.size

        val dumpBytes = json.encodeToString(dump).toByteArray(Charsets.UTF_8)
        val checksum = KeystoreCryptoEngine.sha256Hex(dumpBytes)

        return PhantomBackupContainer(
            manifest = BackupManifest(
                createdAt = System.currentTimeMillis(),
                checksumSha256 = checksum,
                itemCount = itemCount
            ),
            settings = BackupSettingsPayload(
                appSettings = appSettings,
                callShieldEnabled = prefState.callShieldEnabled,
                blockUnknownCallers = prefState.blockUnknownCallers,
                activeFocusMode = prefState.activeFocusMode
            ),
            database = dump
        )
    }

    private fun gzip(data: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(data) }
        return bos.toByteArray()
    }

    private fun gunzip(compressed: ByteArray): ByteArray {
        GZIPInputStream(ByteArrayInputStream(compressed)).use { return it.readBytes() }
    }
}
