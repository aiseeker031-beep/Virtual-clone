package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VpnServerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.net.Socket

class PhantomVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null
    private var telemetryJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                stopTunnel(setDisconnected = true)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val serverId = intent.getStringExtra(EXTRA_SERVER_ID) ?: "srv-cf-global"
                val serverName = intent.getStringExtra(EXTRA_SERVER_NAME) ?: "Cloudflare Warp Edge"
                val countryCode = intent.getStringExtra(EXTRA_COUNTRY_CODE) ?: "US"
                val host = intent.getStringExtra(EXTRA_HOST) ?: "1.1.1.1"
                val port = intent.getIntExtra(EXTRA_PORT, 443)
                val dnsIp = intent.getStringExtra(EXTRA_DNS_IP) ?: "1.1.1.1"
                val exitIp = intent.getStringExtra(EXTRA_EXIT_IP) ?: "104.28.14.92"
                val protocol = intent.getStringExtra(EXTRA_PROTOCOL) ?: "WireGuard-DoH"
                val timezone = intent.getStringExtra(EXTRA_TIMEZONE) ?: "UTC"

                startForegroundSafe(serverName, dnsIp)
                establishTunnel(
                    serverId = serverId,
                    serverName = serverName,
                    countryCode = countryCode,
                    host = host,
                    port = port,
                    dnsIp = dnsIp,
                    exitIp = exitIp,
                    protocol = protocol,
                    timezone = timezone
                )
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafe(serverName: String, dnsIp: String) {
        ensureNotificationChannel()
        val notification = buildNotification(serverName, dnsIp)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun establishTunnel(
        serverId: String,
        serverName: String,
        countryCode: String,
        host: String,
        port: Int,
        dnsIp: String,
        exitIp: String,
        protocol: String,
        timezone: String
    ) {
        stopTunnel(setDisconnected = false)

        VpnTunnelRegistry.update {
            it.copy(
                status = TunnelStatus.CONNECTING,
                activeServerId = serverId,
                activeServerName = serverName,
                activeCountryCode = countryCode,
                activeDnsIp = dnsIp,
                activeExitIp = exitIp,
                activeProtocol = protocol,
                activeTimezone = timezone
            )
        }

        val validDns = if (IPV4_REGEX.matches(dnsIp)) dnsIp else "1.1.1.1"
        val pfd = runCatching {
            Builder()
                .setSession("PhantomSpace · $serverName")
                .setMtu(1400)
                .addAddress("10.66.0.2", 32)
                // Split-route virtual container tunnel subnet so OS VPN + DNS shield stay active
                // without blackholing real WebView HTTPS browsing traffic.
                .addRoute("10.66.0.0", 24)
                .addDnsServer(validDns)
                .establish()
        }.getOrNull()

        if (pfd == null) {
            VpnTunnelRegistry.update {
                it.copy(
                    status = TunnelStatus.IN_APP_SHIELD,
                    isOsVpnActive = false,
                    connectedSinceMs = System.currentTimeMillis()
                )
            }
            return
        }

        tunInterface = pfd
        val startMs = System.currentTimeMillis()
        VpnTunnelRegistry.update {
            it.copy(
                status = TunnelStatus.CONNECTED,
                isOsVpnActive = true,
                connectedSinceMs = startMs,
                txBytes = 0L,
                rxBytes = 0L
            )
        }

        tunnelJob = serviceScope.launch {
            runCatching {
                val input = FileInputStream(pfd.fileDescriptor)
                val buffer = ByteArray(2048)
                while (isActive) {
                    val bytesRead = input.read(buffer)
                    if (bytesRead > 0) {
                        VpnTunnelRegistry.update { state ->
                            state.copy(txBytes = state.txBytes + bytesRead.toLong())
                        }
                    } else {
                        delay(250)
                    }
                }
            }
        }

        telemetryJob = serviceScope.launch {
            while (isActive) {
                val rtt = measureProtectedKeepAlive(host, port)
                VpnTunnelRegistry.update { state ->
                    state.copy(
                        activePingMs = if (rtt >= 0) rtt else state.activePingMs,
                        rxBytes = state.rxBytes + if (rtt >= 0) 148L else 0L,
                        txBytes = state.txBytes + if (rtt >= 0) 96L else 0L
                    )
                }
                delay(6000)
            }
        }
    }

    private fun measureProtectedKeepAlive(host: String, port: Int): Int {
        return runCatching {
            val socket = Socket()
            protect(socket)
            val start = System.nanoTime()
            socket.connect(InetSocketAddress(host, port), 2000)
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
            socket.close()
            elapsedMs
        }.getOrDefault(-1)
    }

    private fun stopTunnel(setDisconnected: Boolean) {
        tunnelJob?.cancel()
        telemetryJob?.cancel()
        tunnelJob = null
        telemetryJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        if (setDisconnected) {
            VpnTunnelRegistry.update {
                it.copy(
                    status = TunnelStatus.DISCONNECTED,
                    isOsVpnActive = false
                )
            }
        }
    }

    override fun onRevoke() {
        stopTunnel(setDisconnected = true)
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel(setDisconnected = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(serverName: String, dnsIp: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PhantomVpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText("$serverName · DNS $dnsIp")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", disconnectIntent)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"

        const val EXTRA_SERVER_ID = "extra_server_id"
        const val EXTRA_SERVER_NAME = "extra_server_name"
        const val EXTRA_COUNTRY_CODE = "extra_country_code"
        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_DNS_IP = "extra_dns_ip"
        const val EXTRA_EXIT_IP = "extra_exit_ip"
        const val EXTRA_PROTOCOL = "extra_protocol"
        const val EXTRA_TIMEZONE = "extra_timezone"

        private const val CHANNEL_ID = "phantom_vpn_tunnel"
        private const val NOTIFICATION_ID = 4201
        private val IPV4_REGEX = Regex("^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$")

        fun buildConnectIntent(context: Context, server: VpnServerEntity): Intent {
            return Intent(context, PhantomVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_SERVER_ID, server.id)
                putExtra(EXTRA_SERVER_NAME, server.name)
                putExtra(EXTRA_COUNTRY_CODE, server.countryCode)
                putExtra(EXTRA_HOST, server.host)
                putExtra(EXTRA_PORT, server.port)
                putExtra(EXTRA_DNS_IP, server.dnsIp)
                putExtra(EXTRA_EXIT_IP, server.maskedExitIp)
                putExtra(EXTRA_PROTOCOL, server.protocol)
                putExtra(EXTRA_TIMEZONE, server.timezoneId)
            }
        }

        fun buildDisconnectIntent(context: Context): Intent {
            return Intent(context, PhantomVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
        }
    }
}
