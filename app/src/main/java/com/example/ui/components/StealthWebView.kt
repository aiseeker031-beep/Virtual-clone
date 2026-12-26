package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.FingerprintEngine
import com.example.data.FingerprintProfile
import com.example.ui.FingerprintAuditResult
import org.json.JSONObject
import java.io.ByteArrayInputStream

class StealthWebController {
    var webView: WebView? = null
        internal set

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    fun reload() {
        webView?.reload()
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward() {
        webView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun clearAllAndReset(homeUrl: String) {
        val wv = webView ?: return
        wv.stopLoading()
        wv.clearCache(true)
        wv.clearFormData()
        wv.clearHistory()
        wv.loadUrl(homeUrl)
    }

    fun applyProfileAndReload(profile: FingerprintProfile) {
        val wv = webView ?: return
        wv.settings.userAgentString = profile.userAgent
        wv.evaluateJavascript(FingerprintEngine.buildInjectionScript(profile), null)
        wv.reload()
    }

    fun runLiveAudit(profile: FingerprintProfile, onResult: (FingerprintAuditResult) -> Unit) {
        val wv = webView ?: return
        // Ensure latest injection script is applied before probing
        wv.evaluateJavascript(FingerprintEngine.buildInjectionScript(profile)) {
            wv.evaluateJavascript(FingerprintEngine.buildLiveAuditScript()) { raw ->
                val parsed = parseAuditJson(raw)
                if (parsed != null) {
                    onResult(parsed)
                }
            }
        }
    }

    private fun parseAuditJson(rawValue: String?): FingerprintAuditResult? {
        if (rawValue.isNullOrBlank() || rawValue == "null") return null
        return runCatching {
            // evaluateJavascript returns a JSON-encoded string literal (quoted and escaped)
            val unwrapped = if (rawValue.startsWith("\"") && rawValue.endsWith("\"")) {
                JSONObject("{\"v\":$rawValue}").getString("v")
            } else {
                rawValue
            }
            val json = JSONObject(unwrapped)
            FingerprintAuditResult(
                userAgent = json.optString("ua", "Unknown"),
                platform = json.optString("platform", "Unknown"),
                cores = json.optInt("cores", 0),
                memoryGb = json.optInt("memory", 0),
                timezone = json.optString("timezone", "UTC"),
                webrtcStatus = json.optString("webrtc", "BLOCKED_SAFE"),
                canvasHash = json.optString("canvasHash", "N/A"),
                audioHash = json.optString("audioHash", "N/A")
            )
        }.getOrNull()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StealthWebView(
    initialUrl: String,
    profile: FingerprintProfile,
    controller: StealthWebController,
    isAnonymousMode: Boolean,
    onUrlChanged: (String) -> Unit,
    onTitleChanged: (String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onNavigationStateChanged: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onTrackerBlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfileHolder = remember { arrayOf(profile) }
    currentProfileHolder[0] = profile

    val webView = remember(context) {
        WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = !isAnonymousMode
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                setSupportMultipleWindows(false)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                userAgentString = profile.userAgent
            }

            val targetWebView = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(targetWebView, false)
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onProgressChanged(newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        onTitleChanged(title)
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return true
                    val scheme = uri.scheme?.lowercase()
                    // Hardened scheme allowlist: block file://, content://, javascript:, data:, intent:
                    return scheme != "http" && scheme != "https"
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val activeProfile = currentProfileHolder[0]
                    if (activeProfile.blockTrackers && FingerprintEngine.isTrackerHost(request?.url?.host)) {
                        onTrackerBlocked()
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val activeProfile = currentProfileHolder[0]
                    view?.settings?.userAgentString = activeProfile.userAgent
                    view?.evaluateJavascript(FingerprintEngine.buildInjectionScript(activeProfile), null)
                    if (!url.isNullOrBlank()) onUrlChanged(url)
                    if (view != null) {
                        onNavigationStateChanged(view.canGoBack(), view.canGoForward())
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val activeProfile = currentProfileHolder[0]
                    view?.evaluateJavascript(FingerprintEngine.buildInjectionScript(activeProfile), null)
                    if (!url.isNullOrBlank()) onUrlChanged(url)
                    if (view != null) {
                        onNavigationStateChanged(view.canGoBack(), view.canGoForward())
                    }
                }
            }

            loadUrl(initialUrl)
        }
    }

    LaunchedEffect(profile.userAgent, profile.canvasSeed, profile.audioSeed, profile.webRtcMode, profile.timezoneId) {
        webView.settings.userAgentString = profile.userAgent
        webView.evaluateJavascript(FingerprintEngine.buildInjectionScript(profile), null)
    }

    DisposableEffect(webView) {
        controller.webView = webView
        onDispose {
            controller.webView = null
            if (isAnonymousMode) {
                webView.clearCache(true)
                webView.clearHistory()
            }
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
    )
}
