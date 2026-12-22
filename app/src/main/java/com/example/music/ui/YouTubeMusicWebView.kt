package com.example.music.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

private fun isAllowedInWebView(uri: Uri): Boolean {
    val host = uri.host?.lowercase().orEmpty()
    return host.endsWith("youtube.com") ||
        host.endsWith("youtu.be") ||
        host.endsWith("google.com") ||
        host.endsWith("gstatic.com") ||
        host.endsWith("googleapis.com") ||
        host.endsWith("googleusercontent.com")
}

private fun isLikelySoftwareRendererEnvironment(): Boolean {
    val hw = Build.HARDWARE.orEmpty().lowercase()
    val fp = Build.FINGERPRINT.orEmpty().lowercase()
    val model = Build.MODEL.orEmpty().lowercase()
    val hasDriRenderNode = runCatching {
        File("/dev/dri/renderD128").exists() ||
            File("/dev/dri").listFiles()?.any { it.name.startsWith("renderD") } == true
    }.getOrDefault(false)
    if (!hasDriRenderNode) return true
    return hw.contains("ranchu") ||
        hw.contains("goldfish") ||
        hw.contains("vbox") ||
        hw.contains("cutf") ||
        hw.contains("vsoc") ||
        hw.contains("virtio") ||
        fp.startsWith("generic") ||
        fp.contains("emulator") ||
        model.contains("sdk_gphone") ||
        model.contains("emulator")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeMusicWebView(
    targetUrl: String,
    countryFlag: String,
    countryName: String,
    onOpenInApp: (String) -> Unit,
    onSwitchOffline: () -> Unit,
    onSwitchToOpenStream: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInstanceKey by remember { mutableIntStateOf(0) }
    val initialSoftwareEnv = remember { isLikelySoftwareRendererEnvironment() }
    var forceSoftwareLayer by remember { mutableStateOf(initialSoftwareEnv) }
    var userOptedIntoWebView by remember { mutableStateOf(!initialSoftwareEnv) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf(targetUrl) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var lastLoadedTarget by remember { mutableStateOf(targetUrl) }

    fun recreateWebView(useSoftwareLayer: Boolean = forceSoftwareLayer) {
        forceSoftwareLayer = useSoftwareLayer
        userOptedIntoWebView = true
        rendererCrashed = false
        hasError = false
        errorMessage = ""
        isLoading = true
        progress = 0
        canGoBack = false
        canGoForward = false
        lastLoadedTarget = targetUrl
        webViewRef?.let { old ->
            runCatching {
                (old.parent as? ViewGroup)?.removeView(old)
                old.stopLoading()
                old.loadUrl("about:blank")
                old.clearHistory()
                old.destroy()
            }
        }
        webViewRef = null
        webViewInstanceKey++
    }

    // Navigate when tab destination changes
    LaunchedEffect(targetUrl, webViewRef, rendererCrashed) {
        if (rendererCrashed) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        if (targetUrl != lastLoadedTarget) {
            lastLoadedTarget = targetUrl
            hasError = false
            runCatching { wv.loadUrl(targetUrl) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.let { wv ->
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
                webViewRef = null
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact official YouTube Music toolbar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                    enabled = canGoBack
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                    enabled = canGoForward
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YouTube Music",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Official web • $countryFlag $countryName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        webViewRef?.loadUrl("https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com/")
                    },
                    modifier = Modifier.testTag("ytmusic_web_signin_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Sign in to Google / YouTube Music",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (rendererCrashed || webViewRef == null) {
                            recreateWebView()
                        } else {
                            hasError = false
                            isLoading = true
                            runCatching { webViewRef?.reload() }.onFailure { recreateWebView() }
                        }
                    },
                    modifier = Modifier.testTag("ytmusic_web_reload_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    onClick = { onOpenInApp(currentUrl) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(48.dp)
                        .testTag("ytmusic_open_app_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open in YouTube Music app",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "App",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (userOptedIntoWebView && isLoading && !hasError) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!userOptedIntoWebView && !rendererCrashed && !hasError) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MusicStateCard(
                            icon = Icons.Rounded.AccountCircle,
                            title = "YouTube Music Safe Mode",
                            message = "This device or emulator does not expose a hardware GPU render node, so the embedded web player is paused automatically to prevent renderer crashes. Use Open Stream for native playback, open the YouTube Music app, or load the web player manually.",
                            primaryActionLabel = if (onSwitchToOpenStream != null) {
                                "Use Open Stream"
                            } else {
                                "Open YouTube Music App"
                            },
                            onPrimaryAction = {
                                if (onSwitchToOpenStream != null) {
                                    onSwitchToOpenStream()
                                } else {
                                    onOpenInApp(currentUrl)
                                }
                            },
                            secondaryActionLabel = "Load Web Player Anyway",
                            onSecondaryAction = { recreateWebView(useSoftwareLayer = true) }
                        )
                    }
                }
            } else if (!rendererCrashed) {
                key(webViewInstanceKey) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                // Avoid Chromium GPU renderer crashes when no hardware rendernode is available.
                                if (forceSoftwareLayer) {
                                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                }

                                runCatching {
                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)
                                }

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    setSupportZoom(false)
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                        isLoading = newProgress < 100
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        if (url != null) currentUrl = url
                                        isLoading = true
                                        hasError = false
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (url != null) currentUrl = url
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                        isLoading = false
                                        runCatching { CookieManager.getInstance().flush() }
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        return if (uri.scheme == "https" && isAllowedInWebView(uri)) {
                                            false
                                        } else {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, uri).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                            true
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            hasError = true
                                            isLoading = false
                                            errorMessage = error?.description?.toString()
                                                ?.takeIf { it.isNotBlank() }
                                                ?: "Unable to reach YouTube Music right now."
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        handler?.cancel()
                                        hasError = true
                                        isLoading = false
                                        errorMessage = "Secure connection (SSL) verification failed."
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        // Recover gracefully without crashing the host app.
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            detail?.didCrash()
                                        }
                                        isLoading = false
                                        rendererCrashed = true
                                        hasError = true
                                        forceSoftwareLayer = true
                                        errorMessage = "The embedded YouTube Music web renderer stopped unexpectedly."
                                        if (webViewRef === view) {
                                            webViewRef = null
                                        }
                                        runCatching {
                                            (view?.parent as? ViewGroup)?.removeView(view)
                                            view?.destroy()
                                        }
                                        return true
                                    }
                                }

                                webViewRef = this
                                post {
                                    if (webViewRef === this) {
                                        runCatching { loadUrl(targetUrl) }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            if (hasError || rendererCrashed) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MusicStateCard(
                            icon = Icons.Rounded.CloudOff,
                            title = if (rendererCrashed) "Web Player Interrupted" else "YouTube Music Unavailable",
                            message = "$errorMessage\nRetry in safe mode, switch to Open Stream for native playback, or open the YouTube Music app.",
                            primaryActionLabel = "Retry",
                            onPrimaryAction = {
                                if (rendererCrashed || webViewRef == null) {
                                    recreateWebView(useSoftwareLayer = true)
                                } else {
                                    hasError = false
                                    isLoading = true
                                    runCatching { webViewRef?.loadUrl(targetUrl) }
                                        .onFailure { recreateWebView(useSoftwareLayer = true) }
                                }
                            },
                            secondaryActionLabel = if (onSwitchToOpenStream != null) {
                                "Switch to Open Stream"
                            } else {
                                "Switch to Offline Music"
                            },
                            onSecondaryAction = {
                                if (onSwitchToOpenStream != null) {
                                    onSwitchToOpenStream()
                                } else {
                                    onSwitchOffline()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
