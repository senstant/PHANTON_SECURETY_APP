package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.phantomDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "phantom_preferences"
)

data class PhantomPrefState(
    val callShieldEnabled: Boolean = true,
    val blockUnknownCallers: Boolean = false,
    val activeFocusMode: String = "NONE", // NONE, STUDY, SLEEP, WORK, AUTO_SILENT
    val antiTheftArmed: Boolean = false,
    val lastBackupTimestamp: Long = 0L,
    val hasRecoverySnapshot: Boolean = false,
    val backupReminderDismissedAt: Long = 0L
)

class PhantomPreferences(private val context: Context) {

    private object Keys {
        val CALL_SHIELD_ENABLED = booleanPreferencesKey("call_shield_enabled")
        val BLOCK_UNKNOWN_CALLERS = booleanPreferencesKey("block_unknown_callers")
        val ACTIVE_FOCUS_MODE = stringPreferencesKey("active_focus_mode")
        val ANTI_THEFT_ARMED = booleanPreferencesKey("anti_theft_armed")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val HAS_RECOVERY_SNAPSHOT = booleanPreferencesKey("has_recovery_snapshot")
        val BACKUP_REMINDER_DISMISSED_AT = longPreferencesKey("backup_reminder_dismissed_at")
    }

    val stateFlow: Flow<PhantomPrefState> = context.phantomDataStore.data.map { prefs ->
        PhantomPrefState(
            callShieldEnabled = prefs[Keys.CALL_SHIELD_ENABLED] ?: true,
            blockUnknownCallers = prefs[Keys.BLOCK_UNKNOWN_CALLERS] ?: false,
            activeFocusMode = prefs[Keys.ACTIVE_FOCUS_MODE] ?: "NONE",
            antiTheftArmed = prefs[Keys.ANTI_THEFT_ARMED] ?: false,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L,
            hasRecoverySnapshot = prefs[Keys.HAS_RECOVERY_SNAPSHOT] ?: false,
            backupReminderDismissedAt = prefs[Keys.BACKUP_REMINDER_DISMISSED_AT] ?: 0L
        )
    }

    suspend fun getSnapshot(): PhantomPrefState = stateFlow.first()

    suspend fun setCallShieldEnabled(enabled: Boolean) {
        context.phantomDataStore.edit { it[Keys.CALL_SHIELD_ENABLED] = enabled }
    }

    suspend fun setBlockUnknownCallers(enabled: Boolean) {
        context.phantomDataStore.edit { it[Keys.BLOCK_UNKNOWN_CALLERS] = enabled }
    }

    suspend fun setActiveFocusMode(mode: String) {
        context.phantomDataStore.edit { it[Keys.ACTIVE_FOCUS_MODE] = mode }
    }

    suspend fun setAntiTheftArmed(armed: Boolean) {
        context.phantomDataStore.edit { it[Keys.ANTI_THEFT_ARMED] = armed }
    }

    suspend fun setLastBackupTimestamp(timestamp: Long) {
        context.phantomDataStore.edit { it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp }
    }

    suspend fun setHasRecoverySnapshot(exists: Boolean) {
        context.phantomDataStore.edit { it[Keys.HAS_RECOVERY_SNAPSHOT] = exists }
    }

    suspend fun dismissBackupReminder(timestamp: Long) {
        context.phantomDataStore.edit { it[Keys.BACKUP_REMINDER_DISMISSED_AT] = timestamp }
    }
}
