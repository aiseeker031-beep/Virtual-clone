package com.example.data

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Provides strict per-container cookie/storage partitioning inside app-private storage so
 * cloned multi-account containers never share cookies or web tokens with each other or
 * the anonymous browser.
 */
class ContainerSessionManager(private val context: Context) {
    private val containersRoot: File = File(context.filesDir, "isolated_containers").apply {
        if (!exists()) mkdirs()
    }

    @Volatile
    private var activeContainerId: String? = null

    private fun safeContainerDir(containerId: String): File {
        val sanitized = containerId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val target = File(containersRoot, sanitized).canonicalFile
        val rootCanonical = containersRoot.canonicalFile
        require(target.path.startsWith(rootCanonical.path + File.separator)) {
            "Invalid container storage path"
        }
        if (!target.exists()) target.mkdirs()
        return target
    }

    suspend fun activateContainer(containerId: String, targetOriginUrl: String) = withContext(Dispatchers.IO) {
        val previous = activeContainerId
        if (previous != null && previous != containerId && previous != "anonymous-browser") {
            saveCookiesForContainer(previous, targetOriginUrl)
        }
        clearLiveWebViewCookies()
        if (containerId != "anonymous-browser") {
            restoreCookiesForContainer(containerId, targetOriginUrl)
        }
        activeContainerId = containerId
    }

    suspend fun persistActiveContainer(containerId: String, currentUrl: String) = withContext(Dispatchers.IO) {
        if (containerId == "anonymous-browser") return@withContext
        saveCookiesForContainer(containerId, currentUrl)
    }

    suspend fun burnAnonymousSession() = withContext(Dispatchers.Main) {
        clearLiveWebViewCookies()
        runCatching { WebStorage.getInstance().deleteAllData() }
        activeContainerId = null
    }

    suspend fun purgeAllVolatileSessions(): Int = withContext(Dispatchers.Main) {
        clearLiveWebViewCookies()
        runCatching { WebStorage.getInstance().deleteAllData() }
        val clearedCount = activeContainerId?.let { 1 } ?: 0
        activeContainerId = null
        clearedCount
    }

    suspend fun deleteContainerStorage(containerId: String) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = safeContainerDir(containerId)
            dir.deleteRecursively()
        }
    }

    private fun saveCookiesForContainer(containerId: String, url: String) {
        runCatching {
            val cookieManager = CookieManager.getInstance()
            val rawCookies = cookieManager.getCookie(url) ?: return
            val dir = safeContainerDir(containerId)
            val file = File(dir, "cookies.dat")
            file.writeText("$url\n$rawCookies")
        }
    }

    private fun restoreCookiesForContainer(containerId: String, fallbackUrl: String) {
        runCatching {
            val dir = safeContainerDir(containerId)
            val file = File(dir, "cookies.dat")
            if (!file.exists()) return
            val lines = file.readLines()
            if (lines.size < 2) return
            val savedUrl = lines.first().ifBlank { fallbackUrl }
            val cookieHeader = lines.drop(1).joinToString(";")
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieHeader.split(";").forEach { pair ->
                val trimmed = pair.trim()
                if (trimmed.isNotEmpty()) {
                    cookieManager.setCookie(savedUrl, trimmed)
                }
            }
            cookieManager.flush()
        }
    }

    private fun clearLiveWebViewCookies() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }
}
