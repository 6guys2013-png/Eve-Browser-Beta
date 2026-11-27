package com.example.browser

import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.URI

object AdBlocker {

    private val blockedHosts: Set<String> = hashSetOf(
        // Google / DoubleClick Ads & Trackers
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "partner.googleadservices.com",
        "www.googletagservices.com",
        "googletagservices.com",
        "googletagmanager.com",
        "google-analytics.com",
        "ssl.google-analytics.com",
        "analytics.google.com",
        "afs.googlesyndication.com",

        // Major Ad Exchanges & Programmatic Networks
        "adnxs.com",
        "ib.adnxs.com",
        "adsrvr.org",
        "advertising.com",
        "amazon-adsystem.com",
        "aax.amazon-adsystem.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "contextweb.com",
        "bidswitch.net",
        "smartadserver.com",
        "sharethrough.com",
        "triplelift.com",
        "indexexchange.com",
        "33across.com",
        "sovrn.com",
        "lijit.com",
        "yieldmo.com",
        "teads.tv",
        "media.net",
        "zedo.com",
        "inmobi.com",
        "mopub.com",
        "applovin.com",
        "unityads.unity3d.com",
        "vungle.com",
        "chartboost.com",
        "ironsrc.com",
        "fyber.com",
        "smaato.net",

        // Native Ads & Content Recommendation Widgets
        "taboola.com",
        "trc.taboola.com",
        "outbrain.com",
        "widgets.outbrain.com",
        "revcontent.com",
        "mgid.com",
        "zergnet.com",
        "nativo.com",
        "plista.com",

        // Pop-under / Aggressive Mobile Ad Networks
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "hilltopads.net",
        "clickadu.com",
        "adcash.com",

        // Trackers, Pixels & Analytics Bloat
        "scorecardresearch.com",
        "sb.scorecardresearch.com",
        "quantserve.com",
        "pixel.quantserve.com",
        "moatads.com",
        "adsafeprotected.com",
        "doubleverify.com",
        "hotjar.com",
        "fullstory.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "crazyegg.com",
        "mouseflow.com",
        "chartbeat.com",
        "chartbeat.net",
        "newrelic.com",
        "nr-data.net",
        "omtrdc.net",
        "2o7.net",
        "demdex.net",
        "krxd.net",
        "bluekai.com",
        "exelator.com",
        "rlcdn.com",
        "tapad.com",
        "mathtag.com",
        "turn.com",
        "serving-sys.com",
        "flashtalking.com",
        "sizmek.com",
        "adform.net",
        "adroll.com",
        "ads.yahoo.com",
        "gemini.yahoo.com",
        "ads.twitter.com",
        "analytics.twitter.com",
        "ads-api.twitter.com",
        "analytics.tiktok.com",
        "ads.tiktok.com",
        "ads.linkedin.com",
        "snap.licdn.com",
        "ct.pinterest.com",
        "an.facebook.com",
        "pixel.facebook.com",
        "adcolony.com",
        "branch.io",
        "app.link",
        "adjust.com",
        "appsflyer.com",
        "kochava.com",
        "singular.net"
    )

    private val blockedPathFragments: List<String> = listOf(
        "/pagead/",
        "/adserver/",
        "/adservice/",
        "/ads/banner",
        "/prebid",
        "show_ads.js",
        "adsbygoogle.js",
        "gpt.js",
        "pubads_impl",
        "popunder",
        "doubleclick"
    )

    fun isAdRequest(url: String?, pageHost: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = try {
            URI(url)
        } catch (_: Exception) {
            return false
        }
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false

        val host = uri.host?.lowercase() ?: return false
        if (pageHost != null && host == pageHost.lowercase()) return false

        if (matchesBlockedHost(host)) return true

        val lowerUrl = url.lowercase()
        for (fragment in blockedPathFragments) {
            if (lowerUrl.contains(fragment)) return true
        }
        return false
    }

    private fun matchesBlockedHost(host: String): Boolean {
        if (blockedHosts.contains(host)) return true
        var index = host.indexOf('.')
        while (index != -1 && index + 1 < host.length) {
            val parent = host.substring(index + 1)
            if (blockedHosts.contains(parent)) return true
            index = host.indexOf('.', index + 1)
        }
        return false
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }

    const val COSMETIC_AD_HIDE_JS: String = """
        (function() {
            if (window.__eveAdCosmeticApplied) return;
            window.__eveAdCosmeticApplied = true;
            var style = document.createElement('style');
            style.id = 'eve-adblock-style';
            style.textContent = [
                'ins.adsbygoogle',
                '[id^="google_ads_"]',
                '[id^="div-gpt-ad"]',
                '[class*="ad-banner"]',
                '[class*="ad-slot"]',
                '[class*="sponsored-ad"]',
                '[data-ad-unit]',
                '[aria-label="Advertisement"]',
                '.taboola-widget',
                '.OUTBRAIN',
                'iframe[src*="doubleclick.net"]',
                'iframe[src*="googlesyndication.com"]'
            ].join(',') + ' { display: none !important; visibility: hidden !important; height: 0 !important; min-height: 0 !important; }';
            (document.head || document.documentElement).appendChild(style);
        })();
    """
}
