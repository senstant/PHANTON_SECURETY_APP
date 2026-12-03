package com.example.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.core.database.PhantomDatabase
import com.example.core.database.SecurityEventEntity
import com.example.core.datastore.PhantomPreferences
import com.example.core.system.PhantomNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar

class PhantomCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val normalized = normalizePhone(rawNumber)

        serviceScope.launch {
            val db = PhantomDatabase.getInstance(applicationContext)
            val prefs = PhantomPreferences(applicationContext).getSnapshot()

            if (!prefs.callShieldEnabled) {
                respondAllow(callDetails)
                return@launch
            }

            val allowed = db.allowedNumberDao().getAllOnce()
            val isWhitelisted = allowed.any { normalizePhone(it.number) == normalized && normalized.isNotEmpty() }
            if (isWhitelisted) {
                respondAllow(callDetails)
                return@launch
            }

            val blocked = db.blockedNumberDao().getAllOnce()
            val blockedMatch = blocked.firstOrNull {
                it.enabled && normalizePhone(it.number) == normalized && normalized.isNotEmpty()
            }
            if (blockedMatch != null) {
                respondBlock(callDetails)
                db.securityEventDao().insert(
                    SecurityEventEntity(
                        eventType = "CALL_BLOCKED",
                        title = "Blocked Call (${blockedMatch.label})",
                        details = "Screened and rejected $rawNumber via Blacklist",
                        severity = "WARNING"
                    )
                )
                PhantomNotificationHelper.postLocalAlert(
                    applicationContext,
                    "Call Shield Blocked Call",
                    "${blockedMatch.label}: $rawNumber"
                )
                return@launch
            }

            val activeRules = db.callRuleDao().getAllOnce().filter { it.enabled }
            val inScheduledWindow = activeRules.any { isCurrentTimeInWindow(it.startTime, it.endTime) }
            val shouldBlockUnknown = (prefs.blockUnknownCallers || activeRules.any { it.blockUnknown && isCurrentTimeInWindow(it.startTime, it.endTime) })

            when {
                inScheduledWindow -> {
                    respondSilence(callDetails)
                    db.securityEventDao().insert(
                        SecurityEventEntity(
                            eventType = "CALL_BLOCKED",
                            title = "Scheduled Call Protection",
                            details = "Silenced call from ${rawNumber.ifBlank { "Private Number" }}",
                            severity = "INFO"
                        )
                    )
                }
                shouldBlockUnknown && rawNumber.isBlank() -> {
                    respondBlock(callDetails)
                    db.securityEventDao().insert(
                        SecurityEventEntity(
                            eventType = "CALL_BLOCKED",
                            title = "Unknown Caller Blocked",
                            details = "Private/hidden caller blocked by Call Shield",
                            severity = "WARNING"
                        )
                    )
                }
                else -> respondAllow(callDetails)
            }
        }
    }

    private fun respondAllow(details: Call.Details) {
        respondToCall(details, CallResponse.Builder().build())
    }

    private fun respondSilence(details: Call.Details) {
        respondToCall(
            details,
            CallResponse.Builder()
                .setSilenceCall(true)
                .build()
        )
    }

    private fun respondBlock(details: Call.Details) {
        respondToCall(
            details,
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build()
        )
    }

    private fun normalizePhone(raw: String): String =
        raw.filter { it.isDigit() }.takeLast(10)

    private fun isCurrentTimeInWindow(startHhMm: String, endHhMm: String): Boolean {
        val startMin = parseMinutes(startHhMm) ?: return false
        val endMin = parseMinutes(endHhMm) ?: return false
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (startMin <= endMin) {
            nowMin in startMin..endMin
        } else {
            nowMin >= startMin || nowMin <= endMin
        }
    }

    private fun parseMinutes(hhMm: String): Int? {
        val parts = hhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return h * 60 + m
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
