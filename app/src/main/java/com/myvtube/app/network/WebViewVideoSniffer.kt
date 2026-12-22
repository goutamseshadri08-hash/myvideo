package com.myvtube.app.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URI
import kotlin.coroutines.resume

object WebViewVideoSniffer {

    private val VIDEO_EXT_REGEX = Regex(
        """\.(?:mp4|m3u8|mpd|webm|mov|m4v|mkv)(?:\?|$)""",
        RegexOption.IGNORE_CASE
    )

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniff(
        context: Context,
        pageUrl: String,
        timeoutMs: Long = 8000L
    ): List<ExtractedVideo> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val handler = Handler(Looper.getMainLooper())
            val found = linkedMapOf<String, ExtractedVideo>()
            val domain = try {
                URI(pageUrl).host?.removePrefix("www.") ?: "web"
            } catch (_: Exception) {
                "web"
            }
            var pageTitle = domain
            var finished = false
            var webView: WebView? = null

            fun detectType(url: String): String {
                val lower = url.lowercase()
                return when {
                    lower.contains(".m3u8") -> "HLS"
                    lower.contains(".mpd") -> "DASH"
                    lower.contains(".mp4") -> "MP4"
                    lower.contains(".webm") -> "WEBM"
                    lower.contains(".mkv") -> "MKV"
                    else -> "VIDEO"
                }
            }

            fun addCandidate(streamUrl: String, title: String? = null, thumb: String? = null) {
                val clean = streamUrl.trim()
                if (!clean.startsWith("http")) return
                if (found.containsKey(clean)) return
                found[clean] = ExtractedVideo(
                    title = title?.takeIf { it.isNotBlank() } ?: pageTitle,
                    originalUrl = pageUrl,
                    streamUrl = clean,
                    thumbnailUrl = thumb?.takeIf { it.startsWith("http") },
                    sourceDomain = domain,
                    mediaType = detectType(clean),
                    isWebEmbed = false
                )
            }

            fun finishUp() {
                if (finished) return
                finished = true
                handler.removeCallbacksAndMessages(null)
                webView?.apply {
                    stopLoading()
                    destroy()
                }
                webView = null
                if (cont.isActive) {
                    cont.resume(found.values.take(50))
                }
            }

            val domExtractJs = """
                (function() {
                    var results = [];
                    var title = document.title || '';
                    var ogImg = (document.querySelector('meta[property="og:image"]') || {}).content || '';
                    document.querySelectorAll('video').forEach(function(v, idx) {
                        var poster = v.poster || ogImg;
                        if (v.src && v.src.startsWith('http')) {
                            results.push({url: v.src, title: title + (idx > 0 ? ' (' + (idx+1) + ')' : ''), thumb: poster});
                        }
                        if (v.currentSrc && v.currentSrc.startsWith('http')) {
                            results.push({url: v.currentSrc, title: title, thumb: poster});
                        }
                        v.querySelectorAll('source').forEach(function(s) {
                            if (s.src && s.src.startsWith('http')) {
                                results.push({url: s.src, title: title, thumb: poster});
                            }
                        });
                    });
                    document.querySelectorAll('[data-src], [data-video-url], [data-mp4]').forEach(function(el) {
                        ['data-src', 'data-video-url', 'data-mp4'].forEach(function(attr) {
                            var val = el.getAttribute(attr);
                            if (val && val.startsWith('http') && /\.(mp4|m3u8|mpd|webm|mov)/i.test(val)) {
                                results.push({url: val, title: title, thumb: ogImg});
                            }
                        });
                    });
                    return JSON.stringify(results);
                })();
            """.trimIndent()

            try {
                val wv = WebView(context).apply {
                    val webViewInstance = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(webViewInstance, true)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString().orEmpty()
                            if (reqUrl.startsWith("http") && VIDEO_EXT_REGEX.containsMatchIn(reqUrl)) {
                                handler.post { addCandidate(reqUrl) }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            view?.title?.takeIf { it.isNotBlank() }?.let { pageTitle = it }
                            handler.postDelayed({
                                if (finished) return@postDelayed
                                view?.evaluateJavascript(domExtractJs) { jsonStr ->
                                    try {
                                        val unescaped = jsonStr
                                            ?.trim()
                                            ?.removeSurrounding("\"")
                                            ?.replace("\\\"", "\"")
                                            ?.replace("\\\\", "\\")
                                            ?: "[]"
                                        val arr = JSONArray(unescaped)
                                        for (i in 0 until arr.length()) {
                                            val obj = arr.optJSONObject(i) ?: continue
                                            addCandidate(
                                                streamUrl = obj.optString("url"),
                                                title = obj.optString("title"),
                                                thumb = obj.optString("thumb")
                                            )
                                        }
                                    } catch (_: Exception) {
                                    }
                                    finishUp()
                                } ?: finishUp()
                            }, 2500L)
                        }
                    }
                }
                webView = wv
                wv.loadUrl(pageUrl)
                handler.postDelayed({ finishUp() }, timeoutMs)

                cont.invokeOnCancellation {
                    handler.post { finishUp() }
                }
            } catch (_: Exception) {
                finishUp()
            }
        }
    }
}
