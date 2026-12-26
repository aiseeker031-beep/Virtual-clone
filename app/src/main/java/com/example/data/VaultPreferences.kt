package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.phantomDataStore: DataStore<Preferences> by preferencesDataStore(name = "phantom_prefs")

data class VaultSettingsState(
    val vpnAlwaysOn: Boolean = true,
    val darkTheme: Boolean = true,
    val hasVaultPin: Boolean = false,
    val autoMatchTimezone: Boolean = true,
    val blockTrackersGlobally: Boolean = true,
    val browserUserAgentPreset: String = "Pixel 9 Pro (Android 15)",
    val browserCustomUa: String = FingerprintEngine.DEFAULT_ANDROID_UA,
    val browserWebRtcMode: WebRtcMode = WebRtcMode.BLOCK_ALL,
    val browserCanvasNoise: Boolean = true,
    val browserCanvasSeed: String = "a9f4c21e7b08",
    val browserAudioNoise: Boolean = true,
    val browserAudioSeed: String = "3d81e54a9c2f",
    val browserCores: Int = 8,
    val browserMemoryGb: Int = 8
)

class VaultPreferences(private val context: Context) {
    private object Keys {
        val VPN_ALWAYS_ON = booleanPreferencesKey("vpn_always_on")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val AUTO_MATCH_TZ = booleanPreferencesKey("auto_match_tz")
        val BLOCK_TRACKERS = booleanPreferencesKey("block_trackers")
        val BROWSER_UA_PRESET = stringPreferencesKey("browser_ua_preset")
        val BROWSER_CUSTOM_UA = stringPreferencesKey("browser_custom_ua")
        val BROWSER_WEBRTC_MODE = stringPreferencesKey("browser_webrtc_mode")
        val BROWSER_CANVAS_NOISE = booleanPreferencesKey("browser_canvas_noise")
        val BROWSER_CANVAS_SEED = stringPreferencesKey("browser_canvas_seed")
        val BROWSER_AUDIO_NOISE = booleanPreferencesKey("browser_audio_noise")
        val BROWSER_AUDIO_SEED = stringPreferencesKey("browser_audio_seed")
        val BROWSER_CORES = intPreferencesKey("browser_cores")
        val BROWSER_MEMORY = intPreferencesKey("browser_memory")
    }

    val settingsFlow: Flow<VaultSettingsState> = context.phantomDataStore.data.map { prefs ->
        VaultSettingsState(
            vpnAlwaysOn = prefs[Keys.VPN_ALWAYS_ON] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            hasVaultPin = !prefs[Keys.VAULT_PIN_HASH].isNullOrEmpty(),
            autoMatchTimezone = prefs[Keys.AUTO_MATCH_TZ] ?: true,
            blockTrackersGlobally = prefs[Keys.BLOCK_TRACKERS] ?: true,
            browserUserAgentPreset = prefs[Keys.BROWSER_UA_PRESET] ?: "Pixel 9 Pro (Android 15)",
            browserCustomUa = prefs[Keys.BROWSER_CUSTOM_UA] ?: FingerprintEngine.DEFAULT_ANDROID_UA,
            browserWebRtcMode = runCatching {
                WebRtcMode.valueOf(prefs[Keys.BROWSER_WEBRTC_MODE] ?: WebRtcMode.BLOCK_ALL.name)
            }.getOrDefault(WebRtcMode.BLOCK_ALL),
            browserCanvasNoise = prefs[Keys.BROWSER_CANVAS_NOISE] ?: true,
            browserCanvasSeed = prefs[Keys.BROWSER_CANVAS_SEED] ?: "a9f4c21e7b08",
            browserAudioNoise = prefs[Keys.BROWSER_AUDIO_NOISE] ?: true,
            browserAudioSeed = prefs[Keys.BROWSER_AUDIO_SEED] ?: "3d81e54a9c2f",
            browserCores = prefs[Keys.BROWSER_CORES] ?: 8,
            browserMemoryGb = prefs[Keys.BROWSER_MEMORY] ?: 8
        )
    }

    suspend fun setVpnAlwaysOn(enabled: Boolean) {
        context.phantomDataStore.edit { it[Keys.VPN_ALWAYS_ON] = enabled }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.phantomDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setAutoMatchTimezone(enabled: Boolean) {
        context.phantomDataStore.edit { it[Keys.AUTO_MATCH_TZ] = enabled }
    }

    suspend fun setBlockTrackersGlobally(enabled: Boolean) {
        context.phantomDataStore.edit { it[Keys.BLOCK_TRACKERS] = enabled }
    }

    suspend fun updateBrowserFingerprint(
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
        context.phantomDataStore.edit { prefs ->
            prefs[Keys.BROWSER_UA_PRESET] = uaPreset
            prefs[Keys.BROWSER_CUSTOM_UA] = customUa
            prefs[Keys.BROWSER_WEBRTC_MODE] = webRtcMode.name
            prefs[Keys.BROWSER_CANVAS_NOISE] = canvasNoise
            prefs[Keys.BROWSER_CANVAS_SEED] = canvasSeed
            prefs[Keys.BROWSER_AUDIO_NOISE] = audioNoise
            prefs[Keys.BROWSER_AUDIO_SEED] = audioSeed
            prefs[Keys.BROWSER_CORES] = cores
            prefs[Keys.BROWSER_MEMORY] = memoryGb
        }
    }

    suspend fun rotateBrowserSeeds() {
        val preset = FingerprintEngine.USER_AGENT_PRESETS.random()
        context.phantomDataStore.edit { prefs ->
            prefs[Keys.BROWSER_UA_PRESET] = preset.label
            prefs[Keys.BROWSER_CUSTOM_UA] = preset.userAgent
            prefs[Keys.BROWSER_CANVAS_SEED] = FingerprintEngine.generateSeed()
            prefs[Keys.BROWSER_AUDIO_SEED] = FingerprintEngine.generateSeed()
            prefs[Keys.BROWSER_CORES] = preset.cores
            prefs[Keys.BROWSER_MEMORY] = preset.memoryGb
        }
    }

    suspend fun setVaultPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hashHex = sha256Hex("$saltHex:$pin")
        context.phantomDataStore.edit {
            it[Keys.VAULT_PIN_SALT] = saltHex
            it[Keys.VAULT_PIN_HASH] = hashHex
        }
    }

    suspend fun clearVaultPin() {
        context.phantomDataStore.edit {
            it.remove(Keys.VAULT_PIN_SALT)
            it.remove(Keys.VAULT_PIN_HASH)
        }
    }

    val pinVerificationFlow: Flow<Pair<String, String>> = context.phantomDataStore.data.map { prefs ->
        (prefs[Keys.VAULT_PIN_SALT] ?: "") to (prefs[Keys.VAULT_PIN_HASH] ?: "")
    }

    fun verifyPin(pin: String, saltHex: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return true
        return sha256Hex("$saltHex:$pin") == storedHash
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
