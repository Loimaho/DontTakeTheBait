package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tsitson.hexlore.data.content.Mode
import com.tsitson.hexlore.data.content.Outcome
import com.tsitson.hexlore.data.content.Tactic
import com.tsitson.hexlore.data.content.Who
import com.tsitson.hexlore.ui.ChatMsg
import com.tsitson.hexlore.ui.DialogueUi
import com.tsitson.hexlore.ui.DialogueViewModel
import com.tsitson.hexlore.ui.HexViewModels
import com.tsitson.hexlore.ui.components.Avatar
import com.tsitson.hexlore.ui.components.DeskBackground
import com.tsitson.hexlore.ui.components.Eyebrow
import com.tsitson.hexlore.ui.components.Ink
import com.tsitson.hexlore.ui.components.InkBar
import com.tsitson.hexlore.ui.components.PillButton
import com.tsitson.hexlore.ui.components.Sheet
import com.tsitson.hexlore.ui.components.Stamp
import com.tsitson.hexlore.ui.components.Tag
import com.tsitson.hexlore.ui.feel.Feel
import com.tsitson.hexlore.ui.feel.LocalFeel
import com.tsitson.hexlore.ui.theme.desk

/** Отдельный экран переписки: из списка сценариев на главной. */
@Composable
fun DialogueScreen(scenarioId: String, onBack: () -> Unit, onAgain: () -> Unit, round: Int = 0) {
    DeskBackground {
        DialogueView(
            scenarioId, standalone = true, inShift = false, key = "$scenarioId-$round", onBack = onBack,
            footer = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Ещё раз", onAgain, Modifier.weight(1f), ink = Ink.Quiet)
                    PillButton("Готово", onBack, Modifier.weight(1f))
                }
            }
        )
    }
}

