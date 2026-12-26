package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FingerprintEngine
import com.example.data.FingerprintProfile
import com.example.data.PhantomRepository
import com.example.data.VaultSettingsState
import com.example.data.WebRtcMode
import com.example.ui.FingerprintAuditResult
import com.example.ui.components.StealthWebController
import com.example.ui.components.StealthWebView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.vpn.TunnelStatus
import com.example.vpn.VpnRuntimeState

data class BrowserTabItem(
    val id: String,
    val title: String,
    val url: String
)

private val QUICK_BOOKMARKS = listOf(
    "DuckDuckGo" to "https://duckduckgo.com",
    "BrowserLeaks" to "https://browserleaks.com/canvas",
    "WebRTC Test" to "https://browserleaks.com/webrtc",
    "Wikipedia" to "https://en.m.wikipedia.org",
    "Brave Search" to "https://search.brave.com"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnonymousBrowserScreen(
    profile: FingerprintProfile,
    settings: VaultSettingsState,
    vpnRuntime: VpnRuntimeState,
    trackersBlocked: Int,
    lastAudit: FingerprintAuditResult?,
    onTrackerBlocked: () -> Unit,
    onRotateSeeds: () -> Unit,
    onBurnSession: () -> Unit,
    onUpdateFingerprint: (
        uaPreset: String,
        customUa: String,
        webRtcMode: WebRtcMode,
        canvasNoise: Boolean,
        canvasSeed: String,
        audioNoise: Boolean,
        audioSeed: String,
        cores: Int,
        memoryGb: Int
    ) -> Unit,
    onAuditResult: (FingerprintAuditResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val controller = remember { StealthWebController() }
    val tabs = remember {
        mutableStateListOf(
            BrowserTabItem("tab-1", "DuckDuckGo", "https://duckduckgo.com")
        )
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("https://duckduckgo.com") }
    var loadProgress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showShieldSheet by remember { mutableStateOf(false) }
    var showStartBookmarks by remember { mutableStateOf(false) }

    val safeIndex = activeTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

    fun navigateTo(raw: String) {
        val target = PhantomRepository.normalizeLaunchUrl(raw)
        urlInput = target
        showStartBookmarks = false
        tabs[safeIndex] = tabs[safeIndex].copy(url = target)
        controller.loadUrl(target)
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Browser Status & Omnibar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Stealth HUD Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isProtected = vpnRuntime.status == TunnelStatus.CONNECTED ||
                            vpnRuntime.status == TunnelStatus.IN_APP_SHIELD
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isProtected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                        )
                        Text(
                            text = "${vpnRuntime.activeCountryCode} · ${vpnRuntime.activeServerName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (vpnRuntime.activePingMs > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${vpnRuntime.activePingMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    controller.runLiveAudit(profile) { result ->
                                        onAuditResult(result)
                                    }
                                    showShieldSheet = true
                                }
                                .testTag("browser_shield_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Fingerprint shield",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$trackersBlocked blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                // URL Omnibar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Encrypted browsing",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 4.dp, end = 6.dp)
                                .size(16.dp)
                        )
                        BasicTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp)
                                .testTag("browser_url_input")
                        )
                        IconButton(
                            onClick = { controller.reload() },
                            modifier = Modifier.testTag("browser_reload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reload page",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact Multi-Tab Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == safeIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    activeTabIndex = index
                                    urlInput = tab.url
                                    showStartBookmarks = false
                                    controller.loadUrl(tab.url)
                                }
                                .testTag("browser_tab_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tab.title.take(14),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                if (tabs.size > 1) {
                                    IconButton(
                                        onClick = {
                                            tabs.removeAt(index)
                                            activeTabIndex = (activeTabIndex - 1).coerceAtLeast(0)
                                            val next = tabs[activeTabIndex]
                                            urlInput = next.url
                                            controller.loadUrl(next.url)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close tab",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val nextNum = tabs.size + 1
                                val newTab = BrowserTabItem(
                                    id = "tab-${System.currentTimeMillis()}",
                                    title = "Stealth #$nextNum",
                                    url = "https://duckduckgo.com"
                                )
                                tabs.add(newTab)
                                activeTabIndex = tabs.lastIndex
                                urlInput = newTab.url
                                showStartBookmarks = true
                            }
                            .testTag("browser_add_tab_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New stealth tab",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        // WebView Viewport or Stealth Quick-Launch Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            StealthWebView(
                initialUrl = tabs[safeIndex].url,
                profile = profile,
                controller = controller,
                isAnonymousMode = true,
                onUrlChanged = { newUrl ->
                    urlInput = newUrl
                    if (safeIndex in tabs.indices) {
                        tabs[safeIndex] = tabs[safeIndex].copy(url = newUrl)
                    }
                },
                onTitleChanged = { newTitle ->
                    if (safeIndex in tabs.indices) {
                        tabs[safeIndex] = tabs[safeIndex].copy(title = newTitle)
                    }
                },
                onProgressChanged = { loadProgress = it },
                onNavigationStateChanged = { back, fwd ->
                    canGoBack = back
                    canGoForward = fwd
                },
                onTrackerBlocked = onTrackerBlocked,
                modifier = Modifier.fillMaxSize()
            )

            androidx.compose.animation.AnimatedVisibility(visible = showStartBookmarks) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Anonymous Launchpad",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            IconButton(onClick = { showStartBookmarks = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close launchpad")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ACTIVE STEALTH IDENTITY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = profile.userAgentPreset,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "WebRTC: ${profile.webRtcMode.label}  ·  Canvas #${profile.canvasSeed.take(6)}  ·  Audio #${profile.audioSeed.take(6)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "Privacy Destinations & Leak Tests",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        QUICK_BOOKMARKS.forEach { (label, url) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { navigateTo(url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open $label",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Browser Control Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { controller.goBack() },
                        enabled = canGoBack,
                        modifier = Modifier.testTag("browser_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (canGoBack) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = { controller.goForward() },
                        enabled = canGoForward,
                        modifier = Modifier.testTag("browser_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Forward",
                            tint = if (canGoForward) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = { showStartBookmarks = !showStartBookmarks },
                        modifier = Modifier.testTag("browser_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Launchpad bookmarks",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            controller.runLiveAudit(profile) { onAuditResult(it) }
                            showShieldSheet = true
                        },
                        modifier = Modifier.testTag("browser_fingerprint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Fingerprint shield and audit",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            onRotateSeeds()
                            controller.reload()
                        },
                        modifier = Modifier.testTag("browser_rotate_identity_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Rotate identity",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = {
                            onBurnSession()
                            controller.clearAllAndReset("https://duckduckgo.com")
                            urlInput = "https://duckduckgo.com"
                            tabs.clear()
                            tabs.add(BrowserTabItem("tab-fresh", "DuckDuckGo", "https://duckduckgo.com"))
                            activeTabIndex = 0
                        },
                        modifier = Modifier.testTag("browser_burn_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Burn anonymous session",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showShieldSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showShieldSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            BrowserShieldSheetContent(
                profile = profile,
                settings = settings,
                lastAudit = lastAudit,
                onRunAudit = {
                    controller.runLiveAudit(profile) { onAuditResult(it) }
                },
                onRotateAll = {
                    onRotateSeeds()
                    controller.reload()
                },
                onSelectPreset = { preset ->
                    onUpdateFingerprint(
                        preset.label,
                        preset.userAgent,
                        settings.browserWebRtcMode,
                        settings.browserCanvasNoise,
                        settings.browserCanvasSeed,
                        settings.browserAudioNoise,
                        settings.browserAudioSeed,
                        preset.cores,
                        preset.memoryGb
                    )
                    controller.reload()
                },
                onSelectWebRtc = { mode ->
                    onUpdateFingerprint(
                        settings.browserUserAgentPreset,
                        settings.browserCustomUa,
                        mode,
                        settings.browserCanvasNoise,
                        settings.browserCanvasSeed,
                        settings.browserAudioNoise,
                        settings.browserAudioSeed,
                        settings.browserCores,
                        settings.browserMemoryGb
                    )
                    controller.reload()
                },
                onToggleCanvas = { enabled ->
                    onUpdateFingerprint(
                        settings.browserUserAgentPreset,
                        settings.browserCustomUa,
                        settings.browserWebRtcMode,
                        enabled,
                        settings.browserCanvasSeed,
                        settings.browserAudioNoise,
                        settings.browserAudioSeed,
                        settings.browserCores,
                        settings.browserMemoryGb
                    )
                },
                onToggleAudio = { enabled ->
                    onUpdateFingerprint(
                        settings.browserUserAgentPreset,
                        settings.browserCustomUa,
                        settings.browserWebRtcMode,
                        settings.browserCanvasNoise,
                        settings.browserCanvasSeed,
                        enabled,
                        settings.browserAudioSeed,
                        settings.browserCores,
                        settings.browserMemoryGb
                    )
                }
            )
        }
    }
}

@Composable
private fun BrowserShieldSheetContent(
    profile: FingerprintProfile,
    settings: VaultSettingsState,
    lastAudit: FingerprintAuditResult?,
    onRunAudit: () -> Unit,
    onRotateAll: () -> Unit,
    onSelectPreset: (com.example.data.UserAgentPreset) -> Unit,
    onSelectWebRtc: (WebRtcMode) -> Unit,
    onToggleCanvas: (Boolean) -> Unit,
    onToggleAudio: (Boolean) -> Unit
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Anti-Fingerprint Shield",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Live WebView spoofing active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            OutlinedButton(onClick = onRotateAll) {
                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rotate")
            }
        }

        // Live Audit Verification Box
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE WEBVIEW PROBE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Button(
                        onClick = onRunAudit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("run_live_audit_button")
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Audit", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (lastAudit != null) {
                    AuditRow("Canvas Hash", lastAudit.canvasHash)
                    AuditRow("Audio Hash", lastAudit.audioHash)
                    AuditRow("WebRTC Guard", lastAudit.webrtcStatus)
                    AuditRow("Timezone", lastAudit.timezone)
                    AuditRow("Platform", "${lastAudit.platform} · ${lastAudit.cores}c / ${lastAudit.memoryGb}GB")
                    Text(
                        text = lastAudit.userAgent,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Tap Run Audit to inspect live spoofed Canvas, Audio, WebRTC, and User-Agent signatures directly from the active page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // User-Agent Preset Selector
        Text("User-Agent Spoof Preset", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FingerprintEngine.USER_AGENT_PRESETS.forEach { preset ->
                val selected = preset.label == settings.browserUserAgentPreset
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
                        .clickable { onSelectPreset(preset) }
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

        // WebRTC Protection Selector
        Text("WebRTC IP Leak Guard", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WebRtcMode.entries.forEach { mode ->
                val selected = mode == settings.browserWebRtcMode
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
                        .clickable { onSelectWebRtc(mode) }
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

        // Canvas & Audio Noise Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Canvas Sub-Pixel Noise", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Seed: ${profile.canvasSeed}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = settings.browserCanvasNoise, onCheckedChange = onToggleCanvas)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AudioContext Perturbation", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Seed: ${profile.audioSeed}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = settings.browserAudioNoise, onCheckedChange = onToggleAudio)
        }
    }
}

@Composable
private fun AuditRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
