package com.example.features.tools

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.PhantomSubTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun SensorLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    // Real Sensor Readings
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var magStrengthUt by remember { mutableFloatStateOf(0f) }
    var peakMagUt by remember { mutableFloatStateOf(0f) }

    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }

    var luxValue by remember { mutableFloatStateOf(-1f) }
    var pressureHpa by remember { mutableFloatStateOf(-1f) }
    var gForceNet by remember { mutableFloatStateOf(0f) }
    var peakGForce by remember { mutableFloatStateOf(0f) }
    val accelHistory = remember { mutableStateListOf<Float>() }

    val hasMag = remember { sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null }
    val hasAccel = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null }
    val hasLight = remember { sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) != null }
    val hasPressure = remember { sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE) != null }

    DisposableEffect(sensorManager) {
        val accelVals = FloatArray(3)
        val magVals = FloatArray(3)
        var hasAccelSample = false
        var hasMagSample = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelVals, 0, 3)
                        hasAccelSample = true

                        val ax = event.values[0]
                        val ay = event.values[1]
                        val az = event.values[2]
                        val norm = sqrt(ax * ax + ay * ay + az * az)
                        val g = norm / SensorManager.GRAVITY_EARTH
                        val delta = abs(g - 1f)
                        gForceNet = delta
                        if (delta > peakGForce) peakGForce = delta
                        accelHistory.add(delta)
                        if (accelHistory.size > 48) accelHistory.removeAt(0)

                        rollDeg = (atan2(ax.toDouble(), az.toDouble()) * 180.0 / PI).toFloat()
                        pitchDeg = (atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble())) * 180.0 / PI).toFloat()
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magVals, 0, 3)
                        hasMagSample = true
                        val mx = event.values[0]
                        val my = event.values[1]
                        val mz = event.values[2]
                        val totalUt = sqrt(mx * mx + my * my + mz * mz)
                        magStrengthUt = totalUt
                        if (totalUt > peakMagUt) peakMagUt = totalUt
                    }
                    Sensor.TYPE_LIGHT -> {
                        luxValue = event.values[0]
                    }
                    Sensor.TYPE_PRESSURE -> {
                        pressureHpa = event.values[0]
                    }
                }

                if (hasAccelSample && hasMagSample) {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, accelVals, magVals)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(r, orientation)
                        var deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        if (deg < 0f) deg += 360f
                        azimuthDeg = deg
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        listOfNotNull(
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD),
            sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT),
            sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        ).forEach { s ->
            sensorManager.registerListener(listener, s, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PhantomSubTopBar(
            title = "Hardware Sensor Lab",
            subtitle = "COMPASS · EMF · LEVEL · LUX · SEISMOGRAPH",
            onBack = onBack
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Compass & EMF") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Bubble Level") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Lux & Motion") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Explore, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tactical Magnetic Compass", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = if (hasMag) "${azimuthDeg.toInt()}° ${cardinalDir(azimuthDeg)}" else "No Sensor",
                                    color = ElectricCyan
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(160.dp)) {
                                    val radius = size.minDimension / 2f - 8.dp.toPx()
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    drawCircle(
                                        color = ElectricCyan.copy(alpha = 0.2f),
                                        radius = radius,
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                    val rad = Math.toRadians((-azimuthDeg - 90f).toDouble())
                                    val tip = Offset(
                                        x = center.x + (radius * 0.82f * cos(rad)).toFloat(),
                                        y = center.y + (radius * 0.82f * sin(rad)).toFloat()
                                    )
                                    drawLine(
                                        color = CrimsonThreat,
                                        start = center,
                                        end = tip,
                                        strokeWidth = 5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(color = ElectricCyan, radius = 6.dp.toPx(), center = center)
                                }
                            }
                        }
                    }

                    item {
                        val isEmfSpike = magStrengthUt > 95f
                        TacticalCard(
                            borderColor = if (isEmfSpike) CrimsonThreat else EmeraldShield.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CompassCalibration, contentDescription = null, tint = if (isEmfSpike) CrimsonThreat else EmeraldShield)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("EMF & Hidden Magnet Detector", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = if (isEmfSpike) "EMF SPIKE!" else "NORMAL",
                                    color = if (isEmfSpike) CrimsonThreat else EmeraldShield
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f µT", magStrengthUt),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (isEmfSpike) CrimsonThreat else ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(Locale.US, "Peak recorded: %.1f µT · Earth baseline ~25–65 µT", peakMagUt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (magStrengthUt / 180f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (isEmfSpike) CrimsonThreat else EmeraldShield
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Move phone slowly near walls, mirrors, or outlets to detect strong magnetic/electronic speaker coils.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        val isLevel = abs(rollDeg) < 1.5f && abs(pitchDeg) < 1.5f
                        TacticalCard(
                            borderColor = if (isLevel) EmeraldShield else ElectricCyan.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Precision 2-Axis Bubble Level", style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    label = if (!hasAccel) "No Accel" else if (isLevel) "LEVEL" else "TILTED",
                                    color = if (isLevel) EmeraldShield else AmberWarning
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(190.dp)) {
                                    val r = size.minDimension / 2f - 6.dp.toPx()
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    drawCircle(
                                        color = ElectricCyan.copy(alpha = 0.35f),
                                        radius = r,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = EmeraldShield.copy(alpha = 0.45f),
                                        radius = r * 0.25f,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                    val dx = (rollDeg / 45f).coerceIn(-1f, 1f) * (r * 0.72f)
                                    val dy = (pitchDeg / 45f).coerceIn(-1f, 1f) * (r * 0.72f)
                                    drawCircle(
                                        color = if (isLevel) EmeraldShield else AmberWarning,
                                        radius = 18.dp.toPx(),
                                        center = Offset(c.x - dx, c.y + dy)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = String.format(Locale.US, "Roll (X): %.1f°   ·   Pitch (Y): %.1f°", rollDeg, pitchDeg),
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }

                else -> {
                    item {
                        TacticalCard(borderColor = AmberWarning.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LightMode, contentDescription = null, tint = AmberWarning)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ambient Light Meter", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = if (hasLight && luxValue >= 0f) lightEnvLabel(luxValue) else "No Sensor",
                                    color = AmberWarning
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (hasLight && luxValue >= 0f) "${luxValue.toInt()} lux" else "Light sensor unavailable",
                                style = MaterialTheme.typography.displayLarge,
                                color = AmberWarning
                            )
                        }
                    }

                    item {
                        TacticalCard(borderColor = CobaltPulse.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = CobaltPulse)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Barometer & Altitude", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = if (hasPressure && pressureHpa > 0f) "ACTIVE" else "No Barometer",
                                    color = CobaltPulse
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (hasPressure && pressureHpa > 0f) {
                                val altMeters = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, pressureHpa)
                                Text(
                                    text = String.format(Locale.US, "%.1f hPa  ·  ~%.0f m ASL", pressureHpa, altMeters),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ElectricCyan
                                )
                            } else {
                                Text("Device does not include a hardware barometric pressure sensor.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    item {
                        TacticalCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Vibration, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Vibration Seismograph", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = String.format(Locale.US, "Peak %.2f G", peakGForce),
                                    color = EmeraldShield
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = String.format(Locale.US, "Live Vibration Delta: %.3f G", gForceNet),
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                            ) {
                                if (accelHistory.size > 1) {
                                    val path = Path()
                                    val stepX = size.width / (accelHistory.size - 1).coerceAtLeast(1)
                                    accelHistory.forEachIndexed { index, v ->
                                        val x = index * stepX
                                        val norm = (v / 1.5f).coerceIn(0f, 1f)
                                        val y = size.height - (norm * size.height * 0.9f) - 4.dp.toPx()
                                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, color = ElectricCyan, style = Stroke(width = 2.5.dp.toPx()))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun cardinalDir(deg: Float): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return dirs[idx]
}

private fun lightEnvLabel(lux: Float): String = when {
    lux < 15f -> "Dark Room"
    lux < 150f -> "Dim Indoor"
    lux < 500f -> "Office Light"
    lux < 5000f -> "Overcast Day"
    else -> "Bright Sunlight"
}
