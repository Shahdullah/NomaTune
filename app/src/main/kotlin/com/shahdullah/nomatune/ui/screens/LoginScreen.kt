/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Based on ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.shahdullah.nomatune.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.JavascriptInterface
import android.content.Intent
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.RenderProcessGoneDetail
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.shahdullah.nomatune.LocalPlayerAwareWindowInsets
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.constants.AccountChannelHandleKey
import com.shahdullah.nomatune.constants.AccountEmailKey
import com.shahdullah.nomatune.constants.AccountNameKey
import com.shahdullah.nomatune.constants.DataSyncIdKey
import com.shahdullah.nomatune.constants.InnerTubeCookieKey
import com.shahdullah.nomatune.constants.VisitorDataKey
import com.shahdullah.nomatune.ui.component.IconButton
import com.shahdullah.nomatune.ui.utils.backToMain
import com.shahdullah.nomatune.utils.PreferenceStore
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.putLegacyPoToken
import com.shahdullah.nomatune.utils.rememberPreference
import com.shahdullah.nomatune.utils.reportException
import com.shahdullah.nomatune.utils.resetAuthWebViewSession
import com.shahdullah.nomatune.innertube.YouTube
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import timber.log.Timber
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val LOGIN_ROUTE = "login"
const val LOGIN_URL_ARGUMENT = "url"

fun buildLoginRoute(startUrl: String? = null): String {
    val resolvedUrl = startUrl?.trim().takeUnless { it.isNullOrBlank() } ?: return LOGIN_ROUTE
    return "$LOGIN_ROUTE?$LOGIN_URL_ARGUMENT=${Uri.encode(resolvedUrl)}"
}

private const val DEFAULT_LOGIN_URL = "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com"

/** How many times a sign-in screen may rebuild itself after its renderer died. */
private const val MAX_WEBVIEW_RESTARTS = 2

/** Name of the on-disk diagnostic log for the sign-in WebView. */
private const val WEBVIEW_LOG_FILE = "webview_login.log"

/** How many times the watchdog may reload a blank page before giving up. */
private const val MAX_WATCHDOG_RELOADS = 3

