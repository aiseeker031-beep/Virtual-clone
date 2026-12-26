package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClonedContainerEntity
import com.example.data.FingerprintEngine
import com.example.data.WebRtcMode

private val TIMEZONE_OPTIONS = listOf(
    "AUTO_VPN" to "Auto (VPN)",
    "UTC" to "UTC",
    "America/New_York" to "New York",
    "Europe/Berlin" to "Berlin",
    "Asia/Tokyo" to "Tokyo",
    "Asia/Singapore" to "Singapore"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContainerEditorSheet(
    container: ClonedContainerEntity,
    onDismiss: () -> Unit,
    onSave: (ClonedContainerEntity) -> Unit,
    onDelete: (ClonedContainerEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var aliasName by remember(container.id) { mutableStateOf(container.aliasName) }
    var launchUrl by remember(container.id) { mutableStateOf(container.launchUrl) }
    var uaPreset by remember(container.id) { mutableStateOf(container.userAgentPreset) }
    var customUa by remember(container.id) { mutableStateOf(container.customUserAgent) }
    var webRtcMode by remember(container.id) {
        mutableStateOf(runCatching { WebRtcMode.valueOf(container.webRtcMode) }.getOrDefault(WebRtcMode.BLOCK_ALL))
    }
    var canvasEnabled by remember(container.id) { mutableStateOf(container.canvasNoiseEnabled) }
    var canvasSeed by remember(container.id) { mutableStateOf(container.canvasSeed) }
    var audioEnabled by remember(container.id) { mutableStateOf(container.audioNoiseEnabled) }
    var audioSeed by remember(container.id) { mutableStateOf(container.audioSeed) }
    var timezone by remember(container.id) { mutableStateOf(container.spoofTimezone) }
    var cores by remember(container.id) { mutableIntStateOf(container.spoofHardwareCores) }
    var memoryGb by remember(container.id) { mutableIntStateOf(container.spoofDeviceMemoryGb) }
    var screenRes by remember(container.id) { mutableStateOf(container.spoofScreenResolution) }
    var blockTrackers by remember(container.id) { mutableStateOf(container.blockTrackers) }
    var hiddenInVault by remember(container.id) { mutableStateOf(container.isHiddenInVault) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Container Fingerprint",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = container.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val random = FingerprintEngine.randomPreset()
                        uaPreset = random.label
                        customUa = random.userAgent
                        canvasSeed = FingerprintEngine.generateSeed()
                        audioSeed = FingerprintEngine.generateSeed()
                        cores = random.cores
                        memoryGb = random.memoryGb
                        screenRes = "${random.screenWidth}x${random.screenHeight}"
                    },
                    modifier = Modifier.testTag("editor_randomize_all_button")
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Randomize")
                }
            }

            OutlinedTextField(
                value = aliasName,
                onValueChange = { aliasName = it },
                label = { Text("Clone Alias Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_alias_input")
            )

            OutlinedTextField(
                value = launchUrl,
                onValueChange = { launchUrl = it },
                label = { Text("Isolated Sandbox URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_url_input")
            )

            // User-Agent Presets
            Text("User-Agent Device Identity", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FingerprintEngine.USER_AGENT_PRESETS.forEach { preset ->
                    val selected = preset.label == uaPreset
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                uaPreset = preset.label
                                customUa = preset.userAgent
                                cores = preset.cores
                                memoryGb = preset.memoryGb
                                screenRes = "${preset.screenWidth}x${preset.screenHeight}"
                            }
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customUa,
                onValueChange = {
                    customUa = it
                    uaPreset = "Custom User-Agent"
                },
                label = { Text("Custom User-Agent String") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_ua_input")
            )

            // WebRTC Protection
            Text("WebRTC IP Leak Protection", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WebRtcMode.entries.forEach { mode ->
                    val selected = mode == webRtcMode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { webRtcMode = mode }
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // Canvas Fingerprint
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Canvas Fingerprint Noise", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Seed: #$canvasSeed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { canvasSeed = FingerprintEngine.generateSeed() }) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Regenerate Canvas seed")
                }
                Switch(checked = canvasEnabled, onCheckedChange = { canvasEnabled = it })
            }

            // Audio Fingerprint
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AudioContext Fingerprint Spoof", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Seed: #$audioSeed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = { audioSeed = FingerprintEngine.generateSeed() }) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Regenerate Audio seed")
                }
                Switch(checked = audioEnabled, onCheckedChange = { audioEnabled = it })
            }

            // Timezone spoofing
            Text("Container Timezone Alignment", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TIMEZONE_OPTIONS.forEach { (tzId, label) ->
                    val selected = timezone == tzId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { timezone = tzId }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Block Ad & Analytics Trackers", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Intercepts third-party fingerprinting scripts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = blockTrackers, onCheckedChange = { blockTrackers = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hide in Privacy Vault", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Move clone out of main Virtual Space dashboard",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = hiddenInVault, onCheckedChange = { hiddenInVault = it })
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onDelete(container) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("editor_delete_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }

                Button(
                    onClick = {
                        onSave(
                            container.copy(
                                aliasName = aliasName.trim().ifBlank { container.aliasName },
                                launchUrl = launchUrl.trim().ifBlank { container.launchUrl },
                                userAgentPreset = uaPreset,
                                customUserAgent = customUa.trim().ifBlank { FingerprintEngine.DEFAULT_ANDROID_UA },
                                webRtcMode = webRtcMode.name,
                                canvasNoiseEnabled = canvasEnabled,
                                canvasSeed = canvasSeed,
                                audioNoiseEnabled = audioEnabled,
                                audioSeed = audioSeed,
                                spoofTimezone = timezone,
                                spoofHardwareCores = cores,
                                spoofDeviceMemoryGb = memoryGb,
                                spoofScreenResolution = screenRes,
                                blockTrackers = blockTrackers,
                                isHiddenInVault = hiddenInVault
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_save_button")
                ) {
                    Text("Save Isolated Profile")
                }
            }
        }
    }
}
