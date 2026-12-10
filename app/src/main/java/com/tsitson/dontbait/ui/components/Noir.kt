package com.tsitson.dontbait.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** Цвета ночного Бэйпорта. Нужны только для «нуарных» вставок, остальной интерфейс светлый. */
object Noir {
    val night = Color(0xFF12141B)
    val dusk = Color(0xFF1E2230)
    val cream = Color(0xFFEFE6D2)
    val creamSoft = Color(0xFFB9B2A3)
    val neon = Color(0xFFE8503A)
    val lamp = Color(0xFFE3A947)
}

/**
 * Ночной город под дождём: силуэт домов с горящими окнами, свет фонаря и косые струи.
 * Рисуется на Canvas, без картинок, поэтому весит ноль и не похож на сток.
 */
@Composable
fun NightCity(modifier: Modifier = Modifier, rain: Boolean = true, seed: Int = 7) {
    val drops = remember(seed) {
        val r = Random(seed)
        List(70) { Triple(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 0.8f) }
    }
    val towers = remember(seed) {
        val r = Random(seed * 31)
        var x = -0.02f
        buildList {
            while (x < 1f) {
                val w = 0.05f + r.nextFloat() * 0.09f
                val h = 0.18f + r.nextFloat() * 0.42f
                val lit = List(14) { r.nextFloat() < 0.22f }
                add(Triple(x, w, h) to lit)
                x += w + 0.004f
            }
        }
    }
    val t by if (rain) rememberInfiniteTransition(label = "rain")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "t")
    else remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Noir.night, Noir.dusk)))
        // фонарь
        drawCircle(
            Brush.radialGradient(listOf(Noir.lamp.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.82f, size.height * 0.28f), radius = size.width * 0.38f),
            radius = size.width * 0.38f, center = Offset(size.width * 0.82f, size.height * 0.28f)
        )
        // дома
        towers.forEach { (geo, lit) ->
            val (x, w, h) = geo
            val left = x * size.width
            val top = size.height * (1f - h)
            drawRect(Color(0xFF0B0C11), Offset(left, top), Size(w * size.width, size.height - top))
            val cols = 2
            val rows = 7
            val cw = w * size.width / (cols * 2 + 1)
            val rh = (size.height - top) / (rows * 2 + 1)
            for (i in 0 until cols * rows) if (lit[i % lit.size]) {
                val cx = left + cw * (1 + (i % cols) * 2)
                val cy = top + rh * (1 + (i / cols) * 2)
                drawRect(Noir.lamp.copy(alpha = 0.75f), Offset(cx, cy), Size(cw, rh * 0.8f))
            }
        }
        // дождь
        if (rain) drops.forEach { (dx, dy, speed) ->
            val y = ((dy + t * speed) % 1f) * (size.height + 40f) - 20f
            val x = dx * size.width + (y / size.height) * 18f
            drawLine(Color.White.copy(alpha = 0.16f), Offset(x, y), Offset(x + 4f, y + 16f), strokeWidth = 1.6f, cap = StrokeCap.Round)
        }
    }
}

/** Карточка «ночной Бэйпорт»: город под дождём на фоне, текст поверх. */
@Composable
fun NoirCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, corner: Dp = 22.dp, rain: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier.clip(shape).background(Noir.night)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        NightCity(Modifier.matchParentSize(), rain = rain)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Noir.night.copy(alpha = 0.85f), Noir.night.copy(alpha = 0.2f)))))
        Column(Modifier.fillMaxWidth().padding(20.dp), content = content)
    }
}
