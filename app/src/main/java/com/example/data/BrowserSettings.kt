package com.example.data

enum class SearchEngine(val label: String, val template: String, val subtitle: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "Private, no tracking"),
    GOOGLE("Google", "https://www.google.com/search?q=%s", "Classic web search"),
    BRAVE("Brave", "https://search.brave.com/search?q=%s", "Independent & fast"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s", "Google results, private"),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=%s", "Plants trees as you search"),
    BING("Bing", "https://www.bing.com/search?q=%s", "Microsoft search"),
    WIKIPEDIA("Wikipedia", "https://en.wikipedia.org/w/index.php?search=%s", "Direct encyclopedia"),
    CUSTOM("Custom", "https://duckduckgo.com/?q=%s", "Use your own %s URL")
}

enum class ThemeMode(val label: String) {
    SUNSET_LIGHT("Warm Sunset"),
    DUSK_DARK("Evening Dusk"),
    PURE_BLACK("OLED Black"),
    SYSTEM("System")
}

data class BrowserSettings(
    val adBlockEnabled: Boolean = true,
    val fastTextMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SUNSET_LIGHT,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val customSearchTemplate: String = "https://duckduckgo.com/?q=%s",
    val darkWebPages: Boolean = true,
    val httpsOnlyUpgrade: Boolean = true,
    val blockPopups: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val bottomOmnibox: Boolean = false,
    val webTextZoomPercent: Int = 100,
    val readerFontScale: Float = 1.0f,
    val customHomeUrl: String = "",
    val totalAdsBlockedLifetime: Long = 0L
)