/**
 * Переписка с мошенником. Реплики приходят по одной, игрок отвечает вариантами
 * (а с ИИ ещё и своими словами). Долгое нажатие на реплику отмечает замеченный приём.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialogueView(
    scenarioId: String,
    standalone: Boolean,
    inShift: Boolean,
    key: String = scenarioId,
    onBack: (() -> Unit)? = null,
    onFinished: (won: Boolean, caught: List<Tactic>, fell: List<Tactic>) -> Unit = { _, _, _ -> },
    footer: (@Composable () -> Unit)? = null,
) {
    val vm: DialogueViewModel = viewModel(key = "dlg-$key-$standalone", factory = HexViewModels.dialogue(scenarioId, standalone))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = vm.scenario
    val dk = desk
    val feel = LocalFeel.current
    val list = rememberLazyListState()
    val verdicts = remember { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(ui.messages.size, ui.typing, ui.outcome) {
        val n = ui.messages.size + 2
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    LaunchedEffect(ui.outcome) {
        ui.outcome?.let { onFinished(it == Outcome.WON, ui.spotted.toList(), ui.fell) }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // шапка как в мессенджере
        Row(
            Modifier.fillMaxWidth().then(if (inShift) Modifier else Modifier.statusBarsPadding()).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", tint = dk.ink) }
            else Spacer(Modifier.width(12.dp))
            Avatar(s.contact, s.avatar, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.contact, style = MaterialTheme.typography.titleMedium, color = dk.ink, maxLines = 1)
                Text(if (ui.typing && ui.outcome == null) "печатает…" else s.contactLine, style = MaterialTheme.typography.bodySmall, color = if (ui.typing) dk.teal else dk.inkSoft)
            }
            Tag(if (ui.ai) "ИИ" else "сценарий", if (ui.ai) dk.teal else dk.inkSoft, if (ui.ai) dk.tealSoft else dk.ink.copy(alpha = 0.06f))
            Spacer(Modifier.width(8.dp))
        }
        if (s.mode == Mode.GUARD) TrustMeter(s.ally.orEmpty(), ui.trust ?: s.start.trust ?: 50)

        LazyColumn(
            state = list, modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text(
                    when {
                        ui.aiFailed -> "ИИ сейчас недоступен, играем по сценарию."
                        s.mode == Mode.GUARD -> "Мошенник звонит родственнику. Вы видите разговор и подсказываете, что делать. Удерживайте реплику, если заметили приём."
                        else -> "Удерживайте реплику, если заметили приём мошенника."
                    },
                    style = MaterialTheme.typography.bodySmall, color = dk.inkSoft, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
            items(ui.messages, key = { it.id }) { m ->
                Bubble(m, s.ally, verdicts[m.id]) {
                    if (verdicts.containsKey(m.id)) return@Bubble
                    val hit = vm.spot(m)
                    verdicts[m.id] = hit
                    feel?.play(if (hit) Feel.Cue.FLAG else Feel.Cue.TICK)
                }
            }
            if (ui.typing && ui.outcome == null) item { Typing() }
            if (ui.outcome != null) item { OutcomePanel(ui, vm.scenario.wonText, vm.scenario.lostText) }
        }

        // ответы
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).animateContentSize()) {
            when {
                ui.outcome != null -> footer?.invoke()
                !ui.typing -> {
                    ui.choices.forEach { c ->
                        Sheet(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(18.dp),
                            padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            onClick = { vm.send(c, "") }
                        ) { Text(c.text, style = MaterialTheme.typography.bodyLarge, color = dk.ink) }
                    }
                    if (ui.ai) FreeInput { vm.send(null, it) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(m: ChatMsg, ally: String?, verdict: Boolean?, onSpot: () -> Unit) {
    val dk = desk
    when (m.who) {
        Who.NOTE -> Text(
            m.text, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = dk.inkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp)
                .clip(RoundedCornerShape(10.dp)).background(dk.ink.copy(alpha = 0.04f)).padding(12.dp)
        )
        Who.ME -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                m.text, style = MaterialTheme.typography.bodyLarge, color = dk.onBubbleMe,
                modifier = Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                    .background(dk.bubbleMe).padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
        Who.THEM, Who.ALLY -> Column(Modifier.fillMaxWidth()) {
            val isAlly = m.who == Who.ALLY
            if (isAlly) Text(ally.orEmpty(), style = MaterialTheme.typography.labelSmall, color = dk.ochre, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
            Text(
                m.text, style = MaterialTheme.typography.bodyLarge, color = dk.ink,
                modifier = Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
                    .background(if (isAlly) dk.ochreSoft else dk.bubbleThem)
                    .combinedClickable(remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = if (isAlly) null else onSpot)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
            AnimatedVisibility(verdict != null, enter = scaleIn(initialScale = 1.6f) + fadeIn()) {
                if (verdict == true) Tag("Приём: ${m.tactic?.label}", dk.signal, dk.signalSoft, Modifier.padding(top = 4.dp, start = 4.dp))
                else Text("Тут приёма нет", style = MaterialTheme.typography.labelSmall, color = dk.inkFaint, modifier = Modifier.padding(top = 4.dp, start = 8.dp))
            }
        }
    }
}

@Composable
private fun Typing() {
    val dk = desk
    val t = rememberInfiniteTransition(label = "typing")
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(dk.bubbleThem).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(3) { i ->
            val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.size(7.dp).graphicsLayer { alpha = a }.clip(CircleShape).background(dk.inkSoft))
        }
    }
}

@Composable
private fun TrustMeter(ally: String, trust: Int) {
    val dk = desk
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Row {
            Text("$ally верит звонящему", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft, modifier = Modifier.weight(1f))
            Text("$trust%", style = MaterialTheme.typography.labelMedium, color = if (trust > 50) dk.signal else dk.teal)
        }
        Spacer(Modifier.height(4.dp))
        InkBar(trust / 100f, color = if (trust > 50) dk.signal else dk.teal)
    }
}

@Composable
private fun FreeInput(onSend: (String) -> Unit) {
    val dk = desk
    var text by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            text, { text = it }, Modifier.weight(1f), placeholder = { Text("Или ответьте своими словами") },
            shape = RoundedCornerShape(24.dp), maxLines = 3,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = dk.teal, unfocusedBorderColor = dk.sheetEdge, focusedContainerColor = dk.sheet, unfocusedContainerColor = dk.sheet)
        )
        IconButton(onClick = { if (text.isNotBlank()) { onSend(text); text = "" } }, enabled = text.isNotBlank()) {
            Icon(Icons.AutoMirrored.Rounded.Send, "Отправить", tint = if (text.isNotBlank()) dk.teal else dk.inkFaint)
        }
    }
}

@Composable
private fun OutcomePanel(ui: DialogueUi, wonText: String, lostText: String) {
    val dk = desk
    val won = ui.outcome == Outcome.WON
    val used = ui.messages.mapNotNull { it.tactic }.distinct()
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Stamp(if (won) "Не повёлся" else "Обманут", if (won) dk.teal else dk.signal, angle = if (won) -8f else 7f)
        Spacer(Modifier.height(14.dp))
        Sheet(Modifier.fillMaxWidth()) {
            Text(if (won) wonText else lostText, style = MaterialTheme.typography.bodyLarge, color = dk.ink)
            if (used.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Eyebrow("Приёмы в разговоре: замечено ${used.count { it in ui.spotted }} из ${used.size}")
                used.forEach { t ->
                    val seen = t in ui.spotted
                    Row(Modifier.padding(top = 6.dp)) {
                        Text(if (seen) "✓" else "·", color = if (seen) dk.teal else dk.inkFaint, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(18.dp))
                        Column {
                            Text(t.label, style = MaterialTheme.typography.labelLarge, color = dk.ink)
                            Text(t.hint, style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
                        }
                    }
                }
            }
            if (ui.fell.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Сработало на вас: ${ui.fell.distinct().joinToString { it.label.lowercase() }}", style = MaterialTheme.typography.bodyMedium, color = dk.signal)
            }
            ui.reward?.takeIf { it.xp > 0 }?.let {
                Spacer(Modifier.height(10.dp))
                Text("+${it.xp} XP", style = MaterialTheme.typography.titleMedium, color = dk.ochre)
            }
        }
        ui.clue?.let { ClueFound(it) }
    }
}
