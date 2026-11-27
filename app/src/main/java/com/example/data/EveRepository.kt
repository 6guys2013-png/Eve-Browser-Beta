package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eveDataStore: DataStore<Preferences> by preferencesDataStore(name = "eve_prefs")

class EveRepository(
    private val context: Context,
    private val dao: EveDao
) {
    private object Keys {
        val AD_BLOCK = booleanPreferencesKey("ad_block_enabled")
        val FAST_TEXT = booleanPreferencesKey("fast_text_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val CUSTOM_SEARCH_URL = stringPreferencesKey("custom_search_template")
        val DARK_WEB_PAGES = booleanPreferencesKey("dark_web_pages")
        val HTTPS_UPGRADE = booleanPreferencesKey("https_only_upgrade")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val JS_ENABLED = booleanPreferencesKey("javascript_enabled")
        val BOTTOM_OMNIBOX = booleanPreferencesKey("bottom_omnibox")
        val WEB_ZOOM = intPreferencesKey("web_text_zoom_percent")
        val READER_SCALE = floatPreferencesKey("reader_font_scale")
        val CUSTOM_HOME_URL = stringPreferencesKey("custom_home_url")
        val LIFETIME_ADS = longPreferencesKey("lifetime_ads_blocked")
    }

    val settings: Flow<BrowserSettings> = context.eveDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.SUNSET_LIGHT

        val engine = prefs[Keys.SEARCH_ENGINE]?.let { name ->
            SearchEngine.entries.firstOrNull { it.name == name }
        } ?: SearchEngine.DUCKDUCKGO

        BrowserSettings(
            adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
            fastTextMode = prefs[Keys.FAST_TEXT] ?: false,
            themeMode = theme,
            searchEngine = engine,
            customSearchTemplate = prefs[Keys.CUSTOM_SEARCH_URL] ?: "https://duckduckgo.com/?q=%s",
            darkWebPages = prefs[Keys.DARK_WEB_PAGES] ?: true,
            httpsOnlyUpgrade = prefs[Keys.HTTPS_UPGRADE] ?: true,
            blockPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
            javaScriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
            bottomOmnibox = prefs[Keys.BOTTOM_OMNIBOX] ?: false,
            webTextZoomPercent = prefs[Keys.WEB_ZOOM] ?: 100,
            readerFontScale = prefs[Keys.READER_SCALE] ?: 1.0f,
            customHomeUrl = prefs[Keys.CUSTOM_HOME_URL] ?: "",
            totalAdsBlockedLifetime = prefs[Keys.LIFETIME_ADS] ?: 0L
        )
    }

    val offlineArticles: Flow<List<OfflineArticleEntity>> = dao.observeOfflineArticles()
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.AD_BLOCK] = enabled }
    }

    suspend fun setFastTextMode(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.FAST_TEXT] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.eveDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.eveDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setCustomSearchTemplate(template: String) {
        context.eveDataStore.edit { it[Keys.CUSTOM_SEARCH_URL] = template.trim() }
    }

    suspend fun setDarkWebPages(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.DARK_WEB_PAGES] = enabled }
    }

    suspend fun setHttpsOnlyUpgrade(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.HTTPS_UPGRADE] = enabled }
    }

    suspend fun setBlockPopups(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.BLOCK_POPUPS] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.JS_ENABLED] = enabled }
    }

    suspend fun setBottomOmnibox(enabled: Boolean) {
        context.eveDataStore.edit { it[Keys.BOTTOM_OMNIBOX] = enabled }
    }

    suspend fun setWebTextZoomPercent(percent: Int) {
        context.eveDataStore.edit { it[Keys.WEB_ZOOM] = percent.coerceIn(75, 150) }
    }

    suspend fun setReaderFontScale(scale: Float) {
        context.eveDataStore.edit { it[Keys.READER_SCALE] = scale.coerceIn(0.85f, 1.45f) }
    }

    suspend fun setCustomHomeUrl(url: String) {
        context.eveDataStore.edit { it[Keys.CUSTOM_HOME_URL] = url.trim() }
    }

    suspend fun incrementLifetimeAdsBlocked(delta: Long = 1L) {
        if (delta <= 0) return
        context.eveDataStore.edit { prefs ->
            val current = prefs[Keys.LIFETIME_ADS] ?: 0L
            prefs[Keys.LIFETIME_ADS] = current + delta
        }
    }

    suspend fun saveOfflineArticle(article: OfflineArticleEntity) {
        dao.upsertOfflineArticle(article)
    }

    suspend fun getOfflineArticleByUrl(url: String): OfflineArticleEntity? {
        return dao.getOfflineArticleByUrl(url)
    }

    suspend fun deleteOfflineArticle(id: Long) {
        dao.deleteOfflineArticle(id)
    }

    suspend fun toggleBookmark(url: String, title: String, domain: String, isCurrentlyBookmarked: Boolean) {
        if (isCurrentlyBookmarked) {
            dao.deleteBookmarkByUrl(url)
        } else {
            dao.upsertBookmark(
                BookmarkEntity(
                    url = url,
                    title = title.ifBlank { domain },
                    domain = domain
                )
            )
        }
    }

    suspend fun deleteBookmark(id: Long) {
        dao.deleteBookmarkById(id)
    }

    suspend fun recordHistory(url: String, title: String, domain: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        dao.insertHistory(
            HistoryEntity(
                url = url,
                title = title.ifBlank { domain },
                domain = domain
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        dao.deleteHistoryItem(id)
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }
}
