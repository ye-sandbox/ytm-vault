package dev.yesandbox.ytmvault.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject
import org.json.JSONTokener

private const val YTM_HOME_URL = "https://music.youtube.com"
private const val YTCFG_EXTRACT_JS =
    "(function(){try{var c=window.ytcfg;if(!c||!c.get){return '{}';}" +
        "return JSON.stringify({authUser:String(c.get('SESSION_INDEX')||'0')," +
        "pageId:String(c.get('DATASYNC_ID')||'')});}catch(e){return '{}';}})();"

/**
 * Android embedded `WebView` login dialog capturing `music.youtube.com` cookies,
 * `X-Goog-AuthUser`, and Brand Account `pageId`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun YouTubeLoginDialog(
    onResult: (YouTubeLoginResult) -> Unit,
    modifier: Modifier,
) {
    var sessionCaptured by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { onResult(YouTubeLoginResult.Cancelled) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(text = "Sign in to YouTube Music") },
                    navigationIcon = {
                        TextButton(onClick = { onResult(YouTubeLoginResult.Cancelled) }) {
                            Text(text = "Close")
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        WebView(context).apply {
                            cookieManager.setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient =
                                object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean = false

                                    override fun onPageFinished(
                                        view: WebView?,
                                        url: String?,
                                    ) {
                                        super.onPageFinished(view, url)
                                        if (sessionCaptured || view == null) return
                                        val rawCookies = cookieManager.getCookie(YTM_HOME_URL).orEmpty()
                                        if (rawCookies.isBlank()) return

                                        val preliminary = YouTubeAuthSession.parseFromCookieHeader(rawCookies)
                                        if (preliminary != null) {
                                            view.evaluateJavascript(YTCFG_EXTRACT_JS) { jsResult ->
                                                if (sessionCaptured) return@evaluateJavascript
                                                val (authUser, pageId) = parseYtCfgResult(jsResult)
                                                val completed =
                                                    YouTubeAuthSession.parseFromCookieHeader(
                                                        cookieHeader = rawCookies,
                                                        authUser = authUser,
                                                        pageId = pageId,
                                                    )
                                                if (completed != null) {
                                                    sessionCaptured = true
                                                    cookieManager.flush()
                                                    onResult(YouTubeLoginResult.Success(completed))
                                                }
                                            }
                                        }
                                    }
                                }
                            loadUrl(YTM_HOME_URL)
                        }
                    },
                )
            }
        }
    }
}

internal fun parseYtCfgResult(rawJsResult: String?): Pair<String, String?> {
    if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return "0" to null
    return runCatching {
        val decoded = JSONTokener(rawJsResult).nextValue()
        val obj =
            when (decoded) {
                is String -> JSONObject(decoded)
                is JSONObject -> decoded
                else -> return@runCatching "0" to null
            }
        val authUser = obj.optString("authUser", "0").takeIf { it.isNotBlank() } ?: "0"
        val pageId = obj.optString("pageId", "").takeIf { it.isNotBlank() }
        authUser to pageId
    }.getOrElse { "0" to null }
}
