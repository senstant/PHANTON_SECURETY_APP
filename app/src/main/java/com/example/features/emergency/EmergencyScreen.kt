package com.example.features.emergency

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.MedicalIceEntity
import com.example.features.PhantomViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield

@Composable
fun EmergencyScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val isSirenSounding by viewModel.isSirenSounding.collectAsStateWithLifecycle()
    val isSosMorseActive by viewModel.isSosMorseActive.collectAsStateWithLifecycle()
    val isWhistleActive by viewModel.isWhistleActive.collectAsStateWithLifecycle()
    val checkInSecondsLeft by viewModel.safetyCheckInSecondsLeft.collectAsStateWithLifecycle()
    val contacts by viewModel.emergencyContacts.collectAsStateWithLifecycle()
    val medicalIce by viewModel.medicalIce.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAddContact by remember { mutableStateOf(false) }
    var showFakeCallDialog by remember { mutableStateOf(false) }
    var showEditIceDialog by remember { mutableStateOf(false) }
    var showFullScreenIceCard by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Emergency & Personal Safety",
            subtitle = "SIREN · MORSE SOS · WHISTLE · FAKE CALL · ICE",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Anti-Theft Siren Guard
            item {
                TacticalCard(
                    borderColor = if (isSirenSounding) CrimsonThreat else AmberWarning.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anti-Theft Siren Guard", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "High-output local alarm tone, vibration, and rear flash strobe",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.antiTheftArmed,
                            onCheckedChange = { viewModel.toggleAntiTheftArmed() },
                            modifier = Modifier.testTag("antitheft_arm_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (isSirenSounding) {
                        Button(
                            onClick = { viewModel.disarmAntiTheftSiren() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldShield),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disarm_siren_btn")
                        ) {
                            Icon(Icons.Default.VolumeOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Disarm & Silence Siren")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.triggerAntiTheftSiren() },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonThreat),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trigger_siren_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sound Anti-Theft Siren Now")
                        }
                    }
                }
            }

            // 2. SOS Morse Torch Beacon + 3. Acoustic Safety Whistle
            item {
                Text(
                    text = "RESCUE BEACONS & PERSONAL SAFETY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TacticalCard(
                        onClick = { viewModel.toggleSosMorseBeacon() },
                        borderColor = if (isSosMorseActive) AmberWarning else ElectricCyan.copy(alpha = 0.35f),
                        containerColor = if (isSosMorseActive) AmberWarning.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sos_morse_beacon_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.FlashlightOn, contentDescription = "SOS Beacon", tint = AmberWarning)
                            StatusPill(
                                label = if (isSosMorseActive) "FLASHING" else "READY",
                                color = if (isSosMorseActive) AmberWarning else ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("SOS Morse Torch", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Signals ... --- ... on camera flash",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TacticalCard(
                        onClick = { viewModel.toggleRescueWhistle() },
                        borderColor = if (isWhistleActive) CrimsonThreat else CobaltPulse.copy(alpha = 0.35f),
                        containerColor = if (isWhistleActive) CrimsonThreat.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rescue_whistle_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Rescue Whistle", tint = CrimsonThreat)
                            StatusPill(
                                label = if (isWhistleActive) "ACTIVE" else "3.15 kHz",
                                color = if (isWhistleActive) CrimsonThreat else CobaltPulse
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Rescue Whistle", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "High-pitch emergency distress tone",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Dead-Man's Safety Check-In Timer
            item {
                TacticalCard(
                    borderColor = if (checkInSecondsLeft != null) AmberWarning else ElectricCyan.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = AmberWarning)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Safety Check-In Guard", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Walking alone? Auto-triggers Siren & SOS Beacon if timer hits 00:00",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (checkInSecondsLeft != null) {
                        val secs = checkInSecondsLeft ?: 0
                        val mm = secs / 60
                        val ss = secs % 60
                        Text(
                            text = String.format(java.util.Locale.US, "%02d:%02d remaining", mm, ss),
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberWarning,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.confirmSafetyCheckIn() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldShield),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_safe_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("I'm Safe — Disarm Timer")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1 to "1m", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.startSafetyCheckIn(mins) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("safety_timer_$mins")
                                )
                            }
                        }
                    }
                }
            }

            // 5. Fake Incoming Call Escape
            item {
                TacticalCard(
                    onClick = { showFakeCallDialog = true },
                    borderColor = EmeraldShield.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("fake_call_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PhoneCallback, contentDescription = "Fake Call", tint = EmeraldShield)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fake Incoming Call Escape", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Simulate an urgent incoming call screen to safely exit uncomfortable situations",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(label = "Trigger", color = EmeraldShield)
                    }
                }
            }

            // 6. Offline Medical & Blood Group ICE Card
            item {
                TacticalCard(borderColor = CrimsonThreat.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MedicalInformation, contentDescription = "Medical ICE", tint = CrimsonThreat)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Medical & Blood Group ICE Card", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (medicalIce.fullName.isNotBlank() || medicalIce.bloodGroup.isNotBlank()) {
                                    "${medicalIce.fullName.ifBlank { "Owner" }} · Blood: ${medicalIce.bloodGroup.ifBlank { "Not set" }}"
                                } else {
                                    "Store blood group, allergies & medications offline for responders"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (medicalIce.bloodGroup.isNotBlank()) {
                            StatusPill(label = medicalIce.bloodGroup, color = CrimsonThreat)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showEditIceDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_ice_btn")
                        ) {
                            Text("Edit ICE Card")
                        }
                        Button(
                            onClick = { showFullScreenIceCard = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonThreat),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_ice_btn")
                        ) {
                            Text("Show Fullscreen ICE")
                        }
                    }
                }
            }

            // Emergency SOS Contacts & Quick Dialers
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EMERGENCY SOS CONTACTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showAddContact = true },
                        modifier = Modifier.testTag("add_sos_contact_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Contact")
                    }
                }
            }

            item {
                TacticalCard {
                    Text("Quick Emergency Dialers", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("999", "911", "112").forEach { code ->
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$code"))
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(code)
                            }
                        }
                    }
                }
            }

            if (contacts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Sos,
                        title = "No Personal SOS Contacts",
                        description = "Add trusted local contacts for one-tap emergency dialing."
                    )
                }
            } else {
                items(contacts, key = { it.id }) { contact ->
                    TacticalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(label = contact.relation, color = AmberWarning)
                                }
                                Text(contact.phoneNumber, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phoneNumber}"))
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Dial SOS")
                            }
                            IconButton(onClick = { viewModel.deleteEmergencyContact(contact.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonThreat)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("Family") }

        AlertDialog(
            onDismissRequest = { showAddContact = false },
            title = { Text("Add Emergency Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Relation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && phone.isNotBlank(),
                    onClick = {
                        viewModel.addEmergencyContact(name, phone, relation, isPrimary = true)
                        showAddContact = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddContact = false }) { Text("Cancel") }
            }
        )
    }

    if (showFakeCallDialog) {
        var callerName by remember { mutableStateOf("Mom") }
        var callerPhone by remember { mutableStateOf("+880 1908-716502") }

        AlertDialog(
            onDismissRequest = { showFakeCallDialog = false },
            title = { Text("Fake Incoming Call Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = callerName,
                        onValueChange = { callerName = it },
                        label = { Text("Caller Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = callerPhone,
                        onValueChange = { callerPhone = it },
                        label = { Text("Displayed Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showFakeCallDialog = false
                    viewModel.triggerFakeIncomingCall(callerName, callerPhone)
                }) { Text("Start Fake Call") }
            },
            dismissButton = {
                TextButton(onClick = { showFakeCallDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditIceDialog) {
        var fullName by remember { mutableStateOf(medicalIce.fullName) }
        var bloodGroup by remember { mutableStateOf(medicalIce.bloodGroup) }
        var allergies by remember { mutableStateOf(medicalIce.allergies) }
        var conditions by remember { mutableStateOf(medicalIce.conditions) }
        var medications by remember { mutableStateOf(medicalIce.medications) }
        var organDonor by remember { mutableStateOf(medicalIce.organDonor) }
        var notes by remember { mutableStateOf(medicalIce.emergencyNote) }

        AlertDialog(
            onDismissRequest = { showEditIceDialog = false },
            title = { Text("Edit Medical ICE Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood Group (e.g. O+, A-)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("Medical Conditions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medications, onValueChange = { medications = it }, label = { Text("Current Medications") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Emergency Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = organDonor, onCheckedChange = { organDonor = it })
                        Text("Registered Organ Donor")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMedicalIce(
                        MedicalIceEntity(
                            id = 1,
                            fullName = fullName.trim(),
                            bloodGroup = bloodGroup.trim(),
                            allergies = allergies.trim(),
                            conditions = conditions.trim(),
                            medications = medications.trim(),
                            organDonor = organDonor,
                            emergencyNote = notes.trim()
                        )
                    )
                    showEditIceDialog = false
                }) { Text("Save ICE") }
            },
            dismissButton = {
                TextButton(onClick = { showEditIceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFullScreenIceCard) {
        Dialog(
            onDismissRequest = { showFullScreenIceCard = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.large,
                color = Color(0xFF1A070A),
                border = BorderStroke(2.dp, CrimsonThreat)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusPill(label = "IN CASE OF EMERGENCY (ICE)", color = CrimsonThreat)
                        Text(
                            text = medicalIce.fullName.ifBlank { "Device Owner (Not Configured)" },
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "BLOOD GROUP: ${medicalIce.bloodGroup.ifBlank { "N/A" }}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberWarning,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Allergies: ${medicalIce.allergies.ifBlank { "None reported" }}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("Conditions: ${medicalIce.conditions.ifBlank { "None reported" }}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("Medications: ${medicalIce.medications.ifBlank { "None reported" }}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("Organ Donor: ${if (medicalIce.organDonor) "YES" else "No / Unspecified"}", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        if (medicalIce.emergencyNote.isNotBlank()) {
                            Text("Notes: ${medicalIce.emergencyNote}", style = MaterialTheme.typography.bodyLarge, color = ElectricCyan)
                        }
                    }
                    Button(
                        onClick = { showFullScreenIceCard = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonThreat),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close ICE Card")
                    }
                }
            }
        }
    }
}

@Composable
fun FakeIncomingCallOverlay(
    callerName: String,
    callerNumber: String,
    onDismiss: () -> Unit
) {
    var answered by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050A14))
                .padding(32.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(48.dp))
                    Text(
                        text = if (answered) "CONNECTED · 00:08" else "INCOMING CALL",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (answered) EmeraldShield else ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = callerName,
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = callerNumber,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = CrimsonThreat,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }

                    if (!answered) {
                        Surface(
                            onClick = { answered = true },
                            shape = CircleShape,
                            color = EmeraldShield,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Call, contentDescription = "Answer", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
