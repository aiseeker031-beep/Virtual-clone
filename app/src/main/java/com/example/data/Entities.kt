package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "cloned_containers")
data class ClonedContainerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appName: String,
    val aliasName: String,
    val cloneIndex: Int = 1,
    val launchUrl: String,
    val accentHex: Long = 0xFF00E5A3L,
    val userAgentPreset: String = "Pixel 9 Pro (Android 15)",
    val customUserAgent: String = FingerprintEngine.DEFAULT_ANDROID_UA,
    val webRtcMode: String = WebRtcMode.BLOCK_ALL.name,
    val canvasNoiseEnabled: Boolean = true,
    val canvasSeed: String = FingerprintEngine.generateSeed(),
    val audioNoiseEnabled: Boolean = true,
    val audioSeed: String = FingerprintEngine.generateSeed(),
    val spoofTimezone: String = "AUTO_VPN",
    val spoofLanguage: String = "en-US",
    val spoofHardwareCores: Int = 8,
    val spoofDeviceMemoryGb: Int = 8,
    val spoofScreenResolution: String = "412x915",
    val blockTrackers: Boolean = true,
    val isHiddenInVault: Boolean = false,
    val lastLaunchedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vpn_servers")
data class VpnServerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val country: String,
    val countryCode: String,
    val host: String,
    val port: Int = 443,
    val dnsIp: String = "1.1.1.1",
    val protocol: String = "WireGuard-DoH",
    val timezoneId: String = "UTC",
    val maskedExitIp: String = "104.28.14.92",
    val lastPingMs: Int = -1,
    val isCustom: Boolean = false,
    val isSelected: Boolean = false
)

enum class WebRtcMode(val label: String, val description: String) {
    BLOCK_ALL("Block All", "Disables RTCPeerConnection and ICE discovery completely"),
    MASK_LOCAL_IP("Mask Local IP", "Strips private LAN candidates while keeping media APIs"),
    SPOOF_VPN_IP("Spoof Tunnel IP", "Rewrites ICE relay candidates to active VPN node IP")
}
