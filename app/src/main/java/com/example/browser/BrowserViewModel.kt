package com.example.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.EveRepository
import com.example.data.HistoryEntity
import com.example.data.OfflineArticleEntity
import com.example.data.SearchEngine
import com.example.data.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class QuickDialSite(
    val title: String,
    val url: String,
    val shortLabel: String
)

val DefaultQuickDials = listOf(
    QuickDialSite("Wikipedia", "https://en.m.wikipedia.org", "W"),
    QuickDialSite("DuckDuckGo", "https://duckduckgo.com", "D"),
    QuickDialSite("Hacker News", "https://news.ycombinator.com", "HN"),
    QuickDialSite("NPR Text", "https://text.npr.org", "NPR"),
    QuickDialSite("MDN Docs", "https://developer.mozilla.org", "MDN"),
    QuickDialSite("OpenStreetMap", "https://www.openstreetmap.org", "OSM")
)

sealed interface OmniboxSuggestion {
    data class SearchQuery(val query: String, val engineLabel: String) : OmniboxSuggestion
    data class SavedOffline(val article: OfflineArticleEntity) : OmniboxSuggestion
    data class BookmarkMatch(val bookmark: BookmarkEntity) : OmniboxSuggestion
    data class HistoryMatch(val entry: HistoryEntity) : OmniboxSuggestion
}

data class TabUiState(
    val id: String = UUID.randomUUID().toString(),
    val url: String = UrlUtils.HOME_URL,
    val title: String = "Eve Home",
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val lastLoadTimeMs: Long? = null,
    val isDesktopMode: Boolean = false,
    val isPrivate: Boolean = false,
    val isReaderMode: Boolean = false,
    val readerArticle: ReaderArticle? = null,
    val loadError: String? = null
) {
    val isHome: Boolean get() = url == UrlUtils.HOME_URL || url.isBlank()
    val domain: String get() = UrlUtils.extractDomain(url)
    val isSecure: Boolean get() = UrlUtils.isSecureUrl(url)
}

sealed interface WebViewCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebViewCommand
    data class Reload(val tabId: String) : WebViewCommand
    data class Stop(val tabId: String) : WebViewCommand
    data class GoBack(val tabId: String) : WebViewCommand
    data class GoForward(val tabId: String) : WebViewCommand
    data class ExtractReader(val tabId: String, val saveOfflineAfter: Boolean) : WebViewCommand
    data class FindInPage(val tabId: String, val query: String) : WebViewCommand
    data class FindNext(val tabId: String, val forward: Boolean) : WebViewCommand
    data class ClearFind(val tabId: String) : WebViewCommand
    data class DestroyTab(val tabId: String) : WebViewCommand
    data object ClearCache : WebViewCommand
    data object ClearCookies : WebViewCommand
}

