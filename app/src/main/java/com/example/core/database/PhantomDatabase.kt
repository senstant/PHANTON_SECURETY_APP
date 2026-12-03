package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppSettingsEntity::class,
        SecurityConfigEntity::class,
        BlockedNumberEntity::class,
        AllowedNumberEntity::class,
        CallRuleEntity::class,
        LockedAppEntity::class,
        SecurityEventEntity::class,
        VaultItemEntity::class,
        SecureNoteEntity::class,
        PasswordEntryEntity::class,
        AutomationRuleEntity::class,
        BackupHistoryEntity::class,
        EmergencyContactEntity::class,
        MedicalIceEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PhantomDatabase : RoomDatabase() {
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun securityConfigDao(): SecurityConfigDao
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun allowedNumberDao(): AllowedNumberDao
    abstract fun callRuleDao(): CallRuleDao
    abstract fun lockedAppDao(): LockedAppDao
    abstract fun securityEventDao(): SecurityEventDao
    abstract fun vaultItemDao(): VaultItemDao
    abstract fun secureNoteDao(): SecureNoteDao
    abstract fun passwordEntryDao(): PasswordEntryDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun backupHistoryDao(): BackupHistoryDao
    abstract fun emergencyContactDao(): EmergencyContactDao
    abstract fun medicalIceDao(): MedicalIceDao

    companion object {
        @Volatile
        private var INSTANCE: PhantomDatabase? = null

        fun getInstance(context: Context): PhantomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PhantomDatabase::class.java,
                    "phantom_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
