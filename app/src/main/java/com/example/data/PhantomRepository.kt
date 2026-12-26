package com.example.data

import com.example.vpn.PingTester
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class PhantomRepository(
    private val containerDao: ClonedContainerDao,
    private val vpnServerDao: VpnServerDao,
    val preferences: VaultPreferences,
    val installedAppsRepo: InstalledAppsRepository,
    val sessionManager: ContainerSessionManager
) {
    val containersFlow: Flow<List<ClonedContainerEntity>> = containerDao.observeAllContainers()
    val vpnServersFlow: Flow<List<VpnServerEntity>> = vpnServerDao.observeAllServers()
    val settingsFlow: Flow<VaultSettingsState> = preferences.settingsFlow

    suspend fun ensureDefaultServersSeeded() {
        val existing = vpnServerDao.getAllServersOnce()
        if (existing.isEmpty()) {
            vpnServerDao.insertAll(PhantomDatabase.DEFAULT_FREE_SERVERS)
        }
    }

    suspend fun cloneApp(
        packageName: String,
        appName: String,
        launchUrl: String,
        customAlias: String? = null
    ): ClonedContainerEntity {
        val existingCount = containerDao.countClonesForPackage(packageName)
        val cloneIndex = existingCount + 1
        val preset = FingerprintEngine.randomPreset()
        val accentPalette = listOf(
            0xFF00E5A3L,
            0xFF38BDF8L,
            0xFFA78BFAL,
            0xFFFBBF24L,
            0xFFFB7185L,
            0xFF2DD4BFL
        )
        val alias = customAlias?.takeIf { it.isNotBlank() } ?: "$appName · Clone #$cloneIndex"
        val container = ClonedContainerEntity(
            packageName = packageName,
            appName = appName,
            aliasName = alias,
            cloneIndex = cloneIndex,
            launchUrl = normalizeLaunchUrl(launchUrl),
            accentHex = accentPalette[(cloneIndex - 1) % accentPalette.size],
            userAgentPreset = preset.label,
            customUserAgent = preset.userAgent,
            webRtcMode = WebRtcMode.BLOCK_ALL.name,
            canvasNoiseEnabled = true,
            canvasSeed = FingerprintEngine.generateSeed(),
            audioNoiseEnabled = true,
            audioSeed = FingerprintEngine.generateSeed(),
            spoofTimezone = "AUTO_VPN",
            spoofLanguage = "en-US",
            spoofHardwareCores = preset.cores,
            spoofDeviceMemoryGb = preset.memoryGb,
            spoofScreenResolution = "${preset.screenWidth}x${preset.screenHeight}",
            blockTrackers = true
        )
        containerDao.upsertContainer(container)
        return container
    }

    suspend fun updateContainer(container: ClonedContainerEntity) {
        containerDao.upsertContainer(container.copy(launchUrl = normalizeLaunchUrl(container.launchUrl)))
    }

    suspend fun markContainerLaunched(containerId: String) {
        containerDao.markLaunched(containerId, System.currentTimeMillis())
    }

    suspend fun deleteContainer(containerId: String) {
        containerDao.deleteContainerById(containerId)
        sessionManager.deleteContainerStorage(containerId)
    }

    suspend fun selectServer(serverId: String): VpnServerEntity? {
        vpnServerDao.selectServer(serverId)
        return vpnServerDao.getSelectedServerOnce()
    }

    suspend fun getSelectedServer(): VpnServerEntity? {
        return vpnServerDao.getSelectedServerOnce() ?: vpnServerDao.getAllServersOnce().firstOrNull()
    }

    suspend fun addCustomServer(
        name: String,
        country: String,
        countryCode: String,
        host: String,
        port: Int,
        dnsIp: String,
        protocol: String
    ): VpnServerEntity? {
        val cleanHost = host.trim()
        if (!PingTester.isSafeExternalHost(cleanHost) || port !in 1..65535) return null
        val measuredPing = PingTester.measureTcpPingMs(cleanHost, port)
        val server = VpnServerEntity(
            name = name.trim().ifBlank { "Custom Tunnel" },
            country = country.trim().ifBlank { "Custom Node" },
            countryCode = countryCode.trim().uppercase().take(2).ifBlank { "CT" },
            host = cleanHost,
            port = port,
            dnsIp = dnsIp.trim().ifBlank { "1.1.1.1" },
            protocol = protocol.ifBlank { "Custom-Tunnel" },
            timezoneId = "UTC",
            maskedExitIp = cleanHost,
            lastPingMs = measuredPing,
            isCustom = true,
            isSelected = false
        )
        vpnServerDao.upsertServer(server)
        return server
    }

    suspend fun deleteCustomServer(serverId: String) {
        vpnServerDao.deleteCustomServer(serverId)
    }

    suspend fun pingAllServers(): List<VpnServerEntity> = coroutineScope {
        val servers = vpnServerDao.getAllServersOnce()
        servers.map { server ->
            async {
                val ping = PingTester.measureTcpPingMs(server.host, server.port)
                vpnServerDao.updatePing(server.id, ping)
                server.copy(lastPingMs = ping)
            }
        }.awaitAll()
    }

    companion object {
        fun normalizeLaunchUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return "https://duckduckgo.com"
            val lower = trimmed.lowercase()
            if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:") || lower.startsWith("content:")) {
                return "https://duckduckgo.com"
            }
            if (lower.startsWith("https://") || lower.startsWith("http://")) {
                return trimmed
            }
            return if (trimmed.contains(".") && !trimmed.contains(" ")) {
                "https://$trimmed"
            } else {
                "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(trimmed, "UTF-8")
            }
        }
    }
}
