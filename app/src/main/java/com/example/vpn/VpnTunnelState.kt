package com.example.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TunnelStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    IN_APP_SHIELD,
    NEEDS_PERMISSION
}

data class VpnRuntimeState(
    val status: TunnelStatus = TunnelStatus.IN_APP_SHIELD,
    val activeServerId: String = "srv-cf-global",
    val activeServerName: String = "Cloudflare Warp Edge",
    val activeCountryCode: String = "US",
    val activeExitIp: String = "104.28.14.92",
    val activeDnsIp: String = "1.1.1.1",
    val activeProtocol: String = "WireGuard-DoH",
    val activeTimezone: String = "America/New_York",
    val activePingMs: Int = -1,
    val connectedSinceMs: Long = System.currentTimeMillis(),
    val txBytes: Long = 0L,
    val rxBytes: Long = 0L,
    val isOsVpnActive: Boolean = false
)

object VpnTunnelRegistry {
    private val _state = MutableStateFlow(VpnRuntimeState())
    val state: StateFlow<VpnRuntimeState> = _state.asStateFlow()

    fun update(transform: (VpnRuntimeState) -> VpnRuntimeState) {
        _state.value = transform(_state.value)
    }
}
