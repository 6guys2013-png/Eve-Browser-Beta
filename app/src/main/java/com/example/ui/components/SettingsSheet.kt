package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Https
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BrowserSettings
import com.example.data.SearchEngine
import com.example.data.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowserSettingsSheet(
    settings: BrowserSettings,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetCustomSearchTemplate: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDarkWebPages: (Boolean) -> Unit,
    onSetBottomOmnibox: (Boolean) -> Unit,
    onSetAdBlockEnabled: (Boolean) -> Unit,
    onSetHttpsOnlyUpgrade: (Boolean) -> Unit,
    onSetBlockPopups: (Boolean) -> Unit,
    onSetFastTextMode: (Boolean) -> Unit,
    onSetJavaScriptEnabled: (Boolean) -> Unit,
    onSetWebTextZoom: (Int) -> Unit,
    onSetCustomHomeUrl: (String) -> Unit,
    onClearCache: () -> Unit,
    onClearCookies: () -> Unit,
    onClearHistory: () -> Unit,
    onPreviewSunsetAnimation: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customSearchDraft by remember(settings.customSearchTemplate) {
        mutableStateOf(settings.customSearchTemplate)
    }
    var customHomeDraft by remember(settings.customHomeUrl) {
        mutableStateOf(settings.customHomeUrl)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .testTag("settings_sheet"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Browser Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Customize search, Black Mode animation, privacy, and performance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Search Engine Customization
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Search,
                    title = "Search Engine"
                ) {
                    SearchEngine.entries.forEachIndexed { index, engine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetSearchEngine(engine) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("search_engine_${engine.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.searchEngine == engine,
                                onClick = { onSetSearchEngine(engine) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = engine.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = engine.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (index < SearchEngine.entries.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        }
                    }

                    if (settings.searchEngine == SearchEngine.CUSTOM) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customSearchDraft,
                                onValueChange = { customSearchDraft = it },
                                label = { Text("Custom search URL (%s for query)") },
                                placeholder = { Text("https://kagi.com/search?q=%s") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_search_input")
                            )
                            Button(
                                onClick = { onSetCustomSearchTemplate(customSearchDraft) },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Save Search URL")
                            }
                        }
                    }
                }
            }

            // 2. Appearance, OLED Black Mode & Sun-Setting Animation
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance & Black Mode"
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                onPreviewSunsetAnimation()
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preview_sunset_animation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Preview Sun-Setting Loading Animation")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Dark Web Pages",
                        subtitle = "Darken websites automatically in Dusk & OLED Black",
                        checked = settings.darkWebPages,
                        onCheckedChange = onSetDarkWebPages,
                        testTag = "setting_dark_web_pages"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.VerticalAlignBottom,
                        title = "Bottom Address Bar",
                        subtitle = "Place omnibox at bottom for one-handed browsing",
                        checked = settings.bottomOmnibox,
                        onCheckedChange = onSetBottomOmnibox,
                        testTag = "setting_bottom_omnibox"
                    )
                }
            }

            // 3. Privacy & Ad Blocking
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Shield,
                    title = "Privacy & Protection"
                ) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Ad & Tracker Blocker",
                        subtitle = "${settings.totalAdsBlockedLifetime} blocked lifetime",
                        checked = settings.adBlockEnabled,
                        onCheckedChange = onSetAdBlockEnabled,
                        testTag = "setting_adblock"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Https,
                        title = "HTTPS-First Upgrade",
                        subtitle = "Automatically upgrade insecure http:// addresses",
                        checked = settings.httpsOnlyUpgrade,
                        onCheckedChange = onSetHttpsOnlyUpgrade,
                        testTag = "setting_https_upgrade"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Block,
                        title = "Block Pop-ups",
                        subtitle = "Prevent sites from opening unwanted windows",
                        checked = settings.blockPopups,
                        onCheckedChange = onSetBlockPopups,
                        testTag = "setting_block_popups"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Clear Browsing Data",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = onClearCache) { Text("Clear Cache") }
                            OutlinedButton(onClick = onClearCookies) { Text("Clear Cookies") }
                            OutlinedButton(onClick = onClearHistory) { Text("Clear History") }
                        }
                    }
                }
            }

            // 4. Performance, Zoom & Homepage
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Bolt,
                    title = "Engine, Zoom & Homepage"
                ) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Bolt,
                        title = "Ultra-Fast Text Mode",
                        subtitle = "Skip loading heavy web images to save data & battery",
                        checked = settings.fastTextMode,
                        onCheckedChange = onSetFastTextMode,
                        testTag = "setting_fast_text"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Code,
                        title = "Enable JavaScript",
                        subtitle = "Required by interactive sites; turn off for strict reading",
                        checked = settings.javaScriptEnabled,
                        onCheckedChange = onSetJavaScriptEnabled,
                        testTag = "setting_javascript"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatSize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Page Text Zoom",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "${settings.webTextZoomPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.webTextZoomPercent.toFloat(),
                            onValueChange = { onSetWebTextZoom((it / 5f).roundToInt() * 5) },
                            valueRange = 75f..150f,
                            steps = 14
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Custom Home Button URL",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        OutlinedTextField(
                            value = customHomeDraft,
                            onValueChange = { customHomeDraft = it },
                            placeholder = { Text("Leave empty for Eve Start Page") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (customHomeDraft.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        customHomeDraft = ""
                                        onSetCustomHomeUrl("")
                                    }
                                ) {
                                    Text("Reset")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Button(onClick = { onSetCustomHomeUrl(customHomeDraft) }) {
                                Text("Save Home")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
