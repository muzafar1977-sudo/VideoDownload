package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.engine.InstagramCookieManager
import com.example.data.engine.MediaEngine
import com.example.data.i18n.LocalAppStrings
import com.example.data.model.SupportedPlatform
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.LocalAppColors

private const val INSTAGRAM_LOGIN_URL = "https://www.instagram.com/accounts/login/"

private fun isAllowedInstagramHost(host: String?): Boolean {
    if (host.isNullOrBlank()) return false
    val lower = host.lowercase()
    return lower == "instagram.com" ||
        lower.endsWith(".instagram.com") ||
        lower.endsWith(".cdninstagram.com") ||
        lower == "facebook.com" ||
        lower.endsWith(".facebook.com") ||
        lower.endsWith(".fbcdn.net") ||
        lower == "meta.com" ||
        lower.endsWith(".meta.com")
}

/**
 * Official Instagram WebView login dialog.
 * - Uses full mobile Chrome User-Agent (not default WebView UA).
 * - Shows live loading progress bar until onPageFinished.
 * - Displays real error + retry button instead of a blank/black screen.
 * - Auto-detects login via sessionid cookie, saves Netscape cookies.txt, and closes cleanly.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InstagramLoginDialog(
    onLoginSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalAppColors.current

    var pageProgress by remember { mutableIntStateOf(0) }
    var isPageLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var handledSuccess by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun tryCaptureCookies() {
        if (handledSuccess) return
        val saved = InstagramCookieManager.saveCookiesFromWebView(context)
        if (saved) {
            handledSuccess = true
            onLoginSuccess()
        }
    }

    fun checkSessionCookieAndFinish() {
        if (handledSuccess) return
        val cm = CookieManager.getInstance()
        val rawWww = cm.getCookie("https://www.instagram.com/")
        val rawRoot = cm.getCookie("https://instagram.com/")
        if (InstagramCookieManager.hasSessionIdInHeader(rawWww) ||
            InstagramCookieManager.hasSessionIdInHeader(rawRoot)
        ) {
            tryCaptureCookies()
        }
    }

    fun retryLoad() {
        loadError = null
        isPageLoading = true
        pageProgress = 10
        webViewRef?.loadUrl(INSTAGRAM_LOGIN_URL)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgDeep)
                .statusBarsPadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBgElevated)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ig_login_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeLabel,
                            tint = colors.textPrimary
                        )
                    }
                    PlatformCircleIcon(platform = SupportedPlatform.INSTAGRAM, size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.igLoginButton,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryGradient)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .clickable { tryCaptureCookies() }
                        .padding(horizontal = 12.dp)
                        .testTag("ig_login_done_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.okLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = Color.White
                        )
                    }
                }
            }

            // Loading progress bar visible until onPageFinished
            if (isPageLoading) {
                LinearProgressIndicator(
                    progress = { (pageProgress.coerceIn(5, 100)) / 100f },
                    color = BrightSkyBlue,
                    trackColor = colors.cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("ig_login_progress_bar")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.White)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(AndroidColor.WHITE)
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)

                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)

                            @Suppress("DEPRECATION")
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                loadsImagesAutomatically = true
                                blockNetworkImage = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                javaScriptCanOpenWindowsAutomatically = true
                                setSupportMultipleWindows(false)
                                cacheMode = WebSettings.LOAD_DEFAULT
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                                allowFileAccess = false
                                allowContentAccess = false
                                userAgentString = MediaEngine.MOBILE_BROWSER_USER_AGENT
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    pageProgress = newProgress
                                    if (newProgress >= 100) {
                                        isPageLoading = false
                                        checkSessionCookieAndFinish()
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    if (uri.scheme != "https") return true
                                    return !isAllowedInstagramHost(uri.host)
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    isPageLoading = true
                                    loadError = null
                                }

                                override fun onPageCommitVisible(view: WebView?, url: String?) {
                                    super.onPageCommitVisible(view, url)
                                    checkSessionCookieAndFinish()
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    url: String?,
                                    isReload: Boolean
                                ) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    checkSessionCookieAndFinish()
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isPageLoading = false
                                    pageProgress = 100
                                    checkSessionCookieAndFinish()
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        isPageLoading = false
                                        loadError = "${error?.errorCode ?: -1}: ${error?.description ?: "Failed to load Instagram login page"}\nURL: ${request.url}"
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    super.onReceivedHttpError(view, request, errorResponse)
                                    if (request?.isForMainFrame == true) {
                                        val code = errorResponse?.statusCode ?: 0
                                        if (code >= 400) {
                                            isPageLoading = false
                                            loadError = "HTTP $code: ${errorResponse?.reasonPhrase ?: "Error"}\nURL: ${request.url}"
                                        }
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    handler?.cancel()
                                    isPageLoading = false
                                    loadError = "SSL error (${error?.primaryError ?: -1}): ${error?.url.orEmpty()}"
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    isPageLoading = false
                                    loadError = "WebView renderer stopped (didCrash=${detail?.didCrash()})"
                                    return true
                                }
                            }

                            loadUrl(INSTAGRAM_LOGIN_URL)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ig_login_webview")
                )

                // Visible error state + retry button (never black/blank screen)
                val currentError = loadError
                if (currentError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.bgDeep)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.errDownloadFailed,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.dangerColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = currentError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("ig_login_error_text")
                            )
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primaryGradient)
                                    .clickable { retryLoad() }
                                    .padding(horizontal = 24.dp)
                                    .testTag("ig_login_retry_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.retryButton,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.let { wv ->
                    wv.stopLoading()
                    wv.destroy()
                }
                webViewRef = null
            }
        }
    }
}
