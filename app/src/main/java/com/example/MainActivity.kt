package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.navigation.AppSecurityRoute
import com.example.core.navigation.AutomationRoute
import com.example.core.navigation.BackupRestoreRoute
import com.example.core.navigation.BatteryRoute
import com.example.core.navigation.CallShieldRoute
import com.example.core.navigation.CyberToolsRoute
import com.example.core.navigation.DeviceInfoRoute
import com.example.core.navigation.EmergencyRoute
import com.example.core.navigation.HomeRoute
import com.example.core.navigation.NetworkRoute
import com.example.core.navigation.PhantomRoute
import com.example.core.navigation.PrivacyGuardRoute
import com.example.core.navigation.ProtectRoute
import com.example.core.navigation.SensorLabRoute
import com.example.core.navigation.SettingsRoute
import com.example.core.navigation.StorageRoute
import com.example.core.navigation.SurvivalToolkitRoute
import com.example.core.navigation.ToolsRoute
import com.example.core.navigation.UsageRoute
import com.example.core.navigation.VaultRoute
import com.example.features.PhantomViewModel
import com.example.features.applock.AppSecurityScreen
import com.example.features.backup.BackupRestoreScreen
import com.example.features.callshield.CallShieldScreen
import com.example.features.dashboard.DashboardScreen
import com.example.features.emergency.EmergencyScreen
import com.example.features.emergency.FakeIncomingCallOverlay
import com.example.features.focus.AutomationScreen
import com.example.features.privacy.PrivacyGuardScreen
import com.example.features.protect.ProtectHubScreen
import com.example.features.settings.SettingsScreen
import com.example.features.tools.BatteryScreen
import com.example.features.tools.CyberToolsScreen
import com.example.features.tools.DeviceInfoScreen
import com.example.features.tools.NetworkScreen
import com.example.features.tools.SensorLabScreen
import com.example.features.tools.StorageScreen
import com.example.features.tools.SurvivalToolkitScreen
import com.example.features.tools.ToolsHubScreen
import com.example.features.tools.UsageScreen
import com.example.features.vault.VaultScreen
import com.example.ui.components.PhantomSplashScreen
import com.example.ui.theme.PhantomTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PhantomViewModel = viewModel()
            val settings by viewModel.appSettings.collectAsStateWithLifecycle()
            val fakeCall by viewModel.fakeCallState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            // Security Rule: Auto-Lock Vault when app moves to background
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                viewModel.onAppMovedToBackground()
            }

            PhantomTheme(themeMode = settings.theme) {
                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(420)) togetherWith fadeOut(animationSpec = tween(420))
                    },
                    label = "splashToApp"
                ) { isSplash ->
                    if (isSplash) {
                        PhantomSplashScreen(onFinished = { showSplash = false })
                    } else {
                        PhantomRootShell(viewModel = viewModel)
                    }
                }

                fakeCall?.let { (callerName, callerNumber) ->
                    FakeIncomingCallOverlay(
                        callerName = callerName,
                        callerNumber = callerNumber,
                        onDismiss = { viewModel.dismissFakeIncomingCall() }
                    )
                }
            }
        }
    }
}

private data class TopLevelDestination(
    val route: PhantomRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(ProtectRoute, "Protect", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_protect"),
    TopLevelDestination(AutomationRoute, "Auto", Icons.Filled.Alarm, Icons.Outlined.Alarm, "nav_automation"),
    TopLevelDestination(ToolsRoute, "Tools", Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
    TopLevelDestination(SettingsRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
private fun PhantomRootShell(viewModel: PhantomViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val isTopLevel = currentDest?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<ProtectRoute>() ||
            dest.hasRoute<AutomationRoute>() ||
            dest.hasRoute<ToolsRoute>() ||
            dest.hasRoute<SettingsRoute>()
    } ?: true

    fun navigateTopLevel(route: PhantomRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail && isTopLevel) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && isTopLevel) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        fadeIn(animationSpec = tween(220)) + slideInHorizontally(
                            animationSpec = tween(220),
                            initialOffsetX = { it / 12 }
                        )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(220))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(180)) + slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { it / 12 }
                        )
                    }
                ) {
                    composable<HomeRoute> {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { route ->
                                if (route is AutomationRoute || route is ProtectRoute || route is ToolsRoute || route is SettingsRoute) {
                                    navigateTopLevel(route)
                                } else {
                                    navController.navigate(route)
                                }
                            }
                        )
                    }
                    composable<ProtectRoute> {
                        ProtectHubScreen(
                            viewModel = viewModel,
                            onNavigate = { navController.navigate(it) }
                        )
                    }
                    composable<AutomationRoute> {
                        AutomationScreen(viewModel = viewModel)
                    }
                    composable<ToolsRoute> {
                        ToolsHubScreen(
                            viewModel = viewModel,
                            onNavigate = { navController.navigate(it) }
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            viewModel = viewModel,
                            onNavigate = { navController.navigate(it) }
                        )
                    }
                    composable<CallShieldRoute> {
                        CallShieldScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<AppSecurityRoute> {
                        AppSecurityScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<VaultRoute> {
                        VaultScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<PrivacyGuardRoute> {
                        PrivacyGuardScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<BatteryRoute> {
                        BatteryScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<StorageRoute> {
                        StorageScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NetworkRoute> {
                        NetworkScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<UsageRoute> {
                        UsageScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<DeviceInfoRoute> {
                        DeviceInfoScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<EmergencyRoute> {
                        EmergencyScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<BackupRestoreRoute> {
                        BackupRestoreScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SensorLabRoute> {
                        SensorLabScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SurvivalToolkitRoute> {
                        SurvivalToolkitScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<CyberToolsRoute> {
                        CyberToolsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
