package com.example.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = PastureEmerald,
    onPrimary = Color(0xFF04291E),
    primaryContainer = PastureEmeraldDark,
    onPrimaryContainer = PastureEmeraldMint,
    secondary = RanchGold,
    onSecondary = Color(0xFF2A1B00),
    secondaryContainer = RanchGoldContainer,
    onSecondaryContainer = RanchGoldLight,
    tertiary = SlateCyan,
    onTertiary = Color(0xFF052436),
    tertiaryContainer = SlateCyanContainer,
    onTertiaryContainer = SlateCyanLight,
    error = CoralError,
    onError = Color(0xFF420815),
    errorContainer = CoralErrorBg,
    onErrorContainer = CoralErrorLight,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ObsidianMutedInk,
    surfaceContainerLowest = ObsidianCard,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianHighest,
    surfaceContainerHighest = Color(0xFF253244),
    outline = ObsidianBorder,
    outlineVariant = ObsidianHairline
)

private val LightColorScheme = lightColorScheme(
    primary = LightEmerald,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmeraldInk,
    secondary = LightGold,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = LightGoldInk,
    tertiary = LightCyan,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = LightCyanContainer,
    onTertiaryContainer = LightCyanInk,
    error = LightCoralError,
    onError = Color(0xFFFFFFFF),
    errorContainer = LightCoralErrorBg,
    onErrorContainer = LightCoralErrorInk,
    background = DaylightBg,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = DaylightMutedInk,
    surfaceContainerLowest = DaylightCard,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = DaylightElevated,
    surfaceContainerHigh = DaylightHighest,
    surfaceContainerHighest = Color(0xFFD6E0E8),
    outline = DaylightBorder,
    outlineVariant = DaylightHairline
)

val GanadoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

data class ThemeController(
    val isDarkTheme: Boolean = true,
    val onToggleTheme: () -> Unit = {}
)

val LocalIsDarkTheme = compositionLocalOf { true }
val LocalThemeController = compositionLocalOf { ThemeController() }

object ThemePrefs {
    private const val PREFS_NAME = "ganado_prefs"
    private const val KEY_DARK_THEME = "dark_theme_enabled"

    fun isDarkTheme(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME, true)

    fun setDarkTheme(context: Context, isDark: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .apply()
    }
}

@Composable
fun GanadoProTheme(
    darkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    content: @Composable () -> Unit
) {
    activeIsDarkTheme = darkTheme
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalThemeController provides ThemeController(
            isDarkTheme = darkTheme,
            onToggleTheme = onToggleTheme
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = GanadoShapes,
            content = content
        )
    }
}
