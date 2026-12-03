package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PhantomDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = CobaltPulse,
    onSecondary = FrostWhite,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = FrostWhite,
    tertiary = EmeraldShield,
    onTertiary = OnElectricCyan,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldShield,
    error = CrimsonThreat,
    onError = FrostWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonThreat,
    background = ObsidianBg,
    onBackground = FrostWhite,
    surface = ArmorSurface,
    onSurface = FrostWhite,
    surfaceVariant = TacticalCard,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLow = ArmorSurface,
    surfaceContainer = TacticalCard,
    surfaceContainerHigh = ElevatedSlate,
    outline = BorderSteel,
    outlineVariant = BorderSteel
)

private val PhantomLightColorScheme = lightColorScheme(
    primary = LightPrimaryCyan,
    onPrimary = LightSurface,
    primaryContainer = LightCard,
    onPrimaryContainer = LightPrimaryCyan,
    secondary = CobaltPulse,
    onSecondary = LightSurface,
    tertiary = EmeraldShield,
    onTertiary = LightSurface,
    error = CrimsonThreat,
    onError = LightSurface,
    background = LightCanvas,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightMuted,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightBorder,
    outline = LightBorder,
    outlineVariant = LightBorder
)

val PhantomShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PhantomTheme(
    themeMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) PhantomDarkColorScheme else PhantomLightColorScheme,
        typography = PhantomTypography,
        shapes = PhantomShapes,
        content = content
    )
}
