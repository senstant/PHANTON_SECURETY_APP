package com.example.features.protect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.navigation.AppSecurityRoute
import com.example.core.navigation.CallShieldRoute
import com.example.core.navigation.PhantomRoute
import com.example.core.navigation.PrivacyGuardRoute
import com.example.core.navigation.VaultRoute
import com.example.features.PhantomViewModel
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun ProtectHubScreen(
    viewModel: PhantomViewModel,
    onNavigate: (PhantomRoute) -> Unit
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val securityConfig by viewModel.securityConfig.collectAsStateWithLifecycle()
    val blocked by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val allowed by viewModel.allowedNumbers.collectAsStateWithLifecycle()
    val lockedApps by viewModel.lockedApps.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val notes by viewModel.secureNotes.collectAsStateWithLifecycle()
    val passwords by viewModel.passwordEntries.collectAsStateWithLifecycle()
    val audit by viewModel.privacyAudit.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Protect Suite", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Call Screening · App Security · Encrypted Vault · Privacy Guard",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            ProtectModuleCard(
                title = "Smart Call Shield",
                subtitle = "Incoming Call Screening, Blacklist (${blocked.size}), Whitelist (${allowed.size}) & Call Schedule",
                badge = if (prefs.callShieldEnabled) "Active" else "Paused",
                badgeColor = if (prefs.callShieldEnabled) EmeraldShield else AmberWarning,
                icon = Icons.Default.Call,
                testTag = "protect_call_shield_card",
                onClick = { onNavigate(CallShieldRoute) }
            )
        }

        item {
            ProtectModuleCard(
                title = "App Lock & Security",
                subtitle = "PIN Protection, Fingerprint Lock, App Lock Registry (${lockedApps.size}) & Intruder Log",
                badge = if (securityConfig.pinHash.isNotBlank()) "PIN Set" else "No PIN",
                badgeColor = if (securityConfig.pinHash.isNotBlank()) ElectricCyan else AmberWarning,
                icon = Icons.Default.Fingerprint,
                testTag = "protect_app_security_card",
                onClick = { onNavigate(AppSecurityRoute) }
            )
        }

        item {
            ProtectModuleCard(
                title = "Encrypted Vault",
                subtitle = "Private Files (${vaultItems.size}), Secure Notes (${notes.size}) & Password Vault (${passwords.size})",
                badge = "AES-256-GCM",
                badgeColor = CobaltPulse,
                icon = Icons.Default.Lock,
                testTag = "protect_vault_card",
                onClick = { onNavigate(VaultRoute) }
            )
        }

        item {
            ProtectModuleCard(
                title = "Privacy Guard",
                subtitle = "Privacy Dashboard, Camera, Mic, Location & Notification permission audits",
                badge = if (audit.callScreeningRoleHeld && audit.dndPolicyAccessGranted) "Hardened" else "Review",
                badgeColor = ElectricCyan,
                icon = Icons.Default.PrivacyTip,
                testTag = "protect_privacy_guard_card",
                onClick = { onNavigate(PrivacyGuardRoute) }
            )
        }
    }
}

@Composable
private fun ProtectModuleCard(
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    TacticalCard(
        onClick = onClick,
        borderColor = badgeColor.copy(alpha = 0.35f),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = badgeColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            StatusPill(label = badge, color = badgeColor)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
