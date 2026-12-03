package com.example.core.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.database.AutomationRuleEntity
import com.example.service.AutomationAlarmReceiver
import java.util.Calendar

class AutomationScheduler(private val context: Context) {

    fun applyFocusModeDnd(mode: String): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return false

        val filter = when (mode) {
            "STUDY", "WORK" -> NotificationManager.INTERRUPTION_FILTER_PRIORITY
            "SLEEP", "AUTO_SILENT" -> NotificationManager.INTERRUPTION_FILTER_ALARMS
            else -> NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(filter)
        return true
    }

    fun hasDndAccess(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun scheduleRule(rule: AutomationRuleEntity) {
        if (!rule.enabled) {
            cancelRule(rule.id)
            return
        }
        scheduleBoundaryAlarm(rule.id * 2, rule.startTime, rule.mode, activate = true, enableDnd = rule.enableDnd)
        scheduleBoundaryAlarm(rule.id * 2 + 1, rule.endTime, rule.mode, activate = false, enableDnd = rule.enableDnd)
    }

    fun cancelRule(ruleId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(ruleId * 2, ruleId * 2 + 1).forEach { reqCode ->
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                Intent(context, AutomationAlarmReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }
    }

    private fun scheduleBoundaryAlarm(
        requestCode: Int,
        hhMm: String,
        mode: String,
        activate: Boolean,
        enableDnd: Boolean
    ) {
        val parts = hhMm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, AutomationAlarmReceiver::class.java).apply {
            putExtra(AutomationAlarmReceiver.EXTRA_MODE, if (activate) mode else "NONE")
            putExtra(AutomationAlarmReceiver.EXTRA_ENABLE_DND, enableDnd)
            putExtra(AutomationAlarmReceiver.EXTRA_ACTIVATE, activate)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else true

        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}
