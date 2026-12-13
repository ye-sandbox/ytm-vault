package dev.yesandbox.ytmvault.media

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import dev.yesandbox.ytmvault.domain.AudioStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val WEBVIEW_RESOLVE_TIMEOUT_MS = 15_000L
private const val DEFAULT_WEBVIEW_BITRATE_KBPS = 128

/**
 * Android [StreamFallbackResolver] that uses a headless [WebView] with the user's
 * authenticated YouTube Music cookies to capture a live `googlevideo.com` audio stream URL
 * complete with browser-generated PO-Token and deciphered `n`/signature parameters.
 */
class WebViewStreamFallbackResolver(
    private val context: Context,
    private val timeoutMs: Long = WEBVIEW_RESOLVE_TIMEOUT_MS,
) : StreamFallbackResolver {
    @SuppressLint("SetJavaScriptEnabled")
    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? {
        val deferred = CompletableDeferred<AudioStream?>()
        var webView: WebView? = null

        return try {
            withContext(Dispatchers.Main.immediate) {
                CookieManager.getInstance().setAcceptCookie(true)
                val view =
                    WebView(context.applicationContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webViewClient =
                            object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    val url = request?.url?.toString().orEmpty()
                                    parseAudioStreamFromRequestUrl(url = url, videoId = videoId)
                                        ?.let { stream -> deferred.complete(stream) }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                        loadUrl("https://music.youtube.com/watch?v=$videoId")
                    }
                webView = view
            }

            withTimeoutOrNull(timeoutMs) {
                deferred.await()
            }
        } finally {
            withContext(Dispatchers.Main.immediate) {
                webView?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    destroy()
                }
            }
        }
    }

    internal fun parseAudioStreamFromRequestUrl(
        url: String,
        videoId: String,
    ): AudioStream? {
        val uri =
            if (url.contains("googlevideo.com/videoplayback") && !url.contains("ump=1")) {
                runCatching { Uri.parse(url) }.getOrNull()
            } else {
                null
            }
        val mime = uri?.getQueryParameter("mime").orEmpty()
        return if (uri != null && mime.startsWith("audio/")) {
            val codec =
                when {
                    mime.contains("webm", ignoreCase = true) -> "opus"
                    mime.contains("mp4", ignoreCase = true) -> "aac"
                    else -> mime.substringAfter("audio/").ifBlank { "audio" }
                }
            val cleanUrl = stripRangeQueryParams(uri)
            AudioStream(
                videoId = videoId,
                streamUrl = cleanUrl,
                codec = codec,
                bitrateKbps = DEFAULT_WEBVIEW_BITRATE_KBPS,
                requiresAuthSession = true,
            )
        } else {
            null
        }
    }

    private fun stripRangeQueryParams(uri: Uri): String {
        val builder = uri.buildUpon().clearQuery()
        for (name in uri.queryParameterNames) {
            if (name != "range" && name != "rn" && name != "rbuf") {
                uri.getQueryParameters(name).forEach { value ->
                    builder.appendQueryParameter(name, value)
                }
            }
        }
        return builder.build().toString()
    }
}
