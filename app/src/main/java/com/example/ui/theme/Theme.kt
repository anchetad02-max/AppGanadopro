package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PastureGreen,
    onPrimary = Color.White,
    primaryContainer = SoftMint,
    onPrimaryContainer = PastureGreen,
    secondary = SaddleAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmSand,
    onSecondaryContainer = SaddleAmber,
    tertiary = MeadowGreen,
    onTertiary = Color.White,
    tertiaryContainer = StatusHealthyBg,
    onTertiaryContainer = PastureGreen,
    error = TerracottaRed,
    onError = Color.White,
    errorContainer = SoftRose,
    onErrorContainer = TerracottaRed,
    background = CreamBackground,
    onBackground = DeepOliveInk,
    surface = CreamBackground,
    onSurface = DeepOliveInk,
    surfaceVariant = WarmLinen,
    onSurfaceVariant = MutedOliveInk,
    surfaceContainerLowest = PureWhiteCard,
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = WarmLinen,
    surfaceContainerHigh = Color(0xFFEBE4D7),
    outline = OutlineStone,
    outlineVariant = Color(0xFFE5DFD3)
)

private val DarkColorScheme = darkColorScheme(
    primary = NightMint,
    onPrimary = Color(0xFF0A2619),
    primaryContainer = PastureGreen,
    onPrimaryContainer = SoftMint,
    secondary = NightAmber,
    onSecondary = Color(0xFF321D00),
    secondaryContainer = Color(0xFF4F300B),
    onSecondaryContainer = WarmSand,
    tertiary = SageLeaf,
    onTertiary = Color(0xFF092316),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4F0E0B),
    errorContainer = Color(0xFF691D1A),
    onErrorContainer = SoftRose,
    background = NightPastureBg,
    onBackground = NightInk,
    surface = NightPastureSurface,
    onSurface = NightInk,
    surfaceVariant = NightPastureCard,
    onSurfaceVariant = NightMutedInk,
    surfaceContainerLowest = Color(0xFF121A15),
    surfaceContainerLow = NightPastureSurface,
    surfaceContainer = NightPastureCard,
    surfaceContainerHigh = Color(0xFF28362D),
    outline = NightOutline,
    outlineVariant = Color(0xFF28372E)
)

val GanadoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GanadoProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GanadoShapes,
        content = content
    )
}
