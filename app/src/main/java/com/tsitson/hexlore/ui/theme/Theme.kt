package com.tsitson.hexlore.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tsitson.hexlore.data.ThemeMode

object HexColors {
    val Mint = Color(0xFF3DF5A7)
    val MintDeep = Color(0xFF00A86B)
    val Violet = Color(0xFF8B5CF6)
    val Cyan = Color(0xFF22D3EE)
    val Amber = Color(0xFFFFB020)
    val Danger = Color(0xFFFF5470)
    val Ink = Color(0xFF070B16)
    val Night = Color(0xFF0A0F1E)
    val NightCard = Color(0xFF121A2E)
    val NightCard2 = Color(0xFF1A2440)
}

private val DarkScheme = darkColorScheme(
    primary = HexColors.Mint,
    onPrimary = Color(0xFF00241A),
    primaryContainer = Color(0xFF0E3B2E),
    onPrimaryContainer = HexColors.Mint,
    secondary = HexColors.Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2B1F55),
    onSecondaryContainer = Color(0xFFD9CCFF),
    tertiary = HexColors.Cyan,
    background = HexColors.Night,
    onBackground = Color(0xFFE6EAF5),
    surface = HexColors.Night,
    onSurface = Color(0xFFE6EAF5),
    surfaceVariant = HexColors.NightCard2,
    onSurfaceVariant = Color(0xFF98A2BE),
    surfaceContainerLowest = HexColors.Ink,
    surfaceContainerLow = Color(0xFF0F1628),
    surfaceContainer = HexColors.NightCard,
    surfaceContainerHigh = Color(0xFF172038),
    surfaceContainerHighest = HexColors.NightCard2,
    outline = Color(0xFF34405F),
    outlineVariant = Color(0xFF232D47),
    error = HexColors.Danger,
)

private val LightScheme = lightColorScheme(
    primary = HexColors.MintDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9F7E3),
    onPrimaryContainer = Color(0xFF00382A),
    secondary = Color(0xFF6D3DE0),
    secondaryContainer = Color(0xFFE8DEFF),
    onSecondaryContainer = Color(0xFF24005A),
    tertiary = Color(0xFF0891B2),
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF0D1324),
    surface = Color(0xFFF4F6FB),
    onSurface = Color(0xFF0D1324),
    surfaceVariant = Color(0xFFE3E8F3),
    onSurfaceVariant = Color(0xFF545E78),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEEF1F8),
    surfaceContainerHighest = Color(0xFFE3E8F3),
    outline = Color(0xFFB8C1D6),
    outlineVariant = Color(0xFFDDE3EF),
    error = Color(0xFFD92D50),
)

val Mono = FontFamily.Monospace

private val HexTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(fontFamily = Mono, letterSpacing = 0.8.sp),
    )
}

/** Подпись в стиле терминала: моноширинный шрифт, капс. */
val MonoLabel = TextStyle(fontFamily = Mono, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)

val LocalIsDark = staticCompositionLocalOf { true }

@Composable
fun HexloreTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = HexTypography,
            content = content
        )
    }
}
