package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import com.example.data.BrowserSettings

object FastWebViewConfigurator {

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(
        webView: WebView,
        context: Context,
        browserSettings: BrowserSettings,
        desktopMode: Boolean,
        isDarkTheme: Boolean,
        isPrivateTab: Boolean
    ) {
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.isScrollbarFadingEnabled = true
        webView.scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY

        CookieManager.getInstance().setAcceptCookie(!isPrivateTab)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)

        val settings = webView.settings
        settings.domStorageEnabled = !isPrivateTab
        settings.databaseEnabled = !isPrivateTab
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportZoom(true)
        settings.mediaPlaybackRequiresUserGesture = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.safeBrowsingEnabled = true
        }

        applyDynamicFlags(
            webView = webView,
            context = context,
            browserSettings = browserSettings,
            desktopMode = desktopMode,
            isDarkTheme = isDarkTheme
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    fun applyDynamicFlags(
        webView: WebView,
        context: Context,
        browserSettings: BrowserSettings,
        desktopMode: Boolean,
        isDarkTheme: Boolean
    ) {
        val settings = webView.settings
        settings.javaScriptEnabled = browserSettings.javaScriptEnabled
        settings.javaScriptCanOpenWindowsAutomatically = !browserSettings.blockPopups
        settings.setSupportMultipleWindows(false)
        settings.loadsImagesAutomatically = !browserSettings.fastTextMode
        settings.blockNetworkImage = browserSettings.fastTextMode
        settings.textZoom = browserSettings.webTextZoomPercent.coerceIn(75, 150)

        settings.cacheMode = if (UrlUtils.isOnline(context)) {
            WebSettings.LOAD_DEFAULT
        } else {
            WebSettings.LOAD_CACHE_ELSE_NETWORK
        }

        val shouldDarken = isDarkTheme && browserSettings.darkWebPages
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            settings.isAlgorithmicDarkeningAllowed = shouldDarken
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            settings.forceDark = if (shouldDarken) {
                WebSettings.FORCE_DARK_ON
            } else {
                WebSettings.FORCE_DARK_OFF
            }
        }

        val defaultUa = WebSettings.getDefaultUserAgent(context)
        settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
    }
}
