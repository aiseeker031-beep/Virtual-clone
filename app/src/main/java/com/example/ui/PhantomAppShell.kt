package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AnonymousBrowserScreen
import com.example.ui.screens.ContainerEditorSheet
import com.example.ui.screens.ContainerSandboxOverlay
import com.example.ui.screens.PrivacyVaultScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.screens.VirtualSpaceScreen
import com.example.ui.screens.VpnTunnelScreen

private const val ROUTE_SPACE = "virtual_space"
private const val ROUTE_VPN = "vpn_tunnel"
private const val ROUTE_BROWSER = "anonymous_browser"
private const val ROUTE_VAULT = "privacy_vault"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(ROUTE_SPACE, "Space", Icons.Filled.Apps, Icons.Outlined.Apps),
    NavDestination(ROUTE_VPN, "VPN", Icons.Filled.VpnKey, Icons.Outlined.VpnKey),
    NavDestination(ROUTE_BROWSER, "Stealth", Icons.Filled.Language, Icons.Outlined.Language),
    NavDestination(ROUTE_VAULT, "Vault", Icons.Filled.Lock, Icons.Outlined.Lock)
)

@Composable
fun PhantomAppShell(viewModel: PhantomViewModel) {
    val containers by viewModel.containers.collectAsStateWithLifecycle()
    val vpnServers by viewModel.vpnServers.collectAsStateWithLifecycle()
    val vpnRuntime by viewModel.vpnRuntime.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val isPingingServers by viewModel.isPingingServers.collectAsStateWithLifecycle()
    val activeContainer by viewModel.activeContainer.collectAsStateWithLifecycle()
    val editingContainer by viewModel.editingContainer.collectAsStateWithLifecycle()
    val trackersBlocked by viewModel.trackersBlocked.collectAsStateWithLifecycle()
    val lastAudit by viewModel.lastAudit.collectAsStateWithLifecycle()
    val needsVpnConsentPrompt by viewModel.needsVpnConsentPrompt.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_SPACE

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onVpnPermissionResult(result.resultCode == Activity.RESULT_OK)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Tunnel notification is optional; VPN runs gracefully either way */ }

    fun launchVpnConsent(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vpnPermissionLauncher.launch(intent)
    }

    fun requestOsVpnElevation() {
        val intent = viewModel.prepareVpnIntent()
        if (intent != null) {
            launchVpnConsent(intent)
        } else {
            viewModel.onVpnPermissionResult(true)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    if (settings.hasVaultPin && !isVaultUnlocked) {
        VaultLockScreen(onUnlockAttempt = { pin, callback -> viewModel.unlockVault(pin, callback) })
        return
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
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
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_rail_${dest.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_SPACE,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_SPACE) {
                            VirtualSpaceScreen(
                                containers = containers,
                                installedApps = installedApps,
                                isLoadingApps = isLoadingApps,
                                vpnRuntime = vpnRuntime,
                                needsVpnConsentPrompt = needsVpnConsentPrompt,
                                onRequestOsVpn = { requestOsVpnElevation() },
                                onNavigateToVpn = { navigateTab(ROUTE_VPN) },
                                onLaunchContainer = { viewModel.openContainerSandbox(it) },
                                onEditContainer = { viewModel.openContainerEditor(it) },
                                onRandomizeContainer = { viewModel.randomizeContainerFingerprint(it) },
                                onCloneInstalledApp = { app, alias, url ->
                                    viewModel.cloneInstalledApp(app, alias, url)
                                },
                                onCloneQuickWebApp = { name, url, pkg ->
                                    viewModel.cloneQuickWebApp(name, url, pkg)
                                },
                                onPurgeSessions = { viewModel.purgeAllVolatileSessions() }
                            )
                        }

                        composable(ROUTE_VPN) {
                            VpnTunnelScreen(
                                servers = vpnServers,
                                vpnRuntime = vpnRuntime,
                                settings = settings,
                                isPinging = isPingingServers,
                                onToggleConnection = {
                                    viewModel.toggleVpnConnection { intent -> launchVpnConsent(intent) }
                                },
                                onSetAlwaysOn = { enabled ->
                                    viewModel.setAlwaysOnDefault(enabled) { intent -> launchVpnConsent(intent) }
                                },
                                onSelectServer = { server ->
                                    viewModel.selectVpnServer(server) { intent -> launchVpnConsent(intent) }
                                },
                                onPingAll = { viewModel.pingAllServers(autoSelectFastest = false) },
                                onAutoFastest = {
                                    viewModel.pingAllServers(autoSelectFastest = true) { intent ->
                                        launchVpnConsent(intent)
                                    }
                                },
                                onAddCustomServer = { name, country, code, host, port, dns, proto ->
                                    viewModel.addCustomServer(name, country, code, host, port, dns, proto)
                                },
                                onDeleteCustomServer = { viewModel.deleteCustomServer(it) },
                                onActivateOsTunnel = { requestOsVpnElevation() }
                            )
                        }

                        composable(ROUTE_BROWSER) {
                            val browserProfile = remember(settings, vpnRuntime.activeTimezone, vpnRuntime.activeExitIp) {
                                viewModel.activeProfileForBrowser()
                            }
                            AnonymousBrowserScreen(
                                profile = browserProfile,
                                settings = settings,
                                vpnRuntime = vpnRuntime,
                                trackersBlocked = trackersBlocked,
                                lastAudit = lastAudit,
                                onTrackerBlocked = { viewModel.incrementTrackersBlocked() },
                                onRotateSeeds = { viewModel.rotateBrowserSeeds() },
                                onBurnSession = { viewModel.burnAnonymousBrowserSession() },
                                onUpdateFingerprint = { uaPreset, customUa, rtc, canvasOn, cSeed, audioOn, aSeed, cores, mem ->
                                    viewModel.updateBrowserFingerprint(
                                        uaPreset, customUa, rtc, canvasOn, cSeed, audioOn, aSeed, cores, mem
                                    )
                                },
                                onAuditResult = { viewModel.updateAuditResult(it) }
                            )
                        }

                        composable(ROUTE_VAULT) {
                            val hiddenContainers = remember(containers) {
                                containers.filter { it.isHiddenInVault }
                            }
                            PrivacyVaultScreen(
                                settings = settings,
                                hiddenContainers = hiddenContainers,
                                onSetPin = { viewModel.setVaultPin(it) },
                                onClearPin = { viewModel.clearVaultPin() },
                                onLockNow = { viewModel.lockVaultNow() },
                                onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                                onToggleAutoTimezone = { viewModel.setAutoMatchTimezone(it) },
                                onToggleTrackerBlocker = { viewModel.setBlockTrackersGlobally(it) },
                                onLaunchContainer = { viewModel.openContainerSandbox(it) },
                                onEditContainer = { viewModel.openContainerEditor(it) }
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Isolated Container Sandbox Overlay
        val runningContainer = activeContainer
        if (runningContainer != null) {
            val profile = remember(runningContainer, vpnRuntime.activeTimezone, vpnRuntime.activeExitIp) {
                viewModel.activeProfileForContainer(runningContainer)
            }
            ContainerSandboxOverlay(
                container = runningContainer,
                profile = profile,
                vpnRuntime = vpnRuntime,
                onClose = { url -> viewModel.closeContainerSandbox(url) },
                onEditProfile = { viewModel.openContainerEditor(runningContainer) },
                onRandomizeProfile = { viewModel.randomizeContainerFingerprint(runningContainer) },
                onTrackerBlocked = { viewModel.incrementTrackersBlocked() }
            )
        }

        // Container Fingerprint Editor Sheet
        val editing = editingContainer
        if (editing != null) {
            ContainerEditorSheet(
                container = editing,
                onDismiss = { viewModel.closeContainerEditor() },
                onSave = { viewModel.saveContainer(it) },
                onDelete = { viewModel.deleteContainer(it) }
            )
        }
    }
}
