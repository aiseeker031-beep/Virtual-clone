package com.example.vpn

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

object PingTester {
    /**
     * Validates that a custom server host is non-empty and not targeting local loopback,
     * private link-local metadata endpoints, or malformed characters.
     */
    fun isSafeExternalHost(host: String): Boolean {
        val trimmed = host.trim().lowercase()
        if (trimmed.isEmpty() || trimmed.length > 253) return false
        if (trimmed == "localhost" || trimmed == "127.0.0.1" || trimmed == "::1" || trimmed.startsWith("169.254.")) {
            return false
        }
        return trimmed.all { it.isLetterOrDigit() || it == '.' || it == '-' || it == ':' }
    }

    /**
     * Performs a real TCP socket connect RTT probe to measure latency in milliseconds.
     * Returns >= 1 on success, or -2 if unreachable/blocked.
     */
    suspend fun measureTcpPingMs(host: String, port: Int, timeoutMs: Int = 2200): Int = withContext(Dispatchers.IO) {
        if (!isSafeExternalHost(host) || port !in 1..65535) return@withContext -2
        runCatching {
            val resolved = InetAddress.getByName(host)
            if (resolved.isLoopbackAddress || resolved.isLinkLocalAddress || resolved.isAnyLocalAddress) {
                return@withContext -2
            }
            val startNs = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(resolved, port), timeoutMs)
            }
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
            rttMs.coerceIn(1, 9999)
        }.getOrDefault(-2)
    }
}
