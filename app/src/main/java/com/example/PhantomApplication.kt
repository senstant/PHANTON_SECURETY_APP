package com.example

import android.app.Application
import com.example.core.database.PhantomDatabase
import com.example.core.datastore.PhantomPreferences
import com.example.core.system.AntiTheftController
import com.example.core.system.AutomationScheduler
import com.example.core.system.DeviceTelemetryManager
import com.example.core.system.PhantomNotificationHelper
import com.example.data.backup.LocalBackupManager
import com.example.data.repository.PhantomRepository

class PhantomApplication : Application() {

    lateinit var database: PhantomDatabase
        private set
    lateinit var preferences: PhantomPreferences
        private set
    lateinit var repository: PhantomRepository
        private set
    lateinit var telemetryManager: DeviceTelemetryManager
        private set
    lateinit var automationScheduler: AutomationScheduler
        private set
    lateinit var antiTheftController: AntiTheftController
        private set

    override fun onCreate() {
        super.onCreate()
        PhantomNotificationHelper.ensureChannels(this)
        database = PhantomDatabase.getInstance(this)
        preferences = PhantomPreferences(this)
        val backupManager = LocalBackupManager(this, database, preferences)
        repository = PhantomRepository(this, database, preferences, backupManager)
        telemetryManager = DeviceTelemetryManager(this)
        automationScheduler = AutomationScheduler(this)
        antiTheftController = AntiTheftController(this)
    }
}
