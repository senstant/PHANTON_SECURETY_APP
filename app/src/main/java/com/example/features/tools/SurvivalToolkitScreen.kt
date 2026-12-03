package com.example.features.tools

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.features.PhantomViewModel
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import kotlinx.coroutines.delay

enum class BeaconPattern(val label: String) {
    NONE("Off"),
    POLICE("Police Red/Blue"),
    HAZARD("Amber Hazard"),
    LANTERN("White Lantern")
}

@Composable
fun SurvivalToolkitScreen(
    viewModel: PhantomViewModel,
    onBack: () -> Unit
) {
    val isCprActive by viewModel.isCprMetronomeActive.collectAsStateWithLifecycle()
    val cprBeats by viewModel.cprBeatCount.collectAsStateWithLifecycle()
    val isMorseActive by viewModel.isSosMorseActive.collectAsStateWithLifecycle()
    val isSteadyTorch by viewModel.isSteadyTorchOn.collectAsStateWithLifecycle()
    val isStrobeTorch by viewModel.isTorchStrobeActive.collectAsStateWithLifecycle()

    var customMorseText by remember { mutableStateOf("SOS") }
    var activeScreenBeacon by remember { mutableStateOf(BeaconPattern.NONE) }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Survival & Rescue Toolkit",
            subtitle = "110 BPM CPR · ROADSIDE STROBE · MORSE · FIRST-AID",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 110 BPM CPR Chest Compression Metronome
            item {
                TacticalCard(
                    borderColor = if (isCprActive) CrimsonThreat else EmeraldShield.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Favorite, contentDescription = "CPR Metronome", tint = CrimsonThreat)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("CPR 110 BPM Metronome", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Audio + haptic chest compression pacer (AHA 100–120 BPM)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            label = if (isCprActive) "$cprBeats BEATS" else "110 BPM",
                            color = if (isCprActive) CrimsonThreat else EmeraldShield
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Push hard & fast at center of chest (5–6 cm depth) on every beat. Give 30 compressions : 2 breaths if trained.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.toggleCprMetronome() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCprActive) EmeraldShield else CrimsonThreat
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cpr_metronome_btn")
                    ) {
                        Text(if (isCprActive) "Stop CPR Metronome" else "Start 110 BPM CPR Pacer")
                    }
                }
            }

            // 2. Roadside Emergency Screen Beacon
            item {
                TacticalCard(borderColor = AmberWarning.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Roadside Emergency Screen Beacon", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Turn your phone screen into a high-visibility distress strobe or pure white emergency lantern during power outages or roadside breakdowns.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(BeaconPattern.POLICE, BeaconPattern.HAZARD, BeaconPattern.LANTERN).forEach { pat ->
                            FilterChip(
                                selected = activeScreenBeacon == pat,
                                onClick = { activeScreenBeacon = pat },
                                label = { Text(pat.label) }
                            )
                        }
                    }
                }
            }

            // 3. Hardware Torch, Strobe & Custom Morse Code Blinker
            item {
                TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hardware Torch & Custom Morse Code", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.toggleSteadyTorch() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSteadyTorch) AmberWarning else CobaltPulse
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isSteadyTorch) "Torch ON" else "Flashlight")
                        }
                        Button(
                            onClick = { viewModel.toggleTorchStrobe(150L) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStrobeTorch) CrimsonThreat else CobaltPulse
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isStrobeTorch) "Stop Strobe" else "Strobe Flash")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customMorseText,
                        onValueChange = { customMorseText = it.take(24) },
                        label = { Text("Custom Morse Text (e.g. SOS, HELP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.toggleSosMorseBeacon(customMorseText) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isMorseActive) "Stop Morse Torch Blinker" else "Blink Morse Code on Rear Flash")
                    }
                }
            }

            // 4. Offline First-Aid Responder Reference
            item {
                TacticalCard(borderColor = EmeraldShield.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MedicalServices, contentDescription = null, tint = EmeraldShield)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Offline First-Aid Field Guide", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FirstAidBlock(
                        title = "Severe Bleeding",
                        steps = "Apply firm, direct pressure with clean cloth for 10+ minutes. Do NOT remove soaked layers—stack fresh cloth on top and keep limb elevated."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FirstAidBlock(
                        title = "Choking (Conscious Adult)",
                        steps = "Give 5 sharp back blows between shoulder blades, then 5 upward abdominal thrusts (Heimlich) above the navel until airway clears."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FirstAidBlock(
                        title = "Thermal Burns",
                        steps = "Cool under running cool (not ice-cold) water for 20 full minutes. Remove tight rings/watches early. Never apply butter, oil, or toothpaste."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FirstAidBlock(
                        title = "Unresponsive & Not Breathing",
                        steps = "Call emergency services (999/911/112) on speakerphone immediately and start the 110 BPM CPR Metronome above."
                    )
                }
            }
        }
    }

    if (activeScreenBeacon != BeaconPattern.NONE) {
        ScreenBeaconFullscreenDialog(
            pattern = activeScreenBeacon,
            onDismiss = { activeScreenBeacon = BeaconPattern.NONE }
        )
    }
}

@Composable
private fun FirstAidBlock(title: String, steps: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontWeight = FontWeight.Bold)
        Text(steps, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ScreenBeaconFullscreenDialog(
    pattern: BeaconPattern,
    onDismiss: () -> Unit
) {
    var phase by remember { mutableStateOf(true) }
    LaunchedEffect(pattern) {
        if (pattern != BeaconPattern.LANTERN) {
            while (true) {
                delay(240L)
                phase = !phase
            }
        }
    }

    val bgColor = when (pattern) {
        BeaconPattern.POLICE -> if (phase) Color(0xFFD50000) else Color(0xFF0044FF)
        BeaconPattern.HAZARD -> if (phase) Color(0xFFFF9800) else Color(0xFF1A1000)
        BeaconPattern.LANTERN -> Color.White
        BeaconPattern.NONE -> Color.Black
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(32.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.5.dp, Color.White)
            ) {
                Text(
                    text = "TAP TO TURN OFF BEACON",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
}
