package com.example.ui

import android.content.Intent
import android.view.View
import android.webkit.WebChromeClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.BrowserViewModel
import com.example.ui.components.BrowserMenuAndTabsSheet
import com.example.ui.components.BrowserSettingsSheet
import com.example.ui.components.ClassicTopOmnibox
import com.example.ui.components.EveStartPage
import com.example.ui.components.FindInPageBar
import com.example.ui.components.MinimalistBottomNavBar
import com.example.ui.components.OfflineLibrarySheet
import com.example.ui.components.OfflineReaderView
import com.example.ui.components.OmniboxSuggestionsOverlay
import com.example.ui.components.SunSettingLoadingBanner
import com.example.ui.components.WebViewHostContainer

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val offlineArticles by viewModel.offlineArticles.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val suggestions by viewModel.omniboxSuggestions.collectAsStateWithLifecycle()

    val activeTab = uiState.activeTab
    val isBookmarked = remember(activeTab.url, bookmarks) {
        bookmarks.any { it.url == activeTab.url }
    }
    val isSavedOffline = remember(activeTab.url, offlineArticles) {
        offlineArticles.any { it.url == activeTab.url }
    }

    var showOfflineLibrarySheet by remember { mutableStateOf(false) }
    var showMenuAndTabsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var longPressedLinkUrl by remember { mutableStateOf<String?>(null) }
    var fullScreenVideoView by remember { mutableStateOf<View?>(null) }
    var fullScreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val omniboxFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    val isLoadingVisual = (activeTab.isLoading && !activeTab.isHome) || uiState.isPreviewingSunset
    val visualProgress = if (uiState.isPreviewingSunset) uiState.previewProgress else activeTab.progress
    val visualDomain = if (uiState.isPreviewingSunset && activeTab.isHome) {
        "Eve Sunset Preview"
    } else {
        activeTab.domain
    }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    BackHandler(
        enabled = fullScreenVideoView != null ||
            showSettingsSheet ||
            showOfflineLibrarySheet ||
            showMenuAndTabsSheet ||
            uiState.isFindBarVisible ||
            uiState.isEditingUrl ||
            activeTab.isReaderMode ||
            activeTab.canGoBack ||
            !activeTab.isHome
    ) {
        when {
            fullScreenVideoView != null -> {
                fullScreenCallback?.onCustomViewHidden()
                fullScreenVideoView = null
                fullScreenCallback = null
            }
            showSettingsSheet -> showSettingsSheet = false
            showOfflineLibrarySheet -> showOfflineLibrarySheet = false
            showMenuAndTabsSheet -> showMenuAndTabsSheet = false
            uiState.isFindBarVisible -> viewModel.closeFindBar()
            uiState.isEditingUrl -> focusManager.clearFocus()
            activeTab.isReaderMode -> viewModel.toggleReaderMode()
            else -> viewModel.goBack()
        }
    }

    if (fullScreenVideoView != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { fullScreenVideoView!! },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val omniboxComposable: @Composable (Boolean) -> Unit = { isTop ->
        ClassicTopOmnibox(
            tab = activeTab,
            urlBarText = uiState.urlBarText,
            isEditingUrl = uiState.isEditingUrl,
            adBlockEnabled = settings.adBlockEnabled,
            isLoadingVisual = isLoadingVisual,
            visualProgress = visualProgress,
            applyStatusBarInsets = isTop,
            onUrlTextChange = viewModel::onUrlBarTextChange,
            onUrlFocusChanged = viewModel::onUrlBarFocusChanged,
            onSubmitUrl = viewModel::submitOmnibox,
            onCopyCurrentUrl = {
                clipboardManager.setText(AnnotatedString(activeTab.url))
                focusManager.clearFocus()
                viewModel.notifyMessage("URL copied to clipboard")
            },
            onToggleReaderMode = viewModel::toggleReaderMode,
            onReloadOrStop = viewModel::reloadOrStop,
            onAdBlockShieldClick = { showMenuAndTabsSheet = true },
            modifier = Modifier.focusRequester(omniboxFocusRequester)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                if (!settings.bottomOmnibox) {
                    omniboxComposable(true)
                } else {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    )
                }
                if (uiState.isFindBarVisible) {
                    FindInPageBar(
                        query = uiState.findQuery,
                        activeMatch = uiState.findActiveMatch,
                        totalMatches = uiState.findTotalMatches,
                        onQueryChange = viewModel::onFindQueryChanged,
                        onPrevious = { viewModel.findNext(false) },
                        onNext = { viewModel.findNext(true) },
                        onClose = viewModel::closeFindBar
                    )
                }
            }
        },
        bottomBar = {
            Column {
                if (settings.bottomOmnibox) {
                    omniboxComposable(false)
                }
                MinimalistBottomNavBar(
                    canGoBack = activeTab.canGoBack,
                    canGoForward = activeTab.canGoForward,
                    isHome = activeTab.isHome,
                    tabCount = uiState.tabs.size,
                    offlineCount = offlineArticles.size,
                    applyNavigationInsets = true,
                    onBack = viewModel::goBack,
                    onForward = viewModel::goForward,
                    onHome = { viewModel.goHome() },
                    onOpenOfflineLibrary = { showOfflineLibrarySheet = true },
                    onOpenMenuAndTabs = { showMenuAndTabsSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!activeTab.isHome && activeTab.loadError == null && !activeTab.isReaderMode) {
                WebViewHostContainer(
                    activeTab = activeTab,
                    browserSettings = settings,
                    commands = viewModel.commands,
                    viewModel = viewModel,
                    onLinkLongPressed = { url -> longPressedLinkUrl = url },
                    onEnterFullScreen = { view, callback ->
                        fullScreenVideoView = view
                        fullScreenCallback = callback
                    },
                    onExitFullScreen = {
                        fullScreenVideoView = null
                        fullScreenCallback = null
                    }
                )
            }

            when {
                activeTab.isHome -> {
                    EveStartPage(
                        isPrivateTab = activeTab.isPrivate,
                        settings = settings,
                        bookmarks = bookmarks,
                        offlineArticles = offlineArticles,
                        onNavigate = viewModel::navigateCurrentTab,
                        onFocusSearchBar = {
                            runCatching { omniboxFocusRequester.requestFocus() }
                        },
                        onOpenOfflineLibrary = { showOfflineLibrarySheet = true },
                        onOpenOfflineArticle = viewModel::openOfflineArticle,
                        onOpenSettings = { showSettingsSheet = true }
                    )
                }

                activeTab.isReaderMode && activeTab.readerArticle != null -> {
                    OfflineReaderView(
                        article = activeTab.readerArticle,
                        isSavedOffline = isSavedOffline,
                        fontScale = settings.readerFontScale,
                        onAdjustFontScale = viewModel::adjustReaderFontScale,
                        onSaveOffline = viewModel::saveCurrentPageOffline,
                        onExitReader = viewModel::toggleReaderMode
                    )
                }

                activeTab.loadError != null -> {
                    OfflineFallbackErrorPane(
                        errorMessage = activeTab.loadError,
                        hasOfflineCopy = isSavedOffline,
                        onRetry = viewModel::reloadOrStop,
                        onOpenOfflineLibrary = { showOfflineLibrarySheet = true },
                        onOpenSavedVersion = {
                            offlineArticles.firstOrNull { it.url == activeTab.url }?.let {
                                viewModel.openOfflineArticle(it)
                            }
                        }
                    )
                }
            }

            // Sun Setting / Black Nightfall Loading Animation
            SunSettingLoadingBanner(
                isLoading = isLoadingVisual,
                progress = visualProgress,
                domain = visualDomain,
                blockedCount = activeTab.blockedCount,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Omnibox Live Autocomplete Overlay (Search, Offline, Bookmarks, History)
            if (uiState.isEditingUrl && suggestions.isNotEmpty()) {
                OmniboxSuggestionsOverlay(
                    suggestions = suggestions,
                    onSelectSearch = { q -> viewModel.submitOmnibox(q) },
                    onOpenOfflineArticle = { article ->
                        focusManager.clearFocus()
                        viewModel.openOfflineArticle(article)
                    },
                    onSelectUrl = { url ->
                        focusManager.clearFocus()
                        viewModel.navigateCurrentTab(url)
                    },
                    modifier = Modifier.align(
                        if (settings.bottomOmnibox) Alignment.BottomCenter else Alignment.TopCenter
                    )
                )
            }

            if (uiState.isExtractingReader) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Preparing clean offline reader…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showOfflineLibrarySheet) {
        OfflineLibrarySheet(
            offlineArticles = offlineArticles,
            bookmarks = bookmarks,
            history = history,
            onOpenOfflineArticle = viewModel::openOfflineArticle,
            onDeleteOfflineArticle = viewModel::deleteOfflineArticle,
            onNavigateUrl = viewModel::navigateCurrentTab,
            onDeleteBookmark = viewModel::deleteBookmark,
            onDeleteHistoryItem = viewModel::deleteHistoryItem,
            onClearHistory = viewModel::clearHistory,
            onDismiss = { showOfflineLibrarySheet = false }
        )
    }

    if (showMenuAndTabsSheet) {
        BrowserMenuAndTabsSheet(
            tabs = uiState.tabs,
            activeTab = activeTab,
            isBookmarked = isBookmarked,
            settings = settings,
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { isPrivate -> viewModel.createNewTab(isPrivate = isPrivate) },
            onToggleBookmark = viewModel::toggleCurrentBookmark,
            onSaveOffline = viewModel::saveCurrentPageOffline,
            onShareCurrentPage = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                    putExtra(Intent.EXTRA_TEXT, activeTab.url)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share link"))
            },
            onFindInPage = viewModel::openFindBar,
            onToggleReaderMode = viewModel::toggleReaderMode,
            onToggleDesktopMode = viewModel::toggleDesktopMode,
            onToggleAdBlock = viewModel::toggleAdBlock,
            onToggleFastTextMode = viewModel::toggleFastTextMode,
            onSetThemeMode = viewModel::setThemeMode,
            onOpenFullSettings = { showSettingsSheet = true },
            onDismiss = { showMenuAndTabsSheet = false }
        )
    }

    if (showSettingsSheet) {
        BrowserSettingsSheet(
            settings = settings,
            onSetSearchEngine = viewModel::setSearchEngine,
            onSetCustomSearchTemplate = viewModel::setCustomSearchTemplate,
            onSetThemeMode = viewModel::setThemeMode,
            onSetDarkWebPages = viewModel::setDarkWebPages,
            onSetBottomOmnibox = viewModel::setBottomOmnibox,
            onSetAdBlockEnabled = viewModel::toggleAdBlock,
            onSetHttpsOnlyUpgrade = viewModel::setHttpsOnlyUpgrade,
            onSetBlockPopups = viewModel::setBlockPopups,
            onSetFastTextMode = viewModel::toggleFastTextMode,
            onSetJavaScriptEnabled = viewModel::setJavaScriptEnabled,
            onSetWebTextZoom = viewModel::setWebTextZoomPercent,
            onSetCustomHomeUrl = viewModel::setCustomHomeUrl,
            onClearCache = viewModel::clearCache,
            onClearCookies = viewModel::clearCookies,
            onClearHistory = viewModel::clearHistory,
            onPreviewSunsetAnimation = viewModel::previewSunsetAnimation,
            onDismiss = { showSettingsSheet = false }
        )
    }

    val linkTarget = longPressedLinkUrl
    if (linkTarget != null) {
        AlertDialog(
            onDismissRequest = { longPressedLinkUrl = null },
            title = { Text("Link Options", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = linkTarget,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = {
                            viewModel.createNewTab(initialUrl = linkTarget, isPrivate = false)
                            longPressedLinkUrl = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open in New Tab", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(
                        onClick = {
                            viewModel.createNewTab(initialUrl = linkTarget, isPrivate = true)
                            longPressedLinkUrl = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open in Private Tab", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(linkTarget))
                            viewModel.notifyMessage("Link copied")
                            longPressedLinkUrl = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy Link Address", modifier = Modifier.fillMaxWidth())
                    }
                    TextButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, linkTarget)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share link"))
                            longPressedLinkUrl = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Share Link", modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedLinkUrl = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun OfflineFallbackErrorPane(
    errorMessage: String,
    hasOfflineCopy: Boolean,
    onRetry: () -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onOpenSavedVersion: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp)
            .testTag("error_pane"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.error_load_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.error_load_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry")
            }
            FilledTonalButton(
                onClick = if (hasOfflineCopy) onOpenSavedVersion else onOpenOfflineLibrary
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hasOfflineCopy) "Read Saved Copy" else "Offline Library")
            }
        }
    }
}
