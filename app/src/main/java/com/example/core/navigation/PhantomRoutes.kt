package com.example.core.navigation

import kotlinx.serialization.Serializable

sealed interface PhantomRoute

@Serializable
data object HomeRoute : PhantomRoute

@Serializable
data object ProtectRoute : PhantomRoute

@Serializable
data object AutomationRoute : PhantomRoute

@Serializable
data object ToolsRoute : PhantomRoute

@Serializable
data object SettingsRoute : PhantomRoute

// Dedicated feature sub-routes
@Serializable
data object CallShieldRoute : PhantomRoute

@Serializable
data object AppSecurityRoute : PhantomRoute

@Serializable
data object VaultRoute : PhantomRoute

@Serializable
data object PrivacyGuardRoute : PhantomRoute

@Serializable
data object BatteryRoute : PhantomRoute

@Serializable
data object StorageRoute : PhantomRoute

@Serializable
data object NetworkRoute : PhantomRoute

@Serializable
data object UsageRoute : PhantomRoute

@Serializable
data object DeviceInfoRoute : PhantomRoute

@Serializable
data object EmergencyRoute : PhantomRoute

@Serializable
data object BackupRestoreRoute : PhantomRoute

// Advanced Tool Suites
@Serializable
data object SensorLabRoute : PhantomRoute

@Serializable
data object SurvivalToolkitRoute : PhantomRoute

@Serializable
data object CyberToolsRoute : PhantomRoute
