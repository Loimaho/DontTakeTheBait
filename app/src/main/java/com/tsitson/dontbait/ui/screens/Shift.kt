package com.tsitson.dontbait.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.statusBarsPadding
import com.tsitson.dontbait.ui.components.Noir
import com.tsitson.dontbait.ui.components.NoirCard
import com.tsitson.dontbait.data.content.StoryDay
import com.tsitson.dontbait.data.content.Story
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tsitson.dontbait.data.content.DocKind
import com.tsitson.dontbait.data.content.Registry
import com.tsitson.dontbait.data.content.Span
import com.tsitson.dontbait.domain.Levels
import com.tsitson.dontbait.domain.ShiftStep
import com.tsitson.dontbait.ui.AskState
import com.tsitson.dontbait.ui.DocState
import com.tsitson.dontbait.ui.BaitViewModels
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.ShiftUi
import com.tsitson.dontbait.ui.ShiftViewModel
import com.tsitson.dontbait.ui.components.DeskBackground
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.InkBar
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.Stamp
import com.tsitson.dontbait.ui.components.Tag
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.DocMono
import com.tsitson.dontbait.ui.theme.ReadingStyle
import com.tsitson.dontbait.ui.theme.desk
import kotlinx.coroutines.launch

/** Смена: документы, вопросы и одна переписка вперемешку, в конце отчёт. */
@Composable
fun ShiftScreen(main: MainViewModel, onClose: () -> Unit) {
    val vm: ShiftViewModel = viewModel(factory = BaitViewModels.Factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.start() }
    LaunchedEffect(Unit) { vm.unlocked.collect(main::announce) }
    var registry by remember { mutableStateOf(false) }

    DeskBackground {
        Column(Modifier.fillMaxSize()) {
            if (!ui.done && ui.briefed && ui.steps.isNotEmpty()) ShiftHeader(ui, onClose) { registry = true }
            AnimatedContent(
                targetState = when { ui.done -> -1; ui.steps.isEmpty() -> -3; !ui.briefed -> -2; else -> ui.index },
                transitionSpec = {
                    (slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { it / 3 } + fadeIn())
                        .togetherWith(slideOutHorizontally { -it / 3 } + fadeOut())
                },
                label = "shift", modifier = Modifier.weight(1f)
            ) { i ->
                when {
                    ui.loading -> Box(Modifier.fillMaxSize())
                    i == -1 -> ShiftReport(ui, main, onClose, vm::restart)
                    i == -3 -> Box(Modifier.fillMaxSize())
                    i == -2 -> ui.day?.let { Briefing(it, onClose, vm::briefed) }
                    else -> when (val step = ui.steps.getOrNull(i)) {
                        is ShiftStep.Doc -> ui.doc?.takeIf { it.case == step.case }?.let { DocStep(it, ui.clue, vm) }
                        is ShiftStep.Ask -> ui.ask?.takeIf { it.step == step }?.let { AskStep(it, vm) }
                        is ShiftStep.Talk -> TalkStep(step, ui, vm)
                        null -> {}
                    }
                }
            }
        }
    }
    if (registry) RegistrySheet { registry = false }
}

