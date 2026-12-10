package com.tsitson.hexlore.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.data.content.Mode
import com.tsitson.hexlore.data.content.Scenarios
import com.tsitson.hexlore.domain.Checker
import com.tsitson.hexlore.domain.Levels
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.components.Avatar
import com.tsitson.hexlore.ui.components.Eyebrow
import com.tsitson.hexlore.ui.components.Ink
import com.tsitson.hexlore.ui.components.InkBar
import com.tsitson.hexlore.ui.components.PillButton
import com.tsitson.hexlore.ui.components.Sheet
import com.tsitson.hexlore.ui.components.Stamp
import com.tsitson.hexlore.ui.components.Tag
import com.tsitson.hexlore.ui.components.TopBar
import com.tsitson.hexlore.ui.feel.Feel
import com.tsitson.hexlore.ui.feel.LocalFeel
import com.tsitson.hexlore.ui.theme.ReadingStyle
import com.tsitson.hexlore.ui.theme.desk
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Главный экран: рабочий стол инспектора. */
@Composable
fun DeskScreen(
    main: MainViewModel, pad: PaddingValues,
    openShift: () -> Unit, openScenario: (String) -> Unit, openReview: () -> Unit, openChecker: () -> Unit,
    openCase: () -> Unit, openRush: () -> Unit, openHelp: () -> Unit,
) {
    val dk = desk
    val user by main.user.collectAsStateWithLifecycle()
    val due by main.dueCount.collectAsStateWithLifecycle()
    val attempts by main.attempts.collectAsStateWithLifecycle()
    val clues by main.clues.collectAsStateWithLifecycle()
    val achievements by main.achievements.collectAsStateWithLifecycle()
    val rushBest by main.rushBest.collectAsStateWithLifecycle()
    val u = user ?: return
    val solved = achievements.any { it.achievementId == com.tsitson.hexlore.domain.Achievement.CASE_CLOSED.name }
    val doneToday = u.shiftDoneDay == LocalDate.now().toEpochDay()
    val won = main.wonScenarios(attempts)
    val level = Levels.levelFor(u.xp)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(pad).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"))))
                Text("${greeting()},\n${u.displayName.substringBefore(' ')}", style = MaterialTheme.typography.headlineLarge, color = dk.ink)
            }
            StreakBadge(u.streak, u.freezes, doneToday)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Меня обманули: что делать →", style = MaterialTheme.typography.labelLarge, color = dk.signal,
            modifier = Modifier.clip(CircleShape).background(dk.signalSoft).clickableNoRipple(openHelp).padding(horizontal = 14.dp, vertical = 8.dp)
        )
        Spacer(Modifier.height(20.dp))

        // смена дня
        Sheet(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Column {
                    Eyebrow("Смена на сегодня")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (doneToday) "Отработана" else "На столе 6 дел: документы, вопросы и одна переписка",
                        style = MaterialTheme.typography.headlineSmall, color = dk.ink
                    )
                    if (doneToday) Text(
                        "Серия продлена. Ещё одна смена даст очки и, может быть, новую улику.",
                        style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, modifier = Modifier.padding(end = 110.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    PaperStack(doneToday)
                    Spacer(Modifier.height(18.dp))
                    PillButton(
                        if (doneToday) "Ещё одна смена" else "Заступить на смену", openShift, Modifier.fillMaxWidth(),
                        ink = if (doneToday) Ink.Quiet else Ink.Teal, cue = Feel.Cue.POP
                    )
                }
                if (doneToday) Stamp("Закрыто", dk.teal, Modifier.align(Alignment.TopEnd).padding(top = 6.dp), angle = 9f, animate = false)
            }
        }
        Spacer(Modifier.height(14.dp))

        // звание: незакрытая цель держит внимание лучше любой кнопки
        Column(Modifier.padding(horizontal = 4.dp)) {
            Row {
                Text(Levels.title(level), style = MaterialTheme.typography.titleSmall, color = dk.ink, modifier = Modifier.weight(1f))
                Text("ещё ${Levels.xpToNext(u.xp)} XP до «${Levels.title(level + 1)}»", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
            }
            Spacer(Modifier.height(6.dp))
            InkBar(Levels.progress(u.xp), color = dk.ochre)
        }

        // расследование: незаконченная история тянет вернуться
        Spacer(Modifier.height(18.dp))
        com.tsitson.hexlore.ui.components.NoirCard(Modifier.fillMaxWidth(), onClick = openCase) {
            val inv = com.tsitson.hexlore.data.content.Investigation
            Text(if (solved) "ДЕЛО ЗАКРЫТО" else "ДЕЛО № 0417 · ОТКРЫТО", style = com.tsitson.hexlore.ui.theme.DocMono, color = com.tsitson.hexlore.ui.components.Noir.neon)
            Spacer(Modifier.height(6.dp))
            Text(inv.TITLE, style = MaterialTheme.typography.headlineMedium, color = com.tsitson.hexlore.ui.components.Noir.cream)
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    solved -> "Призрак за решёткой. Доска с уликами осталась на память."
                    clues.size >= inv.NEEDED -> "Улик достаточно. Пора назвать Призрака по имени."
                    clues.isEmpty() -> "Сотня заявлений, и в каждом один почерк. Улики спрятаны в документах смены."
                    else -> "Улик на доске: ${clues.size} из ${inv.clues.size}. Следующая может прийти в сегодняшней смене."
                },
                style = MaterialTheme.typography.bodyMedium, color = com.tsitson.hexlore.ui.components.Noir.creamSoft,
                modifier = Modifier.padding(end = 40.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                inv.clues.forEach { c ->
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (c.id in clues) com.tsitson.hexlore.ui.components.Noir.neon else Color.White.copy(alpha = 0.16f)))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Sheet(Modifier.fillMaxWidth(), onClick = openRush) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Конвейер", style = MaterialTheme.typography.titleMedium, color = dk.ink)
                    Text("Документы на скорость. Смахивайте, пока не ошиблись трижды.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                }
                if (rushBest > 0) Column(horizontalAlignment = Alignment.End) {
                    Text("$rushBest", style = MaterialTheme.typography.titleLarge, color = dk.ochre)
                    Text("рекорд", style = MaterialTheme.typography.labelSmall, color = dk.inkFaint)
                }
            }
        }

        if (due > 0) {
            Spacer(Modifier.height(18.dp))
            Sheet(Modifier.fillMaxWidth(), onClick = openReview, color = dk.ochreSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Пора повторить: $due", style = MaterialTheme.typography.titleMedium, color = dk.ink)
                        Text("Пара минут, пока не забылось", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                    }
                    Text("→", style = MaterialTheme.typography.headlineSmall, color = dk.ochre)
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Text("Переписки с мошенниками", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
        Text("Вас пытаются обмануть. Не поддайтесь, а лучше заметьте все приёмы.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        Spacer(Modifier.height(12.dp))
        Scenarios.all.forEach { s ->
            Sheet(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = { openScenario(s.id) }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.contact, s.avatar, 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, color = dk.ink)
                        Text(s.teaser, style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, maxLines = 2)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (s.mode == Mode.GUARD) Tag("спасти родных", dk.ochre, dk.ochreSoft) else Tag("переписка", dk.inkSoft, dk.ink.copy(alpha = 0.06f))
                            if (s.id in won) Tag("пройдено", dk.teal, dk.tealSoft)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Sheet(Modifier.fillMaxWidth(), onClick = openChecker, color = dk.tealSoft) {
            Text("Пришло странное сообщение?", style = MaterialTheme.typography.titleMedium, color = dk.ink)
            Text("Вставьте текст или перешлите его в Hexlore через «Поделиться». Проверим по тем же правилам, что и в смене.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

@Composable
private fun StreakBadge(streak: Int, freezes: Int, today: Boolean) {
    val dk = desk
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(58.dp).clip(CircleShape).background(if (today) dk.ochre else dk.ochreSoft),
            contentAlignment = Alignment.Center
        ) {
            Text("$streak", style = MaterialTheme.typography.headlineMedium, color = if (today) Color.White else dk.ochre)
        }
        Text(days(streak), style = MaterialTheme.typography.labelSmall, color = dk.inkSoft)
        if (freezes > 0) Text("заморозок: $freezes", style = MaterialTheme.typography.labelSmall, color = dk.inkFaint)
    }
}

/** Стопка листов: сколько дел в смене. Закрытая смена показывает их перевёрнутыми. */
@Composable
private fun PaperStack(done: Boolean) {
    val dk = desk
    val kinds = listOf("СМС", "?", "Письмо", "Чат", "Сайт", "?")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        kinds.forEachIndexed { i, k ->
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (done) dk.tealSoft else if (k == "Чат") dk.signalSoft else dk.paper)
                    .border(1.dp, dk.sheetEdge, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (done) Icon(Icons.Rounded.Check, null, tint = dk.teal, modifier = Modifier.size(18.dp))
                else Text(k, style = MaterialTheme.typography.labelSmall, color = if (k == "Чат") dk.signal else dk.inkSoft)
            }
        }
    }
}

// ================================================================== проверка сообщения

@Composable
fun CheckerScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val feel = LocalFeel.current
    val clipboard = LocalClipboardManager.current
    val shared by main.shared.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf(shared.orEmpty()) }
    var report by remember { mutableStateOf<Checker.Report?>(null) }
    fun check() {
        if (text.isBlank()) return
        report = Checker.analyze(text).also { feel?.play(if (it.level == 0) Feel.Cue.GOOD else Feel.Cue.FLAG) }
        main.checked()
    }
    LaunchedEffect(shared) { shared?.let { text = it; main.shared.value = null; check() } }

    Column(Modifier.fillMaxSize()) {
        TopBar("Проверить сообщение", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            OutlinedTextField(
                text, { text = it; report = null }, Modifier.fillMaxWidth().heightIn(min = 140.dp),
                placeholder = { Text("Вставьте текст СМС, письма или сообщения") },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = dk.teal, unfocusedBorderColor = dk.sheetEdge, focusedContainerColor = dk.sheet, unfocusedContainerColor = dk.sheet)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Вставить", { clipboard.getText()?.text?.let { text = it; report = null } }, Modifier.weight(1f), ink = Ink.Quiet, icon = Icons.Rounded.ContentPaste)
                PillButton("Проверить", ::check, Modifier.weight(1f), enabled = text.isNotBlank())
            }
            report?.let { r ->
                Spacer(Modifier.height(20.dp))
                val color = when (r.level) { 0 -> dk.teal; 1 -> dk.ochre; else -> dk.signal }
                Text(r.title, style = MaterialTheme.typography.headlineSmall, color = color)
                Spacer(Modifier.height(10.dp))
                Sheet(Modifier.fillMaxWidth()) {
                    Text(
                        buildAnnotatedString {
                            r.spans.forEach { s ->
                                if (s.isFlag) withStyle(SpanStyle(background = dk.signalSoft, color = dk.onSignalSoft, fontWeight = FontWeight(600))) { append(s.text) }
                                else append(s.text)
                            }
                        },
                        style = ReadingStyle, color = dk.ink
                    )
                }
                if (r.tactics.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Eyebrow("Что насторожило")
                    r.spans.filter { it.isFlag }.distinctBy { it.tactic }.forEach { s ->
                        Column(Modifier.padding(top = 8.dp)) {
                            Text(s.tactic!!.label, style = MaterialTheme.typography.labelLarge, color = dk.signal)
                            Text(s.why.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Это подсказка, а не приговор. Если сомневаетесь, свяжитесь с организацией сами: по номеру с карты, через официальное приложение или по номеру из справки.",
                    style = MaterialTheme.typography.bodySmall, color = dk.inkFaint
                )
            }
        }
    }
}
