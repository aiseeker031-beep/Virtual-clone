package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val suggestedUrl: String,
    val category: String
)

object KnownAppCatalog {
    private val knownWebMap: Map<String, Pair<String, String>> = mapOf(
        "com.instagram.android" to ("https://www.instagram.com" to "Social"),
        "com.whatsapp" to ("https://web.whatsapp.com" to "Messaging"),
        "com.whatsapp.w4b" to ("https://web.whatsapp.com" to "Messaging"),
        "com.facebook.katana" to ("https://m.facebook.com" to "Social"),
        "com.facebook.orca" to ("https://www.messenger.com" to "Messaging"),
        "com.twitter.android" to ("https://x.com" to "Social"),
        "org.telegram.messenger" to ("https://web.telegram.org" to "Messaging"),
        "com.zhiliaoapp.musically" to ("https://www.tiktok.com" to "Social"),
        "com.ss.android.ugc.trill" to ("https://www.tiktok.com" to "Social"),
        "com.discord" to ("https://discord.com/app" to "Messaging"),
        "com.reddit.frontpage" to ("https://www.reddit.com" to "Social"),
        "com.linkedin.android" to ("https://www.linkedin.com" to "Work"),
        "com.google.android.gm" to ("https://mail.google.com" to "Work"),
        "com.google.android.youtube" to ("https://m.youtube.com" to "Media"),
        "com.pinterest" to ("https://www.pinterest.com" to "Social"),
        "tv.twitch.android.app" to ("https://m.twitch.tv" to "Media"),
        "com.snapchat.android" to ("https://web.snapchat.com" to "Social"),
        "com.spotify.music" to ("https://open.spotify.com" to "Media"),
        "com.amazon.mShop.android.shopping" to ("https://www.amazon.com" to "Shopping"),
        "com.ebay.mobile" to ("https://www.ebay.com" to "Shopping"),
        "com.github.android" to ("https://github.com" to "Work"),
        "com.Slack" to ("https://app.slack.com" to "Work"),
        "notion.id" to ("https://www.notion.so" to "Work"),
        "com.android.chrome" to ("https://duckduckgo.com" to "Browser"),
        "org.mozilla.firefox" to ("https://duckduckgo.com" to "Browser"),
        "com.brave.browser" to ("https://search.brave.com" to "Browser")
    )

    val QUICK_WEB_APPS = listOf(
        Triple("Instagram", "https://www.instagram.com", "com.instagram.android"),
        Triple("X / Twitter", "https://x.com", "com.twitter.android"),
        Triple("Telegram Web", "https://web.telegram.org", "org.telegram.messenger"),
        Triple("Discord", "https://discord.com/app", "com.discord"),
        Triple("Reddit", "https://www.reddit.com", "com.reddit.frontpage"),
        Triple("TikTok", "https://www.tiktok.com", "com.zhiliaoapp.musically"),
        Triple("WhatsApp Web", "https://web.whatsapp.com", "com.whatsapp"),
        Triple("Facebook", "https://m.facebook.com", "com.facebook.katana"),
        Triple("LinkedIn", "https://www.linkedin.com", "com.linkedin.android"),
        Triple("Twitch", "https://m.twitch.tv", "tv.twitch.android.app")
    )

    fun resolveSuggestedUrl(packageName: String, appLabel: String): Pair<String, String> {
        knownWebMap[packageName]?.let { return it }
        val cleanName = appLabel.lowercase().replace(Regex("[^a-z0-9]"), "")
        val query = java.net.URLEncoder.encode(appLabel, "UTF-8")
        return if (cleanName.length in 3..18 && knownWebMap.values.none { it.first.contains(cleanName) }) {
            "https://duckduckgo.com/?q=$query+login" to "Installed App"
        } else {
            "https://duckduckgo.com/?q=$query" to "Installed App"
        }
    }
}

class InstalledAppsRepository(private val context: Context) {
    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName
        val resolved = runCatching {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        val seenPackages = HashSet<String>()
        resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == selfPkg || !seenPackages.add(pkg)) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val (url, category) = KnownAppCatalog.resolveSuggestedUrl(pkg, label)
            InstalledAppInfo(
                packageName = pkg,
                appName = label,
                icon = icon,
                suggestedUrl = url,
                category = category
            )
        }.sortedBy { it.appName.lowercase() }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
    }
}