@Composable
private fun ShiftHeader(ui: ShiftUi, onClose: () -> Unit, openRegistry: () -> Unit) {
    Column {
        TopBar(ui.day?.let { "День ${it.number}" } ?: "Смена", onBack = onClose, trailing = {
            TextButton(onClick = openRegistry) {
                Icon(Icons.Rounded.MenuBook, null, tint = desk.teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Справка", color = desk.teal, style = MaterialTheme.typography.labelLarge)
            }
        })
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${(ui.index + 1).coerceAtMost(ui.steps.size)} из ${ui.steps.size}", style = MaterialTheme.typography.labelMedium, color = desk.inkSoft)
            Spacer(Modifier.width(12.dp))
            InkBar((ui.results.size).toFloat() / ui.steps.size.coerceAtLeast(1), Modifier.weight(1f))
            AnimatedVisibility(ui.combo >= 2) {
                Text(
                    "серия ×${ui.combo}", style = MaterialTheme.typography.labelMedium, color = desk.ochre,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ================================================================== документ

@Composable
private fun DocStep(d: DocState, clue: com.tsitson.dontbait.data.content.Clue?, vm: ShiftViewModel) {
    val feel = LocalFeel.current
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                if (d.stamped) "Разбор" else "Найдите, что не так. Нажимайте на подозрительные места, сверяйтесь со справкой.",
                style = MaterialTheme.typography.bodyMedium, color = desk.inkSoft
            )
            Spacer(Modifier.height(14.dp))
            Box {
                Document(d, Modifier.graphicsLayer { translationX = shake.value }) { i ->
                    when (vm.tap(i)) {
                        true -> feel?.play(Feel.Cue.FLAG)
                        false -> {
                            feel?.play(Feel.Cue.TICK)
                            scope.launch { shake.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = 900f), initialVelocity = 900f) }
                        }
                        null -> {}
                    }
                }
                if (d.stamped) {
                    Stamp(
                        if (d.verdict == true) "Мошенники" else "Чисто",
                        if (d.verdict == true) desk.signal else desk.teal,
                        Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-6).dp), seed = d.case.id.hashCode()
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Отмечено: ${d.marked.size}", style = MaterialTheme.typography.labelMedium, color = desk.inkSoft)
                if (d.misses > 0) Text("  ·  мимо: ${d.misses}", style = MaterialTheme.typography.labelMedium, color = desk.inkFaint)
            }
            AnimatedVisibility(d.stamped, enter = fadeIn(tween(300, 500)) + slideInVertically(tween(400, 500)) { it / 4 }) {
                Column {
                    Verdict(d)
                    clue?.let { ClueFound(it) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!d.stamped) {
                PillButton("Чисто", { vm.stamp(false) }, Modifier.weight(1f), ink = Ink.Outline, cue = Feel.Cue.POP)
                PillButton("Мошенники", { vm.stamp(true) }, Modifier.weight(1f), ink = Ink.Signal, cue = Feel.Cue.POP)
            } else {
                PillButton("Дальше", vm::next, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.ArrowForward)
            }
        }
    }
}

/** Документ на бумаге. Каждый кусок текста можно нажать; найденные флажки обводятся «маркером». */
@Composable
fun Document(d: DocState, modifier: Modifier = Modifier, onTap: (Int) -> Unit) {
    val c = d.case
    val dk = desk
    val fromCount = c.from.size
    fun text(range: IntRange, base: SpanStyle): AnnotatedString = buildAnnotatedString {
        for (i in range) {
            val s = d.spans[i]
            val marked = i in d.marked
            val missed = d.stamped && s.isFlag && !marked
            val style = when {
                marked -> SpanStyle(background = dk.signalSoft, color = dk.onSignalSoft, fontWeight = FontWeight(600))
                missed -> SpanStyle(background = dk.ochreSoft, textDecoration = TextDecoration.Underline)
                else -> SpanStyle()
            }
            withLink(LinkAnnotation.Clickable("s$i", TextLinkStyles(style)) { if (!d.stamped) onTap(i) }) {
                withStyle(base) { append(s.text) }
            }
        }
    }
    Sheet(modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        // шапка документа зависит от типа: так СМС выглядит как СМС, а сайт как сайт
        Row(
            Modifier.fillMaxWidth().background(dk.ink.copy(alpha = 0.04f)).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tag(c.kind.label, dk.inkSoft, dk.ink.copy(alpha = 0.07f))
            Spacer(Modifier.width(10.dp))
            val label = when (c.kind) {
                DocKind.WEBSITE -> "адрес"
                DocKind.EMAIL -> "от"
                DocKind.QR -> "где"
                else -> "от"
            }
            Text("$label ", style = MaterialTheme.typography.labelMedium, color = dk.inkFaint)
            Text(text(0 until fromCount, SpanStyle()), style = DocMono.copy(color = dk.ink), modifier = Modifier.weight(1f))
        }
        Column(Modifier.padding(18.dp)) {
            c.subject?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, color = dk.ink)
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text(fromCount until d.spans.size, SpanStyle()),
                style = (if (c.kind == DocKind.WEBSITE || c.kind == DocKind.QR) MaterialTheme.typography.bodyLarge else ReadingStyle).copy(color = dk.ink)
            )
        }
    }
}

