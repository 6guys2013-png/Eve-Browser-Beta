package com.example.browser

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Patterns
import com.example.data.SearchEngine
import java.net.URLEncoder

object UrlUtils {

    const val HOME_URL = "about:eve"

    fun resolveInputToUrl(
        rawInput: String,
        searchEngine: SearchEngine,
        customSearchTemplate: String = "https://duckduckgo.com/?q=%s",
        upgradeHttpToHttps: Boolean = false
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.equals(HOME_URL, ignoreCase = true)) {
            return HOME_URL
        }
        if (trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return if (upgradeHttpToHttps && !trimmed.contains("localhost", ignoreCase = true)) {
                "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            } else {
                trimmed
            }
        }
        val looksLikeDomain = !trimmed.contains(" ") &&
            (trimmed.contains(".") || trimmed.startsWith("localhost", ignoreCase = true)) &&
            (Patterns.WEB_URL.matcher("https://$trimmed").matches() || trimmed.contains("."))

        return if (looksLikeDomain) {
            if (trimmed.startsWith("localhost", ignoreCase = true)) "http://$trimmed"
            else "https://$trimmed"
        } else {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            buildSearchUrl(searchEngine, encoded, customSearchTemplate)
        }
    }

    fun buildSearchUrl(
        searchEngine: SearchEngine,
        encodedQuery: String,
        customSearchTemplate: String
    ): String {
        val template = if (searchEngine == SearchEngine.CUSTOM) {
            customSearchTemplate.ifBlank { SearchEngine.DUCKDUCKGO.template }
        } else {
            searchEngine.template
        }
        return if (template.contains("%s")) {
            template.replace("%s", encodedQuery)
        } else {
            "$template$encodedQuery"
        }
    }

    fun extractDomain(url: String?): String {
        if (url.isNullOrBlank() || url == HOME_URL) return "Eve Home"
        return try {
            val host = Uri.parse(url).host.orEmpty()
            host.removePrefix("www.").ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    fun isSecureUrl(url: String?): Boolean {
        return url?.startsWith("https://", ignoreCase = true) == true
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
