package com.tsitson.dontbait.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.tsitson.dontbait.data.Reward
import com.tsitson.dontbait.data.content.Cases
import com.tsitson.dontbait.data.content.FlagCase
import com.tsitson.dontbait.ui.DocState
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.InkBar
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.Stamp
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.desk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class RushPhase { INTRO, PLAY, OVER }

/**
 * «Ночной завал»: документы идут один за другим, на каждый всё меньше времени.
 * Свайп вправо означает «мошенники», влево «чисто». Три ошибки и смена окончена.
 */
@Composable
fun RushScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val feel = LocalFeel.current
    val best by main.rushBest.collectAsState()
    var phase by remember { mutableStateOf(RushPhase.INTRO) }
    var deck by remember { mutableStateOf(Cases.all.shuffled()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var solved by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableFloatStateOf(1f) }
    var flash by remember { mutableStateOf<FlagCase?>(null) }
    val mistakes = remember { mutableStateListOf<FlagCase>() }
    var result by remember { mutableStateOf<Pair<Reward, Boolean>?>(null) }
    val mult = (1 + streak / 3).coerceAtMost(5)

    fun reset() {
        deck = Cases.all.shuffled(); index = 0; score = 0; streak = 0; lives = 3; solved = 0
        mistakes.clear(); flash = null; result = null; phase = RushPhase.PLAY
    }

    fun answer(scam: Boolean?) {
        if (phase != RushPhase.PLAY || flash != null) return
        val c = deck[index % deck.size]
        if (scam == c.scam) {
            score += 100 * mult; streak++; solved++
            feel?.play(if (streak % 3 == 0) Feel.Cue.LEVEL_UP else Feel.Cue.GOOD)
            index++
        } else {
            lives--; streak = 0
            if (c !in mistakes) mistakes += c
            feel?.play(Feel.Cue.BAD)
            flash = c
        }
    }

    // таймер документа: от 10 секунд до 4, быстрее с каждым верным ответом
    LaunchedEffect(index, phase, flash) {
        if (phase != RushPhase.PLAY || flash != null) return@LaunchedEffect
        val total = (10_000L - solved * 300L).coerceAtLeast(4_000L)
        val start = System.currentTimeMillis()
        while (true) {
            val left = 1f - (System.currentTimeMillis() - start).toFloat() / total
            timeLeft = left.coerceAtLeast(0f)
            if (left <= 0f) { answer(null); break }
            delay(40)
        }
    }
    // после ошибки на секунду показываем, почему
    LaunchedEffect(flash) {
        if (flash == null) return@LaunchedEffect
        delay(2200)
        flash = null
        index++
        if (lives <= 0) {
            phase = RushPhase.OVER
            main.finishRush(score) { r, record -> result = r to record }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Ночной завал", onBack)
        when (phase) {
            RushPhase.INTRO -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                com.tsitson.dontbait.ui.components.NoirCard(Modifier.fillMaxWidth()) {
                    Text("ПЯТНИЦА · 23:40 · ОТДЕЛ ПУСТ", style = com.tsitson.dontbait.ui.theme.DocMono, color = com.tsitson.dontbait.ui.components.Noir.neon)
                    Spacer(Modifier.height(60.dp))
                    Text("Ночной завал", style = MaterialTheme.typography.headlineLarge, color = com.tsitson.dontbait.ui.components.Noir.cream)
                    Text("Все ушли домой. Заявления сыплются, а на смене только вы.", style = MaterialTheme.typography.bodyMedium, color = com.tsitson.dontbait.ui.components.Noir.creamSoft)
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Смахните вправо, если это мошенники, и влево, если всё чисто. Времени всё меньше, а каждые три верных подряд повышают множитель. Три ошибки, и смена окончена.",
                    style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stamp("← Чисто", dk.teal, angle = -6f, animate = false)
                    Stamp("Мошенники →", dk.signal, angle = 5f, animate = false)
                }
                Spacer(Modifier.height(24.dp))
                if (best > 0) Text("Ваш рекорд: $best", style = MaterialTheme.typography.titleMedium, color = dk.ochre)
                Spacer(Modifier.weight(1f))
                PillButton("Разобрать завал", ::reset, Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp), cue = Feel.Cue.POP)
            }
            RushPhase.PLAY -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$score", style = MaterialTheme.typography.headlineMedium, color = dk.ink)
                    Spacer(Modifier.width(10.dp))
                    if (mult > 1) Text("×$mult", style = MaterialTheme.typography.titleLarge, color = dk.ochre)
                    Spacer(Modifier.weight(1f))
                    repeat(3) { i ->
                        Box(Modifier.padding(start = 6.dp).size(14.dp).clip(CircleShape).background(if (i < lives) dk.signal else dk.ink.copy(alpha = 0.1f)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                InkBar(timeLeft, color = if (timeLeft < 0.3f) dk.signal else dk.teal, height = 6.dp)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(index, transitionSpec = { (scaleIn(initialScale = 0.9f) + fadeIn()) togetherWith fadeOut(tween(90)) }, label = "card") { i ->
                        SwipeCard(deck[i % deck.size], flash != null, onSwipe = ::answer)
                    }
                    flash?.let { c ->
                        Sheet(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = dk.signalSoft) {
                            Text(if (c.scam) "Это был обман" else "Здесь всё было честно", style = MaterialTheme.typography.titleMedium, color = dk.onSignalSoft)
                            Text(c.verdict, style = MaterialTheme.typography.bodyMedium, color = dk.ink)
                        }
                    }
                }
                Row(Modifier.navigationBarsPadding().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton("Чисто", { answer(false) }, Modifier.weight(1f), ink = Ink.Outline)
                    PillButton("Мошенники", { answer(true) }, Modifier.weight(1f), ink = Ink.Signal)
                }
            }
            RushPhase.OVER -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Text("Смена окончена", style = MaterialTheme.typography.displayMedium, color = dk.ink)
                Spacer(Modifier.height(10.dp))
                Text("$score", style = MaterialTheme.typography.displayLarge, color = dk.ochre)
                Text("очков · разобрано $solved", style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft)
                result?.let { (r, record) ->
                    if (record) Stamp("Новый рекорд", dk.ochre, Modifier.padding(vertical = 14.dp), angle = -5f)
                    if (r.xp > 0) Text("+${r.xp} XP", style = MaterialTheme.typography.titleLarge, color = dk.ochre)
                }
                if (mistakes.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Eyebrow("Разбор ошибок")
                    mistakes.forEach { c ->
                        Sheet(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Text("${c.kind.label} · ${if (c.scam) "обман" else "честно"}", style = MaterialTheme.typography.labelLarge, color = if (c.scam) dk.signal else dk.teal)
                            Text(c.verdict, style = MaterialTheme.typography.bodyMedium, color = dk.ink)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                PillButton("Ещё раз", ::reset, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                PillButton("На стол", onBack, Modifier.fillMaxWidth().navigationBarsPadding(), ink = Ink.Quiet)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SwipeCard(c: FlagCase, locked: Boolean, onSwipe: (Boolean) -> Unit) {
    val dk = desk
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    Box(
        Modifier.fillMaxWidth()
            .graphicsLayer { translationX = x.value; rotationZ = x.value / 40f }
            .pointerInput(locked) {
                if (locked) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(x.value) > threshold) {
                                val right = x.value > 0
                                x.animateTo(if (right) size.width * 1.5f else -size.width * 1.5f, tween(160))
                                onSwipe(right)
                            } else x.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                        }
                    }
                ) { change, dx -> change.consume(); scope.launch { x.snapTo(x.value + dx) } }
            }
    ) {
        Document(DocState(c)) {}
        val p = (x.value / threshold).coerceIn(-1f, 1f)
        if (abs(p) > 0.15f) {
            Stamp(
                if (p > 0) "Мошенники" else "Чисто", if (p > 0) dk.signal else dk.teal,
                Modifier.align(if (p > 0) Alignment.TopStart else Alignment.TopEnd).padding(18.dp).graphicsLayer { alpha = abs(p) },
                angle = if (p > 0) -12f else 12f, animate = false
            )
        }
    }
}
