package com.example

import com.example.browser.AdBlocker
import com.example.browser.UrlUtils
import com.example.data.BrowserSettings
import com.example.data.SearchEngine
import com.example.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun adBlockerBlocksAdDomainsAndAllowsPageHost() {
        assertTrue(
            AdBlocker.isAdRequest(
                "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                "en.wikipedia.org"
            )
        )
        assertTrue(
            AdBlocker.isAdRequest(
                "https://sub.doubleclick.net/pixel",
                "example.org"
            )
        )
        assertTrue(
            AdBlocker.isAdRequest(
                "https://cdn.example.com/pagead/banner.js",
                "news.example.org"
            )
        )
        assertFalse(
            AdBlocker.isAdRequest(
                "https://en.wikipedia.org/wiki/Sunset",
                "en.wikipedia.org"
            )
        )
    }

    @Test
    fun customSearchEngineTemplateFormatsQueries() {
        val url = UrlUtils.buildSearchUrl(
            searchEngine = SearchEngine.CUSTOM,
            encodedQuery = "retro+sunset",
            customSearchTemplate = "https://kagi.com/search?q=%s"
        )
        assertEquals("https://kagi.com/search?q=retro+sunset", url)
    }

    @Test
    fun defaultBrowserSettingsEnableAdBlockAndSunsetTheme() {
        val defaults = BrowserSettings()
        assertTrue(defaults.adBlockEnabled)
        assertTrue(defaults.httpsOnlyUpgrade)
        assertTrue(defaults.blockPopups)
        assertEquals(ThemeMode.SUNSET_LIGHT, defaults.themeMode)
        assertEquals(SearchEngine.DUCKDUCKGO, defaults.searchEngine)
    }
}
