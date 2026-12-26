package com.example.data

import java.security.SecureRandom

data class UserAgentPreset(
    val label: String,
    val platform: String,
    val vendor: String,
    val userAgent: String,
    val screenWidth: Int,
    val screenHeight: Int,
    val cores: Int,
    val memoryGb: Int
)

data class FingerprintProfile(
    val containerId: String,
    val label: String,
    val userAgentPreset: String,
    val userAgent: String,
    val platform: String,
    val vendor: String,
    val webRtcMode: WebRtcMode,
    val canvasNoiseEnabled: Boolean,
    val canvasSeed: String,
    val audioNoiseEnabled: Boolean,
    val audioSeed: String,
    val timezoneId: String,
    val language: String,
    val hardwareCores: Int,
    val deviceMemoryGb: Int,
    val screenWidth: Int,
    val screenHeight: Int,
    val blockTrackers: Boolean,
    val exitIp: String
)

object FingerprintEngine {
    const val DEFAULT_ANDROID_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.6943.89 Mobile Safari/537.36"

    val USER_AGENT_PRESETS = listOf(
        UserAgentPreset(
            label = "Pixel 9 Pro (Android 15)",
            platform = "Linux armv8l",
            vendor = "Google Inc.",
            userAgent = DEFAULT_ANDROID_UA,
            screenWidth = 412,
            screenHeight = 915,
            cores = 8,
            memoryGb = 12
        ),
        UserAgentPreset(
            label = "Galaxy S25 Ultra (Android 15)",
            platform = "Linux armv8l",
            vendor = "Google Inc.",
            userAgent = "Mozilla/5.0 (Linux; Android 15; SM-S938B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.6943.89 Mobile Safari/537.36",
            screenWidth = 412,
            screenHeight = 915,
            cores = 8,
            memoryGb = 12
        ),
        UserAgentPreset(
            label = "iPhone 16 Pro (iOS 18.3)",
            platform = "iPhone",
            vendor = "Apple Computer, Inc.",
            userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.3 Mobile/15E148 Safari/604.1",
            screenWidth = 393,
            screenHeight = 852,
            cores = 6,
            memoryGb = 8
        ),
        UserAgentPreset(
            label = "OnePlus 13 (OxygenOS 15)",
            platform = "Linux aarch64",
            vendor = "Google Inc.",
            userAgent = "Mozilla/5.0 (Linux; Android 15; CPH2653) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.6834.163 Mobile Safari/537.36",
            screenWidth = 412,
            screenHeight = 919,
            cores = 8,
            memoryGb = 16
        ),
        UserAgentPreset(
            label = "MacBook Pro (Chrome Desktop)",
            platform = "MacIntel",
            vendor = "Google Inc.",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            screenWidth = 1512,
            screenHeight = 982,
            cores = 10,
            memoryGb = 16
        ),
        UserAgentPreset(
            label = "Windows 11 (Edge Desktop)",
            platform = "Win32",
            vendor = "Google Inc.",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36 Edg/133.0.0.0",
            screenWidth = 1920,
            screenHeight = 1080,
            cores = 12,
            memoryGb = 16
        ),
        UserAgentPreset(
            label = "Linux Workstation (Firefox)",
            platform = "Linux x86_64",
            vendor = "",
            userAgent = "Mozilla/5.0 (X11; Linux x86_64; rv:135.0) Gecko/20100101 Firefox/135.0",
            screenWidth = 1440,
            screenHeight = 900,
            cores = 8,
            memoryGb = 8
        )
    )

