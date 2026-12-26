package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VaultSettingsState
import com.example.data.VpnServerEntity
import com.example.vpn.TunnelStatus
import com.example.vpn.VpnRuntimeState
import kotlinx.coroutines.delay

@Composable
fun VpnTunnelScreen(
    servers: List<VpnServerEntity>,
    vpnRuntime: VpnRuntimeState,
    settings: VaultSettingsState,
    isPinging: Boolean,
    onToggleConnection: () -> Unit,
    onSetAlwaysOn: (Boolean) -> Unit,
    onSelectServer: (VpnServerEntity) -> Unit,
    onPingAll: () -> Unit,
    onAutoFastest: () -> Unit,
    onAddCustomServer: (
        name: String,
        country: String,
        countryCode: String,
        host: String,
        port: String,
        dnsIp: String,
        protocol: String
    ) -> Unit,
    onDeleteCustomServer: (String) -> Unit,
    onActivateOsTunnel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddServerDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    val isProtected = vpnRuntime.status == TunnelStatus.CONNECTED ||
        vpnRuntime.status == TunnelStatus.IN_APP_SHIELD

    LaunchedEffect(vpnRuntime.status, vpnRuntime.connectedSinceMs) {
        while (isProtected) {
            elapsedSeconds = ((System.currentTimeMillis() - vpnRuntime.connectedSinceMs) / 1000L).coerceAtLeast(0L)
            delay(1000)
        }
        if (!isProtected) elapsedSeconds = 0L
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // VPN Hero Tunnel Status Card
        item {
            VpnHeroCard(
                vpnRuntime = vpnRuntime,
                settings = settings,
                elapsedSeconds = elapsedSeconds,
                onToggleConnection = onToggleConnection,
                onSetAlwaysOn = onSetAlwaysOn,
                onActivateOsTunnel = onActivateOsTunnel
            )
        }

        // Ping Benchmark & Custom Server Toolbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPingAll,
                    enabled = !isPinging,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vpn_ping_all_button")
                ) {
                    if (isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Ping All", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onAutoFastest,
                    enabled = !isPinging,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vpn_fastest_button")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fastest", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = { showAddServerDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vpn_add_custom_server_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Global Tunnel Nodes",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Sorted by live ping",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(servers, key = { it.id }) { server ->
            VpnServerRow(
                server = server,
                onSelect = { onSelectServer(server) },
                onDelete = if (server.isCustom) {
                    { onDeleteCustomServer(server.id) }
                } else null
            )
        }
    }

    if (showAddServerDialog) {
        AddCustomServerDialog(
            onDismiss = { showAddServerDialog = false },
            onSave = { name, country, code, host, port, dns, proto ->
                onAddCustomServer(name, country, code, host, port, dns, proto)
                showAddServerDialog = false
            }
        )
    }
}

@Composable
private fun VpnHeroCard(
    vpnRuntime: VpnRuntimeState,
    settings: VaultSettingsState,
    elapsedSeconds: Long,
    onToggleConnection: () -> Unit,
    onSetAlwaysOn: (Boolean) -> Unit,
    onActivateOsTunnel: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vpn_tunnel_banner_1798243722691)
    } else {
        null
    }

    val isConnected = vpnRuntime.status == TunnelStatus.CONNECTED ||
        vpnRuntime.status == TunnelStatus.IN_APP_SHIELD
    val accent = when (vpnRuntime.status) {
        TunnelStatus.CONNECTED -> MaterialTheme.colorScheme.primary
        TunnelStatus.IN_APP_SHIELD -> MaterialTheme.colorScheme.secondary
        TunnelStatus.CONNECTING -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_vpn_tunnel_banner_1798243722691,
                contentDescription = "Encrypted VPN network globe",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBB070A0F),
                                Color(0xF00B111C)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (vpnRuntime.status) {
                                TunnelStatus.CONNECTED -> "OS VPN TUNNEL ACTIVE"
                                TunnelStatus.IN_APP_SHIELD -> "ALWAYS-ON STEALTH SHIELD"
                                TunnelStatus.CONNECTING -> "ESTABLISHING TUNNEL..."
                                else -> "TUNNEL PAUSED"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Text(
                            text = vpnRuntime.activeServerName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${vpnRuntime.activeProtocol} · Exit ${vpnRuntime.activeExitIp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    // Power Ring Toggle
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.2f),
                        border = BorderStroke(2.dp, accent),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable { onToggleConnection() }
                            .testTag("vpn_power_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = if (isConnected) "Pause VPN tunnel" else "Connect VPN tunnel",
                                tint = accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // Live Telemetry Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VpnTelemetryPill(
                        label = "PING",
                        value = if (vpnRuntime.activePingMs > 0) "${vpnRuntime.activePingMs} ms" else "Testing",
                        modifier = Modifier.weight(1f)
                    )
                    VpnTelemetryPill(
                        label = "DNS",
                        value = vpnRuntime.activeDnsIp,
                        modifier = Modifier.weight(1.1f)
                    )
                    VpnTelemetryPill(
                        label = "UPTIME",
                        value = formatUptime(elapsedSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!vpnRuntime.isOsVpnActive && isConnected) {
                    Button(
                        onClick = onActivateOsTunnel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vpn_activate_os_tun_button")
                    ) {
                        Icon(Icons.Default.VpnLock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Elevate to Android OS VPN Interface")
                    }
                }

                // Always-On Default Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xAA121A26),
                    border = BorderStroke(1.dp, Color(0x3394A3B8))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Always-On Tunnel (Default)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFF8FAFC)
                            )
                            Text(
                                text = "Auto-connects whenever PhantomSpace launches",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Switch(
                            checked = settings.vpnAlwaysOn,
                            onCheckedChange = onSetAlwaysOn,
                            modifier = Modifier.testTag("vpn_always_on_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VpnTelemetryPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xAA101722),
        border = BorderStroke(1.dp, Color(0x3394A3B8)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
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
private fun VpnServerRow(
    server: VpnServerEntity,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val pingColor = when {
        server.lastPingMs in 1..65 -> MaterialTheme.colorScheme.primary
        server.lastPingMs in 66..150 -> MaterialTheme.colorScheme.tertiary
        server.lastPingMs > 150 || server.lastPingMs == -2 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val pingText = when {
        server.lastPingMs > 0 -> "${server.lastPingMs} ms"
        server.lastPingMs == -2 -> "Timeout"
        else -> "···"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (server.isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (server.isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("vpn_server_row_${server.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = server.countryCode,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (server.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = server.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (server.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "CUSTOM",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${server.country} · ${server.protocol} · ${server.host}:${server.port}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            // Signal Bars + Ping ms
            Column(horizontalAlignment = Alignment.End) {
                SignalBars(pingMs = server.lastPingMs, activeColor = pingColor)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = pingColor
                )
            }

            if (server.isSelected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected server",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete custom server",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SignalBars(pingMs: Int, activeColor: Color) {
    val activeBars = when {
        pingMs in 1..45 -> 4
        pingMs in 46..95 -> 3
        pingMs in 96..180 -> 2
        pingMs > 180 -> 1
        else -> 0
    }
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(5.dp, 8.dp, 11.dp, 14.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (idx < activeBars) activeColor
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun AddCustomServerDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        country: String,
        countryCode: String,
        host: String,
        port: String,
        dnsIp: String,
        protocol: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("US") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("443") }
    var dnsIp by remember { mutableStateOf("1.1.1.1") }
    var protocol by remember { mutableStateOf("WireGuard-Custom") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom VPN / Tunnel Server") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Server Label") },
                    placeholder = { Text("e.g. Private Frankfurt Node") },
                    singleLine = true,
                    modifier = Modifier.testTag("custom_server_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Location") },
                        placeholder = { Text("Germany") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                    OutlinedTextField(
                        value = countryCode,
                        onValueChange = { countryCode = it.take(2).uppercase() },
                        label = { Text("Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host / IP") },
                        placeholder = { Text("1.1.1.1 or vpn.host") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.6f)
                            .testTag("custom_server_host_input")
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = dnsIp,
                    onValueChange = { dnsIp = it },
                    label = { Text("Tunnel DNS IPv4") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = protocol,
                    onValueChange = { protocol = it },
                    label = { Text("Protocol") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, country, countryCode, host, port, dnsIp, protocol) },
                enabled = host.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_custom_server_button")
            ) {
                Text("Ping & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatUptime(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return "%02d:%02d:%02d".format(hrs, mins, secs)
}
