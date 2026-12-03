package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val theme: String = "DARK",
    val language: String = "EN",
    val haptics: Boolean = true,
    val autoLockVaultOnBackground: Boolean = true
)

@Serializable
@Entity(tableName = "security_config")
data class SecurityConfigEntity(
    @PrimaryKey val id: Int = 1,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
)

@Serializable
@Entity(tableName = "blocked_numbers")
data class BlockedNumberEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val number: String,
    val label: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "allowed_numbers")
data class AllowedNumberEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val number: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "call_rules")
data class CallRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val startTime: String, // "HH:mm"
    val endTime: String,   // "HH:mm"
    val blockUnknown: Boolean = false,
    val enabled: Boolean = true
)

@Serializable
@Entity(tableName = "locked_apps")
data class LockedAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "security_events")
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String, // PIN_FAIL, CALL_BLOCKED, VAULT_ACCESS, BACKUP, ANTI_THEFT, AUTOMATION
    val title: String,
    val details: String,
    val severity: String = "INFO", // INFO, WARNING, CRITICAL
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val filename: String,
    val mimeType: String,
    val encryptedPath: String,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "secure_notes")
data class SecureNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val encryptedContent: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "password_entries")
data class PasswordEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val service: String,
    val username: String,
    val encryptedPassword: String,
    val category: String = "General",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mode: String, // STUDY, SLEEP, WORK, AUTO_SILENT
    val label: String,
    val startTime: String, // "HH:mm"
    val endTime: String,   // "HH:mm"
    val enableDnd: Boolean = true,
    val enabled: Boolean = true
)

@Serializable
@Entity(tableName = "backup_history")
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val filename: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // EXPORTED, RESTORED, SNAPSHOT, FAILED
    val itemCount: Int = 0,
    val checksum: String = ""
)

@Serializable
@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phoneNumber: String,
    val relation: String,
    val isPrimary: Boolean = false
)

@Serializable
@Entity(tableName = "medical_ice")
data class MedicalIceEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String = "",
    val bloodGroup: String = "",
    val allergies: String = "",
    val conditions: String = "",
    val medications: String = "",
    val organDonor: Boolean = false,
    val emergencyNote: String = ""
)