@Composable
private fun Verdict(d: DocState) {
    val dk = desk
    Column(Modifier.padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(if (d.right) dk.teal else dk.signal),
                contentAlignment = Alignment.Center
            ) { Icon(if (d.right) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(
                if (d.right) (if (d.case.scam) "Верно, это обман" else "Верно, всё чисто") else (if (d.case.scam) "Это был обман" else "Здесь всё было честно"),
                style = MaterialTheme.typography.headlineSmall, color = dk.ink
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(d.case.verdict, style = MaterialTheme.typography.bodyLarge, color = dk.ink)
        if (d.flagIdx.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Eyebrow("Флажки: найдено ${d.found} из ${d.flagIdx.size}")
            Spacer(Modifier.height(6.dp))
            d.flagIdx.forEach { i -> FlagRow(d.spans[i], i in d.marked) }
        }
    }
}

@Composable
private fun FlagRow(s: Span, found: Boolean) {
    val dk = desk
    Row(Modifier.padding(vertical = 6.dp)) {
        Box(
            Modifier.padding(top = 3.dp).size(10.dp).clip(CircleShape)
                .background(if (found) dk.signal else Color.Transparent)
                .border(1.5.dp, if (found) dk.signal else dk.ochre, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text("${s.tactic!!.label}${if (found) "" else " · пропущено"}", style = MaterialTheme.typography.labelLarge, color = if (found) dk.signal else dk.ochre)
            Text(s.why.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        }
    }
}

// ================================================================== справка

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrySheet(onClose: () -> Unit) {
    val dk = desk
    ModalBottomSheet(onDismissRequest = onClose, containerColor = dk.sheet) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Справка отдела", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
            Text("Официальные имена, сайты и номера. Всё, что не совпадает, это несостыковка.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
            Spacer(Modifier.height(14.dp))
            RegistryTable()
            Spacer(Modifier.height(16.dp))
            Eyebrow("Правила")
            Registry.rules.forEach { Text("·  $it", style = MaterialTheme.typography.bodyMedium, color = dk.ink, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
fun RegistryTable() {
    val dk = desk
    val mono = DocMono.copy(fontSize = DocMono.fontSize * 0.92f)
    // каждая организация в две строки: так адреса и номера не рвутся посередине
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, dk.sheetEdge, RoundedCornerShape(12.dp))) {
        Registry.entries.forEachIndexed { i, e ->
            Column(
                Modifier.fillMaxWidth().background(if (i % 2 == 1) dk.ink.copy(alpha = 0.03f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.org, style = MaterialTheme.typography.titleSmall, color = dk.ink, modifier = Modifier.weight(1f))
                    Text("пишет как ", style = MaterialTheme.typography.labelSmall, color = dk.inkFaint)
                    Text(e.sender, style = mono, color = dk.ink, maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.site, style = mono, color = dk.teal, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(e.phone, style = mono, color = dk.inkSoft, maxLines = 1)
                }
            }
        }
    }
}

// ================================================================== вопрос

@Composable
private fun AskStep(a: AskState, vm: ShiftViewModel) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Eyebrow(if (a.step.review) "Повторение: вы уже видели этот вопрос" else "Вопрос из справочника")
            Spacer(Modifier.height(10.dp))
            QuestionBlock(a.step.question.text, a.options, a.correct, a.picked, a.confident, a.step.question.explanation) { i, c -> vm.pick(i, c) }
        }
        if (a.picked != null) {
            PillButton(
                "Дальше", vm::next,
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                icon = Icons.AutoMirrored.Rounded.ArrowForward
            )
        }
    }
}

/**
 * Вопрос с отметкой уверенности. Варианты можно выбрать двумя способами:
 * обычное нажатие означает «уверен», а переключатель «наугад» честно отмечает догадку.
 * Уверенные ошибки подсвечиваются отдельно: их исправление запоминается лучше всего.
 */
@Composable
fun QuestionBlock(
    text: String, options: List<String>, correct: Int, picked: Int?, confident: Boolean, explanation: String,
    onPick: (Int, Boolean) -> Unit,
) {
    val dk = desk
    var guess by remember(text) { mutableStateOf(false) }
    Text(text, style = MaterialTheme.typography.headlineSmall, color = dk.ink)
    Spacer(Modifier.height(16.dp))
    if (picked == null) {
        Row(
            Modifier.clip(CircleShape).background(dk.ink.copy(alpha = 0.06f)).padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(false to "Знаю", true to "Наугад").forEach { (g, label) ->
                val on = guess == g
                Text(
                    label, style = MaterialTheme.typography.labelMedium, color = if (on) dk.sheet else dk.inkSoft,
                    modifier = Modifier.clip(CircleShape).background(if (on) dk.ink else Color.Transparent)
                        .clickableNoRipple { guess = g }.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    val feel = LocalFeel.current
    options.forEachIndexed { i, o ->
        val state = when {
            picked == null -> 0
            i == correct -> 1
            i == picked -> 2
            else -> 3
        }
        val bg = when (state) { 1 -> dk.tealSoft; 2 -> dk.signalSoft; else -> dk.sheet }
        Sheet(
            Modifier.fillMaxWidth().padding(vertical = 5.dp).graphicsLayer { alpha = if (state == 3) 0.5f else 1f },
            color = bg, shape = RoundedCornerShape(16.dp),
            padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            onClick = if (picked == null) ({
                feel?.play(if (i == correct) Feel.Cue.GOOD else Feel.Cue.BAD)
                onPick(i, !guess)
            }) else null
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o, style = MaterialTheme.typography.bodyLarge, color = if (state == 2) dk.onSignalSoft else dk.ink, modifier = Modifier.weight(1f))
                if (state == 1) Icon(Icons.Rounded.Check, null, tint = dk.teal)
                if (state == 2) Icon(Icons.Rounded.Close, null, tint = dk.signal)
            }
        }
    }
    if (picked != null) {
        Spacer(Modifier.height(12.dp))
        val right = picked == correct
        if (!right && confident) {
            Text("Уверенная ошибка", style = MaterialTheme.typography.titleMedium, color = dk.signal)
            Text("Это даже хорошо: такие ошибки запоминаются лучше всего. Вопрос вернётся завтра.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
            Spacer(Modifier.height(8.dp))
        } else if (right && !confident) {
            Text("Угадали", style = MaterialTheme.typography.titleMedium, color = dk.ochre)
            Text("Вопрос вернётся чуть позже, чтобы закрепить.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
            Spacer(Modifier.height(8.dp))
        }
        Text(explanation, style = ReadingStyle, color = dk.ink)
    }
}

// ================================================================== переписка внутри смены

@Composable
private fun TalkStep(step: ShiftStep.Talk, ui: ShiftUi, vm: ShiftViewModel) {
    val finished = ui.results.size > ui.index
    DialogueView(
        scenarioId = step.scenario.id, standalone = false, inShift = true, key = "${step.scenario.id}-${ui.steps.hashCode()}",
        onFinished = { won, caught, fell -> vm.talkDone(won, caught, fell) },
        footer = if (finished) ({ PillButton("Дальше", vm::next, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.ArrowForward) }) else null,
    )
}

// ================================================================== отчёт

/** Отчёт в конце смены: сделан как чек из принтера. Конец запоминается сильнее всего, поэтому он самый щедрый. */
@Composable
private fun ShiftReport(ui: ShiftUi, main: MainViewModel, onClose: () -> Unit, again: () -> Unit) {
    val dk = desk
    val r = ui.reward ?: return
    val feel = LocalFeel.current
    val user by main.user.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        feel?.play(Feel.Cue.PRINTER)
        repeat(ui.results.size + 1) { kotlinx.coroutines.delay(160); shown++ }
        if (r.newLevel != null) feel?.play(Feel.Cue.LEVEL_UP)
    }
    val xp by animateIntAsState(if (shown > ui.results.size) r.xp else 0, tween(900), label = "xp")
    val right = ui.results.count { it.correct }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
            .padding(top = 56.dp, bottom = 24.dp).navigationBarsPadding()
    ) {
        Text("Смена закрыта", style = MaterialTheme.typography.displayMedium, color = dk.ink)
        Text(
            when {
                right == ui.results.size -> "Ни одной ошибки. Мошенникам сегодня не повезло."
                right >= ui.results.size * 0.6 -> "Хорошая работа. Разбор ошибок уже в повторении."
                else -> "Трудная смена. Ошибки вернутся в повторении, так и учатся."
            },
            style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
        )
        ui.day?.let { day ->
            Spacer(Modifier.height(20.dp))
            Newspaper(day, good = right >= ui.results.size * 0.6)
        }
        Spacer(Modifier.height(20.dp))
        Sheet(Modifier.fillMaxWidth()) {
            Text("НЕ ВЕДИСЬ · ОТЧЁТ СМЕНЫ", style = DocMono, color = dk.inkSoft)
            Text("-".repeat(34), style = DocMono, color = dk.inkFaint)
            ui.results.forEachIndexed { i, res ->
                AnimatedVisibility(shown > i, enter = fadeIn() + slideInVertically { -it }) {
                    val name = when (val s = res.step) {
                        is ShiftStep.Doc -> s.case.kind.label + if (s.case.scam) ", обман" else ", чисто"
                        is ShiftStep.Ask -> "Вопрос"
                        is ShiftStep.Talk -> s.scenario.title
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(if (res.correct) "✓" else "×", style = DocMono, color = if (res.correct) dk.teal else dk.signal)
                        Spacer(Modifier.width(10.dp))
                        Text(name, style = DocMono, color = dk.ink, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("+${res.xp}", style = DocMono, color = dk.inkSoft)
                    }
                }
            }
            val bonus = r.xp - ui.results.sumOf { it.xp }
            if (bonus > 0) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text("★", style = DocMono, color = dk.ochre)
                Spacer(Modifier.width(10.dp))
                Text(if (right == ui.results.size) "смена дня, без ошибок" else "бонус за смену дня", style = DocMono, color = dk.ink, modifier = Modifier.weight(1f))
                Text("+$bonus", style = DocMono, color = dk.inkSoft)
            }
            Text("-".repeat(34), style = DocMono, color = dk.inkFaint)
            Row(Modifier.fillMaxWidth()) {
                Text("ИТОГО", style = DocMono.copy(fontWeight = FontWeight(500)), color = dk.ink, modifier = Modifier.weight(1f))
                Text("+$xp XP", style = DocMono.copy(fontWeight = FontWeight(500)), color = dk.ochre)
            }
            if (r.streak > 0) Text("серия: ${r.streak} ${days(r.streak)}${if (r.freezeUsed) " (спасла заморозка)" else ""}", style = DocMono, color = dk.inkSoft)
        }
        r.newLevel?.let {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Stamp("Повышение", dk.ochre, angle = -6f)
                Spacer(Modifier.width(18.dp))
                Text(Levels.title(it), style = MaterialTheme.typography.headlineSmall, color = dk.ink, modifier = Modifier.weight(1f))
            }
            if (ui.day == null && Levels.docRank(it) > Levels.docRank(it - 1)) {
                Text(
                    "Теперь в смены попадают " + when (Levels.docRank(it)) { 2 -> "письма"; 3 -> "сайты"; else -> "посты и QR-коды" } + ".",
                    style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
        }
        if (r.unlocked.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Eyebrow("Новые отметки в паспорте")
            r.unlocked.forEach { Text(it.title, style = MaterialTheme.typography.titleMedium, color = dk.ink, modifier = Modifier.padding(top = 4.dp)) }
        }
        user?.let { u ->
            Spacer(Modifier.height(18.dp))
            Text("${Levels.title(Levels.levelFor(u.xp))} · до следующего звания ${Levels.xpToNext(u.xp)} XP", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
            Spacer(Modifier.height(6.dp))
            InkBar(Levels.progress(u.xp), color = dk.ochre)
        }
        Spacer(Modifier.height(24.dp))
        PillButton("На стол", onClose, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        val context = androidx.compose.ui.platform.LocalContext.current
        PillButton("Бросить вызов другу", {
            val text = "Я отработал смену в «Не ведись»: $right из ${ui.results.size} без ошибок. Мошенники пишут, звонят, присылают ссылки. А ты бы распознал? ${com.tsitson.dontbait.BuildInfo.REPO_URL}"
            context.startActivity(android.content.Intent.createChooser(
                android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text), "Бросить вызов"
            ))
        }, Modifier.fillMaxWidth(), ink = Ink.Outline)
        Spacer(Modifier.height(10.dp))
        val nextDay = ui.day?.let { Story.day(it.number + 1) }
        PillButton(if (nextDay != null) "День ${nextDay.number}: ${nextDay.title}" else "Ещё одна смена", again, Modifier.fillMaxWidth(), ink = Ink.Quiet)
    }
}

/** Утренняя вводная капитана перед сюжетным днём. */
@Composable
private fun Briefing(day: StoryDay, onClose: () -> Unit, onGo: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Дело «Призрак» · день ${day.number} из ${Story.days.size}", Modifier.weight(1f))
            androidx.compose.material3.IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Закрыть", tint = desk.inkSoft) }
        }
        Spacer(Modifier.height(8.dp))
        NoirCard(Modifier.fillMaxWidth()) {
            Text("ПОЛИЦИЯ БЭЙПОРТА · УТРЕННЯЯ ВВОДНАЯ", style = DocMono, color = Noir.neon)
            Spacer(Modifier.height(14.dp))
            Text(day.title, style = MaterialTheme.typography.headlineMedium, color = Noir.cream)
            Spacer(Modifier.height(14.dp))
            Text(day.briefing, style = ReadingStyle.copy(fontSize = ReadingStyle.fontSize * 0.95f), color = Noir.cream)
            Spacer(Modifier.height(14.dp))
            Text("Капитан Рейес", style = DocMono, color = Noir.lamp)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Сегодня на столе три документа, одна переписка и два вопроса из справочника. Не все, кто пишет, мошенники.",
            style = MaterialTheme.typography.bodyMedium, color = desk.inkSoft
        )
        Spacer(Modifier.weight(1f, fill = false))
        Spacer(Modifier.height(24.dp))
        PillButton("К делам", onGo, Modifier.fillMaxWidth(), cue = Feel.Cue.POP)
    }
}

/** Вечерний выпуск городской газеты: заголовок зависит от того, как прошла смена. */
@Composable
private fun Newspaper(day: StoryDay, good: Boolean) {
    val dk = desk
    Sheet(Modifier.fillMaxWidth()) {
        Text(Story.NEWSPAPER, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight(700)), color = dk.ink, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text("вечерний выпуск · день ${day.number}", style = DocMono, color = dk.inkSoft, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(2.dp).background(dk.ink))
        Text(if (good) day.goodNews else day.badNews, style = MaterialTheme.typography.headlineSmall, color = if (good) dk.ink else dk.signal)
        if (day.number == Story.days.size) {
            Spacer(Modifier.height(10.dp))
            Text("Капитан ждёт вас у доски улик: пора назвать имя организатора.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        }
    }
}

fun days(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "день"
        m10 in 2..4 && m100 !in 12..14 -> "дня"
        else -> "дней"
    }
}

@Composable
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
