package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
    surfaceContainerHighest = Color(0xFF2D3C53),
    outline = ObsidianBorder,
    outlineVariant = ObsidianHairline
)

val GanadoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun GanadoProTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = GanadoShapes,
        content = content
    )
}
