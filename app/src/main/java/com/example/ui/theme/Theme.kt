package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val SunsetLightColorScheme = lightColorScheme(
    primary = SunsetCoralDeep,
    onPrimary = Color.White,
    primaryContainer = SunsetApricot,
    onPrimaryContainer = SunsetEspresso,
    secondary = SunsetMarigold,
    onSecondary = SunsetEspresso,
    secondaryContainer = SunsetCream,
    onSecondaryContainer = SunsetEspresso,
    tertiary = SunsetTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE1D2),
    onTertiaryContainer = SunsetEspresso,
    background = SunsetPaper,
    onBackground = SunsetEspresso,
    surface = SunsetCream,
    onSurface = SunsetEspresso,
    surfaceVariant = SunsetApricot,
    onSurfaceVariant = SunsetUmber,
    surfaceContainerLowest = SunsetPaperElevated,
    surfaceContainerLow = SunsetPaper,
    surfaceContainer = SunsetCream,
    surfaceContainerHigh = Color(0xFFF2D9BA),
    surfaceContainerHighest = SunsetApricot,
    outline = SunsetOutline,
    outlineVariant = Color(0xFFEAD4B9)
)

private val SunsetDarkColorScheme = darkColorScheme(
    primary = DuskPrimary,
    onPrimary = DuskBackground,
    primaryContainer = Color(0xFF5A2B16),
    onPrimaryContainer = DuskTextPrimary,
    secondary = DuskSecondary,
    onSecondary = DuskBackground,
    secondaryContainer = Color(0xFF4D3214),
    onSecondaryContainer = DuskTextPrimary,
    tertiary = DuskTertiary,
    onTertiary = DuskBackground,
    background = DuskBackground,
    onBackground = DuskTextPrimary,
    surface = DuskSurface,
    onSurface = DuskTextPrimary,
    surfaceVariant = DuskSurfaceElevated,
    onSurfaceVariant = DuskTextSecondary,
    surfaceContainerLowest = Color(0xFF140B07),
    surfaceContainerLow = DuskBackground,
    surfaceContainer = DuskSurface,
    surfaceContainerHigh = DuskSurfaceElevated,
    surfaceContainerHighest = DuskSurfaceHighest,
    outline = DuskOutline,
    outlineVariant = Color(0xFF3E291E)
)

private val PureBlackColorScheme = darkColorScheme(
    primary = SunsetTerracotta,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF3A1A0D),
    onPrimaryContainer = ObsidianTextPrimary,
    secondary = SunsetMarigold,
    onSecondary = ObsidianBlack,
    secondaryContainer = Color(0xFF2B1C0B),
    onSecondaryContainer = ObsidianTextPrimary,
    tertiary = DuskTertiary,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianBlack,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

data class EveThemeVisualState(
    val isDark: Boolean = false,
    val isPureBlack: Boolean = false
)

val LocalEveThemeState = staticCompositionLocalOf { EveThemeVisualState() }

val EveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EveBrowserTheme(
    themeMode: ThemeMode = ThemeMode.SUNSET_LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val visualState = when (themeMode) {
        ThemeMode.SUNSET_LIGHT -> EveThemeVisualState(isDark = false, isPureBlack = false)
        ThemeMode.DUSK_DARK -> EveThemeVisualState(isDark = true, isPureBlack = false)
        ThemeMode.PURE_BLACK -> EveThemeVisualState(isDark = true, isPureBlack = true)
        ThemeMode.SYSTEM -> EveThemeVisualState(isDark = systemDark, isPureBlack = false)
    }

    val colorScheme = when {
        visualState.isPureBlack -> PureBlackColorScheme
        visualState.isDark -> SunsetDarkColorScheme
        else -> SunsetLightColorScheme
    }

    CompositionLocalProvider(LocalEveThemeState provides visualState) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = EveShapes,
            content = content
        )
    }
}
