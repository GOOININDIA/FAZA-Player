package com.example.ui.screens

import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.net.http.SslError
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.openEmailIntent
import com.example.ui.components.openExternalUrl

@Composable
fun PrivacyPolicyWebViewScreen(
    url: String = FazaContactLinks.PRIVACY_POLICY,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val backgroundArgb = MaterialTheme.colorScheme.background.toArgb()

    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasLoadError by remember { mutableStateOf(false) }
    var loadErrorDetail by remember { mutableStateOf<String?>(null) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var webViewInstanceKey by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun recreateWebView() {
        hasLoadError = false
        loadErrorDetail = null
        rendererCrashed = false
        isLoading = true
        loadProgress = 0
        webViewRef = null
        webViewInstanceKey++
    }

    BackHandler {
        val currentWebView = webViewRef
        val canNavigateBack = runCatching {
            !rendererCrashed && currentWebView != null && currentWebView.canGoBack()
        }.getOrDefault(false)
        if (canNavigateBack) {
            runCatching { currentWebView?.goBack() }
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .testTag("privacy_policy_webview_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("privacy_webview_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = url.removePrefix("https://").trimEnd('/'),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    if (rendererCrashed || webViewRef == null) {
                        recreateWebView()
                    } else {
                        hasLoadError = false
                        loadErrorDetail = null
                        isLoading = true
                        runCatching { webViewRef?.reload() }.onFailure { recreateWebView() }
                    }
                },
                modifier = Modifier.testTag("privacy_webview_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.privacy_policy_refresh)
                )
            }
            IconButton(
                onClick = { openExternalUrl(context, url) },
                modifier = Modifier.testTag("privacy_webview_open_external_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.privacy_policy_open_browser)
                )
            }
        }

        if (isLoading && !hasLoadError && !rendererCrashed) {
            LinearProgressIndicator(
                progress = { (loadProgress.coerceIn(5, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (!rendererCrashed) {
                key(webViewInstanceKey) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("privacy_policy_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(backgroundArgb)
                                // Static Privacy Policy HTML renders reliably with software compositing,
                                // avoiding Chromium GPU renderer crashes on constrained devices/emulators.
                                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                settings.apply {
                                    javaScriptEnabled = false
                                    domStorageEnabled = false
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    setSupportZoom(true)
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        if (newProgress >= 100) {
                                            isLoading = false
                                        }
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(
                                        view: WebView?,
                                        pageUrl: String?,
                                        favicon: Bitmap?
                                    ) {
                                        isLoading = true
                                        hasLoadError = false
                                        loadErrorDetail = null
                                    }

                                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                        isLoading = false
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUri = request?.url ?: return false
                                        val targetUrl = targetUri.toString()
                                        val scheme = targetUri.scheme?.lowercase().orEmpty()

                                        if (scheme == "mailto") {
                                            val email = targetUri.schemeSpecificPart
                                                ?.substringBefore("?")
                                                .orEmpty()
                                            if (email.isNotBlank()) {
                                                openEmailIntent(
                                                    ctx,
                                                    email,
                                                    "FAZA Player Privacy Inquiry"
                                                )
                                            }
                                            return true
                                        }

                                        // Keep the official Privacy Policy page inside the WebView
                                        if (scheme == "https" &&
                                            targetUri.host.equals("gooinindia.github.io", ignoreCase = true) &&
                                            targetUri.path.orEmpty().startsWith("/FAZA-Player", ignoreCase = true)
                                        ) {
                                            return false
                                        }

                                        // Hand off other external HTTPS links safely to the system browser
                                        if (scheme == "https") {
                                            openExternalUrl(ctx, targetUrl)
                                        }
                                        return true
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            hasLoadError = true
                                            loadErrorDetail = when (error?.errorCode) {
                                                WebViewClient.ERROR_HOST_LOOKUP,
                                                WebViewClient.ERROR_CONNECT ->
                                                    "No internet connection or the Privacy Policy page is unreachable."
                                                WebViewClient.ERROR_TIMEOUT ->
                                                    "Connection timed out while loading the Privacy Policy page."
                                                else -> null
                                            }
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        val code = errorResponse?.statusCode ?: 0
                                        if (request?.isForMainFrame == true && code >= 400) {
                                            isLoading = false
                                            hasLoadError = true
                                            loadErrorDetail = "Server returned HTTP $code while loading the Privacy Policy page."
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        // Always cancel untrusted TLS connections and show an error overlay.
                                        handler?.cancel()
                                        isLoading = false
                                        hasLoadError = true
                                        loadErrorDetail = "Secure connection (SSL) verification failed. Check device date/time or network."
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        // Handle Chromium renderer crashes cleanly so the host app never terminates
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            detail?.didCrash()
                                        }
                                        isLoading = false
                                        rendererCrashed = true
                                        hasLoadError = true
                                        loadErrorDetail = "The embedded web viewer stopped unexpectedly. Tap Try Again to reload."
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
                                if (url.startsWith("https://", ignoreCase = true)) {
                                    loadUrl(url)
                                } else {
                                    isLoading = false
                                    hasLoadError = true
                                    loadErrorDetail = "Only secure HTTPS pages can be opened in this viewer."
                                }
                            }
                        },
                        onRelease = { view ->
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                            runCatching {
                                view.stopLoading()
                                view.onPause()
                                view.webChromeClient = null
                                (view.parent as? ViewGroup)?.removeView(view)
                                view.removeAllViews()
                                view.destroy()
                            }
                        }
                    )
                }
            }

            if (hasLoadError || rendererCrashed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.privacy_policy_load_error_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = loadErrorDetail ?: stringResource(R.string.privacy_policy_load_error_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { recreateWebView() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("privacy_webview_retry_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.privacy_policy_retry),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(context, url) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("privacy_webview_fallback_browser_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.privacy_policy_open_browser),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
