package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GoldPulseDarkColorScheme = darkColorScheme(
    primary = BullionGold,
    onPrimary = Color(0xFF1A1405),
    primaryContainer = BullionGoldDim,
    onPrimaryContainer = BullionGoldSoft,
    secondary = Gold22KDark,
    onSecondary = Color(0xFF1D1303),
    secondaryContainer = Color(0xFF2E2212),
    onSecondaryContainer = Color(0xFFFFD8A6),
    tertiary = UsaCyanDark,
    onTertiary = Color(0xFF071B2C),
    tertiaryContainer = Color(0xFF12283C),
    onTertiaryContainer = Color(0xFFC2E4FF),
    background = ObsidianBg,
    onBackground = ChampagneText,
    surface = ObsidianSurface,
    onSurface = ChampagneText,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = Color(0xFF2D3344),
    outlineVariant = Color(0xFF222736)
)

private val GoldPulseLightColorScheme = lightColorScheme(
    primary = BurnishedGold,
    onPrimary = Color.White,
    primaryContainer = BurnishedGoldContainer,
    onPrimaryContainer = Color(0xFF332100),
    secondary = Gold22KLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5CC),
    onSecondaryContainer = Color(0xFF381A00),
    tertiary = UsaCyanLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5EBFF),
    onTertiaryContainer = Color(0xFF002442),
    background = IvoryBg,
    onBackground = WarmInkText,
    surface = IvorySurface,
    onSurface = WarmInkText,
    surfaceVariant = IvorySurfaceElevated,
    onSurfaceVariant = WarmMutedText,
    surfaceContainerLow = IvorySurface,
    surfaceContainer = IvorySurfaceElevated,
    surfaceContainerHigh = IvorySurfaceHighest,
    outline = Color(0xFFD5CBB7),
    outlineVariant = Color(0xFFE7DEC9)
)

private val GoldPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GoldPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GoldPulseDarkColorScheme else GoldPulseLightColorScheme
    val semanticColors = if (darkTheme) DarkGoldSemanticColors else LightGoldSemanticColors

    CompositionLocalProvider(LocalGoldColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GoldPulseTypography,
            shapes = GoldPulseShapes,
            content = content
        )
    }
}
