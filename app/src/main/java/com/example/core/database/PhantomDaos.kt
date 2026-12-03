package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}

@Dao
interface SecurityConfigDao {
    @Query("SELECT * FROM security_config WHERE id = 1")
    fun observeConfig(): Flow<SecurityConfigEntity?>

    @Query("SELECT * FROM security_config WHERE id = 1")
    suspend fun getConfig(): SecurityConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: SecurityConfigEntity)
}

@Dao
interface BlockedNumberDao {
    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT * FROM blocked_numbers")
    suspend fun getAllOnce(): List<BlockedNumberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BlockedNumberEntity)

    @Update
    suspend fun update(item: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM blocked_numbers")
    suspend fun deleteAll()
}

@Dao
interface AllowedNumberDao {
    @Query("SELECT * FROM allowed_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AllowedNumberEntity>>

    @Query("SELECT * FROM allowed_numbers")
    suspend fun getAllOnce(): List<AllowedNumberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AllowedNumberEntity)

    @Query("DELETE FROM allowed_numbers WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM allowed_numbers")
    suspend fun deleteAll()
}

@Dao
interface CallRuleDao {
    @Query("SELECT * FROM call_rules ORDER BY id DESC")
    fun observeAll(): Flow<List<CallRuleEntity>>

    @Query("SELECT * FROM call_rules")
    suspend fun getAllOnce(): List<CallRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CallRuleEntity)

    @Update
    suspend fun update(item: CallRuleEntity)

    @Query("DELETE FROM call_rules WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM call_rules")
    suspend fun deleteAll()
}

@Dao
interface LockedAppDao {
    @Query("SELECT * FROM locked_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<LockedAppEntity>>

    @Query("SELECT * FROM locked_apps")
    suspend fun getAllOnce(): List<LockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LockedAppEntity)

    @Update
    suspend fun update(item: LockedAppEntity)

    @Query("DELETE FROM locked_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM locked_apps")
    suspend fun deleteAll()
}

@Dao
interface SecurityEventDao {
    @Query("SELECT * FROM security_events ORDER BY timestamp DESC LIMIT 200")
    fun observeAll(): Flow<List<SecurityEventEntity>>

    @Query("SELECT * FROM security_events ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<SecurityEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: SecurityEventEntity)

    @Query("DELETE FROM security_events")
    suspend fun clearAll()
}

@Dao
interface VaultItemDao {
    @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items")
    suspend fun getAllOnce(): List<VaultItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM vault_items")
    suspend fun deleteAll()
}

@Dao
interface SecureNoteDao {
    @Query("SELECT * FROM secure_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SecureNoteEntity>>

    @Query("SELECT * FROM secure_notes")
    suspend fun getAllOnce(): List<SecureNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: SecureNoteEntity)

    @Update
    suspend fun update(note: SecureNoteEntity)

    @Query("DELETE FROM secure_notes WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM secure_notes")
    suspend fun deleteAll()
}

@Dao
interface PasswordEntryDao {
    @Query("SELECT * FROM password_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PasswordEntryEntity>>

    @Query("SELECT * FROM password_entries")
    suspend fun getAllOnce(): List<PasswordEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PasswordEntryEntity)

    @Update
    suspend fun update(entry: PasswordEntryEntity)

    @Query("DELETE FROM password_entries WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM password_entries")
    suspend fun deleteAll()
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules")
    suspend fun getAllOnce(): List<AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AutomationRuleEntity)

    @Update
    suspend fun update(rule: AutomationRuleEntity)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM automation_rules")
    suspend fun deleteAll()
}

@Dao
interface BackupHistoryDao {
    @Query("SELECT * FROM backup_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<BackupHistoryEntity>>

    @Query("SELECT * FROM backup_history")
    suspend fun getAllOnce(): List<BackupHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: BackupHistoryEntity)

    @Query("DELETE FROM backup_history")
    suspend fun deleteAll()
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY isPrimary DESC, name ASC")
    fun observeAll(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM emergency_contacts")
    suspend fun getAllOnce(): List<EmergencyContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: EmergencyContactEntity)

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM emergency_contacts")
    suspend fun deleteAll()
}

@Dao
interface MedicalIceDao {
    @Query("SELECT * FROM medical_ice WHERE id = 1")
    fun observeIce(): Flow<MedicalIceEntity?>

    @Query("SELECT * FROM medical_ice WHERE id = 1")
    suspend fun getIceOnce(): MedicalIceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ice: MedicalIceEntity)
}
