package com.tsitson.dontbait.ui.screens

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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tsitson.dontbait.data.content.Mode
import com.tsitson.dontbait.data.content.Outcome
import com.tsitson.dontbait.data.content.Tactic
import com.tsitson.dontbait.data.content.Who
import com.tsitson.dontbait.ui.ChatMsg
import com.tsitson.dontbait.ui.DialogueUi
import com.tsitson.dontbait.ui.DialogueViewModel
import com.tsitson.dontbait.ui.BaitViewModels
import com.tsitson.dontbait.ui.components.Avatar
import com.tsitson.dontbait.ui.components.DeskBackground
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.InkBar
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.Stamp
import com.tsitson.dontbait.ui.components.Tag
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.desk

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
    val vm: DialogueViewModel = viewModel(key = "dlg-$key-$standalone", factory = BaitViewModels.dialogue(scenarioId, standalone))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = vm.scenario
    val dk = desk
    val feel = LocalFeel.current
    val list = rememberLazyListState()
    val verdicts = remember { mutableStateMapOf<Int, Boolean>() }

    var draft by remember { mutableStateOf("") }
    var inputFocused by remember { mutableStateOf(false) }
    val writing = inputFocused || draft.isNotBlank()
    val focus = LocalFocusManager.current
    val inputFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    // к последней реплике; ждём, пока панель ответов поменяет высоту
    LaunchedEffect(ui.messages.size, ui.typing, ui.outcome, ui.choices.size, writing) {
        kotlinx.coroutines.delay(260)
        val n = list.layoutInfo.totalItemsCount
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    LaunchedEffect(ui.outcome) {
        ui.outcome?.let { onFinished(it == Outcome.WON, ui.spotted.toList(), ui.fell) }
    }

    Column(
        Modifier.fillMaxSize().imePadding().onPreviewKeyEvent { e ->
            // на ПК и в эмуляторе печатают с физической клавиатуры: буквы сразу идут в поле ответа,
            // иначе пробел нажимает первую кнопку на экране
            val ch = e.utf16CodePoint
            if (inputFocused || ui.outcome != null || e.type != KeyEventType.KeyDown || ch < 32 || ch == 127) return@onPreviewKeyEvent false
            draft += ch.toChar(); inputFocus.requestFocus(); true
        }
    ) {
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
                        else -> "Удерживайте реплику, если заметили подвох."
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
            if (ui.outcome != null) item { OutcomePanel(ui, vm.scenario.wonText, vm.scenario.lostText, vm.scenario.honest) }
            item(key = "end") { Spacer(Modifier.height(2.dp)) }
        }

        // ответы
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).animateContentSize()) {
            when {
                ui.outcome != null -> footer?.invoke()
                !ui.typing -> {
                    // пока игрок печатает, варианты прячутся, чтобы переписку было видно над клавиатурой
                    if (!writing) ui.choices.forEach { c ->
                        Sheet(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(18.dp),
                            padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            onClick = { vm.send(c, "") }
                        ) { Text(c.text, style = MaterialTheme.typography.bodyLarge, color = dk.ink) }
                    }
                    if (ui.ai) {
                        if (writing && ui.choices.isNotEmpty()) Text(
                            "Показать варианты ответа", style = MaterialTheme.typography.labelLarge, color = dk.teal,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { focus.clearFocus(); draft = "" }.padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                        FreeInput(draft, { draft = it }, { inputFocused = it }, inputFocus) { vm.send(null, draft); draft = ""; focus.clearFocus() }
                    }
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
private fun FreeInput(text: String, onText: (String) -> Unit, onFocus: (Boolean) -> Unit, requester: androidx.compose.ui.focus.FocusRequester, onSend: () -> Unit) {
    val dk = desk
    // текст может прийти снаружи (с физической клавиатуры), тогда курсор ставим в конец
    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(text, androidx.compose.ui.text.TextRange(text.length))) }
    if (field.text != text) field = androidx.compose.ui.text.input.TextFieldValue(text, androidx.compose.ui.text.TextRange(text.length))
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Bottom) {
        OutlinedTextField(
            field, { field = it; onText(it.text) },
            Modifier.weight(1f).heightIn(min = 56.dp).focusRequester(requester).onFocusChanged { onFocus(it.isFocused) },
            placeholder = { Text("Или ответьте своими словами", style = MaterialTheme.typography.bodyLarge) },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(24.dp), minLines = 1, maxLines = 6,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = dk.ink, unfocusedTextColor = dk.ink, cursorColor = dk.teal,
                focusedPlaceholderColor = dk.inkFaint, unfocusedPlaceholderColor = dk.inkFaint,
                focusedBorderColor = dk.teal, unfocusedBorderColor = dk.sheetEdge,
                focusedContainerColor = dk.sheet, unfocusedContainerColor = dk.sheet,
            )
        )
        IconButton(onClick = { if (text.isNotBlank()) onSend() }, enabled = text.isNotBlank(), modifier = Modifier.padding(bottom = 4.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Send, "Отправить", tint = if (text.isNotBlank()) dk.teal else dk.inkFaint)
        }
    }
}

@Composable
private fun OutcomePanel(ui: DialogueUi, wonText: String, lostText: String, honest: Boolean = false) {
    val dk = desk
    val won = ui.outcome == Outcome.WON
    val used = ui.messages.mapNotNull { it.tactic }.distinct()
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Stamp(
            when { honest && won -> "Проверил"; honest -> "Перестраховался"; won -> "Не повёлся"; else -> "Обманут" },
            if (won) dk.teal else dk.signal, angle = if (won) -8f else 7f
        )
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
