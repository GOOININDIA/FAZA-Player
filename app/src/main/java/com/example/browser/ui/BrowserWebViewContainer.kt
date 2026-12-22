package com.example.browser.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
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
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.engine.AdBlockRuleSnapshot
import com.example.browser.engine.BlockedCategory
import com.example.browser.engine.BrowserAdBlockEngine
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.model.BrowserSettings
import com.example.browser.model.BrowserTabState
import com.example.browser.viewmodel.BrowserWebCommand
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.SharedFlow

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private fun isLikelySoftwareRenderer(): Boolean {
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

@Composable
fun BrowserWebViewContainer(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    settings: BrowserSettings,
    adBlockSnapshot: AdBlockRuleSnapshot,
    commands: SharedFlow<BrowserWebCommand>,
    onPageStarted: (tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onProgressChanged: (tabId: String, progress: Int) -> Unit,
    onTitleReceived: (tabId: String, title: String) -> Unit,
    onPageFinished: (tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onPageError: (tabId: String, failedUrl: String?, errorCode: Int, description: String) -> Unit,
    onSslCertificateError: (tabId: String, host: String) -> Unit,
    onDownloadRequested: (
        url: String,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        userAgent: String?
    ) -> Unit,
    onExternalLinkRequested: (url: String) -> Unit,
    onFindMatchesUpdated: (tabId: String, activeOrdinal: Int, count: Int) -> Unit,
    onBlockedResource: (tabId: String, category: BlockedCategory, estimatedBytesSaved: Long) -> Unit,
    onBlockedWebsiteNavigation: (tabId: String, blockedUrl: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val webViews = remember { mutableStateMapOf<String, WebView>() }
    val defaultMobileUserAgents = remember { mutableMapOf<String, String?>() }
    val currentTabUrls = remember { ConcurrentHashMap<String, String>() }
    val snapshotRef = remember { AtomicReference(adBlockSnapshot) }
    snapshotRef.set(adBlockSnapshot)

    val latestOnPageStarted by rememberUpdatedState(onPageStarted)
    val latestOnProgressChanged by rememberUpdatedState(onProgressChanged)
    val latestOnTitleReceived by rememberUpdatedState(onTitleReceived)
    val latestOnPageFinished by rememberUpdatedState(onPageFinished)
    val latestOnPageError by rememberUpdatedState(onPageError)
    val latestOnSslError by rememberUpdatedState(onSslCertificateError)
    val latestOnDownloadRequested by rememberUpdatedState(onDownloadRequested)
    val latestOnExternalLinkRequested by rememberUpdatedState(onExternalLinkRequested)
    val latestOnFindMatchesUpdated by rememberUpdatedState(onFindMatchesUpdated)
    val latestOnBlockedResource by rememberUpdatedState(onBlockedResource)
    val latestOnBlockedWebsiteNavigation by rememberUpdatedState(onBlockedWebsiteNavigation)

    fun applyCosmeticRules(webView: WebView, pageUrl: String?) {
        val css = BrowserAdBlockEngine.buildElementHidingCss(pageUrl, snapshotRef.get())
        val script = if (css != null) {
            BrowserAdBlockEngine.buildCssInjectionScript(css)
        } else {
            BrowserAdBlockEngine.buildRemoveCssInjectionScript()
        }
        webView.evaluateJavascript(script, null)
    }

    fun configureWebViewSettings(webView: WebView, tabId: String, desktopMode: Boolean) {
        val defaultUa = defaultMobileUserAgents.getOrPut(tabId) {
            webView.settings.userAgentString
        }
        webView.settings.apply {
            @SuppressLint("SetJavaScriptEnabled")
            javaScriptEnabled = settings.javaScriptEnabled
            domStorageEnabled = settings.javaScriptEnabled
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            setSupportMultipleWindows(settings.adBlockEnabled)
            userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = settings.safeBrowsingEnabled
            } else {
                @Suppress("DEPRECATION")
                saveFormData = false
            }
        }
    }

    fun createConfiguredWebView(context: Context, tab: BrowserTabState): WebView {
        return WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            val softwareMode = isLikelySoftwareRenderer()
            if (softwareMode) {
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !softwareMode) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }
            configureWebViewSettings(this, tab.id, tab.isDesktopMode)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val target = request?.url?.toString() ?: return true
                    if (BrowserUrlHelper.isBlockedNavigationUrl(target)) {
                        return true
                    }
                    if (BrowserUrlHelper.isExternalAppUrl(target)) {
                        latestOnExternalLinkRequested(target)
                        return true
                    }
                    if (!BrowserUrlHelper.isSafeWebViewUrl(target)) {
                        return true
                    }
                    val navBlock = BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
                        targetUrl = target,
                        isRedirect = request.isRedirect,
                        snapshot = snapshotRef.get()
                    )
                    if (navBlock.blocked) {
                        val category = navBlock.category ?: BlockedCategory.POPUP
                        latestOnBlockedResource(tab.id, category, navBlock.estimatedBytesSaved)
                        if (category == BlockedCategory.CUSTOM_RULE) {
                            latestOnBlockedWebsiteNavigation(tab.id, target)
                        }
                        return true
                    }
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): android.webkit.WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                        ?: return super.shouldInterceptRequest(view, request)
                    val pageUrl = currentTabUrls[tab.id]
                    val decision = BrowserAdBlockEngine.evaluateSubResourceRequest(
                        requestUrl = reqUrl,
                        pageUrl = pageUrl,
                        isMainFrame = request.isForMainFrame,
                        snapshot = snapshotRef.get()
                    )
                    if (decision.blocked) {
                        val category = decision.category ?: BlockedCategory.AD
                        view?.post {
                            latestOnBlockedResource(tab.id, category, decision.estimatedBytesSaved)
                        }
                        return BrowserAdBlockEngine.buildBlockedWebResourceResponse(reqUrl)
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val safeUrl = url ?: return
                    if (BrowserUrlHelper.isSafeWebViewUrl(safeUrl)) {
                        currentTabUrls[tab.id] = safeUrl
                        latestOnPageStarted(
                            tab.id,
                            safeUrl,
                            view?.canGoBack() == true,
                            view?.canGoForward() == true
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val safeUrl = url ?: return
                    if (BrowserUrlHelper.isSafeWebViewUrl(safeUrl)) {
                        currentTabUrls[tab.id] = safeUrl
                        view?.let { applyCosmeticRules(it, safeUrl) }
                        latestOnPageFinished(
                            tab.id,
                            safeUrl,
                            view?.title.orEmpty(),
                            view?.canGoBack() == true,
                            view?.canGoForward() == true
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        val code = error?.errorCode ?: -1
                        val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Unable to load page"
                        latestOnPageError(
                            tab.id,
                            request.url?.toString(),
                            code,
                            desc
                        )
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    // Strictly cancel invalid SSL connections; never bypass certificate checks.
                    handler?.cancel()
                    val host = runCatching {
                        android.net.Uri.parse(error?.url).host
                    }.getOrNull().orEmpty()
                    latestOnSslError(tab.id, host)
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        detail?.didCrash()
                    }
                    val failedUrl = currentTabUrls[tab.id]
                    webViews.remove(tab.id)
                    runCatching {
                        (view?.parent as? ViewGroup)?.removeView(view)
                        view?.destroy()
                    }
                    latestOnPageError(
                        tab.id,
                        failedUrl,
                        WebViewClient.ERROR_UNKNOWN,
                        "The page renderer stopped unexpectedly. Tap reload to try again."
                    )
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    latestOnProgressChanged(tab.id, newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrBlank()) {
                        latestOnTitleReceived(tab.id, title)
                    }
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?
                ): Boolean {
                    val snapshot = snapshotRef.get()
                    val pageUrl = currentTabUrls[tab.id]
                    val blockingActive = snapshot.adBlockEnabled &&
                        !BrowserAdBlockEngine.isPageWhitelisted(pageUrl, snapshot)

                    if (!isUserGesture && blockingActive) {
                        latestOnBlockedResource(tab.id, BlockedCategory.POPUP, 65_000L)
                        return false
                    }

                    val hitUrl = view?.hitTestResult?.extra
                    if (!hitUrl.isNullOrBlank() && BrowserUrlHelper.isSafeWebViewUrl(hitUrl)) {
                        val host = BrowserAdBlockEngine.extractHost(hitUrl)
                        val navDecision = BrowserAdBlockEngine.shouldBlockMainFrameNavigation(
                            targetUrl = hitUrl,
                            isRedirect = false,
                            snapshot = snapshot
                        )
                        if (blockingActive && (navDecision.blocked || BrowserAdBlockEngine.isPopupOrAdHost(host))) {
                            latestOnBlockedResource(tab.id, BlockedCategory.POPUP, 65_000L)
                            return false
                        }
                        view.loadUrl(hitUrl)
                        return false
                    }

                    if (blockingActive) {
                        latestOnBlockedResource(tab.id, BlockedCategory.POPUP, 65_000L)
                    }
                    return false
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                latestOnDownloadRequested(
                    url,
                    contentDisposition,
                    mimetype,
                    contentLength,
                    userAgent
                )
            }

            setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
                if (isDoneCounting) {
                    latestOnFindMatchesUpdated(tab.id, activeMatchOrdinal, numberOfMatches)
                }
            }
        }
    }

    LaunchedEffect(commands) {
        commands.collect { cmd ->
            when (cmd) {
                is BrowserWebCommand.LoadUrl -> {
                    if (BrowserUrlHelper.isSafeWebViewUrl(cmd.url)) {
                        currentTabUrls[cmd.tabId] = cmd.url
                        webViews[cmd.tabId]?.loadUrl(cmd.url)
                    }
                }
                is BrowserWebCommand.GoBack -> {
                    webViews[cmd.tabId]?.takeIf { it.canGoBack() }?.goBack()
                }
                is BrowserWebCommand.GoForward -> {
                    webViews[cmd.tabId]?.takeIf { it.canGoForward() }?.goForward()
                }
                is BrowserWebCommand.Reload -> {
                    webViews[cmd.tabId]?.reload()
                }
                is BrowserWebCommand.StopLoading -> {
                    webViews[cmd.tabId]?.stopLoading()
                }
                is BrowserWebCommand.FindInPage -> {
                    if (cmd.query.isBlank()) {
                        webViews[cmd.tabId]?.clearMatches()
                        latestOnFindMatchesUpdated(cmd.tabId, 0, 0)
                    } else {
                        webViews[cmd.tabId]?.findAllAsync(cmd.query)
                    }
                }
                is BrowserWebCommand.FindNext -> {
                    webViews[cmd.tabId]?.findNext(cmd.forward)
                }
                is BrowserWebCommand.ClearFindInPage -> {
                    webViews[cmd.tabId]?.clearMatches()
                }
                is BrowserWebCommand.RefreshCosmeticRules -> {
                    webViews[cmd.tabId]?.let { wv ->
                        applyCosmeticRules(wv, currentTabUrls[cmd.tabId] ?: wv.url)
                    }
                }
                is BrowserWebCommand.DisposeTab -> {
                    defaultMobileUserAgents.remove(cmd.tabId)
                    currentTabUrls.remove(cmd.tabId)
                    webViews.remove(cmd.tabId)?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.stopLoading()
                        wv.destroy()
                    }
                }
                BrowserWebCommand.ClearCacheAndCookies -> {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    webViews.values.forEach { wv ->
                        wv.clearCache(true)
                        @Suppress("DEPRECATION")
                        wv.clearFormData()
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val all = webViews.values.toList()
            webViews.clear()
            defaultMobileUserAgents.clear()
            currentTabUrls.clear()
            all.forEach { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.destroy()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { container ->
            snapshotRef.set(adBlockSnapshot)
            val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: return@AndroidView
            val activeWebView = webViews.getOrPut(activeTab.id) {
                createConfiguredWebView(container.context, activeTab)
            }
            configureWebViewSettings(activeWebView, activeTab.id, activeTab.isDesktopMode)

            if (activeWebView.parent != container) {
                (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                container.addView(activeWebView)
            }

            webViews.forEach { (id, view) ->
                view.visibility = if (id == activeTab.id) View.VISIBLE else View.GONE
            }

            if (!activeTab.isHome &&
                BrowserUrlHelper.isSafeWebViewUrl(activeTab.url) &&
                activeWebView.url.isNullOrBlank()
            ) {
                currentTabUrls[activeTab.id] = activeTab.url
                activeWebView.loadUrl(activeTab.url)
            }
        },
        modifier = modifier
    )
}
