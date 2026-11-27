package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.AdBlocker
import com.example.browser.BrowserViewModel
import com.example.browser.FastWebViewConfigurator
import com.example.browser.ReaderExtractor
import com.example.browser.TabUiState
import com.example.browser.UrlUtils
import com.example.browser.WebViewCommand
import com.example.data.BrowserSettings
import com.example.ui.theme.LocalEveThemeState
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun WebViewHostContainer(
    activeTab: TabUiState,
    browserSettings: BrowserSettings,
    commands: SharedFlow<WebViewCommand>,
    viewModel: BrowserViewModel,
    onLinkLongPressed: (String) -> Unit,
    onEnterFullScreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeState = LocalEveThemeState.current
    val webViewPool = remember { mutableStateMapOf<String, WebView>() }

    val latestSettings by rememberUpdatedState(browserSettings)
    val latestTab by rememberUpdatedState(activeTab)
    val latestIsDark by rememberUpdatedState(themeState.isDark)

    // Keep dynamic WebView settings synced with user preferences
    LaunchedEffect(
        activeTab.id,
        browserSettings.fastTextMode,
        browserSettings.darkWebPages,
        browserSettings.javaScriptEnabled,
        browserSettings.blockPopups,
        browserSettings.webTextZoomPercent,
        activeTab.isDesktopMode,
        themeState.isDark
    ) {
        webViewPool[activeTab.id]?.let { wv ->
            FastWebViewConfigurator.applyDynamicFlags(
                webView = wv,
                context = context,
                browserSettings = browserSettings,
                desktopMode = activeTab.isDesktopMode,
                isDarkTheme = themeState.isDark
            )
        }
    }

    // Execute imperative commands emitted by BrowserViewModel
    LaunchedEffect(commands) {
        commands.collect { cmd ->
            when (cmd) {
                is WebViewCommand.LoadUrl -> {
                    val wv = webViewPool.getOrPut(cmd.tabId) {
                        createConfiguredWebView(
                            context = context,
                            tabId = cmd.tabId,
                            browserSettings = latestSettings,
                            desktopMode = latestTab.isDesktopMode,
                            isDarkTheme = latestIsDark,
                            isPrivateTab = latestTab.isPrivate,
                            settingsProvider = { latestSettings },
                            currentHostProvider = { UrlUtils.extractDomain(latestTab.url) },
                            viewModel = viewModel,
                            onLinkLongPressed = onLinkLongPressed,
                            onEnterFullScreen = onEnterFullScreen,
                            onExitFullScreen = onExitFullScreen
                        )
                    }
                    FastWebViewConfigurator.applyDynamicFlags(
                        webView = wv,
                        context = context,
                        browserSettings = latestSettings,
                        desktopMode = latestTab.isDesktopMode,
                        isDarkTheme = latestIsDark
                    )
                    wv.loadUrl(cmd.url)
                }

                is WebViewCommand.Reload -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        FastWebViewConfigurator.applyDynamicFlags(
                            webView = wv,
                            context = context,
                            browserSettings = latestSettings,
                            desktopMode = latestTab.isDesktopMode,
                            isDarkTheme = latestIsDark
                        )
                        wv.reload()
                    }
                }

                is WebViewCommand.Stop -> {
                    webViewPool[cmd.tabId]?.stopLoading()
                }

                is WebViewCommand.GoBack -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        if (wv.canGoBack()) wv.goBack()
                    }
                }

                is WebViewCommand.GoForward -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        if (wv.canGoForward()) wv.goForward()
                    }
                }

                is WebViewCommand.ExtractReader -> {
                    val wv = webViewPool[cmd.tabId]
                    if (wv == null) {
                        viewModel.onReaderExtracted(cmd.tabId, null, cmd.saveOfflineAfter)
                    } else {
                        wv.evaluateJavascript(ReaderExtractor.EXTRACTION_SCRIPT) { result ->
                            viewModel.onReaderExtracted(cmd.tabId, result, cmd.saveOfflineAfter)
                        }
                    }
                }

                is WebViewCommand.FindInPage -> {
                    webViewPool[cmd.tabId]?.findAllAsync(cmd.query)
                }

                is WebViewCommand.FindNext -> {
                    webViewPool[cmd.tabId]?.findNext(cmd.forward)
                }

                is WebViewCommand.ClearFind -> {
                    webViewPool[cmd.tabId]?.clearMatches()
                }

                is WebViewCommand.DestroyTab -> {
                    webViewPool.remove(cmd.tabId)?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.stopLoading()
                        wv.destroy()
                    }
                }

                WebViewCommand.ClearCache -> {
                    webViewPool.values.forEach { it.clearCache(true) }
                }

                WebViewCommand.ClearCookies -> {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewPool.values.forEach { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.destroy()
            }
            webViewPool.clear()
        }
    }

    val currentWebView = remember(activeTab.id) {
        webViewPool.getOrPut(activeTab.id) {
            createConfiguredWebView(
                context = context,
                tabId = activeTab.id,
                browserSettings = browserSettings,
                desktopMode = activeTab.isDesktopMode,
                isDarkTheme = themeState.isDark,
                isPrivateTab = activeTab.isPrivate,
                settingsProvider = { latestSettings },
                currentHostProvider = { UrlUtils.extractDomain(latestTab.url) },
                viewModel = viewModel,
                onLinkLongPressed = onLinkLongPressed,
                onEnterFullScreen = onEnterFullScreen,
                onExitFullScreen = onExitFullScreen
            ).also { wv ->
                if (!activeTab.isHome && activeTab.url.startsWith("http")) {
                    wv.loadUrl(activeTab.url)
                }
            }
        }
    }

    AndroidView(
        factory = { currentWebView },
        update = { view ->
            if (view != currentWebView) return@AndroidView
            if (!activeTab.isHome && view.url.isNullOrBlank() && activeTab.url.startsWith("http")) {
                view.loadUrl(activeTab.url)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private fun createConfiguredWebView(
    context: Context,
    tabId: String,
    browserSettings: BrowserSettings,
    desktopMode: Boolean,
    isDarkTheme: Boolean,
    isPrivateTab: Boolean,
    settingsProvider: () -> BrowserSettings,
    currentHostProvider: () -> String,
    viewModel: BrowserViewModel,
    onLinkLongPressed: (String) -> Unit,
    onEnterFullScreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullScreen: () -> Unit
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        FastWebViewConfigurator.configure(
            webView = this,
            context = context,
            browserSettings = browserSettings,
            desktopMode = desktopMode,
            isDarkTheme = isDarkTheme,
            isPrivateTab = isPrivateTab
        )

        setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                viewModel.onFindResultsUpdated(activeMatchOrdinal, numberOfMatches)
            }
        }

        setOnLongClickListener {
            val hitResult = hitTestResult
            val url = when (hitResult.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE,
                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> hitResult.extra
                else -> null
            }
            if (!url.isNullOrBlank()) {
                onLinkLongPressed(url)
                true
            } else {
                false
            }
        }

        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val filename = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType)
                    addRequestHeader("User-Agent", userAgent)
                    setTitle(filename)
                    setDescription("Downloading via Eve Browser")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                viewModel.notifyMessage("Downloading $filename")
            } catch (_: Exception) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    viewModel.notifyMessage("Could not start download")
                }
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                viewModel.onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    viewModel.onPageTitleChanged(tabId, title)
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    onEnterFullScreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                onExitFullScreen()
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" && settingsProvider().httpsOnlyUpgrade && uri.host != "localhost") {
                    val upgraded = uri.buildUpon().scheme("https").build().toString()
                    view?.loadUrl(upgraded)
                    return true
                }
                if (scheme == "http" || scheme == "https") {
                    return false
                }
                return try {
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                } catch (_: Exception) {
                    true
                }
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                if (settingsProvider().adBlockEnabled) {
                    val reqUrl = request?.url?.toString()
                    if (AdBlocker.isAdRequest(reqUrl, currentHostProvider())) {
                        viewModel.onAdBlocked(tabId)
                        return AdBlocker.emptyResponse()
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) {
                    viewModel.onPageStarted(tabId, url)
                }
                if (view != null) {
                    viewModel.onNavigationStateChanged(tabId, view.canGoBack(), view.canGoForward())
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null && !url.isNullOrBlank()) {
                    if (settingsProvider().adBlockEnabled) {
                        view.evaluateJavascript(AdBlocker.COSMETIC_AD_HIDE_JS, null)
                    }
                    viewModel.onPageFinished(
                        tabId = tabId,
                        url = url,
                        title = view.title.orEmpty(),
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward()
                    )
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    val msg = error?.description?.toString()?.ifBlank { null }
                        ?: "Unable to reach ${Uri.parse(request.url.toString()).host ?: "site"}"
                    viewModel.onPageError(tabId, msg)
                }
            }
        }
    }
}
