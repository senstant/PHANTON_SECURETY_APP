package com.example.data.backup

import com.example.core.database.AllowedNumberEntity
import com.example.core.database.AppSettingsEntity
import com.example.core.database.AutomationRuleEntity
import com.example.core.database.BlockedNumberEntity
import com.example.core.database.CallRuleEntity
import com.example.core.database.EmergencyContactEntity
import com.example.core.database.LockedAppEntity
import com.example.core.database.PasswordEntryEntity
import com.example.core.database.SecureNoteEntity
import com.example.core.database.SecurityConfigEntity
import com.example.core.database.SecurityEventEntity
import com.example.core.database.VaultItemEntity
import kotlinx.serialization.Serializable

@Serializable
data class BackupManifest(
    val formatVersion: Int = 1,
    val appName: String = "PHANTOM",
    val appVersion: String = "1.0",
    val createdAt: Long,
    val checksumSha256: String,
    val itemCount: Int
)

@Serializable
data class BackupSettingsPayload(
    val appSettings: AppSettingsEntity,
    val callShieldEnabled: Boolean,
    val blockUnknownCallers: Boolean,
    val activeFocusMode: String
)

@Serializable
data class BackupVaultFilePayload(
    val filename: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long,
    val contentBase64: String
)

@Serializable
data class DecryptedBackupNote(
    val title: String,
    val plainContent: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class DecryptedBackupPassword(
    val service: String,
    val username: String,
    val plainPassword: String,
    val category: String,
    val notes: String,
    val updatedAt: Long
)

@Serializable
data class BackupDatabaseDump(
    val securityConfig: SecurityConfigEntity? = null,
    val blockedNumbers: List<BlockedNumberEntity> = emptyList(),
    val allowedNumbers: List<AllowedNumberEntity> = emptyList(),
    val callRules: List<CallRuleEntity> = emptyList(),
    val lockedApps: List<LockedAppEntity> = emptyList(),
    val securityEvents: List<SecurityEventEntity> = emptyList(),
    val automationRules: List<AutomationRuleEntity> = emptyList(),
    val emergencyContacts: List<EmergencyContactEntity> = emptyList(),
    val notes: List<DecryptedBackupNote> = emptyList(),
    val passwords: List<DecryptedBackupPassword> = emptyList(),
    val vaultFiles: List<BackupVaultFilePayload> = emptyList(),
    val rawVaultItems: List<VaultItemEntity> = emptyList(),
    val rawNotes: List<SecureNoteEntity> = emptyList(),
    val rawPasswords: List<PasswordEntryEntity> = emptyList()
)

@Serializable
data class PhantomBackupContainer(
    val manifest: BackupManifest,
    val settings: BackupSettingsPayload,
    val database: BackupDatabaseDump
)
