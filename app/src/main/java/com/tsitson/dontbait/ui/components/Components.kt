package com.tsitson.dontbait.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.Desk
import com.tsitson.dontbait.ui.theme.Onest
import com.tsitson.dontbait.ui.theme.desk
import kotlin.random.Random

// ------------------------------------------------------------------ стол и бумага

/** Зерно бумаги: маленькая текстура, которую повторяем по всему фону. */
private fun grainBitmap(d: Desk): ImageBitmap {
    val size = 96
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val rnd = Random(11)
    val base = d.paper
    for (x in 0 until size) for (y in 0 until size) {
        val n = rnd.nextFloat()
        val k = if (d.dark) (n - 0.5f) * 0.05f else (n - 0.5f) * 0.035f
        val c = Color(
            (base.red + k).coerceIn(0f, 1f),
            (base.green + k).coerceIn(0f, 1f),
            (base.blue + k * 1.2f).coerceIn(0f, 1f),
        )
        bmp.setPixel(x, y, android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()))
    }
    return bmp.asImageBitmap()
}

/** Фон стола с лёгкой фактурой бумаги. */
@Composable
fun DeskBackground(content: @Composable BoxScope.() -> Unit) {
    val d = desk
    val brush = remember(d) { ShaderBrush(ImageShader(grainBitmap(d), TileMode.Repeated, TileMode.Repeated)) }
    Box(Modifier.fillMaxSize().background(brush), content = content)
}

/**
 * Лист бумаги на столе: светлее фона, тонкий край и плотная тень снизу, как у листа, лежащего на столе.
 * Карточки-коробочки в приложении не используются: всё, что лежит отдельно, выглядит как предмет.
 */
@Composable
fun Sheet(
    modifier: Modifier = Modifier,
    color: Color = desk.sheet,
    shape: Shape = MaterialTheme.shapes.large,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val d = desk
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "sheet")
    val feel = LocalFeel.current
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .drawBehind {
                val r = 22.dp.toPx()
                drawRoundRect(d.shade, topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = CornerRadius(r, r))
            }
            .clip(shape)
            .background(color)
            .border(1.dp, d.sheetEdge, shape)
            .then(if (onClick != null) Modifier.clickable(source, indication = null) { feel?.play(Feel.Cue.TICK); onClick() } else Modifier)
            .padding(padding),
        content = content
    )
}

// ------------------------------------------------------------------ кнопки

enum class Ink { Teal, Signal, Outline, Quiet }

/** Пружинное сжатие при нажатии: кнопка ощущается физической. */
@Composable
fun Modifier.springPress(source: MutableInteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) pressedScale else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "press")
    return graphicsLayer { scaleX = s; scaleY = s }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Ink = Ink.Teal,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    cue: Feel.Cue = Feel.Cue.TICK,
) {
    val d = desk
    val feel = LocalFeel.current
    val source = remember { MutableInteractionSource() }
    val (bg, fg, border) = when (ink) {
        Ink.Teal -> Triple(d.teal, d.onTeal, null)
        Ink.Signal -> Triple(d.signal, if (d.dark) d.paper else Color.White, null)
        Ink.Outline -> Triple(Color.Transparent, d.ink, BorderStroke(1.5.dp, d.ink.copy(alpha = 0.8f)))
        Ink.Quiet -> Triple(d.ink.copy(alpha = 0.06f), d.ink, null)
    }
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier
            .springPress(source)
            .graphicsLayer { this.alpha = alpha }
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(bg)
            .then(if (border != null) Modifier.border(border, CircleShape) else Modifier)
            .clickable(source, indication = null, enabled = enabled) { feel?.play(cue); onClick() }
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ------------------------------------------------------------------ заголовки

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", tint = desk.ink) }
        } else Spacer(Modifier.width(12.dp))
        Text(
            title, style = MaterialTheme.typography.titleLarge, color = desk.ink,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        trailing()
    }
}

