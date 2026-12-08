package com.tsitson.hexlore.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tsitson.hexlore.data.content.Course
import com.tsitson.hexlore.data.content.CourseIcon
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.LocalIsDark
import com.tsitson.hexlore.ui.theme.MonoLabel
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

fun CourseIcon.vector(): ImageVector = when (this) {
    CourseIcon.SHIELD -> Icons.Filled.Shield
    CourseIcon.KEY -> Icons.Filled.Key
    CourseIcon.LAN -> Icons.Filled.Lan
    CourseIcon.WEB -> Icons.Filled.Public
    CourseIcon.PSYCHOLOGY -> Icons.Filled.Psychology
    CourseIcon.TERMINAL -> Icons.Filled.Terminal
}

fun Course.brush(): Brush = Brush.linearGradient(listOf(Color(colorA), Color(colorB)))

val AvatarEmojis = listOf("🦊", "🐺", "🦉", "🐉", "🐙", "🤖", "👾", "🦾")
private val AvatarColors = listOf(
    0xFF00C9A7 to 0xFF0077B6, 0xFF8B5CF6 to 0xFFEC4899, 0xFFF97316 to 0xFFEF4444, 0xFF06B6D4 to 0xFF3B82F6,
    0xFFFACC15 to 0xFFF97316, 0xFF22C55E to 0xFF14B8A6, 0xFF6366F1 to 0xFFA855F7, 0xFF64748B to 0xFF0EA5E9
)

@Composable
fun Avatar(index: Int, size: Dp, modifier: Modifier = Modifier) {
    val (a, b) = AvatarColors[index.mod(AvatarColors.size)]
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(a), Color(b)))),
        contentAlignment = Alignment.Center
    ) {
        Text(AvatarEmojis[index.mod(AvatarEmojis.size)], fontSize = (size.value * 0.5f).sp)
    }
}

/** Фон с едва заметной сеткой шестиугольников и свечением — фирменный стиль Hexlore. */
@Composable
fun HexBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = LocalIsDark.current
    val bg = MaterialTheme.colorScheme.background
    val line = if (dark) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.035f)
    val glow = MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.10f else 0.08f)
    val glow2 = MaterialTheme.colorScheme.secondary.copy(alpha = if (dark) 0.10f else 0.06f)
    Box(modifier.fillMaxSize().background(bg)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(size.width * 0.9f, 0f), radius = size.width), radius = size.width, center = Offset(size.width * 0.9f, 0f))
            drawCircle(Brush.radialGradient(listOf(glow2, Color.Transparent), center = Offset(0f, size.height * 0.85f), radius = size.width), radius = size.width, center = Offset(0f, size.height * 0.85f))
            val r = 28.dp.toPx()
            val w = sqrt(3f) * r
            var row = 0
            var y = 0f
            while (y < size.height + r) {
                var x = if (row % 2 == 0) 0f else w / 2
                while (x < size.width + w) {
                    val p = Path()
                    for (i in 0..5) {
                        val ang = Math.toRadians(60.0 * i - 30)
                        val px = x + r * cos(ang).toFloat()
                        val py = y + r * sin(ang).toFloat()
                        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                    }
                    p.close()
                    drawPath(p, line, style = Stroke(1.dp.toPx()))
                    x += w
                }
                y += r * 1.5f
                row++
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun HexCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val brush = if (enabled) Brush.horizontalGradient(listOf(HexColors.Mint, HexColors.Cyan))
    else Brush.horizontalGradient(listOf(Color.Gray.copy(0.4f), Color.Gray.copy(0.4f)))
    Row(
        modifier
            .height(56.dp)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = HexColors.Ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = HexColors.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 8.dp, brush: Brush? = null) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "progress")
    val b = brush ?: Brush.horizontalGradient(listOf(HexColors.Mint, HexColors.Cyan))
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(b)
        )
    }
}

@Composable
fun MonoTag(text: String, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MonoLabel,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("// ", style = MonoLabel.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(6.dp)
            )
        }
    }
}

@Composable
fun StatTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier, emoji: String? = null) {
    HexCard(modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (emoji != null) {
                Text(emoji, fontSize = 18.sp)
                Spacer(Modifier.width(6.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, maxLines = 1)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HexTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

@Composable
fun CourseBadge(course: Course, size: Dp = 48.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).background(course.brush()),
        contentAlignment = Alignment.Center
    ) {
        Icon(course.icon.vector(), null, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Русское склонение: plural(5, "урок", "урока", "уроков") → "5 уроков". */
fun plural(n: Int, one: String, few: String, many: String): String {
    val m10 = n % 10
    val m100 = n % 100
    val w = when {
        m10 == 1 && m100 != 11 -> one
        m10 in 2..4 && m100 !in 12..14 -> few
        else -> many
    }
    return "$n $w"
}
