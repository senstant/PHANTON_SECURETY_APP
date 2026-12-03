package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.database.PhantomDatabase
import com.example.core.database.SecurityEventEntity
import com.example.core.datastore.PhantomPreferences
import com.example.core.system.AutomationScheduler
import com.example.core.system.PhantomNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AutomationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val mode = intent.getStringExtra(EXTRA_MODE) ?: "NONE"
        val enableDnd = intent.getBooleanExtra(EXTRA_ENABLE_DND, true)
        val activate = intent.getBooleanExtra(EXTRA_ACTIVATE, true)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PhantomPreferences(context)
                prefs.setActiveFocusMode(mode)
                if (enableDnd) {
                    AutomationScheduler(context).applyFocusModeDnd(mode)
                }
                PhantomDatabase.getInstance(context).securityEventDao().insert(
                    SecurityEventEntity(
                        eventType = "AUTOMATION",
                        title = if (activate) "Scheduled Profile Active: $mode" else "Scheduled Profile Ended",
                        details = if (activate) "Focus/DND rule triggered automatically" else "Device restored to normal mode",
                        severity = "INFO"
                    )
                )
                PhantomNotificationHelper.postLocalAlert(
                    context,
                    if (activate) "PHANTOM $mode Active" else "PHANTOM Schedule Complete",
                    if (activate) "Automation profile engaged" else "Normal notification mode restored",
                    PhantomNotificationHelper.CHANNEL_AUTOMATION
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_ENABLE_DND = "extra_enable_dnd"
        const val EXTRA_ACTIVATE = "extra_activate"
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = PhantomDatabase.getInstance(context)
                val scheduler = AutomationScheduler(context)
                db.automationRuleDao().getAllOnce().filter { it.enabled }.forEach { rule ->
                    scheduler.scheduleRule(rule)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