/** Маленькая подпись над блоком. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = desk.inkSoft) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

@Composable
fun Tag(text: String, color: Color, soft: Color, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, color = color,
        modifier = modifier.clip(RoundedCornerShape(50)).background(soft).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// ------------------------------------------------------------------ прогресс

/** Полоса прогресса, нарисованная «чернилами»: толстая линия со скруглёнными концами. */
@Composable
fun InkBar(progress: Float, modifier: Modifier = Modifier, color: Color = desk.teal, track: Color = desk.ink.copy(alpha = 0.08f), height: Dp = 8.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).drawBehind {
            val h = size.height
            drawLine(track, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), strokeWidth = h, cap = StrokeCap.Round)
            if (p > 0.001f) drawLine(color, Offset(h / 2, h / 2), Offset(h / 2 + (size.width - h) * p, h / 2), strokeWidth = h, cap = StrokeCap.Round)
        }
    )
}

// ------------------------------------------------------------------ штамп

/**
 * Штамп с чернильным оттиском. Падает сверху крупным, сжимается от удара и чуть отскакивает.
 * Звук и вибрация срабатывают в момент касания бумаги.
 */
@Composable
fun Stamp(text: String, color: Color, modifier: Modifier = Modifier, angle: Float = -11f, seed: Int = text.hashCode(), animate: Boolean = true) {
    val feel = LocalFeel.current
    val scale = remember { Animatable(if (animate) 2.6f else 1f) }
    val alpha = remember { Animatable(if (animate) 0f else 0.9f) }
    val paper = desk.sheet
    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        alpha.animateTo(0.92f, tween(90))
        scale.animateTo(0.86f, tween(150))
        feel?.play(Feel.Cue.STAMP)
        scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
    }
    Box(
        modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; this.alpha = alpha.value; rotationZ = angle }
            .border(3.5.dp, color, RoundedCornerShape(8.dp))
            .padding(3.dp)
            .border(1.2.dp, color, RoundedCornerShape(5.dp))
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .drawWithContent {
                drawContent()
                // неровный оттиск: «съеденные» точки краски
                val rnd = Random(seed)
                repeat(70) {
                    val x = rnd.nextFloat() * size.width
                    val y = rnd.nextFloat() * size.height
                    drawCircle(paper.copy(alpha = 0.55f + rnd.nextFloat() * 0.45f), radius = 0.6f + rnd.nextFloat() * 2.4f, center = Offset(x, y))
                }
            }
    ) {
        Text(
            text.uppercase(), color = color, fontFamily = Onest, fontWeight = FontWeight(700),
            fontSize = 22.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center
        )
    }
}

// ------------------------------------------------------------------ аватары

private val avatarColors = listOf(
    Color(0xFF0F6E6A), Color(0xFFB7791F), Color(0xFFD9442A), Color(0xFF4F6D8A),
    Color(0xFF6B8F71), Color(0xFF7D5A7A), Color(0xFFA0643C), Color(0xFF3B3C44),
)

/** Аватар из инициалов на «печенье» Material 3 Expressive. Без эмодзи. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Avatar(name: String, index: Int, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny)
    val shape = shapes[index.mod(shapes.size)].toShape()
    val initials = name.substringBefore('(').substringBefore('·').split(' ', '_', '.', '|', '«', '»').filter { it.isNotBlank() && it.first().isUpperCase() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "?" }
    Box(modifier.size(size).clip(shape).background(avatarColors[index.mod(avatarColors.size)]), contentAlignment = Alignment.Center) {
        Text(initials, color = Color.White, fontFamily = Onest, fontWeight = FontWeight(600), fontSize = (size.value * 0.36f).sp)
    }
}

/** Число и подпись под ним: для статистики. */
@Composable
fun StatCell(value: String, label: String, modifier: Modifier = Modifier, color: Color = desk.ink) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = desk.inkSoft)
    }
}

/** Отступ для содержимого внутри экранов с нижней панелью. */
val ScreenPadding = PaddingValues(horizontal = 20.dp)

