package com.tsitson.dontbait.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.dontbait.data.Reward
import com.tsitson.dontbait.data.content.Clue
import com.tsitson.dontbait.data.content.Investigation
import com.tsitson.dontbait.data.content.Suspect
import com.tsitson.dontbait.domain.Achievement
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.components.Avatar
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.InkBar
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.Stamp
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.DocMono
import com.tsitson.dontbait.ui.theme.ReadingStyle
import com.tsitson.dontbait.ui.theme.desk

/** Доска расследования: улики на пробке, красная нить между связанными. */
@Composable
fun CaseScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val found by main.clues.collectAsStateWithLifecycle()
    val achievements by main.achievements.collectAsStateWithLifecycle()
    val solved = achievements.any { it.achievementId == Achievement.CASE_CLOSED.name }
    // после десятого дня к доске можно выйти, даже если какие-то улики упущены
    val storyDone = remember { main.session.value?.let { main.repo.prefs.storyDay(it) >= com.tsitson.dontbait.data.content.Story.days.size } ?: false }
    var result by remember { mutableStateOf<Pair<Suspect, Reward?>?>(null) }
    val feel = LocalFeel.current

    Column(Modifier.fillMaxSize()) {
        TopBar(Investigation.TITLE, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp).navigationBarsPadding()) {
            // записка капитана поверх ночного города
            com.tsitson.dontbait.ui.components.NoirCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text("ДЕЛО № 0417 · ПОЛИЦИЯ БЭЙПОРТА", style = DocMono, color = com.tsitson.dontbait.ui.components.Noir.neon)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (solved) "Капитан Рейес: чистая работа, детектив. Призрак за решёткой, кошелёк заморожен. Город сегодня спит спокойнее." else Investigation.note(found.size),
                    style = ReadingStyle.copy(fontSize = ReadingStyle.fontSize * 0.95f), color = com.tsitson.dontbait.ui.components.Noir.cream
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Улики: ${found.size} из ${Investigation.clues.size}", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
                Spacer(Modifier.width(12.dp))
                InkBar(found.size.toFloat() / Investigation.clues.size, Modifier.weight(1f), color = dk.signal)
            }
            Spacer(Modifier.height(14.dp))
            Board(found)
            Spacer(Modifier.height(24.dp))

            when {
                solved -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Stamp("Дело закрыто", dk.teal, animate = false)
                    Spacer(Modifier.height(14.dp))
                    Text(Investigation.suspects.first { it.guilty }.verdict, style = MaterialTheme.typography.bodyLarge, color = dk.ink)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Главное из этого дела: на карту дропа и номер пенсионерки записаны чужие люди, а имя «Миллера» просто маска. Деньги уходят тому, кто платит за всё остальное.",
                        style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft
                    )
                }
                found.size >= Investigation.NEEDED || storyDone -> {
                    Text("Кто такой Призрак?", style = MaterialTheme.typography.headlineSmall, color = dk.ink, modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Выберите одного. Ошибиться можно, но подумайте, куда в итоге уходят деньги.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, modifier = Modifier.padding(horizontal = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Investigation.suspects.forEach { s ->
                        val wrongPicked = result?.first == s && !s.guilty
                        Sheet(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            color = if (wrongPicked) dk.signalSoft else dk.sheet,
                            onClick = {
                                main.solveCase(s.id) { r ->
                                    result = s to r
                                    feel?.play(if (s.guilty) Feel.Cue.LEVEL_UP else Feel.Cue.BAD)
                                }
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(s.name, s.avatar, 48.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleMedium, color = dk.ink)
                                    Text(s.role, style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                                }
                            }
                            AnimatedVisibility(wrongPicked) {
                                Text("Не он. ${s.verdict}", style = MaterialTheme.typography.bodyMedium, color = dk.onSignalSoft, modifier = Modifier.padding(top = 10.dp))
                            }
                        }
                    }
                }
                else -> Text(
                    "Найдите ещё ${Investigation.NEEDED - found.size}, чтобы назвать организатора, или доведите дело до десятого дня. Улики приходят с полностью разобранных документов и выигранных переписок.",
                    style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/** Пробковая доска: найденные улики приколоты, ненайденные пустые карточки с подсказкой. */
@Composable
private fun Board(found: Set<String>) {
    val dk = desk
    val cork = if (dk.dark) Color(0xFF3A3128) else Color(0xFFD9C3A0)
    val pins = remember { mutableStateMapOf<String, Offset>() }
    val string = remember { Animatable(0f) }
    LaunchedEffect(found.size) { string.snapTo(0f); string.animateTo(1f, tween(900)) }

    var boardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(Modifier.fillMaxWidth().onGloballyPositioned { boardCoords = it }.clip(RoundedCornerShape(18.dp)).background(cork).border(6.dp, cork.copy(alpha = 0.6f), RoundedCornerShape(18.dp))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Investigation.clues.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { col, c ->
                        val angle = listOf(-2.5f, 1.8f, 2.2f, -1.5f)[(row * 2 + col) % 4]
                        ClueCard(
                            c, c.id in found,
                            Modifier.weight(1f).rotate(angle).onGloballyPositioned { lc ->
                                boardCoords?.takeIf { it.isAttached }?.let { pins[c.id] = it.localPositionOf(lc, Offset(lc.size.width / 2f, 10f)) }
                            }
                        )
                    }
                }
            }
        }
        // нить и булавки поверх карточек
        Canvas(Modifier.matchParentSize()) {
            for (c in Investigation.clues) {
                if (c.id !in found) continue
                val a = pins[c.id] ?: continue
                for (l in c.links) {
                    if (l !in found) continue
                    val b = pins[l] ?: continue
                    val end = Offset(a.x + (b.x - a.x) * string.value, a.y + (b.y - a.y) * string.value)
                    drawLine(Color(0xFFB3261E), a, end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            for (c in Investigation.clues) {
                val p = pins[c.id] ?: continue
                val has = c.id in found
                drawCircle(Color.Black.copy(alpha = 0.25f), 6.dp.toPx(), p + Offset(1.5f, 2.5f))
                drawCircle(if (has) Color(0xFFD9442A) else Color(0xFF8A8478), 6.dp.toPx(), p)
                drawCircle(Color.White.copy(alpha = 0.5f), 2.dp.toPx(), p - Offset(2f, 2f))
            }
        }
    }
}

@Composable
fun ClueCard(c: Clue, found: Boolean, modifier: Modifier = Modifier) {
    val dk = desk
    Column(
        modifier.heightIn(min = 130.dp).background(if (found) dk.sheet else dk.sheet.copy(alpha = 0.45f)).padding(start = 10.dp, end = 10.dp, top = 22.dp, bottom = 10.dp)
    ) {
        if (found) {
            Text(c.title, style = MaterialTheme.typography.titleSmall, color = dk.ink)
            Spacer(Modifier.height(4.dp))
            Text(c.detail, style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
        } else {
            Text("?", style = MaterialTheme.typography.headlineMedium, color = dk.inkFaint)
            Text("Ищите: ${c.hint}", style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
        }
    }
}

/** Плашка «Улика найдена» в разборе документа и в конце переписки. */
@Composable
fun ClueFound(c: Clue) {
    val dk = desk
    AnimatedVisibility(true, enter = scaleIn(initialScale = 0.6f) + fadeIn()) {
        Sheet(Modifier.fillMaxWidth().padding(top = 16.dp), color = dk.ochreSoft, padding = PaddingValues(16.dp)) {
            Eyebrow("УЛИКА НАЙДЕНА · ${Investigation.TITLE}", color = dk.ochre)
            Spacer(Modifier.height(4.dp))
            Text(c.title, style = MaterialTheme.typography.titleMedium, color = dk.ink)
            Text(c.detail, style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
            Spacer(Modifier.height(6.dp))
            Text("Приколота на доску расследования", style = DocMono, color = dk.ochre)
        }
    }
}
