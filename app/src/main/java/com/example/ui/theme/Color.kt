package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// Obsidiana Ganadera — Dark-First Precision Ranching Palette
val ObsidianBg = Color(0xFF0A0E14)
val ObsidianSurface = Color(0xFF0F151E)
val ObsidianCard = Color(0xFF151D28)
val ObsidianElevated = Color(0xFF192230)
val ObsidianHighest = Color(0xFF1E2938)
val ObsidianBorder = Color(0xFF33445B)
val ObsidianHairline = Color(0xFF233043)

val ObsidianInk = Color(0xFFF8FAFC)
val ObsidianMutedInk = Color(0xFFCBD5E1)

// Marfil Ganadero — Crisp High-Contrast Light Palette
val DaylightBg = Color(0xFFF2F6F8)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightCard = Color(0xFFFFFFFF)
val DaylightElevated = Color(0xFFEAF0F4)
val DaylightHighest = Color(0xFFE1E8EE)
val DaylightBorder = Color(0xFFB9C6D4)
val DaylightHairline = Color(0xFFD5DFE8)

val DaylightInk = Color(0xFF0F172A)
val DaylightMutedInk = Color(0xFF475569)

// Signature Accents (Dark)
val PastureEmerald = Color(0xFF34D399)
val PastureEmeraldDark = Color(0xFF0F3D2E)
val PastureEmeraldMint = Color(0xFFA7F3D0)

val RanchGold = Color(0xFFE5A93C)
val RanchGoldContainer = Color(0xFF2E230E)
val RanchGoldLight = Color(0xFFFDE68A)

val SlateCyan = Color(0xFF38BDF8)
val SlateCyanContainer = Color(0xFF0E2A3F)
val SlateCyanLight = Color(0xFFBAE6FD)

val CoralError = Color(0xFFFB7185)
val CoralErrorBg = Color(0xFF38141F)
val CoralErrorLight = Color(0xFFFFD9DF)

// Signature Accents (Light)
val LightEmerald = Color(0xFF059669)
val LightEmeraldContainer = Color(0xFFD1FAE5)
val LightEmeraldInk = Color(0xFF064E3B)

val LightGold = Color(0xFFB45309)
val LightGoldContainer = Color(0xFFFEF3C7)
val LightGoldInk = Color(0xFF78350F)

val LightCyan = Color(0xFF0284C7)
val LightCyanContainer = Color(0xFFE0F2FE)
val LightCyanInk = Color(0xFF0C4A6E)

val LightCoralError = Color(0xFFE11D48)
val LightCoralErrorBg = Color(0xFFFFE4E6)
val LightCoralErrorInk = Color(0xFF881337)

// Compatibility luminous accents for charts & lineage nodes
val RanchBlue = PastureEmerald
val RoyalBlue = SlateCyan
val AzureBlue = Color(0xFF60A5FA)

// Snapshot-backed semantic status tokens that adapt automatically between Dark & Light themes
internal var activeIsDarkTheme by mutableStateOf(true)

val StatusHealthy: Color
    get() = if (activeIsDarkTheme) Color(0xFF34D399) else Color(0xFF047857)
val StatusHealthyBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF0E2B22) else Color(0xFFD1FAE5)

val StatusWarning: Color
    get() = if (activeIsDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
val StatusWarningBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF2D210B) else Color(0xFFFEF3C7)

val StatusUrgent: Color
    get() = if (activeIsDarkTheme) Color(0xFFFB7185) else Color(0xFFBE123C)
val StatusUrgentBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF34131D) else Color(0xFFFFE4E6)

val StatusPregnancy: Color
    get() = if (activeIsDarkTheme) Color(0xFFA78BFA) else Color(0xFF6D28D9)
val StatusPregnancyBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF20183A) else Color(0xFFEDE9FE)

val StatusCalving: Color
    get() = if (activeIsDarkTheme) Color(0xFFFB923C) else Color(0xFFC2410C)
val StatusCalvingBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF321B0D) else Color(0xFFFFEDD5)

val StatusInseminated: Color
    get() = if (activeIsDarkTheme) Color(0xFF38BDF8) else Color(0xFF0369A1)
val StatusInseminatedBg: Color
    get() = if (activeIsDarkTheme) Color(0xFF0E263A) else Color(0xFFE0F2FE)
