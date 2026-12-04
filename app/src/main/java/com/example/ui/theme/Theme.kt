package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemePreference

@Immutable
data class CalcSurfacePalette(
    val displayPanel: Color,
    val numberKey: Color,
    val functionKey: Color,
    val operatorKey: Color,
    val operatorText: Color,
    val equalsKey: Color,
    val equalsText: Color,
    val clearKey: Color,
    val clearText: Color,
    val cardBorder: Color,
    val gridLine: Color,
    val graphColors: List<Color>,
)

val LocalCalcPalette = staticCompositionLocalOf {
    CalcSurfacePalette(
        displayPanel = Color(0xFF0F172A),
        numberKey = Color(0xFF192233),
        functionKey = Color(0xFF131B29),
        operatorKey = Color(0xFF1E3A8A),
        operatorText = Color(0xFF93C5FD),
        equalsKey = Color(0xFF2563EB),
        equalsText = Color.White,
        clearKey = Color(0xFF3B1923),
        clearText = Color(0xFFFCA5A5),
        cardBorder = Color(0xFF283548),
        gridLine = Color(0xFF1E293B),
        graphColors = listOf(Color(0xFF3B82F6), Color(0xFF14B8A6), Color(0xFFF59E0B)),
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = TealSecondary,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = TealContainer,
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = AmberTertiary,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = CarbonSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = SlateContainer,
    outline = SlateBorder,
    error = ErrorDark,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = TealSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = Color(0xFF115E59),
    tertiary = AmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = PorcelainBg,
    onBackground = TextPrimaryLight,
    surface = CrispWhiteSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CoolSlateVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainer = CoolContainer,
    outline = LightBorder,
    error = ErrorLight,
    onError = Color.White,
)

private val DarkCalcPalette = CalcSurfacePalette(
    displayPanel = Color(0xFF0D1320),
    numberKey = Color(0xFF1A2334),
    functionKey = Color(0xFF131B2B),
    operatorKey = Color(0xFF1D3566),
    operatorText = Color(0xFF93C5FD),
    equalsKey = Color(0xFF2563EB),
    equalsText = Color.White,
    clearKey = Color(0xFF3A1D24),
    clearText = Color(0xFFFCA5A5),
    cardBorder = Color(0xFF263347),
    gridLine = Color(0xFF1F2B3E),
    graphColors = listOf(Color(0xFF60A5FA), Color(0xFF2DD4BF), Color(0xFFFBBF24)),
)

private val LightCalcPalette = CalcSurfacePalette(
    displayPanel = Color(0xFFFFFFFF),
    numberKey = Color(0xFFFFFFFF),
    functionKey = Color(0xFFE9EFF6),
    operatorKey = Color(0xFFDBEAFE),
    operatorText = Color(0xFF1D4ED8),
    equalsKey = Color(0xFF1D4ED8),
    equalsText = Color.White,
    clearKey = Color(0xFFFEE2E2),
    clearText = Color(0xFFB91C1C),
    cardBorder = Color(0xFFD0D9E6),
    gridLine = Color(0xFFE2E8F0),
    graphColors = listOf(Color(0xFF1D4ED8), Color(0xFF0F766E), Color(0xFFD97706)),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun AdvancedCalculatorTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    isPersian: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val calcPalette = if (isDark) DarkCalcPalette else LightCalcPalette

    CompositionLocalProvider(LocalCalcPalette provides calcPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isPersian),
            shapes = AppShapes,
            content = content,
        )
    }
}
