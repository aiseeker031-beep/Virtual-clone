package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ClonedContainerEntity
import com.example.data.InstalledAppInfo
import com.example.data.KnownAppCatalog
import com.example.data.WebRtcMode
import com.example.ui.components.AppDrawableIcon
import com.example.vpn.TunnelStatus
import com.example.vpn.VpnRuntimeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirtualSpaceScreen(
    containers: List<ClonedContainerEntity>,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    vpnRuntime: VpnRuntimeState,
    needsVpnConsentPrompt: Boolean,
    onRequestOsVpn: () -> Unit,
    onNavigateToVpn: () -> Unit,
    onLaunchContainer: (ClonedContainerEntity) -> Unit,
    onEditContainer: (ClonedContainerEntity) -> Unit,
    onRandomizeContainer: (ClonedContainerEntity) -> Unit,
    onCloneInstalledApp: (InstalledAppInfo, String?, String?) -> Unit,
    onCloneQuickWebApp: (String, String, String) -> Unit,
    onPurgeSessions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAppPicker by remember { mutableStateOf(false) }
    val visibleContainers = remember(containers) { containers.filter { !it.isHiddenInVault } }
    val hiddenCount = containers.size - visibleContainers.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            item {
                VirtualSpaceHeroBanner(
                    cloneCount = visibleContainers.size,
                    hiddenCount = hiddenCount,
                    vpnRuntime = vpnRuntime,
                    needsVpnConsentPrompt = needsVpnConsentPrompt,
                    onRequestOsVpn = onRequestOsVpn,
                    onNavigateToVpn = onNavigateToVpn,
                    onPurgeSessions = onPurgeSessions
                )
            }

            // Quick Multi-Account Clone Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Instant Isolated Clones",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${installedApps.size} apps detected",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KnownAppCatalog.QUICK_WEB_APPS.forEach { (name, url, pkg) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCloneQuickWebApp(name, url, pkg) }
                                    .testTag("quick_clone_${name.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section Title for Cloned Containers
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Isolated Containers",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = { showAppPicker = true },
                        modifier = Modifier.testTag("open_app_cloner_button")
                    ) {
                        Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Installed Apps")
                    }
                }
            }

            if (visibleContainers.isEmpty()) {
                item {
                    EmptySpaceCard(onOpenPicker = { showAppPicker = true })
                }
            } else {
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 560.dp
                        if (isWide) {
                            val rows = visibleContainers.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { container ->
                                            ContainerCard(
                                                container = container,
                                                context = context,
                                                onLaunch = { onLaunchContainer(container) },
                                                onEdit = { onEditContainer(container) },
                                                onRandomize = { onRandomizeContainer(container) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                visibleContainers.forEach { container ->
                                    ContainerCard(
                                        container = container,
                                        context = context,
                                        onLaunch = { onLaunchContainer(container) },
                                        onEdit = { onEditContainer(container) },
                                        onRandomize = { onRandomizeContainer(container) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAppPicker = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_clone_app")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Clone installed app")
                Text("Clone App", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showAppPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAppPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            InstalledAppPickerSheet(
                installedApps = installedApps,
                isLoading = isLoadingApps,
                onCloneApp = { app, alias, url ->
                    onCloneInstalledApp(app, alias, url)
                    showAppPicker = false
                }
            )
        }
    }
}

@Composable
private fun VirtualSpaceHeroBanner(
    cloneCount: Int,
    hiddenCount: Int,
    vpnRuntime: VpnRuntimeState,
    needsVpnConsentPrompt: Boolean,
    onRequestOsVpn: () -> Unit,
    onNavigateToVpn: () -> Unit,
    onPurgeSessions: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_hero_1798243702438)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_vault_hero_1798243702438,
                contentDescription = "PhantomSpace isolated virtual environment banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC070A0F),
                                Color(0xE80A0F18)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "PHANTOMSPACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Virtual Parallel Engine",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFF8FAFC)
                        )
                    }

                    // Active VPN Pill
                    val isTunnelOn = vpnRuntime.status == TunnelStatus.CONNECTED ||
                        vpnRuntime.status == TunnelStatus.IN_APP_SHIELD
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isTunnelOn) Color(0x3300E5A3) else Color(0x33FB7185),
                        border = BorderStroke(
                            1.dp,
                            if (isTunnelOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onNavigateToVpn() }
                            .testTag("hero_vpn_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isTunnelOn) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error
                                    )
                            )
                            Text(
                                text = if (vpnRuntime.activePingMs > 0) {
                                    "${vpnRuntime.activeCountryCode} · ${vpnRuntime.activePingMs}ms"
                                } else {
                                    "${vpnRuntime.activeCountryCode} · ON"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC)
                            )
                        }
                    }
                }

                // Bottom metrics & action bar
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricChip(
                            label = "CLONES",
                            value = "$cloneCount Active",
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricChip(
                            label = "SPOOF ENGINE",
                            value = "UA·RTC·CNV·AUD",
                            modifier = Modifier.weight(1.35f)
                        )
                        HeroMetricChip(
                            label = "VAULT",
                            value = "$hiddenCount Hidden",
                            modifier = Modifier.weight(0.95f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (needsVpnConsentPrompt && !vpnRuntime.isOsVpnActive) {
                            Button(
                                onClick = onRequestOsVpn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_enable_os_vpn_button")
                            ) {
                                Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enable OS VPN", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedButton(
                            onClick = onPurgeSessions,
                            border = BorderStroke(1.dp, Color(0x6638BDF8)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE0F2FE)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_purge_sessions_button")
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Purge RAM", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x99121A26),
        border = BorderStroke(1.dp, Color(0x3394A3B8)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF8FAFC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ContainerCard(
    container: ClonedContainerEntity,
    context: Context,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onRandomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(container.accentHex)
    val appIcon = remember(container.packageName) {
        runCatching { context.packageManager.getApplicationIcon(container.packageName) }.getOrNull()
    }
    val rtcLabel = runCatching { WebRtcMode.valueOf(container.webRtcMode).label }.getOrDefault("Block All")

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onLaunch() }
            .testTag("container_card_${container.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    AppDrawableIcon(
                        drawable = appIcon,
                        fallbackLabel = container.appName,
                        accentColor = accent,
                        size = 48.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${container.cloneIndex}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF061018)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = container.aliasName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = container.userAgentPreset,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onRandomize,
                    modifier = Modifier.testTag("container_shuffle_${container.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Randomize fingerprint seeds",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("container_tune_${container.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Configure fingerprint",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Anti-Ban Fingerprint Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FingerprintTag("RTC: $rtcLabel", MaterialTheme.colorScheme.primary)
                if (container.canvasNoiseEnabled) {
                    FingerprintTag("Canvas #${container.canvasSeed.take(5)}", MaterialTheme.colorScheme.secondary)
                }
                if (container.audioNoiseEnabled) {
                    FingerprintTag("Audio #${container.audioSeed.take(5)}", MaterialTheme.colorScheme.tertiary)
                }
            }

            // Launch Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = container.launchUrl.removePrefix("https://").removePrefix("http://"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onLaunch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.16f),
                        contentColor = accent
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("container_launch_${container.id}")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Launch", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FingerprintTag(text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptySpaceCard(onOpenPicker: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Your Virtual Space is Ready",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Clone any installed app or web service into a sandboxed container with unique User-Agent, WebRTC, Canvas, and Audio fingerprints.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenPicker,
                modifier = Modifier.testTag("empty_clone_cta")
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Select App to Clone")
            }
        }
    }
}

@Composable
private fun InstalledAppPickerSheet(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    onCloneApp: (InstalledAppInfo, String?, String?) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedForCustomize by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var customAlias by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }

    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (selectedForCustomize == null) "Clone Installed Application" else "Configure New Clone",
            style = MaterialTheme.typography.titleLarge
        )

        if (selectedForCustomize != null) {
            val target = selectedForCustomize!!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppDrawableIcon(
                    drawable = target.icon,
                    fallbackLabel = target.appName,
                    accentColor = MaterialTheme.colorScheme.primary,
                    size = 48.dp
                )
                Column {
                    Text(target.appName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        target.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = customAlias,
                onValueChange = { customAlias = it },
                label = { Text("Account / Clone Label") },
                placeholder = { Text("e.g. ${target.appName} · Work") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customUrl,
                onValueChange = { customUrl = it },
                label = { Text("Isolated Container URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "A fresh unique User-Agent, WebRTC blocker, Canvas noise seed, and Audio seed will be generated automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { selectedForCustomize = null },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = { onCloneApp(target, customAlias.takeIf { it.isNotBlank() }, customUrl) },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("confirm_clone_app_button")
                ) {
                    Text("Create Clone")
                }
            }
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search installed apps...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("installed_app_search_input")
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (filtered.isEmpty()) {
                Text(
                    text = "No matching installed apps found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedForCustomize = app
                                    customAlias = ""
                                    customUrl = app.suggestedUrl
                                }
                                .testTag("installed_app_row_${app.packageName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppDrawableIcon(
                                    drawable = app.icon,
                                    fallbackLabel = app.appName,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    size = 42.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Clone",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
