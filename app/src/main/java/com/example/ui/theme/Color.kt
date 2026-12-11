package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Obsidian Bullion Dark Palette
val ObsidianBg = Color(0xFF0B0D12)
val ObsidianSurface = Color(0xFF12151E)
val ObsidianSurfaceElevated = Color(0xFF1A1E2A)
val ObsidianSurfaceHighest = Color(0xFF232838)
val BullionGold = Color(0xFFF5C542)
val BullionGoldSoft = Color(0xFFFFDF85)
val BullionGoldDim = Color(0xFF3A2E12)
val ChampagneText = Color(0xFFF6F1E6)
val MutedSlateText = Color(0xFF9AA3B5)
val HairlineGoldDark = Color(0x33F5C542)

// Warm Ivory Vault Light Palette
val IvoryBg = Color(0xFFFAF6EE)
val IvorySurface = Color(0xFFFFFFFF)
val IvorySurfaceElevated = Color(0xFFF3ECDD)
val IvorySurfaceHighest = Color(0xFFE9DFCA)
val BurnishedGold = Color(0xFF9B6A00)
val BurnishedGoldContainer = Color(0xFFFFE7AD)
val WarmInkText = Color(0xFF1B1710)
val WarmMutedText = Color(0xFF625A4B)
val HairlineGoldLight = Color(0x339B6A00)

// Semantic Market & Chart Accents
val EmeraldGainDark = Color(0xFF2EE59D)
val EmeraldGainBgDark = Color(0x1F2EE59D)
val CrimsonLossDark = Color(0xFFFF5E7E)
val CrimsonLossBgDark = Color(0x1FFF5E7E)

val EmeraldGainLight = Color(0xFF0E8A56)
val EmeraldGainBgLight = Color(0x1A0E8A56)
val CrimsonLossLight = Color(0xFFC92A4B)
val CrimsonLossBgLight = Color(0x1AC92A4B)

val Gold24KDark = Color(0xFFF5C542)
val Gold22KDark = Color(0xFFE59A3C)
val Gold18KDark = Color(0xFFB784F6)
val UsaCyanDark = Color(0xFF56B4FF)

val Gold24KLight = Color(0xFFB57B00)
val Gold22KLight = Color(0xFFC86D14)
val Gold18KLight = Color(0xFF7A49C4)
val UsaCyanLight = Color(0xFF1769AA)

@Immutable
data class GoldSemanticColors(
    val gain: Color,
    val gainContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val gold24k: Color,
    val gold22k: Color,
    val gold18k: Color,
    val indiaLine: Color,
    val usaLine: Color,
    val cardBorder: Color,
    val chartGrid: Color,
    val heroTextPrimary: Color,
    val heroTextSecondary: Color
)

val DarkGoldSemanticColors = GoldSemanticColors(
    gain = EmeraldGainDark,
    gainContainer = EmeraldGainBgDark,
    loss = CrimsonLossDark,
    lossContainer = CrimsonLossBgDark,
    gold24k = Gold24KDark,
    gold22k = Gold22KDark,
    gold18k = Gold18KDark,
    indiaLine = Gold24KDark,
    usaLine = UsaCyanDark,
    cardBorder = HairlineGoldDark,
    chartGrid = Color(0x1FFFFFFF),
    heroTextPrimary = Color(0xFFFFFBF2),
    heroTextSecondary = Color(0xFFC8C2B4)
)

val LightGoldSemanticColors = GoldSemanticColors(
    gain = EmeraldGainLight,
    gainContainer = EmeraldGainBgLight,
    loss = CrimsonLossLight,
    lossContainer = CrimsonLossBgLight,
    gold24k = Gold24KLight,
    gold22k = Gold22KLight,
    gold18k = Gold18KLight,
    indiaLine = Gold24KLight,
    usaLine = UsaCyanLight,
    cardBorder = HairlineGoldLight,
    chartGrid = Color(0x1A1B1710),
    heroTextPrimary = Color(0xFFFFFBF2),
    heroTextSecondary = Color(0xFFD2C9B8)
)

val LocalGoldColors = staticCompositionLocalOf { DarkGoldSemanticColors }