data class BrowserUiState(
    val tabs: List<TabUiState> = listOf(TabUiState()),
    val activeTabId: String = "",
    val urlBarText: String = "",
    val isEditingUrl: Boolean = false,
    val isExtractingReader: Boolean = false,
    val isFindBarVisible: Boolean = false,
    val findQuery: String = "",
    val findActiveMatch: Int = 0,
    val findTotalMatches: Int = 0,
    val isPreviewingSunset: Boolean = false,
    val previewProgress: Int = 0,
    val statusToast: String? = null
) {
    val activeTab: TabUiState
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

class BrowserViewModel(
    private val repository: EveRepository
) : ViewModel() {

    private val initialTab = TabUiState()

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            urlBarText = ""
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _commands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<WebViewCommand> = _commands.asSharedFlow()

    val settings: StateFlow<BrowserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    val offlineArticles: StateFlow<List<OfflineArticleEntity>> = repository.offlineArticles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val omniboxSuggestions: StateFlow<List<OmniboxSuggestion>> = combine(
        _uiState,
        settings,
        offlineArticles,
        bookmarks,
        history
    ) { state, currentSettings, offline, bms, hist ->
        if (!state.isEditingUrl) return@combine emptyList()
        val query = state.urlBarText.trim()
        if (query.isBlank()) {
            bms.take(4).map { OmniboxSuggestion.BookmarkMatch(it) }
        } else {
            val result = mutableListOf<OmniboxSuggestion>()
            result.add(OmniboxSuggestion.SearchQuery(query, currentSettings.searchEngine.label))
            offline.filter {
                it.title.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
            }.take(2).forEach { result.add(OmniboxSuggestion.SavedOffline(it)) }
            bms.filter {
                it.title.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
            }.take(3).forEach { result.add(OmniboxSuggestion.BookmarkMatch(it)) }
            hist.distinctBy { it.url }.filter {
                it.title.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
            }.take(4).forEach { result.add(OmniboxSuggestion.HistoryMatch(it)) }
            result
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val loadStartTimestamps = mutableMapOf<String, Long>()
    private val lastRecordedHistory = mutableMapOf<String, String>()

    fun submitOmnibox(rawInput: String) {
        val currentSettings = settings.value
        val resolved = UrlUtils.resolveInputToUrl(
            rawInput = rawInput,
            searchEngine = currentSettings.searchEngine,
            customSearchTemplate = currentSettings.customSearchTemplate,
            upgradeHttpToHttps = currentSettings.httpsOnlyUpgrade
        )
        val tabId = _uiState.value.activeTab.id
        _uiState.update { it.copy(isEditingUrl = false) }
        navigateTab(tabId, resolved)
    }

    fun navigateCurrentTab(url: String) {
        _uiState.update { it.copy(isEditingUrl = false) }
        navigateTab(_uiState.value.activeTab.id, url)
    }

    fun navigateTab(tabId: String, url: String) {
        if (url == UrlUtils.HOME_URL) {
            goToStartPage(tabId)
            return
        }
        val upgradedUrl = if (
            settings.value.httpsOnlyUpgrade &&
            url.startsWith("http://", ignoreCase = true) &&
            !url.contains("localhost", ignoreCase = true)
        ) {
            "https://" + url.substring(7)
        } else {
            url
        }

        loadStartTimestamps[tabId] = System.currentTimeMillis()
        updateTab(tabId) { tab ->
            tab.copy(
                url = upgradedUrl,
                isLoading = true,
                progress = 8,
                blockedCount = 0,
                loadError = null,
                isReaderMode = false,
                readerArticle = null
            )
        }
        closeFindBar()
        syncUrlBarWithActiveTab()
        _commands.tryEmit(WebViewCommand.LoadUrl(tabId, upgradedUrl))
    }

    fun goHome(tabId: String = _uiState.value.activeTab.id) {
        val customHome = settings.value.customHomeUrl.trim()
        if (customHome.isNotEmpty()) {
            val resolved = UrlUtils.resolveInputToUrl(
                rawInput = customHome,
                searchEngine = settings.value.searchEngine,
                customSearchTemplate = settings.value.customSearchTemplate,
                upgradeHttpToHttps = settings.value.httpsOnlyUpgrade
            )
            navigateTab(tabId, resolved)
        } else {
            goToStartPage(tabId)
        }
    }

    private fun goToStartPage(tabId: String) {
        closeFindBar()
        updateTab(tabId) { tab ->
            tab.copy(
                url = UrlUtils.HOME_URL,
                title = if (tab.isPrivate) "Private Eve" else "Eve Home",
                isLoading = false,
                progress = 100,
                loadError = null,
                isReaderMode = false,
                readerArticle = null
            )
        }
        syncUrlBarWithActiveTab()
    }

    fun goBack() {
        val tab = _uiState.value.activeTab
        if (tab.isReaderMode) {
            updateTab(tab.id) { it.copy(isReaderMode = false) }
            return
        }
        if (tab.canGoBack) {
            _commands.tryEmit(WebViewCommand.GoBack(tab.id))
        } else if (!tab.isHome) {
            goToStartPage(tab.id)
        }
    }

    fun goForward() {
        val tab = _uiState.value.activeTab
        if (tab.canGoForward) {
            _commands.tryEmit(WebViewCommand.GoForward(tab.id))
        }
    }

    fun reloadOrStop() {
        val tab = _uiState.value.activeTab
        if (tab.isHome) return
        if (tab.isLoading) {
            _commands.tryEmit(WebViewCommand.Stop(tab.id))
            updateTab(tab.id) { it.copy(isLoading = false, progress = 100) }
        } else {
            loadStartTimestamps[tab.id] = System.currentTimeMillis()
            updateTab(tab.id) { it.copy(isLoading = true, progress = 10, loadError = null) }
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun onUrlBarFocusChanged(editing: Boolean) {
        val active = _uiState.value.activeTab
        _uiState.update { state ->
            state.copy(
                isEditingUrl = editing,
                urlBarText = if (active.isHome) "" else active.url
            )
        }
    }

    fun onUrlBarTextChange(newText: String) {
        _uiState.update { it.copy(urlBarText = newText) }
    }

    // Find in Page
    fun openFindBar() {
        val tab = _uiState.value.activeTab
        if (tab.isHome || tab.isReaderMode) return
        _uiState.update {
            it.copy(
                isFindBarVisible = true,
                findQuery = "",
                findActiveMatch = 0,
                findTotalMatches = 0
            )
        }
    }

    fun onFindQueryChanged(query: String) {
        val tabId = _uiState.value.activeTab.id
        _uiState.update { it.copy(findQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(findActiveMatch = 0, findTotalMatches = 0) }
            _commands.tryEmit(WebViewCommand.ClearFind(tabId))
        } else {
            _commands.tryEmit(WebViewCommand.FindInPage(tabId, query))
        }
    }

    fun findNext(forward: Boolean) {
        val tabId = _uiState.value.activeTab.id
        if (_uiState.value.findQuery.isNotBlank()) {
            _commands.tryEmit(WebViewCommand.FindNext(tabId, forward))
        }
    }

    fun onFindResultsUpdated(activeMatchOrdinal: Int, numberOfMatches: Int) {
        _uiState.update {
            it.copy(
                findActiveMatch = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                findTotalMatches = numberOfMatches
            )
        }
    }

    fun closeFindBar() {
        val tabId = _uiState.value.activeTab.id
        if (_uiState.value.isFindBarVisible) {
            _commands.tryEmit(WebViewCommand.ClearFind(tabId))
        }
        _uiState.update {
            it.copy(
                isFindBarVisible = false,
                findQuery = "",
                findActiveMatch = 0,
                findTotalMatches = 0
            )
        }
    }

    // WebView callbacks
    fun onPageStarted(tabId: String, url: String) {
        if (!loadStartTimestamps.containsKey(tabId)) {
            loadStartTimestamps[tabId] = System.currentTimeMillis()
        }
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                isLoading = true,
                progress = tab.progress.coerceAtLeast(10),
                blockedCount = 0,
                loadError = null,
                isReaderMode = false
            )
        }
        syncUrlBarWithActiveTab()
    }

    fun onProgressChanged(tabId: String, newProgress: Int) {
        updateTab(tabId) { tab ->
            if (tab.isHome) tab
            else tab.copy(
                progress = newProgress,
                isLoading = newProgress < 100
            )
        }
    }

    fun onPageFinished(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        val start = loadStartTimestamps.remove(tabId)
        val elapsed = if (start != null) (System.currentTimeMillis() - start).coerceAtLeast(1L) else null
        var isPrivateTab = false
        updateTab(tabId) { tab ->
            isPrivateTab = tab.isPrivate
            if (tab.isHome) tab
            else tab.copy(
                url = url,
                title = title.ifBlank { UrlUtils.extractDomain(url) },
                progress = 100,
                isLoading = false,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                lastLoadTimeMs = elapsed ?: tab.lastLoadTimeMs
            )
        }
        syncUrlBarWithActiveTab()

        if (!isPrivateTab && !url.startsWith("about:") && lastRecordedHistory[tabId] != url) {
            lastRecordedHistory[tabId] = url
            viewModelScope.launch {
                repository.recordHistory(
                    url = url,
                    title = title,
                    domain = UrlUtils.extractDomain(url)
                )
            }
        }
    }

    fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onPageTitleChanged(tabId: String, title: String) {
        if (title.isBlank()) return
        updateTab(tabId) { tab ->
            if (tab.isHome) tab else tab.copy(title = title)
        }
    }

    fun onPageError(tabId: String, errorDescription: String) {
        updateTab(tabId) { tab ->
            tab.copy(
                isLoading = false,
                progress = 100,
                loadError = errorDescription
            )
        }
    }

    fun onAdBlocked(tabId: String) {
        updateTab(tabId) { tab ->
            tab.copy(blockedCount = tab.blockedCount + 1)
        }
        viewModelScope.launch {
            repository.incrementLifetimeAdsBlocked(1L)
        }
    }

    // Tabs
    fun createNewTab(initialUrl: String = UrlUtils.HOME_URL, isPrivate: Boolean = false) {
        val newTab = TabUiState(
            url = initialUrl,
            title = if (isPrivate) "Private Eve" else "Eve Home",
            isPrivate = isPrivate
        )
        closeFindBar()
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                urlBarText = if (initialUrl == UrlUtils.HOME_URL) "" else initialUrl,
                isEditingUrl = false
            )
        }
        if (initialUrl != UrlUtils.HOME_URL) {
            navigateTab(newTab.id, initialUrl)
        }
    }

    fun selectTab(tabId: String) {
        closeFindBar()
        _uiState.update { state ->
            val target = state.tabs.firstOrNull { it.id == tabId } ?: return@update state
            state.copy(
                activeTabId = target.id,
                urlBarText = if (target.isHome) "" else target.url,
                isEditingUrl = false
            )
        }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _uiState.value.tabs
        if (currentTabs.size <= 1) {
            goToStartPage(tabId)
            return
        }
        val idx = currentTabs.indexOfFirst { it.id == tabId }
        val remaining = currentTabs.filterNot { it.id == tabId }
        val nextActive = if (_uiState.value.activeTabId == tabId) {
            remaining.getOrElse((idx - 1).coerceAtLeast(0)) { remaining.first() }
        } else {
            remaining.firstOrNull { it.id == _uiState.value.activeTabId } ?: remaining.first()
        }
        _commands.tryEmit(WebViewCommand.DestroyTab(tabId))
        _uiState.update { state ->
            state.copy(
                tabs = remaining,
                activeTabId = nextActive.id,
                urlBarText = if (nextActive.isHome) "" else nextActive.url,
                isEditingUrl = false
            )
        }
    }

    // Reader & Offline Reading Mode
    fun toggleReaderMode() {
        val tab = _uiState.value.activeTab
        if (tab.isHome) return
        closeFindBar()

        if (tab.isReaderMode) {
            updateTab(tab.id) { it.copy(isReaderMode = false) }
            return
        }

        if (tab.readerArticle != null) {
            updateTab(tab.id) { it.copy(isReaderMode = true) }
            return
        }

        _uiState.update { it.copy(isExtractingReader = true) }
        _commands.tryEmit(WebViewCommand.ExtractReader(tab.id, saveOfflineAfter = false))
    }

    fun saveCurrentPageOffline() {
        val tab = _uiState.value.activeTab
        if (tab.isHome) return
        val cached = tab.readerArticle
        if (cached != null) {
            persistOfflineArticle(cached)
        } else {
            _uiState.update { it.copy(isExtractingReader = true) }
            _commands.tryEmit(WebViewCommand.ExtractReader(tab.id, saveOfflineAfter = true))
        }
    }

    fun onReaderExtracted(tabId: String, rawJson: String?, saveOfflineAfter: Boolean) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        if (tab == null) {
            _uiState.update { it.copy(isExtractingReader = false) }
            return
        }

        val parsed = ReaderExtractor.parseExtractedJson(rawJson, tab.url, tab.title)
        if (parsed != null) {
            updateTab(tabId) { current ->
                current.copy(
                    readerArticle = parsed,
                    isReaderMode = !saveOfflineAfter || current.isReaderMode
                )
            }
            if (saveOfflineAfter) {
                persistOfflineArticle(parsed)
            }
        } else {
            viewModelScope.launch {
                val saved = repository.getOfflineArticleByUrl(tab.url)
                if (saved != null) {
                    val article = saved.toReaderArticle()
                    updateTab(tabId) { it.copy(readerArticle = article, isReaderMode = true) }
                } else {
                    showToast("No readable article detected on this page.")
                }
            }
        }
        _uiState.update { it.copy(isExtractingReader = false) }
    }

    fun openOfflineArticle(entity: OfflineArticleEntity) {
        val article = entity.toReaderArticle()
        val tab = _uiState.value.activeTab
        closeFindBar()
        updateTab(tab.id) { current ->
            current.copy(
                url = entity.url,
                title = entity.title,
                isLoading = false,
                progress = 100,
                loadError = null,
                isReaderMode = true,
                readerArticle = article
            )
        }
        syncUrlBarWithActiveTab()
    }

    fun deleteOfflineArticle(id: Long) {
        viewModelScope.launch {
            repository.deleteOfflineArticle(id)
            showToast("Removed from Offline Reading")
        }
    }

    private fun persistOfflineArticle(article: ReaderArticle) {
        viewModelScope.launch {
            repository.saveOfflineArticle(
                OfflineArticleEntity(
                    url = article.url,
                    title = article.title,
                    domain = article.domain,
                    byline = article.byline,
                    excerpt = article.excerpt,
                    contentBlocksJson = ReaderExtractor.serializeBlocks(article.blocks),
                    plainText = article.plainText,
                    readingTimeMinutes = article.readingTimeMinutes,
                    wordCount = article.wordCount
                )
            )
            showToast("Saved for offline reading")
        }
    }

    // Bookmarks & History
    fun toggleCurrentBookmark() {
        val tab = _uiState.value.activeTab
        if (tab.isHome) return
        val currentlyBookmarked = bookmarks.value.any { it.url == tab.url }
        viewModelScope.launch {
            repository.toggleBookmark(
                url = tab.url,
                title = tab.title,
                domain = tab.domain,
                isCurrentlyBookmarked = currentlyBookmarked
            )
            showToast(if (currentlyBookmarked) "Bookmark removed" else "Bookmarked ${tab.domain}")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showToast("History cleared")
        }
    }

    fun clearCache() {
        _commands.tryEmit(WebViewCommand.ClearCache)
        showToast("Browser cache cleared")
    }

    fun clearCookies() {
        _commands.tryEmit(WebViewCommand.ClearCookies)
        showToast("Cookies cleared")
    }

    // Settings & Customization
    fun toggleAdBlock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAdBlockEnabled(enabled)
            val active = _uiState.value.activeTab
            if (!active.isHome) {
                _commands.tryEmit(WebViewCommand.Reload(active.id))
            }
        }
    }

    fun toggleFastTextMode(enabled: Boolean) {
        viewModelScope.launch { repository.setFastTextMode(enabled) }
    }

    fun toggleDesktopMode() {
        val tab = _uiState.value.activeTab
        val next = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        if (!tab.isHome) {
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engine) }
    }

    fun setCustomSearchTemplate(template: String) {
        viewModelScope.launch {
            repository.setCustomSearchTemplate(template)
            showToast("Custom search engine saved")
        }
    }

    fun setDarkWebPages(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkWebPages(enabled) }
    }

    fun setHttpsOnlyUpgrade(enabled: Boolean) {
        viewModelScope.launch { repository.setHttpsOnlyUpgrade(enabled) }
    }

    fun setBlockPopups(enabled: Boolean) {
        viewModelScope.launch { repository.setBlockPopups(enabled) }
    }

    fun setJavaScriptEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setJavaScriptEnabled(enabled) }
    }

    fun setBottomOmnibox(enabled: Boolean) {
        viewModelScope.launch { repository.setBottomOmnibox(enabled) }
    }

    fun setWebTextZoomPercent(percent: Int) {
        viewModelScope.launch { repository.setWebTextZoomPercent(percent) }
    }

    fun setCustomHomeUrl(url: String) {
        viewModelScope.launch {
            repository.setCustomHomeUrl(url)
            showToast(if (url.isBlank()) "Homepage reset to Eve Start" else "Custom homepage saved")
        }
    }

    fun adjustReaderFontScale(delta: Float) {
        viewModelScope.launch {
            repository.setReaderFontScale(settings.value.readerFontScale + delta)
        }
    }

    fun previewSunsetAnimation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreviewingSunset = true, previewProgress = 5) }
            for (p in 10..95 step 5) {
                delay(120)
                _uiState.update { it.copy(previewProgress = p) }
            }
            delay(250)
            _uiState.update { it.copy(isPreviewingSunset = false, previewProgress = 100) }
        }
    }

    fun notifyMessage(message: String) {
        showToast(message)
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(statusToast = message) }
    }

    private fun updateTab(tabId: String, transform: (TabUiState) -> TabUiState) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) transform(it) else it }
            )
        }
    }

    private fun syncUrlBarWithActiveTab() {
        _uiState.update { state ->
            if (state.isEditingUrl) state
            else {
                val active = state.tabs.firstOrNull { it.id == state.activeTabId } ?: state.tabs.first()
                state.copy(urlBarText = if (active.isHome) "" else active.url)
            }
        }
    }

    private fun OfflineArticleEntity.toReaderArticle(): ReaderArticle {
        return ReaderArticle(
            url = url,
            title = title,
            domain = domain,
            byline = byline,
            excerpt = excerpt,
            blocks = ReaderExtractor.deserializeBlocks(contentBlocksJson),
            plainText = plainText,
            wordCount = wordCount,
            readingTimeMinutes = readingTimeMinutes
        )
    }

    class Factory(private val repository: EveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BrowserViewModel(repository) as T
        }
    }
}