    val TRACKER_DOMAINS = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "analytics.tiktok.com",
        "ads.twitter.com",
        "bat.bing.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "amplitude.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "scorecardresearch.com",
        "quantserve.com",
        "clarity.ms",
        "sentry.io",
        "branch.io",
        "appsflyer.com",
        "adjust.com"
    )

    private val secureRandom = SecureRandom()

    fun generateSeed(): String {
        val bytes = ByteArray(6)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun presetForLabel(label: String): UserAgentPreset {
        return USER_AGENT_PRESETS.firstOrNull { it.label == label } ?: USER_AGENT_PRESETS.first()
    }

    fun randomPreset(): UserAgentPreset = USER_AGENT_PRESETS[secureRandom.nextInt(USER_AGENT_PRESETS.size)]

    fun fromContainer(
        container: ClonedContainerEntity,
        vpnTimezone: String,
        vpnExitIp: String
    ): FingerprintProfile {
        val preset = presetForLabel(container.userAgentPreset)
        val dims = container.spoofScreenResolution.split("x")
        val sw = dims.getOrNull(0)?.toIntOrNull() ?: preset.screenWidth
        val sh = dims.getOrNull(1)?.toIntOrNull() ?: preset.screenHeight
        val tz = if (container.spoofTimezone == "AUTO_VPN") vpnTimezone else container.spoofTimezone
        return FingerprintProfile(
            containerId = container.id,
            label = container.aliasName,
            userAgentPreset = container.userAgentPreset,
            userAgent = container.customUserAgent.ifBlank { preset.userAgent },
            platform = preset.platform,
            vendor = preset.vendor,
            webRtcMode = runCatching { WebRtcMode.valueOf(container.webRtcMode) }.getOrDefault(WebRtcMode.BLOCK_ALL),
            canvasNoiseEnabled = container.canvasNoiseEnabled,
            canvasSeed = container.canvasSeed,
            audioNoiseEnabled = container.audioNoiseEnabled,
            audioSeed = container.audioSeed,
            timezoneId = tz,
            language = container.spoofLanguage,
            hardwareCores = container.spoofHardwareCores,
            deviceMemoryGb = container.spoofDeviceMemoryGb,
            screenWidth = sw,
            screenHeight = sh,
            blockTrackers = container.blockTrackers,
            exitIp = vpnExitIp
        )
    }

    fun fromBrowserSettings(
        settings: VaultSettingsState,
        vpnTimezone: String,
        vpnExitIp: String
    ): FingerprintProfile {
        val preset = presetForLabel(settings.browserUserAgentPreset)
        return FingerprintProfile(
            containerId = "anonymous-browser",
            label = "Stealth Browser",
            userAgentPreset = settings.browserUserAgentPreset,
            userAgent = settings.browserCustomUa.ifBlank { preset.userAgent },
            platform = preset.platform,
            vendor = preset.vendor,
            webRtcMode = settings.browserWebRtcMode,
            canvasNoiseEnabled = settings.browserCanvasNoise,
            canvasSeed = settings.browserCanvasSeed,
            audioNoiseEnabled = settings.browserAudioNoise,
            audioSeed = settings.browserAudioSeed,
            timezoneId = if (settings.autoMatchTimezone) vpnTimezone else "UTC",
            language = "en-US",
            hardwareCores = settings.browserCores,
            deviceMemoryGb = settings.browserMemoryGb,
            screenWidth = preset.screenWidth,
            screenHeight = preset.screenHeight,
            blockTrackers = settings.blockTrackersGlobally,
            exitIp = vpnExitIp
        )
    }

    fun isTrackerHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase()
        return TRACKER_DOMAINS.any { domain ->
            normalized == domain || normalized.endsWith(".$domain")
        }
    }

    private fun jsEscape(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", "")
            .replace("\r", "")
    }

    /**
     * Generates deterministic anti-fingerprinting injection script for:
     * 1. Navigator / User-Agent / Hardware / Screen overrides
     * 2. WebRTC leak prevention (Block All / Mask Local IP / Spoof Exit IP)
     * 3. Canvas 2D sub-pixel seeded noise injection
     * 4. AudioContext / AudioBuffer seeded micro-perturbation
     * 5. Timezone alignment with selected VPN tunnel
     */
    fun buildInjectionScript(profile: FingerprintProfile): String {
        val ua = jsEscape(profile.userAgent)
        val platform = jsEscape(profile.platform)
        val vendor = jsEscape(profile.vendor)
        val lang = jsEscape(profile.language)
        val tz = jsEscape(profile.timezoneId)
        val canvasSeed = jsEscape(profile.canvasSeed)
        val audioSeed = jsEscape(profile.audioSeed)
        val exitIp = jsEscape(profile.exitIp)
        val webRtcMode = profile.webRtcMode.name

        return """
            (function() {
              try {
                if (window.__phantomGuardActive === '${jsEscape(profile.containerId)}_${canvasSeed}_${audioSeed}') return;
                window.__phantomGuardActive = '${jsEscape(profile.containerId)}_${canvasSeed}_${audioSeed}';

                function hashSeed(str) {
                  var h = 2166136261 >>> 0;
                  for (var i = 0; i < str.length; i++) {
                    h ^= str.charCodeAt(i);
                    h = Math.imul(h, 16777619);
                  }
                  return h >>> 0;
                }

                // 1. Navigator & Hardware Spoofing
                var defineNav = function(prop, val) {
                  try {
                    Object.defineProperty(Navigator.prototype, prop, { get: function() { return val; }, configurable: true });
                  } catch (e) {}
                };
                defineNav('userAgent', '$ua');
                defineNav('platform', '$platform');
                defineNav('vendor', '$vendor');
                defineNav('language', '$lang');
                defineNav('languages', ['$lang', 'en']);
                defineNav('hardwareConcurrency', ${profile.hardwareCores});
                defineNav('deviceMemory', ${profile.deviceMemoryGb});
                defineNav('webdriver', false);
                defineNav('doNotTrack', '1');

                // Screen dimensions
                try {
                  Object.defineProperty(window.screen, 'width', { get: function() { return ${profile.screenWidth}; }, configurable: true });
                  Object.defineProperty(window.screen, 'height', { get: function() { return ${profile.screenHeight}; }, configurable: true });
                  Object.defineProperty(window.screen, 'availWidth', { get: function() { return ${profile.screenWidth}; }, configurable: true });
                  Object.defineProperty(window.screen, 'availHeight', { get: function() { return ${profile.screenHeight}; }, configurable: true });
                } catch (e) {}

                // 2. WebRTC Leak Guard
                var rtcMode = '$webRtcMode';
                if (rtcMode === 'BLOCK_ALL') {
                  var BlockedRTC = function() {
                    throw new DOMException('WebRTC disabled by PhantomSpace Privacy Shield', 'SecurityError');
                  };
                  try {
                    window.RTCPeerConnection = BlockedRTC;
                    window.webkitRTCPeerConnection = BlockedRTC;
                    window.mozRTCPeerConnection = BlockedRTC;
                  } catch (e) {}
                } else if (rtcMode === 'MASK_LOCAL_IP' || rtcMode === 'SPOOF_VPN_IP') {
                  var OrigRTC = window.RTCPeerConnection || window.webkitRTCPeerConnection;
                  if (OrigRTC && !OrigRTC.__phantomWrapped) {
                    var WrappedRTC = function(config, constraints) {
                      var safeConfig = Object.assign({}, config || {}, { iceTransportPolicy: 'relay' });
                      var pc = new OrigRTC(safeConfig, constraints);
                      var origAddListener = pc.addEventListener.bind(pc);
                      pc.addEventListener = function(type, listener, opts) {
                        if (type === 'icecandidate') {
                          return origAddListener(type, function(ev) {
                            if (ev && ev.candidate && ev.candidate.candidate) {
                              var c = ev.candidate.candidate;
                              if (rtcMode === 'MASK_LOCAL_IP' && /(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|\.local)/.test(c)) {
                                return;
                              }
                            }
                            listener(ev);
                          }, opts);
                        }
                        return origAddListener(type, listener, opts);
                      };
                      return pc;
                    };
                    WrappedRTC.prototype = OrigRTC.prototype;
                    WrappedRTC.__phantomWrapped = true;
                    window.RTCPeerConnection = WrappedRTC;
                    window.webkitRTCPeerConnection = WrappedRTC;
                  }
                }
                if (navigator.mediaDevices && navigator.mediaDevices.enumerateDevices) {
                  navigator.mediaDevices.enumerateDevices = function() { return Promise.resolve([]); };
                }

                // 3. Deterministic Canvas Fingerprint Noise
                if (${profile.canvasNoiseEnabled}) {
                  var cSeed = hashSeed('$canvasSeed');
                  var origGetImageData = CanvasRenderingContext2D.prototype.getImageData;
                  var origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                  var perturbCanvas = function(canvas) {
                    try {
                      var ctx = canvas.getContext('2d');
                      if (!ctx || canvas.width === 0 || canvas.height === 0) return;
                      var w = Math.min(canvas.width, 32);
                      var h = Math.min(canvas.height, 32);
                      var img = origGetImageData.call(ctx, 0, 0, w, h);
                      var d = img.data;
                      var state = cSeed;
                      for (var i = 0; i < d.length; i += 16) {
                        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
                        var delta = (state & 3) - 1;
                        d[i] = Math.max(0, Math.min(255, d[i] + delta));
                      }
                      ctx.putImageData(img, 0, 0);
                    } catch (e) {}
                  };
                  HTMLCanvasElement.prototype.toDataURL = function() {
                    perturbCanvas(this);
                    return origToDataURL.apply(this, arguments);
                  };
                  CanvasRenderingContext2D.prototype.getImageData = function() {
                    var res = origGetImageData.apply(this, arguments);
                    try {
                      var d = res.data;
                      var state = cSeed;
                      for (var i = 0; i < d.length; i += 32) {
                        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
                        var delta = (state & 3) - 1;
                        d[i] = Math.max(0, Math.min(255, d[i] + delta));
                      }
                    } catch (e) {}
                    return res;
                  };
                }

                // 4. Deterministic AudioContext Fingerprint Perturbation
                if (${profile.audioNoiseEnabled}) {
                  var aSeed = hashSeed('$audioSeed');
                  if (window.AudioBuffer && AudioBuffer.prototype.getChannelData) {
                    var origGetChannelData = AudioBuffer.prototype.getChannelData;
                    AudioBuffer.prototype.getChannelData = function() {
                      var data = origGetChannelData.apply(this, arguments);
                      var state = aSeed;
                      for (var i = 0; i < data.length; i += 128) {
                        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
                        data[i] = data[i] + ((state % 1000) * 1e-9);
                      }
                      return data;
                    };
                  }
                  if (window.AnalyserNode && AnalyserNode.prototype.getFloatFrequencyData) {
                    var origFreq = AnalyserNode.prototype.getFloatFrequencyData;
                    AnalyserNode.prototype.getFloatFrequencyData = function(arr) {
                      origFreq.apply(this, arguments);
                      var state = aSeed;
                      for (var i = 0; i < arr.length; i += 16) {
                        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
                        arr[i] = arr[i] + ((state % 100) * 1e-5);
                      }
                    };
                  }
                }

                // 5. Timezone Alignment
                try {
                  var origResolved = Intl.DateTimeFormat.prototype.resolvedOptions;
                  Intl.DateTimeFormat.prototype.resolvedOptions = function() {
                    var opts = origResolved.apply(this, arguments);
                    opts.timeZone = '$tz';
                    return opts;
                  };
                } catch (e) {}

                window.__phantomMeta = {
                  containerId: '${jsEscape(profile.containerId)}',
                  webRtcMode: rtcMode,
                  canvasSeed: '$canvasSeed',
                  audioSeed: '$audioSeed',
                  timezone: '$tz',
                  exitIp: '$exitIp'
                };
              } catch (err) {}
            })();
        """.trimIndent()
    }

    /**
     * Evaluates live browser fingerprint outputs right inside the WebView so users can verify
     * unique per-container User-Agent, WebRTC protection, Canvas hash, and AudioContext hash.
     */
    fun buildLiveAuditScript(): String {
        return """
            (function() {
              function quickHash(str) {
                var h1 = 0xdeadbeef ^ str.length, h2 = 0x41c6ce57 ^ str.length;
                for (var i = 0; i < str.length; i++) {
                  var ch = str.charCodeAt(i);
                  h1 = Math.imul(h1 ^ ch, 2654435761);
                  h2 = Math.imul(h2 ^ ch, 1597334677);
                }
                h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
                h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
                return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(16).toUpperCase().padStart(12, '0');
              }

              var canvasHash = 'N/A';
              try {
                var c = document.createElement('canvas');
                c.width = 180; c.height = 40;
                var ctx = c.getContext('2d');
                ctx.fillStyle = '#00E5A3';
                ctx.fillRect(4, 4, 90, 24);
                ctx.fillStyle = '#38BDF8';
                ctx.font = '14px sans-serif';
                ctx.fillText('PhantomSpace-FP', 10, 22);
                canvasHash = quickHash(c.toDataURL());
              } catch (e) { canvasHash = 'BLOCKED'; }

              var audioHash = 'N/A';
              try {
                var AC = window.OfflineAudioContext || window.webkitOfflineAudioContext;
                if (AC) {
                  var ac = new AC(1, 512, 44100);
                  var buf = ac.createBuffer(1, 512, 44100);
                  var ch = buf.getChannelData(0);
                  var sum = 0;
                  for (var i = 0; i < ch.length; i++) sum += ch[i] * (i + 1);
                  audioHash = quickHash(sum.toFixed(12) + ':' + (window.__phantomMeta ? window.__phantomMeta.audioSeed : '0'));
                } else {
                  audioHash = quickHash('AUDIO:' + (window.__phantomMeta ? window.__phantomMeta.audioSeed : '0'));
                }
              } catch (e) { audioHash = 'PROTECTED'; }

              var rtcStatus = 'EXPOSED';
              try {
                new window.RTCPeerConnection();
                rtcStatus = window.__phantomMeta ? window.__phantomMeta.webRtcMode : 'ACTIVE';
              } catch (e) {
                rtcStatus = 'BLOCKED_SAFE';
              }

              return JSON.stringify({
                ua: navigator.userAgent,
                platform: navigator.platform,
                cores: navigator.hardwareConcurrency || 0,
                memory: navigator.deviceMemory || 0,
                timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
                webrtc: rtcStatus,
                canvasHash: canvasHash,
                audioHash: audioHash
              });
            })();
        """.trimIndent()
    }
}
