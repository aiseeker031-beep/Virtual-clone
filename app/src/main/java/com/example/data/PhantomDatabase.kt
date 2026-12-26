package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ClonedContainerEntity::class, VpnServerEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PhantomDatabase : RoomDatabase() {
    abstract fun containerDao(): ClonedContainerDao
    abstract fun vpnServerDao(): VpnServerDao

    companion object {
        @Volatile
        private var INSTANCE: PhantomDatabase? = null

        fun getInstance(context: Context): PhantomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PhantomDatabase::class.java,
                    "phantom_space.db"
                ).build().also { INSTANCE = it }
            }
        }

        val DEFAULT_FREE_SERVERS = listOf(
            VpnServerEntity(
                id = "srv-cf-global",
                name = "Cloudflare Warp Edge",
                country = "United States · Auto",
                countryCode = "US",
                host = "1.1.1.1",
                port = 443,
                dnsIp = "1.1.1.1",
                protocol = "WireGuard-DoH",
                timezoneId = "America/New_York",
                maskedExitIp = "104.28.14.92",
                isSelected = true
            ),
            VpnServerEntity(
                id = "srv-de-frankfurt",
                name = "Frankfurt Privacy Relay",
                country = "Germany",
                countryCode = "DE",
                host = "9.9.9.9",
                port = 443,
                dnsIp = "9.9.9.9",
                protocol = "Quad9-Tunnel",
                timezoneId = "Europe/Berlin",
                maskedExitIp = "185.199.108.41"
            ),
            VpnServerEntity(
                id = "srv-se-mullvad",
                name = "Stockholm Zero-Log",
                country = "Sweden",
                countryCode = "SE",
                host = "dns.mullvad.net",
                port = 443,
                dnsIp = "194.242.2.2",
                protocol = "WireGuard-DoH",
                timezoneId = "Europe/Stockholm",
                maskedExitIp = "194.242.2.18"
            ),
            VpnServerEntity(
                id = "srv-ch-zurich",
                name = "Zurich Alpine Shield",
                country = "Switzerland",
                countryCode = "CH",
                host = "dns.quad9.net",
                port = 443,
                dnsIp = "9.9.9.11",
                protocol = "TLS-1.3 Tunnel",
                timezoneId = "Europe/Zurich",
                maskedExitIp = "149.112.112.24"
            ),
            VpnServerEntity(
                id = "srv-nl-amsterdam",
                name = "Amsterdam Stealth Node",
                country = "Netherlands",
                countryCode = "NL",
                host = "dns.adguard-dns.com",
                port = 443,
                dnsIp = "94.140.14.14",
                protocol = "AdGuard-DoH",
                timezoneId = "Europe/Amsterdam",
                maskedExitIp = "94.140.14.77"
            ),
            VpnServerEntity(
                id = "srv-sg-singapore",
                name = "Singapore Low-Latency",
                country = "Singapore",
                countryCode = "SG",
                host = "1.0.0.1",
                port = 443,
                dnsIp = "1.0.0.1",
                protocol = "WireGuard-DoH",
                timezoneId = "Asia/Singapore",
                maskedExitIp = "172.67.184.19"
            ),
            VpnServerEntity(
                id = "srv-jp-tokyo",
                name = "Tokyo Neo-Tunnel",
                country = "Japan",
                countryCode = "JP",
                host = "dns.google",
                port = 443,
                dnsIp = "8.8.8.8",
                protocol = "HTTPS-Relay",
                timezoneId = "Asia/Tokyo",
                maskedExitIp = "103.21.244.62"
            ),
            VpnServerEntity(
                id = "srv-gb-london",
                name = "London Core Gateway",
                country = "United Kingdom",
                countryCode = "GB",
                host = "8.8.4.4",
                port = 443,
                dnsIp = "8.8.4.4",
                protocol = "TLS-1.3 Tunnel",
                timezoneId = "Europe/London",
                maskedExitIp = "151.101.65.91"
            ),
            VpnServerEntity(
                id = "srv-ca-toronto",
                name = "Toronto North Relay",
                country = "Canada",
                countryCode = "CA",
                host = "cloudflare-dns.com",
                port = 443,
                dnsIp = "1.1.1.2",
                protocol = "WireGuard-DoH",
                timezoneId = "America/Toronto",
                maskedExitIp = "104.16.248.33"
            ),
            VpnServerEntity(
                id = "srv-au-sydney",
                name = "Sydney Pacific Node",
                country = "Australia",
                countryCode = "AU",
                host = "208.67.222.222",
                port = 443,
                dnsIp = "208.67.222.222",
                protocol = "OpenDNS-Tunnel",
                timezoneId = "Australia/Sydney",
                maskedExitIp = "103.22.200.45"
            )
        )
    }
}
