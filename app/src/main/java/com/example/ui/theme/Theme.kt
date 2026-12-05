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
    primary = RanchBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueTint,
    onPrimaryContainer = Color(0xFF082D4F),
    secondary = RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = IceBlueContainer,
    onSecondaryContainer = Color(0xFF0A395E),
    tertiary = AzureBlue,
    onTertiary = Color.White,
    tertiaryContainer = IceBlueContainer,
    onTertiaryContainer = Color(0xFF073B5C),
    error = TerracottaRed,
    onError = Color.White,
    errorContainer = SoftRose,
    onErrorContainer = TerracottaRed,
    background = IceSlateBackground,
    onBackground = DeepNavyInk,
    surface = IceSlateBackground,
    onSurface = DeepNavyInk,
    surfaceVariant = SoftBlueLinen,
    onSurfaceVariant = MutedNavyInk,
    surfaceContainerLowest = PureWhiteCard,
    surfaceContainerLow = Color(0xFFEDF3FA),
    surfaceContainer = SoftBlueLinen,
    surfaceContainerHigh = Color(0xFFDFEAF6),
    outline = OutlineBlueStone,
    outlineVariant = Color(0xFFD7E2EE)
)

private val DarkColorScheme = darkColorScheme(
    primary = NightSkyBlue,
    onPrimary = Color(0xFF062547),
    primaryContainer = RanchBlue,
    onPrimaryContainer = SkyBlueTint,
    secondary = NightCyanBlue,
    onSecondary = Color(0xFF062942),
    secondaryContainer = Color(0xFF173A5E),
    onSecondaryContainer = IceBlueContainer,
    tertiary = NightAmber,
    onTertiary = Color(0xFF321D00),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4F0E0B),
    errorContainer = Color(0xFF691D1A),
    onErrorContainer = SoftRose,
    background = NightNavyBg,
    onBackground = NightInk,
    surface = NightNavySurface,
    onSurface = NightInk,
    surfaceVariant = NightNavyCard,
    onSurfaceVariant = NightMutedInk,
    surfaceContainerLowest = Color(0xFF0D1524),
    surfaceContainerLow = NightNavySurface,
    surfaceContainer = NightNavyCard,
    surfaceContainerHigh = Color(0xFF20324E),
    outline = NightOutline,
    outlineVariant = Color(0xFF233550)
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
