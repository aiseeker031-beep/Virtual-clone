package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClonedContainerEntity
import com.example.data.FingerprintProfile
import com.example.ui.FingerprintAuditResult
import com.example.ui.components.StealthWebController
import com.example.ui.components.StealthWebView
import com.example.vpn.VpnRuntimeState

@Composable
fun ContainerSandboxOverlay(
    container: ClonedContainerEntity,
    profile: FingerprintProfile,
    vpnRuntime: VpnRuntimeState,
    onClose: (currentUrl: String?) -> Unit,
    onEditProfile: () -> Unit,
    onRandomizeProfile: () -> Unit,
    onTrackerBlocked: () -> Unit
) {
    val controller = remember(container.id) { StealthWebController() }
    var currentUrl by remember(container.id) { mutableStateOf(container.launchUrl) }
    var progress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var auditResult by remember { mutableStateOf<FingerprintAuditResult?>(null) }

    BackHandler {
        if (!controller.goBack()) {
            onClose(currentUrl)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Isolated Container Top HUD
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (!controller.goBack()) onClose(currentUrl)
                        },
                        modifier = Modifier.testTag("sandbox_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back or exit container"
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(container.accentHex))
                    )
                    Spacer(Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = container.aliasName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "VPN ${vpnRuntime.activeCountryCode} · ${profile.userAgentPreset.substringBefore(" (")} · #${container.canvasSeed.take(5)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            controller.runLiveAudit(profile) { auditResult = it }
                        },
                        modifier = Modifier.testTag("sandbox_audit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Inspect live container fingerprint",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            onRandomizeProfile()
                            controller.reload()
                        },
                        modifier = Modifier.testTag("sandbox_randomize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Rotate container fingerprint",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    IconButton(
                        onClick = onEditProfile,
                        modifier = Modifier.testTag("sandbox_tune_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configure container fingerprint"
                        )
                    }

                    IconButton(
                        onClick = { onClose(currentUrl) },
                        modifier = Modifier.testTag("sandbox_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Save and exit container",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Micro status strip showing isolated protections
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SandboxPill("ISOLATED STORAGE")
                    SandboxPill("RTC: ${profile.webRtcMode.label.uppercase()}")
                    if (profile.canvasNoiseEnabled) SandboxPill("CANVAS")
                    if (profile.audioNoiseEnabled) SandboxPill("AUDIO")
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { controller.reload() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reload container",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = Color(container.accentHex)
            )
        } else {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Isolated WebView Engine
        StealthWebView(
            initialUrl = container.launchUrl,
            profile = profile,
            controller = controller,
            isAnonymousMode = false,
            onUrlChanged = { currentUrl = it },
            onTitleChanged = {},
            onProgressChanged = { progress = it },
            onNavigationStateChanged = { back, _ -> canGoBack = back },
            onTrackerBlocked = onTrackerBlocked,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }

    if (auditResult != null) {
        val res = auditResult!!
        AlertDialog(
            onDismissRequest = { auditResult = null },
            title = { Text("Container Fingerprint Audit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = container.aliasName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Canvas Hash: ${res.canvasHash}", style = MaterialTheme.typography.labelMedium)
                    Text("Audio Hash: ${res.audioHash}", style = MaterialTheme.typography.labelMedium)
                    Text("WebRTC: ${res.webrtcStatus}", style = MaterialTheme.typography.labelMedium)
                    Text("Timezone: ${res.timezone}", style = MaterialTheme.typography.labelMedium)
                    Text("Hardware: ${res.platform} (${res.cores}c / ${res.memoryGb}GB)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = res.userAgent,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { auditResult = null }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun SandboxPill(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
