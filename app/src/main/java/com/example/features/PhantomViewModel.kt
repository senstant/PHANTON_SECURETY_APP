package com.example.features

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PhantomApplication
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
import com.example.core.database.SecurityConfigEntity
import com.example.core.database.SecurityEventEntity
import com.example.core.database.VaultItemEntity
import com.example.core.datastore.PhantomPrefState
import com.example.core.system.AppUsageStatItem
import com.example.core.system.BatteryTelemetry
import com.example.core.system.DailyUsageSummary
import com.example.core.system.DeviceHardwareInfo
import com.example.core.system.InstalledAppPermissionItem
import com.example.core.system.LiveSystemPulse
import com.example.core.system.NetworkTelemetry
import com.example.core.system.PingDiagnosticResult
import com.example.core.system.PrivacyAuditSummary
import com.example.core.system.StorageTelemetry
import com.example.data.backup.BackupResult
import com.example.data.repository.DecryptedNoteView
import com.example.data.repository.DecryptedPasswordView
import com.example.data.repository.PinVerifyResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupOperationUiState(
    val isBusy: Boolean = false,
    val lastResult: BackupResult? = null
)

class PhantomViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PhantomApplication
    private val repository = app.repository
    val telemetry = app.telemetryManager
    val scheduler = app.automationScheduler
    val antiTheft = app.antiTheftController

    val appSettings: StateFlow<AppSettingsEntity> = repository.appSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val securityConfig: StateFlow<SecurityConfigEntity> = repository.securityConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecurityConfigEntity())

    val prefs: StateFlow<PhantomPrefState> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PhantomPrefState())

    val blockedNumbers: StateFlow<List<BlockedNumberEntity>> = repository.blockedNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allowedNumbers: StateFlow<List<AllowedNumberEntity>> = repository.allowedNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callRules: StateFlow<List<CallRuleEntity>> = repository.callRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lockedApps: StateFlow<List<LockedAppEntity>> = repository.lockedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityEvents: StateFlow<List<SecurityEventEntity>> = repository.securityEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultItems: StateFlow<List<VaultItemEntity>> = repository.vaultItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val secureNotes: StateFlow<List<DecryptedNoteView>> = repository.secureNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val passwordEntries: StateFlow<List<DecryptedPasswordView>> = repository.passwordEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationRules: StateFlow<List<AutomationRuleEntity>> = repository.automationRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupHistory: StateFlow<List<BackupHistoryEntity>> = repository.backupHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val emergencyContacts: StateFlow<List<EmergencyContactEntity>> = repository.emergencyContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val medicalIce: StateFlow<MedicalIceEntity> = repository.medicalIce
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MedicalIceEntity())

    val isSirenSounding: StateFlow<Boolean> = antiTheft.isSounding
    val isSosMorseActive: StateFlow<Boolean> = antiTheft.isSosMorseActive
    val isWhistleActive: StateFlow<Boolean> = antiTheft.isWhistleActive
    val isSteadyTorchOn: StateFlow<Boolean> = antiTheft.isSteadyTorchOn
    val isTorchStrobeActive: StateFlow<Boolean> = antiTheft.isTorchStrobeActive
    val isCprMetronomeActive: StateFlow<Boolean> = antiTheft.isCprMetronomeActive
    val cprBeatCount: StateFlow<Int> = antiTheft.cprBeatCount

    private val _selectedDayOffset = MutableStateFlow(0)
    val selectedDayOffset: StateFlow<Int> = _selectedDayOffset.asStateFlow()

    private val _dailySummary = MutableStateFlow(
        DailyUsageSummary(System.currentTimeMillis(), 0L, 0, emptyList(), emptyList(), null)
    )
    val dailySummary: StateFlow<DailyUsageSummary> = _dailySummary.asStateFlow()

    private val _safetyCheckInSecondsLeft = MutableStateFlow<Int?>(null)
    val safetyCheckInSecondsLeft: StateFlow<Int?> = _safetyCheckInSecondsLeft.asStateFlow()
    private var safetyTimerJob: Job? = null

    private val _fakeCallState = MutableStateFlow<Pair<String, String>?>(null)
    val fakeCallState: StateFlow<Pair<String, String>?> = _fakeCallState.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _clipboardWarningVisible = MutableStateFlow(false)
    val clipboardWarningVisible: StateFlow<Boolean> = _clipboardWarningVisible.asStateFlow()

    private val _batteryTelemetry = MutableStateFlow(telemetry.getBatteryTelemetry())
    val batteryTelemetry: StateFlow<BatteryTelemetry> = _batteryTelemetry.asStateFlow()

    private val _storageTelemetry = MutableStateFlow(telemetry.getStorageTelemetry())
    val storageTelemetry: StateFlow<StorageTelemetry> = _storageTelemetry.asStateFlow()

    private val _networkTelemetry = MutableStateFlow(telemetry.getNetworkTelemetry())
    val networkTelemetry: StateFlow<NetworkTelemetry> = _networkTelemetry.asStateFlow()

    private val _privacyAudit = MutableStateFlow(telemetry.getPrivacyAuditSummary())
    val privacyAudit: StateFlow<PrivacyAuditSummary> = _privacyAudit.asStateFlow()

    private val _hardwareInfo = MutableStateFlow(telemetry.getHardwareInfo())
    val hardwareInfo: StateFlow<DeviceHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _usageStats = MutableStateFlow<List<AppUsageStatItem>>(emptyList())
    val usageStats: StateFlow<List<AppUsageStatItem>> = _usageStats.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppPermissionItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppPermissionItem>> = _installedApps.asStateFlow()

    private val _backupUiState = MutableStateFlow(BackupOperationUiState())
    val backupUiState: StateFlow<BackupOperationUiState> = _backupUiState.asStateFlow()

    private val _vaultPreviewBytes = MutableStateFlow<Pair<VaultItemEntity, ByteArray>?>(null)
    val vaultPreviewBytes: StateFlow<Pair<VaultItemEntity, ByteArray>?> = _vaultPreviewBytes.asStateFlow()

    private val _livePulse = MutableStateFlow(telemetry.sampleLivePulse())
    val livePulse: StateFlow<LiveSystemPulse> = _livePulse.asStateFlow()

    private val _pingResult = MutableStateFlow<PingDiagnosticResult?>(null)
    val pingResult: StateFlow<PingDiagnosticResult?> = _pingResult.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
            refreshAllTelemetry()
        }
        viewModelScope.launch(Dispatchers.IO) {
            var tick = 0
            while (true) {
                delay(1000L)
                _livePulse.value = telemetry.sampleLivePulse()
                tick++
                if (tick % 3 == 0) {
                    _networkTelemetry.value = telemetry.getNetworkTelemetry()
                    _batteryTelemetry.value = telemetry.getBatteryTelemetry()
                }
            }
        }
    }

    fun refreshAllTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _batteryTelemetry.value = telemetry.getBatteryTelemetry()
            _storageTelemetry.value = telemetry.getStorageTelemetry()
            _networkTelemetry.value = telemetry.getNetworkTelemetry()
            _privacyAudit.value = telemetry.getPrivacyAuditSummary()
            _hardwareInfo.value = telemetry.getHardwareInfo()
            val summary = telemetry.getDailyUsageSummary(_selectedDayOffset.value)
            _dailySummary.value = summary
            _usageStats.value = summary.topApps
            _installedApps.value = telemetry.getLauncherAppsWithPermissions()
        }
    }

    fun selectSummaryDay(dayOffset: Int) {
        _selectedDayOffset.value = dayOffset
        refreshUsageStats()
    }

    fun refreshUsageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _privacyAudit.value = telemetry.getPrivacyAuditSummary()
            _networkTelemetry.value = telemetry.getNetworkTelemetry()
            val summary = telemetry.getDailyUsageSummary(_selectedDayOffset.value)
            _dailySummary.value = summary
            _usageStats.value = summary.topApps
        }
    }

    fun checkInternetForSummaryDownload(): Boolean {
        val online = telemetry.isInternetAvailableForDownload()
        if (!online) {
            _statusBanner.value = "Internet connection required to download the Daily Summary report."
        }
        return online
    }

    fun downloadDailySummary(targetUri: Uri) {
        viewModelScope.launch {
            if (!telemetry.isInternetAvailableForDownload()) {
                _statusBanner.value = "Download aborted: active internet connection is required."
                return@launch
            }
            val report = buildFormattedDailyReport()
            val res = repository.exportDailySummaryTextToUri(targetUri, report)
            _statusBanner.value = if (res.isSuccess) {
                "Daily Usage & Security Summary downloaded successfully."
            } else {
                res.exceptionOrNull()?.message ?: "Failed to save summary report."
            }
        }
    }

    fun buildFormattedDailyReport(): String {
        val summary = _dailySummary.value
        val dateFmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val totalMins = summary.totalScreenTimeMillis / 60_000L
        val hrs = totalMins / 60L
        val mins = totalMins % 60L
        return buildString {
            appendLine("====================================================")
            appendLine("PHANTOM - DAILY SCREEN TIME & SECURITY SUMMARY")
            appendLine("Date: ${dateFmt.format(Date(summary.dateMillis))}")
            appendLine("Generated: ${timeFmt.format(Date())}")
            appendLine("====================================================")
            appendLine("Total Screen Time : ${hrs}h ${mins}m")
            appendLine("Total App Launches: ${summary.totalLaunches}")
            appendLine("Peak Activity Hour: ${summary.mostActiveHour?.let { String.format(Locale.US, "%02d:00 - %02d:59", it, it) } ?: "N/A"}")
            appendLine("Security Events   : ${securityEvents.value.size} logged")
            appendLine("Blocked Numbers   : ${blockedNumbers.value.size}")
            appendLine()
            appendLine("--- APP USAGE BREAKDOWN (HOW LONG & WHEN) ---")
            if (summary.topApps.isEmpty()) {
                appendLine("No usage data recorded (ensure Usage Access is granted).")
            } else {
                summary.topApps.forEachIndexed { idx, app ->
                    val appMins = (app.totalForegroundMillis / 60_000L)
                    val appSecs = (app.totalForegroundMillis / 1000L) % 60L
                    appendLine(
                        "${idx + 1}. ${app.appName} (${app.packageName})\n" +
                            "   Duration: ${appMins}m ${appSecs}s | Launches: ${app.launchCount} | " +
                            "First: ${timeFmt.format(Date(app.firstUsedTime))} | Last: ${timeFmt.format(Date(app.lastTimeUsed))}"
                    )
                }
            }
            appendLine()
            appendLine("--- RECENT APP SESSIONS TIMELINE ---")
            summary.timelineSessions.take(30).forEach { s ->
                val sMin = s.durationMillis / 60_000L
                val sSec = (s.durationMillis / 1000L) % 60L
                appendLine(
                    "[${timeFmt.format(Date(s.startTime))} -> ${timeFmt.format(Date(s.endTime))}] " +
                        "${s.appName} (${sMin}m ${sSec}s)"
                )
            }
            appendLine("====================================================")
        }
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = telemetry.clearAppCache()
            _storageTelemetry.value = telemetry.getStorageTelemetry()
            _statusBanner.value = "Cleared ${freed / 1024} KB of temporary cache"
        }
    }

    // --- Lock & Auth ---
    fun onAppMovedToBackground() {
        if (appSettings.value.autoLockVaultOnBackground && _isVaultUnlocked.value) {
            _isVaultUnlocked.value = false
            _vaultPreviewBytes.value = null
        }
    }

    fun unlockWithBiometricSuccess() {
        _isVaultUnlocked.value = true
        _pinError.value = null
        viewModelScope.launch {
            repository.logEvent("VAULT_ACCESS", "Biometric Unlock", "Vault unlocked using device fingerprint/biometrics", "INFO")
        }
    }

    fun lockVaultManually() {
        _isVaultUnlocked.value = false
        _vaultPreviewBytes.value = null
    }

    fun verifyPinAndUnlock(pin: String) {
        viewModelScope.launch {
            when (val res = repository.verifyPin(pin)) {
                PinVerifyResult.Success -> {
                    _isVaultUnlocked.value = true
                    _pinError.value = null
                }
                PinVerifyResult.NotConfigured -> {
                    _isVaultUnlocked.value = true
                    _pinError.value = null
                }
                is PinVerifyResult.Invalid -> {
                    _pinError.value = "Incorrect PIN. ${res.remainingAttempts} attempts remaining."
                }
                is PinVerifyResult.LockedOut -> {
                    _pinError.value = "Too many failed attempts. Locked for ${res.remainingSeconds}s."
                }
            }
        }
    }

    fun setupOrUpdatePin(pin: String, biometricEnabled: Boolean) {
        viewModelScope.launch {
            repository.setPin(pin, biometricEnabled)
            _isVaultUnlocked.value = true
            _pinError.value = null
            _statusBanner.value = "PIN protection saved securely"
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBiometricEnabled(enabled) }
    }

    fun removePin() {
        viewModelScope.launch {
            repository.clearPin()
            _statusBanner.value = "Local PIN removed"
        }
    }

    fun clearPinError() {
        _pinError.value = null
    }

    // --- Call Shield ---
    fun setCallShieldEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setCallShieldEnabled(enabled) }
    }

    fun setBlockUnknownCallers(enabled: Boolean) {
        viewModelScope.launch { repository.setBlockUnknownCallers(enabled) }
    }

    fun addBlockedNumber(number: String, label: String) {
        if (number.isBlank()) return
        viewModelScope.launch { repository.addBlockedNumber(number, label) }
    }

    fun toggleBlockedNumber(item: BlockedNumberEntity) {
        viewModelScope.launch { repository.toggleBlockedNumber(item) }
    }

    fun removeBlockedNumber(id: Int) {
        viewModelScope.launch { repository.removeBlockedNumber(id) }
    }

    fun addAllowedNumber(number: String, label: String) {
        if (number.isBlank()) return
        viewModelScope.launch { repository.addAllowedNumber(number, label) }
    }

    fun removeAllowedNumber(id: Int) {
        viewModelScope.launch { repository.removeAllowedNumber(id) }
    }

    fun addCallRule(label: String, startTime: String, endTime: String, blockUnknown: Boolean) {
        viewModelScope.launch { repository.addCallRule(label, startTime, endTime, blockUnknown) }
    }

    fun toggleCallRule(rule: CallRuleEntity) {
        viewModelScope.launch { repository.toggleCallRule(rule) }
    }

    fun deleteCallRule(id: Int) {
        viewModelScope.launch { repository.deleteCallRule(id) }
    }

    // --- App Lock & Intruder Log ---
    fun toggleAppLock(packageName: String, appName: String, currentlyLocked: Boolean) {
        viewModelScope.launch { repository.toggleAppLock(packageName, appName, currentlyLocked) }
    }

    fun clearSecurityEvents() {
        viewModelScope.launch { repository.clearSecurityEvents() }
    }

    // --- Vault, Notes, Passwords ---
    fun importFileToVault(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importFileToVault(uri)
            _statusBanner.value = if (result.isSuccess) {
                "Encrypted & stored in Private Vault"
            } else {
                result.exceptionOrNull()?.message ?: "Failed to import file"
            }
            _storageTelemetry.value = telemetry.getStorageTelemetry()
        }
    }

    fun openVaultPreview(item: VaultItemEntity) {
        viewModelScope.launch {
            val res = repository.decryptVaultFile(item)
            if (res.isSuccess) {
                _vaultPreviewBytes.value = item to res.getOrThrow()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "Decryption error"
            }
        }
    }

    fun closeVaultPreview() {
        _vaultPreviewBytes.value = null
    }

    fun exportVaultItem(item: VaultItemEntity, targetUri: Uri) {
        viewModelScope.launch {
            val res = repository.exportVaultItemToUri(item, targetUri)
            _statusBanner.value = if (res.isSuccess) "Decrypted copy exported" else "Export failed"
        }
    }

    fun deleteVaultItem(item: VaultItemEntity) {
        viewModelScope.launch {
            repository.deleteVaultItem(item)
            _storageTelemetry.value = telemetry.getStorageTelemetry()
        }
    }

    fun saveSecureNote(id: Int = 0, title: String, content: String) {
        viewModelScope.launch { repository.saveSecureNote(id, title, content) }
    }

    fun deleteSecureNote(id: Int) {
        viewModelScope.launch { repository.deleteSecureNote(id) }
    }

    fun savePasswordEntry(
        id: Int = 0,
        service: String,
        username: String,
        password: String,
        category: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.savePasswordEntry(id, service, username, password, category, notes)
        }
    }

    fun deletePasswordEntry(id: Int) {
        viewModelScope.launch { repository.deletePasswordEntry(id) }
    }

    fun notifySensitiveClipboardCopy() {
        _clipboardWarningVisible.value = true
    }

    fun dismissClipboardWarning() {
        _clipboardWarningVisible.value = false
    }

    // --- Focus & Automation ---
    fun activateFocusMode(mode: String) {
        viewModelScope.launch {
            repository.setActiveFocusMode(mode)
            val dndApplied = scheduler.applyFocusModeDnd(mode)
            if (!dndApplied && mode != "NONE") {
                _statusBanner.value = "$mode active in PHANTOM. Grant DND access for system silent."
            }
        }
    }

    fun addAutomationRule(mode: String, label: String, startTime: String, endTime: String, enableDnd: Boolean) {
        viewModelScope.launch {
            repository.addAutomationRule(mode, label, startTime, endTime, enableDnd)
            automationRules.value.forEach { scheduler.scheduleRule(it) }
        }
    }

    fun toggleAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            val updated = rule.copy(enabled = !rule.enabled)
            repository.toggleAutomationRule(rule)
            scheduler.scheduleRule(updated)
        }
    }

    fun deleteAutomationRule(id: Int) {
        viewModelScope.launch {
            scheduler.cancelRule(id)
            repository.deleteAutomationRule(id)
        }
    }

    // --- Emergency & Anti-Theft ---
    fun toggleAntiTheftArmed() {
        val next = !prefs.value.antiTheftArmed
        viewModelScope.launch { repository.setAntiTheftArmed(next) }
        if (!next && antiTheft.isSounding.value) {
            antiTheft.stopSiren()
        }
    }

    fun triggerAntiTheftSiren() {
        antiTheft.triggerSiren()
        viewModelScope.launch {
            repository.setAntiTheftArmed(true)
            repository.logEvent("ANTI_THEFT", "Anti-Theft Siren Triggered", "Local alarm & strobe activated", "CRITICAL")
        }
    }

    fun disarmAntiTheftSiren() {
        antiTheft.stopSiren()
        viewModelScope.launch {
            repository.setAntiTheftArmed(false)
            repository.logEvent("ANTI_THEFT", "Anti-Theft Siren Disarmed", "Local alarm silenced", "INFO")
        }
    }

    fun addEmergencyContact(name: String, phone: String, relation: String, isPrimary: Boolean) {
        if (name.isBlank() || phone.isBlank()) return
        viewModelScope.launch { repository.addEmergencyContact(name, phone, relation, isPrimary) }
    }

    fun deleteEmergencyContact(id: Int) {
        viewModelScope.launch { repository.deleteEmergencyContact(id) }
    }

    fun saveMedicalIce(ice: MedicalIceEntity) {
        viewModelScope.launch {
            repository.saveMedicalIce(ice)
            _statusBanner.value = "Medical ICE Card saved offline"
        }
    }

    fun toggleSosMorseBeacon(customMessage: String = "SOS") {
        antiTheft.toggleSosMorseBeacon(customMessage)
    }

    fun toggleSteadyTorch() {
        antiTheft.toggleSteadyTorch()
    }

    fun toggleTorchStrobe(intervalMs: Long = 160L) {
        antiTheft.toggleTorchStrobe(intervalMs)
    }

    fun toggleCprMetronome() {
        antiTheft.toggleCprMetronome()
    }

    fun toggleRescueWhistle() {
        antiTheft.toggleRescueWhistle()
    }

    fun runPingDiagnostic(host: String, port: Int = 443) {
        if (_isPinging.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isPinging.value = true
            _pingResult.value = telemetry.runTcpPingDiagnostic(host, port)
            _isPinging.value = false
        }
    }

    fun saveWifiCredentialToVault(ssid: String, password: String) {
        if (ssid.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            val existing = passwordEntries.value.firstOrNull {
                it.category.equals("Wi-Fi", ignoreCase = true) && it.service.equals(ssid, ignoreCase = true)
            }
            repository.savePasswordEntry(
                id = existing?.id ?: 0,
                service = ssid,
                username = "Wi-Fi SSID",
                plainPassword = password,
                category = "Wi-Fi",
                notes = "Saved from PHANTOM Wi-Fi Inspector"
            )
            _statusBanner.value = "Wi-Fi credential saved in Encrypted Vault"
        }
    }

    fun showStatusMessage(message: String) {
        _statusBanner.value = message
    }

    fun triggerFakeIncomingCall(callerName: String, callerNumber: String) {
        _fakeCallState.value = callerName.ifBlank { "Mom" } to callerNumber.ifBlank { "+8801908716502" }
    }

    fun dismissFakeIncomingCall() {
        _fakeCallState.value = null
    }

    fun startSafetyCheckIn(minutes: Int) {
        safetyTimerJob?.cancel()
        val totalSec = (minutes * 60).coerceAtLeast(10)
        _safetyCheckInSecondsLeft.value = totalSec
        safetyTimerJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _safetyCheckInSecondsLeft.value = remaining
            }
            _safetyCheckInSecondsLeft.value = null
            antiTheft.triggerSiren()
            antiTheft.startSosMorseBeacon()
            repository.logEvent(
                "ANTI_THEFT",
                "Safety Check-In Missed!",
                "Dead-man safety timer expired without confirmation; Siren & SOS Beacon triggered",
                "CRITICAL"
            )
        }
    }

    fun confirmSafetyCheckIn() {
        safetyTimerJob?.cancel()
        safetyTimerJob = null
        _safetyCheckInSecondsLeft.value = null
        _statusBanner.value = "Check-in confirmed: Safety Timer disarmed"
    }

    // --- Settings ---
    fun updateSettings(settings: AppSettingsEntity) {
        viewModelScope.launch { repository.updateAppSettings(settings) }
    }

    // --- Backup & Restore ---
    fun exportBackup(uri: Uri, password: String, filename: String) {
        viewModelScope.launch {
            _backupUiState.value = BackupOperationUiState(isBusy = true)
            val result = repository.exportBackup(uri, password, filename)
            _backupUiState.value = BackupOperationUiState(isBusy = false, lastResult = result)
        }
    }

    fun restoreBackup(uri: Uri, password: String, filename: String) {
        viewModelScope.launch {
            _backupUiState.value = BackupOperationUiState(isBusy = true)
            val result = repository.restoreBackup(uri, password, filename)
            _backupUiState.value = BackupOperationUiState(isBusy = false, lastResult = result)
            refreshAllTelemetry()
        }
    }

    fun rollbackRecoverySnapshot() {
        viewModelScope.launch {
            _backupUiState.value = BackupOperationUiState(isBusy = true)
            val result = repository.rollbackRecoverySnapshot()
            _backupUiState.value = BackupOperationUiState(isBusy = false, lastResult = result)
            refreshAllTelemetry()
        }
    }

    fun clearBackupStatus() {
        _backupUiState.value = BackupOperationUiState()
    }

    fun dismissBackupReminder() {
        viewModelScope.launch { repository.dismissBackupReminder() }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }
}
