package com.example.ui.theme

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

@Immutable
data class DiaryExtendedColors(
    val isDark: Boolean,
    val themeName: String,
    val goldAccent: Color,
    val indigoAccent: Color,
    val cyanAccent: Color,
    val emeraldAccent: Color,
    val roseAccent: Color,
    val cardBorder: Color,
    val subtleGlow: Color,
    val leatherBase: Color,
    val leatherHighlight: Color,
    val paperSheet: Color,
    val paperRuleLine: Color
)

val LocalDiaryColors = staticCompositionLocalOf {
    DiaryExtendedColors(
        isDark = true,
        themeName = "Night Leather",
        goldAccent = GoldAmber,
        indigoAccent = IndigoGlow,
        cyanAccent = CyanGlow,
        emeraldAccent = EmeraldCalm,
        roseAccent = RoseSoft,
        cardBorder = NavyOutline,
        subtleGlow = Color(0x33F59E0B),
        leatherBase = LeatherDarkBase,
        leatherHighlight = LeatherDarkHighlight,
        paperSheet = NavySurface,
        paperRuleLine = PaperRuleLineDark
    )
}

val LocalDiaryFontChoice = staticCompositionLocalOf { DiaryFontChoice.LITERARY_SERIF }

private val NightLeatherColorScheme = darkColorScheme(
    primary = GoldAmber,
    onPrimary = Color(0xFF1F1300),
    primaryContainer = Color(0xFF33240B),
    onPrimaryContainer = GoldAmberSoft,
    secondary = IndigoGlow,
    onSecondary = Color(0xFF0E1438),
    secondaryContainer = Color(0xFF1E264D),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = CyanGlow,
    onTertiary = Color(0xFF042233),
    tertiaryContainer = Color(0xFF123047),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = NavyBackground,
    onBackground = NavyTextPrimary,
    surface = NavySurface,
    onSurface = NavyTextPrimary,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = NavyTextSecondary,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavySurfaceElevated,
    surfaceContainerHigh = NavySurfaceHighest,
    outline = NavyOutline,
    outlineVariant = Color(0xFF1E2B42),
    error = RoseSoft,
    onError = Color(0xFF3B0914)
)

private val SunlitAlabasterColorScheme = lightColorScheme(
    primary = PaperAmber,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = PaperIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = PaperCyan,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = PaperBackground,
    onBackground = PaperTextPrimary,
    surface = PaperSurface,
    onSurface = PaperTextPrimary,
    surfaceVariant = PaperSurfaceElevated,
    onSurfaceVariant = PaperTextSecondary,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperSurfaceElevated,
    surfaceContainerHigh = PaperSurfaceHighest,
    outline = PaperOutline,
    outlineVariant = Color(0xFFEAE0D0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val DiaryShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FarhanDiaryTheme(
    darkTheme: Boolean = true,
    fontChoice: DiaryFontChoice = DiaryFontChoice.LITERARY_SERIF,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NightLeatherColorScheme else SunlitAlabasterColorScheme
    val extendedColors = if (darkTheme) {
        DiaryExtendedColors(
            isDark = true,
            themeName = "Night Leather",
            goldAccent = GoldAmber,
            indigoAccent = IndigoGlow,
            cyanAccent = CyanGlow,
            emeraldAccent = EmeraldCalm,
            roseAccent = RoseSoft,
            cardBorder = NavyOutline,
            subtleGlow = Color(0x28F59E0B),
            leatherBase = LeatherDarkBase,
            leatherHighlight = LeatherDarkHighlight,
            paperSheet = Color(0xFF141E32),
            paperRuleLine = PaperRuleLineDark
        )
    } else {
        DiaryExtendedColors(
            isDark = false,
            themeName = "Sunlit Alabaster",
            goldAccent = PaperAmber,
            indigoAccent = PaperIndigo,
            cyanAccent = PaperCyan,
            emeraldAccent = PaperEmerald,
            roseAccent = Color(0xFFE11D48),
            cardBorder = PaperOutline,
            subtleGlow = Color(0x1AD97706),
            leatherBase = AlabasterLeatherBase,
            leatherHighlight = AlabasterLeatherHighlight,
            paperSheet = Color(0xFFFFFCF5),
            paperRuleLine = PaperRuleLineLight
        )
    }

    CompositionLocalProvider(
        LocalDiaryColors provides extendedColors,
        LocalDiaryFontChoice provides fontChoice
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DiaryTypography,
            shapes = DiaryShapes,
            content = content
        )
    }
}
