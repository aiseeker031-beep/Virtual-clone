package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClonedContainerEntity
import com.example.data.ContainerSessionManager
import com.example.data.FingerprintEngine
import com.example.data.FingerprintProfile
import com.example.data.InstalledAppInfo
import com.example.data.InstalledAppsRepository
import com.example.data.PhantomDatabase
import com.example.data.PhantomRepository
import com.example.data.VaultPreferences
import com.example.data.VaultSettingsState
import com.example.data.VpnServerEntity
import com.example.data.WebRtcMode
import com.example.vpn.PhantomVpnService
import com.example.vpn.TunnelStatus
import com.example.vpn.VpnRuntimeState
import com.example.vpn.VpnTunnelRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FingerprintAuditResult(
    val userAgent: String,
    val platform: String,
    val cores: Int,
    val memoryGb: Int,
    val timezone: String,
    val webrtcStatus: String,
    val canvasHash: String,
    val audioHash: String,
    val checkedAtMs: Long = System.currentTimeMillis()
)

class PhantomViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PhantomDatabase.getInstance(application)
    val repository = PhantomRepository(
        containerDao = db.containerDao(),
        vpnServerDao = db.vpnServerDao(),
        preferences = VaultPreferences(application),
        installedAppsRepo = InstalledAppsRepository(application),
        sessionManager = ContainerSessionManager(application)
    )

    val containers: StateFlow<List<ClonedContainerEntity>> = repository.containersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vpnServers: StateFlow<List<VpnServerEntity>> = repository.vpnServersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<VaultSettingsState> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VaultSettingsState())

    val vpnRuntime: StateFlow<VpnRuntimeState> = VpnTunnelRegistry.state

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _isPingingServers = MutableStateFlow(false)
    val isPingingServers: StateFlow<Boolean> = _isPingingServers.asStateFlow()

    private val _activeContainer = MutableStateFlow<ClonedContainerEntity?>(null)
    val activeContainer: StateFlow<ClonedContainerEntity?> = _activeContainer.asStateFlow()

    private val _editingContainer = MutableStateFlow<ClonedContainerEntity?>(null)
    val editingContainer: StateFlow<ClonedContainerEntity?> = _editingContainer.asStateFlow()

    private val _trackersBlocked = MutableStateFlow(0)
    val trackersBlocked: StateFlow<Int> = _trackersBlocked.asStateFlow()

    private val _lastAudit = MutableStateFlow<FingerprintAuditResult?>(null)
    val lastAudit: StateFlow<FingerprintAuditResult?> = _lastAudit.asStateFlow()

    private val _needsVpnConsentPrompt = MutableStateFlow(false)
    val needsVpnConsentPrompt: StateFlow<Boolean> = _needsVpnConsentPrompt.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultServersSeeded()
            loadInstalledApps()
            val prefs = repository.settingsFlow.first()
            if (!prefs.hasVaultPin) {
                _isVaultUnlocked.value = true
            }
            val selected = repository.getSelectedServer()
            if (selected != null) {
                syncRuntimeMetadata(selected)
                // Always-ON VPN by default
                if (prefs.vpnAlwaysOn) {
                    attemptAutoStartVpn(selected)
                }
            }
            pingAllServers(autoSelectFastest = false)
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = repository.installedAppsRepo.loadInstalledApps()
            _isLoadingApps.value = false
        }
    }

    private fun syncRuntimeMetadata(server: VpnServerEntity) {
        VpnTunnelRegistry.update {
            it.copy(
                activeServerId = server.id,
                activeServerName = server.name,
                activeCountryCode = server.countryCode,
                activeExitIp = server.maskedExitIp,
                activeDnsIp = server.dnsIp,
                activeProtocol = server.protocol,
                activeTimezone = server.timezoneId,
                activePingMs = if (server.lastPingMs > 0) server.lastPingMs else it.activePingMs
            )
        }
    }

    private fun attemptAutoStartVpn(server: VpnServerEntity) {
        val context = getApplication<Application>()
        val prepareIntent = runCatching { VpnService.prepare(context) }.getOrNull()
        if (prepareIntent == null) {
            startVpnService(context, server)
        } else {
            // Keep built-in encrypted DoH / container shield active immediately and offer 1-tap OS TUN grant
            VpnTunnelRegistry.update {
                it.copy(
                    status = TunnelStatus.IN_APP_SHIELD,
                    isOsVpnActive = false,
                    connectedSinceMs = System.currentTimeMillis()
                )
            }
            _needsVpnConsentPrompt.value = true
        }
    }

    fun prepareVpnIntent(): Intent? {
        return runCatching { VpnService.prepare(getApplication()) }.getOrNull()
    }

    fun onVpnPermissionResult(granted: Boolean) {
        _needsVpnConsentPrompt.value = false
        viewModelScope.launch {
            val server = repository.getSelectedServer() ?: return@launch
            if (granted) {
                startVpnService(getApplication(), server)
                showMessage("Encrypted VPN tunnel connected to ${server.name}")
            } else {
                VpnTunnelRegistry.update {
                    it.copy(
                        status = TunnelStatus.IN_APP_SHIELD,
                        isOsVpnActive = false
                    )
                }
                showMessage("In-app Stealth Shield remains active (OS TUN declined)")
            }
        }
    }

    fun startVpnService(context: Context, server: VpnServerEntity) {
        syncRuntimeMetadata(server)
        val intent = PhantomVpnService.buildConnectIntent(context, server)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }.onFailure {
            VpnTunnelRegistry.update {
                it.copy(status = TunnelStatus.IN_APP_SHIELD, isOsVpnActive = false)
            }
        }
    }

    fun toggleVpnConnection(requestOsConsent: (Intent) -> Unit) {
        viewModelScope.launch {
            val currentStatus = vpnRuntime.value.status
            val context = getApplication<Application>()
            if (currentStatus == TunnelStatus.CONNECTED || currentStatus == TunnelStatus.IN_APP_SHIELD) {
                runCatching { context.startService(PhantomVpnService.buildDisconnectIntent(context)) }
                VpnTunnelRegistry.update {
                    it.copy(status = TunnelStatus.DISCONNECTED, isOsVpnActive = false)
                }
                repository.preferences.setVpnAlwaysOn(false)
                showMessage("VPN tunnel paused")
            } else {
                repository.preferences.setVpnAlwaysOn(true)
                val server = repository.getSelectedServer() ?: return@launch
                val prepareIntent = prepareVpnIntent()
                if (prepareIntent != null) {
                    requestOsConsent(prepareIntent)
                } else {
                    startVpnService(context, server)
                    showMessage("Connected to ${server.name}")
                }
            }
        }
    }

    fun setAlwaysOnDefault(enabled: Boolean, requestOsConsent: (Intent) -> Unit) {
        viewModelScope.launch {
            repository.preferences.setVpnAlwaysOn(enabled)
            if (enabled) {
                val server = repository.getSelectedServer() ?: return@launch
                val prepareIntent = prepareVpnIntent()
                if (prepareIntent != null) {
                    requestOsConsent(prepareIntent)
                } else {
                    startVpnService(getApplication(), server)
                }
                showMessage("Always-On VPN enabled by default")
            } else {
                showMessage("Always-On auto-connect disabled")
            }
        }
    }

    fun selectVpnServer(server: VpnServerEntity, requestOsConsent: (Intent) -> Unit) {
        viewModelScope.launch {
            repository.selectServer(server.id)
            syncRuntimeMetadata(server)
            val shouldStayConnected = settings.value.vpnAlwaysOn ||
                vpnRuntime.value.status == TunnelStatus.CONNECTED ||
                vpnRuntime.value.status == TunnelStatus.IN_APP_SHIELD
            if (shouldStayConnected) {
                val prepareIntent = prepareVpnIntent()
                if (prepareIntent != null) {
                    VpnTunnelRegistry.update {
                        it.copy(
                            status = TunnelStatus.IN_APP_SHIELD,
                            isOsVpnActive = false,
                            connectedSinceMs = System.currentTimeMillis()
                        )
                    }
                    requestOsConsent(prepareIntent)
                } else {
                    startVpnService(getApplication(), server)
                }
            }
            showMessage("Switched tunnel route to ${server.name}")
        }
    }

    fun pingAllServers(autoSelectFastest: Boolean = false, requestOsConsent: ((Intent) -> Unit)? = null) {
        viewModelScope.launch {
            _isPingingServers.value = true
            val updated = repository.pingAllServers()
            _isPingingServers.value = false
            val currentId = vpnRuntime.value.activeServerId
            updated.firstOrNull { it.id == currentId }?.let { active ->
                if (active.lastPingMs > 0) {
                    VpnTunnelRegistry.update { it.copy(activePingMs = active.lastPingMs) }
                }
            }
            if (autoSelectFastest) {
                val fastest = updated.filter { it.lastPingMs > 0 }.minByOrNull { it.lastPingMs }
                if (fastest != null) {
                    selectVpnServer(fastest) { intent -> requestOsConsent?.invoke(intent) }
                    showMessage("Auto-selected fastest: ${fastest.name} (${fastest.lastPingMs} ms)")
                } else {
                    showMessage("Ping check completed")
                }
            }
        }
    }

    fun addCustomServer(
        name: String,
        country: String,
        countryCode: String,
        host: String,
        portText: String,
        dnsIp: String,
        protocol: String
    ) {
        viewModelScope.launch {
            val port = portText.toIntOrNull() ?: 443
            val created = repository.addCustomServer(name, country, countryCode, host, port, dnsIp, protocol)
            if (created != null) {
                val pingLabel = if (created.lastPingMs > 0) "${created.lastPingMs} ms" else "Saved"
                showMessage("Added ${created.name} ($pingLabel)")
            } else {
                showMessage("Enter a valid public host/IP and port (1-65535)")
            }
        }
    }

    fun deleteCustomServer(serverId: String) {
        viewModelScope.launch {
            repository.deleteCustomServer(serverId)
            showMessage("Removed custom server")
        }
    }

    fun cloneInstalledApp(app: InstalledAppInfo, customAlias: String? = null, customUrl: String? = null) {
        viewModelScope.launch {
            val container = repository.cloneApp(
                packageName = app.packageName,
                appName = app.appName,
                launchUrl = customUrl?.takeIf { it.isNotBlank() } ?: app.suggestedUrl,
                customAlias = customAlias
            )
            showMessage("Created isolated clone: ${container.aliasName}")
        }
    }

    fun cloneQuickWebApp(name: String, url: String, packageName: String) {
        viewModelScope.launch {
            val container = repository.cloneApp(
                packageName = packageName,
                appName = name,
                launchUrl = url
            )
            showMessage("Created isolated clone: ${container.aliasName}")
        }
    }

    fun openContainerSandbox(container: ClonedContainerEntity) {
        viewModelScope.launch {
            repository.markContainerLaunched(container.id)
            repository.sessionManager.activateContainer(container.id, container.launchUrl)
            _activeContainer.value = container
        }
    }

    fun closeContainerSandbox(currentUrl: String?) {
        val current = _activeContainer.value
        _activeContainer.value = null
        if (current != null && !currentUrl.isNullOrBlank()) {
            viewModelScope.launch {
                repository.sessionManager.persistActiveContainer(current.id, currentUrl)
            }
        }
    }

    fun openContainerEditor(container: ClonedContainerEntity) {
        _editingContainer.value = container
    }

    fun closeContainerEditor() {
        _editingContainer.value = null
    }

    fun saveContainer(updated: ClonedContainerEntity) {
        viewModelScope.launch {
            repository.updateContainer(updated)
            if (_activeContainer.value?.id == updated.id) {
                _activeContainer.value = updated
            }
            _editingContainer.value = null
            showMessage("Saved fingerprint profile for ${updated.aliasName}")
        }
    }

    fun randomizeContainerFingerprint(container: ClonedContainerEntity) {
        viewModelScope.launch {
            val preset = FingerprintEngine.randomPreset()
            val updated = container.copy(
                userAgentPreset = preset.label,
                customUserAgent = preset.userAgent,
                canvasSeed = FingerprintEngine.generateSeed(),
                audioSeed = FingerprintEngine.generateSeed(),
                spoofHardwareCores = preset.cores,
                spoofDeviceMemoryGb = preset.memoryGb,
                spoofScreenResolution = "${preset.screenWidth}x${preset.screenHeight}"
            )
            repository.updateContainer(updated)
            if (_editingContainer.value?.id == updated.id) {
                _editingContainer.value = updated
            }
            if (_activeContainer.value?.id == updated.id) {
                _activeContainer.value = updated
            }
            showMessage("Rotated UA, Canvas & Audio seeds")
        }
    }

    fun deleteContainer(container: ClonedContainerEntity) {
        viewModelScope.launch {
            if (_activeContainer.value?.id == container.id) _activeContainer.value = null
            if (_editingContainer.value?.id == container.id) _editingContainer.value = null
            repository.deleteContainer(container.id)
            showMessage("Removed ${container.aliasName} and wiped isolated storage")
        }
    }

    fun purgeAllVolatileSessions() {
        viewModelScope.launch {
            repository.sessionManager.purgeAllVolatileSessions()
            showMessage("Purged active caches & freed virtual container memory")
        }
    }

    fun burnAnonymousBrowserSession() {
        viewModelScope.launch {
            repository.sessionManager.burnAnonymousSession()
            repository.preferences.rotateBrowserSeeds()
            _trackersBlocked.value = 0
            showMessage("Session burned: cookies wiped & new fingerprint generated")
        }
    }

    fun updateBrowserFingerprint(
        uaPreset: String,
        customUa: String,
        webRtcMode: WebRtcMode,
        canvasNoise: Boolean,
        canvasSeed: String,
        audioNoise: Boolean,
        audioSeed: String,
        cores: Int,
        memoryGb: Int
    ) {
        viewModelScope.launch {
            repository.preferences.updateBrowserFingerprint(
                uaPreset, customUa, webRtcMode, canvasNoise, canvasSeed, audioNoise, audioSeed, cores, memoryGb
            )
            showMessage("Updated Stealth Browser fingerprint")
        }
    }

    fun rotateBrowserSeeds() {
        viewModelScope.launch {
            repository.preferences.rotateBrowserSeeds()
            showMessage("Generated fresh UA, Canvas & Audio fingerprint")
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repository.preferences.setDarkTheme(dark) }
    }

    fun setAutoMatchTimezone(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setAutoMatchTimezone(enabled) }
    }

    fun setBlockTrackersGlobally(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setBlockTrackersGlobally(enabled) }
    }

    fun incrementTrackersBlocked() {
        _trackersBlocked.value = _trackersBlocked.value + 1
    }

    fun updateAuditResult(result: FingerprintAuditResult) {
        _lastAudit.value = result
    }

    fun activeProfileForContainer(container: ClonedContainerEntity): FingerprintProfile {
        val vpn = vpnRuntime.value
        return FingerprintEngine.fromContainer(container, vpn.activeTimezone, vpn.activeExitIp)
    }

    fun activeProfileForBrowser(): FingerprintProfile {
        val vpn = vpnRuntime.value
        return FingerprintEngine.fromBrowserSettings(settings.value, vpn.activeTimezone, vpn.activeExitIp)
    }

    fun setVaultPin(pin: String) {
        if (pin.length < 4) {
            showMessage("PIN must be at least 4 digits")
            return
        }
        viewModelScope.launch {
            repository.preferences.setVaultPin(pin)
            _isVaultUnlocked.value = true
            showMessage("Privacy Vault PIN enabled")
        }
    }

    fun clearVaultPin() {
        viewModelScope.launch {
            repository.preferences.clearVaultPin()
            _isVaultUnlocked.value = true
            showMessage("Privacy Vault PIN removed")
        }
    }

    fun unlockVault(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val (salt, hash) = repository.preferences.pinVerificationFlow.first()
            val ok = repository.preferences.verifyPin(pin, salt, hash)
            if (ok) _isVaultUnlocked.value = true
            onResult(ok)
        }
    }

    fun lockVaultNow() {
        if (settings.value.hasVaultPin) {
            _isVaultUnlocked.value = false
        }
    }

    fun dismissVpnConsentPrompt() {
        _needsVpnConsentPrompt.value = false
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeMessage() {
        _snackbarMessage.value = null
    }
}
