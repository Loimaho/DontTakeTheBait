package com.tsitson.dontbait.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tsitson.dontbait.R
import com.tsitson.dontbait.data.ThemeMode

/*
 * Визуальный язык «Не ведись»: стол детектива.
 * Днём тёплая бумага и чернила, ночью угольный стол под лампой.
 * Один рабочий цвет (бирюзовый: «чисто», действия) и один сигнальный (киноварь: флажки, «мошенники»).
 */

@Immutable
data class Desk(
    val paper: Color,        // фон стола
    val sheet: Color,        // лист бумаги поверх стола
    val sheetEdge: Color,    // край листа и тонкие линии
    val shade: Color,        // тень под листом
    val ink: Color,          // основной текст
    val inkSoft: Color,      // вторичный текст
    val inkFaint: Color,     // подсказки и неактивное
    val teal: Color,
    val tealSoft: Color,
    val onTeal: Color,
    val signal: Color,
    val signalSoft: Color,
    val onSignalSoft: Color,
    val ochre: Color,
    val ochreSoft: Color,
    val bubbleThem: Color,   // сообщения собеседника
    val bubbleMe: Color,     // мои сообщения
    val onBubbleMe: Color,
    val dark: Boolean,
)

val DayDesk = Desk(
    paper = Color(0xFFF3F0E8),
    sheet = Color(0xFFFBFAF6),
    sheetEdge = Color(0xFFDCD6C8),
    shade = Color(0xFFE2DDD0),
    ink = Color(0xFF1E1F24),
    inkSoft = Color(0xFF5D5F66),
    inkFaint = Color(0xFF8E8C85),
    teal = Color(0xFF0F6E6A),
    tealSoft = Color(0xFFD5EAE5),
    onTeal = Color(0xFFFFFFFF),
    signal = Color(0xFFD9442A),
    signalSoft = Color(0xFFF7DDD5),
    onSignalSoft = Color(0xFF8C2414),
    ochre = Color(0xFFB7791F),
    ochreSoft = Color(0xFFF4E6C9),
    bubbleThem = Color(0xFFFFFFFF),
    bubbleMe = Color(0xFF0F6E6A),
    onBubbleMe = Color(0xFFFFFFFF),
    dark = false,
)

val NightDesk = Desk(
    paper = Color(0xFF18181B),
    sheet = Color(0xFF222226),
    sheetEdge = Color(0xFF34343A),
    shade = Color(0xFF0E0E10),
    ink = Color(0xFFECE9E1),
    inkSoft = Color(0xFFA9A59C),
    inkFaint = Color(0xFF76736C),
    teal = Color(0xFF5DBDB3),
    tealSoft = Color(0xFF1C3634),
    onTeal = Color(0xFF00302C),
    signal = Color(0xFFFF7A5C),
    signalSoft = Color(0xFF3D211B),
    onSignalSoft = Color(0xFFFFB4A2),
    ochre = Color(0xFFE3A947),
    ochreSoft = Color(0xFF3A2E19),
    bubbleThem = Color(0xFF2B2B30),
    bubbleMe = Color(0xFF2E6F69),
    onBubbleMe = Color(0xFFF2FFFC),
    dark = true,
)

val LocalDesk = staticCompositionLocalOf { DayDesk }

/** Короткий доступ к палитре стола: `desk.ink`, `desk.signal`. */
val desk: Desk @Composable get() = LocalDesk.current

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int, opsz: Float? = null) = Font(
    res,
    weight = FontWeight(weight),
    variationSettings = if (opsz != null) FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("opsz", opsz))
    else FontVariation.Settings(FontVariation.weight(weight))
)

/** Книжная антиква для заголовков и текста уроков. */
val Literata = FontFamily(
    variable(R.font.literata, 400, 12f),
    variable(R.font.literata, 500, 24f),
    variable(R.font.literata, 600, 36f),
)

/** Гротеск интерфейса. */
val Onest = FontFamily(
    variable(R.font.onest, 400),
    variable(R.font.onest, 500),
    variable(R.font.onest, 600),
)

/** Моноширинный только там, где он по делу: номера, ссылки, хеши. */
val Mono = FontFamily(variable(R.font.jetbrainsmono, 400), variable(R.font.jetbrainsmono, 500))

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = Literata, fontWeight = FontWeight(600), fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = Literata, fontWeight = FontWeight(600), fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.3).sp),
    headlineLarge = TextStyle(fontFamily = Literata, fontWeight = FontWeight(500), fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Literata, fontWeight = FontWeight(500), fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Literata, fontWeight = FontWeight(500), fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight(600), fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight(600), fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight(500), fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight(400), fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight(400), fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight(400), fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight(500), fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight(500), fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.2.sp),
)

/** Текст урока: книжный, крупнее и с большим интерлиньяжем. */
val ReadingStyle = TextStyle(fontFamily = Literata, fontWeight = FontWeight(400), fontSize = 17.sp, lineHeight = 27.sp)

/** Номера, ссылки, коды в «документах». */
val DocMono = TextStyle(fontFamily = Mono, fontWeight = FontWeight(400), fontSize = 13.sp, lineHeight = 19.sp)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

private fun schemeFor(d: Desk) = if (d.dark) darkColorScheme(
    primary = d.teal, onPrimary = d.onTeal, primaryContainer = d.tealSoft, onPrimaryContainer = d.ink,
    secondary = d.ochre, onSecondary = d.paper, secondaryContainer = d.ochreSoft, onSecondaryContainer = d.ink,
    tertiary = d.signal, onTertiary = d.paper,
    error = d.signal, onError = d.paper, errorContainer = d.signalSoft, onErrorContainer = d.onSignalSoft,
    background = d.paper, onBackground = d.ink, surface = d.paper, onSurface = d.ink,
    surfaceVariant = d.sheet, onSurfaceVariant = d.inkSoft,
    surfaceContainerLowest = d.paper, surfaceContainerLow = d.sheet, surfaceContainer = d.sheet,
    surfaceContainerHigh = d.sheetEdge, surfaceContainerHighest = d.sheetEdge,
    outline = d.sheetEdge, outlineVariant = d.sheetEdge, inverseSurface = d.ink, inverseOnSurface = d.paper,
) else lightColorScheme(
    primary = d.teal, onPrimary = d.onTeal, primaryContainer = d.tealSoft, onPrimaryContainer = d.ink,
    secondary = d.ochre, onSecondary = d.sheet, secondaryContainer = d.ochreSoft, onSecondaryContainer = d.ink,
    tertiary = d.signal, onTertiary = d.sheet,
    error = d.signal, onError = d.sheet, errorContainer = d.signalSoft, onErrorContainer = d.onSignalSoft,
    background = d.paper, onBackground = d.ink, surface = d.paper, onSurface = d.ink,
    surfaceVariant = d.sheet, onSurfaceVariant = d.inkSoft,
    surfaceContainerLowest = d.sheet, surfaceContainerLow = d.sheet, surfaceContainer = d.sheet,
    surfaceContainerHigh = d.shade, surfaceContainerHighest = d.shade,
    outline = d.sheetEdge, outlineVariant = d.sheetEdge, inverseSurface = d.ink, inverseOnSurface = d.paper,
)

@Composable
fun BaitTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val d = if (dark) NightDesk else DayDesk
    CompositionLocalProvider(LocalDesk provides d) {
        MaterialTheme(colorScheme = schemeFor(d), typography = typography, shapes = shapes, content = content)
    }
}