private val YOUTUBE_COOKIE_URLS = listOf(
    "https://music.youtube.com",
    "https://www.youtube.com",
    "https://youtube.com",
)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class, DelicateCoroutinesApi::class)
@Composable
fun LoginScreen(
    navController: NavController,
    startUrl: String? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    var visitorData by rememberPreference(VisitorDataKey, "")
    var dataSyncId by rememberPreference(DataSyncIdKey, "")
    var innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    var accountName by rememberPreference(AccountNameKey, "")
    var accountEmail by rememberPreference(AccountEmailKey, "")
    var accountChannelHandle by rememberPreference(AccountChannelHandleKey, "")

    var hasNavigated by remember { mutableStateOf(false) }

    var webView: WebView? = null

    // Bumped when the WebView's renderer process dies. It is the AndroidView `key`, so a fresh
    // WebView is built instead of the dead one being reused (reusing it throws).
    var webViewGeneration by remember { mutableStateOf(0) }

    // Set when the page reports a load error, so the screen can offer a retry instead of
    // leaving a blank white rectangle.
    var pageError by remember { mutableStateOf<String?>(null) }

    // Number of times the watchdog has reloaded a blank page this visit. Capped so a page
    // that will not render cannot loop forever.
    var watchdogReloads by remember { mutableStateOf(0) }

    // Append a line to the on-disk WebView diagnostic log and to logcat. The log is what
    // tells us what the sign-in page is actually doing when it goes blank.
    fun logWebView(message: String) {
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$stamp] $message"
        Timber.tag("LoginWebView").d(line)
        runCatching {
            val file = File(appContext.filesDir, WEBVIEW_LOG_FILE)
            file.appendText(line + "\n")
        }
    }

    // Share the diagnostic log so it can be sent for analysis.
    fun shareWebViewLog() {
        val text = runCatching {
            File(appContext.filesDir, WEBVIEW_LOG_FILE).readText()
        }.getOrDefault("(log is empty)")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "NomaTune sign-in WebView log:\n\n$text")
            putExtra(Intent.EXTRA_SUBJECT, "NomaTune sign-in WebView log")
        }
        // applicationContext is not an Activity, so the chooser needs NEW_TASK.
        val chooser = Intent.createChooser(intent, "Share WebView log")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(chooser) }
            .onFailure { Timber.tag("LoginWebView").e(it, "could not open the share sheet") }
    }

    // A new renderer means a new WebView: the crashed one can never be reloaded.
    key(webViewGeneration) {
    AndroidView(
        modifier = Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                val cookieManager = CookieManager.getInstance()
                // THE LIKELY CULPRIT. Google's sign-in flow hops accounts.google.com ->
                // youtube.com and back. Without third-party cookies enabled on THIS WebView,
                // the cookies set on that first hop are invisible on the hop back, so the page
                // renders its chrome and then blanks out while it waits for a session it can
                // never see. Every other WebView in this app already sets this; the login
                // WebView never did. Enable it before the first load.
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)
                logWebView("third-party cookies enabled for the login WebView")
                // Google's sign-in page runs BotGuard, a WebAssembly challenge. When the WebView's
                // renderer process dies while running it, every phone shows the same thing: the
                // page that was rendering turns into a blank white rectangle. Android's default
                // for that is to kill the whole app, which is the crash reported here.
                //
                // Returning true claims the failure: the dead view is dropped and a new WebView
                // (and renderer) is built, which loads the sign-in page again. If it dies a second
                // time we stop retrying and say so, instead of dying with it.
                // Google's page reports its own failures (CSP violations, blocked XHRs, BotGuard
                // errors) to the JS console. Those never reach WebViewClient, so capture them.
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                        logWebView("console[${msg.messageLevel()}] ${msg.message()} @${msg.lineNumber()}")
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        logWebView("onPageStarted: $url")
                        if (view === webView) pageError = null
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        logWebView("onRenderProcessGone: crashed=${detail.didCrash()} generation=$webViewGeneration")
                        // Do not call destroy()/removeAllViews() here: on a dead renderer those
                        // throw, and the view is already unusable. Dropping the reference is
                        // enough — the next generation builds a replacement.
                        webView = null
                        if (webViewGeneration < MAX_WEBVIEW_RESTARTS) {
                            webViewGeneration += 1
                        } else {
                            Toast.makeText(
                                context,
                                R.string.login_webview_failed,
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        return true
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: WebResourceError,
                    ) {
                        super.onReceivedError(view, request, error)
                        val url = request.url?.toString()
                        logWebView("onReceivedError: code=${error.errorCode} desc=${error.description} url=$url main=${request.isForMainFrame}")
                        if (view === webView && request.isForMainFrame) {
                            pageError = error.description?.toString()
                        }
                    }

                    override fun onReceivedHttpError(
                        view: WebView,
                        request: WebResourceRequest,
                        errorResponse: android.webkit.WebResourceResponse,
                    ) {
                        super.onReceivedHttpError(view, request, errorResponse)
                        logWebView("onReceivedHttpError: status=${errorResponse.statusCode} url=${request.url} main=${request.isForMainFrame}")
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        logWebView("shouldOverrideUrlLoading: ${request.url} (letting WebView handle it)")
                        return false
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        logWebView("onPageFinished: $url")
                        // A page from a WebView that has since been replaced (its renderer died)
                        // must not drive this screen: evaluating JavaScript on it throws.
                        if (view !== webView) return
                        val isYouTubePage = url?.contains("youtube.com", ignoreCase = true) == true
                        if (isYouTubePage) {
                            loadUrl("javascript:void((function(){try{var c=window.ytcfg;if(c&&c.get){var v=c.get('VISITOR_DATA');if(v){Android.onRetrieveVisitorData(v);return}}var y=window.yt&&window.yt.config_;if(y&&y.VISITOR_DATA){Android.onRetrieveVisitorData(y.VISITOR_DATA);return}var s=document.querySelectorAll('script');for(var i=0;i<s.length;i++){var m=s[i].textContent.match(/\"VISITOR_DATA\":\"([^\"]+)\"/);if(m){Android.onRetrieveVisitorData(m[1]);return}}}catch(e){}})())")
                            loadUrl("javascript:void((function(){try{var c=window.ytcfg;if(c&&c.get){var d=c.get('DATASYNC_ID');if(d){Android.onRetrieveDataSyncId(d);return}}var y=window.yt&&window.yt.config_;if(y&&y.DATASYNC_ID){Android.onRetrieveDataSyncId(y.DATASYNC_ID);return}var s=document.querySelectorAll('script');for(var i=0;i<s.length;i++){var m=s[i].textContent.match(/\"DATASYNC_ID\":\"([^\"]+)\"/);if(m){Android.onRetrieveDataSyncId(m[1]);return}}}catch(e){}})())")
                            loadUrl("javascript:void((function(){try{var c=window.ytcfg;if(c&&c.get){var t=c.get('PO_TOKEN');if(t){Android.onRetrievePoToken(t);return}}var s=document.querySelectorAll('script');for(var i=0;i<s.length;i++){var m=s[i].textContent.match(/\"PO_TOKEN\":\"([^\"]+)\"/);if(m){Android.onRetrievePoToken(m[1]);return}}}catch(e){}})())")
                        }

                        val mergedCookie = mergeYouTubeCookies(cookieManager, url)
                        if (!mergedCookie.isNullOrBlank()) {
                            innerTubeCookie = mergedCookie
                            coroutineScope.launch {
                                YouTube.accountInfo().onSuccess {
                                    accountName = it.name
                                    accountEmail = it.email.orEmpty()
                                    accountChannelHandle = it.channelHandle.orEmpty()

                                    if (!hasNavigated) {
                                        hasNavigated = true
                                        Toast.makeText(context, R.string.login_success, Toast.LENGTH_SHORT).show()
                                        navController.navigateUp()
                                    }
                                }.onFailure {
                                    reportException(it)
                                }
                            }
                        }
                    }
                }
                settings.apply {
                    javaScriptEnabled = true
                    // Google's sign-in needs DOM storage and a database; enable them explicitly
                    // rather than relying on defaults.
                    domStorageEnabled = true
                    databaseEnabled = true
                    loadsImagesAutomatically = true
                    // Google redirects through http in places; never let mixed content block it.
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportMultipleWindows(false)
                    mediaPlaybackRequiresUserGesture = false
                }
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onRetrieveVisitorData(newVisitorData: String?) {
                        if (!newVisitorData.isNullOrBlank()) {
                            visitorData = newVisitorData
                        }
                    }
                    @JavascriptInterface
                    fun onRetrieveDataSyncId(newDataSyncId: String?) {
                        if (!newDataSyncId.isNullOrBlank()) {
                            dataSyncId = newDataSyncId
                        }
                    }
                    @JavascriptInterface
                    fun onRetrievePoToken(newPoToken: String?) {
                        if (!newPoToken.isNullOrBlank()) {
                            PreferenceStore.launchEdit(context.dataStore) {
                                putLegacyPoToken(newPoToken)
                            }
                        }
                    }
                }, "Android")
                webView = this
                resetAuthWebViewSession(context, this, clearCookies = true) {
                    loadUrl(startUrl?.takeIf { it.isNotBlank() } ?: DEFAULT_LOGIN_URL)
                }
            }
        }
    )
    }

    // Watchdog: Google's sign-in page sometimes renders and then goes blank (white page,
    // footer only). Nothing in the WebView reports that, so check the page ourselves. If the
    // page has no visible text, log it and reload — a handful of times, then stop.
    LaunchedEffect(webViewGeneration) {
        while (isActive) {
            delay(5000)
            val current = webView ?: continue
            // Report EVERY tick, not only when the page looks blank. Silence was ambiguous:
            // it could mean "page is fine", "JavaScript never ran", or "the DOM has text but
            // nothing is painted". Those are three different bugs, so measure all of them.
            logWebView(
                "heartbeat: attached=${current.isAttachedToWindow} " +
                    "visible=${current.visibility == android.view.View.VISIBLE} " +
                    "size=${current.width}x${current.height} " +
                    "hwAccel=${current.isHardwareAccelerated}"
            )
            runCatching {
                current.evaluateJavascript(
                    "(function(){try{var b=document.body;return JSON.stringify({" +
                        "text:(b?b.innerText.length:-1)," +
                        "html:(b?b.innerHTML.length:-1)," +
                        "ready:document.readyState," +
                        "url:location.href.substring(0,80)});}catch(e){return 'ERR:'+e;}})()"
                ) { result ->
                    logWebView("heartbeat-js: $result")
                    val textLen = Regex("\"text\":(\\d+)").find(result ?: "")?.groupValues?.get(1)?.toIntOrNull()
                    if (textLen == 0 && watchdogReloads < MAX_WATCHDOG_RELOADS) {
                        watchdogReloads += 1
                        logWebView("WATCHDOG: empty page, reload #$watchdogReloads")
                        runCatching { current.reload() }
                    }
                }
            }
        }
    }

    // When the page reports a load error, show why and offer a retry instead of a blank page.
    if (pageError != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(androidx.compose.foundation.layout.PaddingValues(24.dp)),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.login_page_failed),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pageError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        pageError = null
                        webView?.reload()
                    },
                ) {
                    Text(text = stringResource(R.string.retry))
                }
            }
        }
    }

    TopAppBar(
        title = { Text(stringResource(R.string.login)) },
        actions = {
            IconButton(
                onClick = {
                    logWebView("manual reload requested")
                    pageError = null
                    webView?.reload()
                },
                onLongClick = {
                    logWebView("manual reload requested (long press)")
                    pageError = null
                    webView?.reload()
                },
            ) {
                Icon(
                    painterResource(R.drawable.sync),
                    contentDescription = stringResource(R.string.reload),
                )
            }
            IconButton(
                onClick = { shareWebViewLog() },
                onLongClick = { shareWebViewLog() },
            ) {
                Icon(
                    painterResource(R.drawable.share),
                    contentDescription = stringResource(R.string.share_log),
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }
}

private fun mergeYouTubeCookies(
    cookieManager: CookieManager,
    currentUrl: String? = null,
): String? {
    val cookieParts = linkedMapOf<String, String>()
    val candidateUrls = linkedSetOf<String>()

    currentUrl.toYouTubeCookieOrigin()?.let(candidateUrls::add)
    candidateUrls.addAll(YOUTUBE_COOKIE_URLS)

    cookieManager.flush()

    candidateUrls.forEach { url ->
        cookieManager.getCookie(url)
            ?.split(";")
            ?.map(String::trim)
            ?.filter(String::isNotBlank)
            ?.forEach { part ->
                val separatorIndex = part.indexOf('=')
                if (separatorIndex <= 0) return@forEach

                val key = part.substring(0, separatorIndex).trim()
                val value = part.substring(separatorIndex + 1).trim()
                if (key.isNotEmpty()) {
                    cookieParts[key] = value
                }
            }
    }

    return cookieParts.takeIf { it.isNotEmpty() }
        ?.entries
        ?.joinToString(separator = "; ") { (key, value) -> "$key=$value" }
}

private fun String?.toYouTubeCookieOrigin(): String? {
    val parsed = this?.let(Uri::parse) ?: return null
    val host = parsed.host?.lowercase() ?: return null
    if (host != "youtube.com" && !host.endsWith(".youtube.com")) return null

    val scheme = parsed.scheme
        ?.takeIf { it.equals("https", ignoreCase = true) || it.equals("http", ignoreCase = true) }
        ?: "https"

    return "$scheme://$host"
}
