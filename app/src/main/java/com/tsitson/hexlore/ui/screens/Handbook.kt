package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.Section
import com.tsitson.hexlore.data.content.Tactic
import com.tsitson.hexlore.domain.XpRules
import com.tsitson.hexlore.ui.HexViewModels
import com.tsitson.hexlore.ui.LessonPhase
import com.tsitson.hexlore.ui.LessonViewModel
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.ReviewViewModel
import com.tsitson.hexlore.ui.components.Eyebrow
import com.tsitson.hexlore.ui.components.Ink
import com.tsitson.hexlore.ui.components.InkBar
import com.tsitson.hexlore.ui.components.PillButton
import com.tsitson.hexlore.ui.components.Sheet
import com.tsitson.hexlore.ui.components.Stamp
import com.tsitson.hexlore.ui.components.TopBar
import com.tsitson.hexlore.ui.theme.ReadingStyle
import com.tsitson.hexlore.ui.theme.desk

@Composable
fun HandbookScreen(main: MainViewModel, pad: PaddingValues, openLesson: (String) -> Unit) {
    val dk = desk
    val progress by main.progress.collectAsStateWithLifecycle()
    val stats by main.tactics.collectAsStateWithLifecycle()
    val course = CourseCatalog.courses.first()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(pad).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 24.dp)
    ) {
        Text("Справочник", style = MaterialTheme.typography.headlineLarge, color = dk.ink)
        Text("Пять историй о том, как обманывают, и что делать. Каждая на 5 минут.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        Spacer(Modifier.height(18.dp))
        course.lessons.forEachIndexed { i, l ->
            val p = progress[l.id]
            Sheet(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = { openLesson(l.id) }, padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", style = MaterialTheme.typography.displayMedium, color = if (p?.completed == true) dk.teal else dk.inkFaint, modifier = Modifier.width(44.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.title, style = MaterialTheme.typography.titleMedium, color = dk.ink)
                        val first = (l.sections.firstOrNull() as? Section.Text)?.body.orEmpty()
                        Text(first, style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, maxLines = 2)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${l.minutes} мин" + (p?.let { " · лучший результат ${it.bestCorrect} из ${it.total}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall, color = dk.inkFaint
                        )
                    }
                    if (p?.completed == true) Icon(Icons.Rounded.Check, null, tint = dk.teal)
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Text("Приёмы мошенников", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
        Text("Полоса показывает, как часто вы замечаете приём в сменах и переписках.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        Spacer(Modifier.height(8.dp))
        val byName = stats.associateBy { it.tactic }
        Tactic.entries.forEach { t ->
            val s = byName[t.name]
            val total = (s?.caught ?: 0) + (s?.missed ?: 0)
            Column(Modifier.padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.label, style = MaterialTheme.typography.titleSmall, color = dk.ink, modifier = Modifier.weight(1f))
                    Text(if (total == 0) "ещё не встречался" else "${s!!.caught} из $total", style = MaterialTheme.typography.labelSmall, color = dk.inkSoft)
                }
                Text(t.hint, style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
                if (total > 0) {
                    Spacer(Modifier.height(4.dp))
                    val ratio = s!!.caught.toFloat() / total
                    InkBar(ratio, height = 5.dp, color = if (ratio >= 0.7f) dk.teal else if (ratio >= 0.4f) dk.ochre else dk.signal)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Справка отдела", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
        Text("С ней сверяют документы в сменах. Город Бэйпорт и все организации в нём вымышленные.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        Spacer(Modifier.height(10.dp))
        RegistryTable()
    }
}

// ================================================================== урок

@Composable
fun LessonScreen(lessonId: String, onBack: () -> Unit) {
    val vm: LessonViewModel = viewModel(key = "lesson-$lessonId", factory = HexViewModels.lesson(lessonId))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val dk = desk
    Column(Modifier.fillMaxSize()) {
        TopBar(vm.lesson.title, onBack)
        AnimatedContent(ui.phase, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "phase", modifier = Modifier.weight(1f)) { phase ->
            when (phase) {
                LessonPhase.PRETEST -> Column(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Eyebrow("Сначала угадайте")
                        Text("Ответ найдёте в тексте. Ошибиться не страшно: так текст запомнится лучше.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                        Spacer(Modifier.height(14.dp))
                        ui.pretest?.let { q ->
                            QuestionBlock(q.source.text, q.options, q.correct, ui.pretestPicked, true, "Почему так, объясняется в уроке.") { i, _ -> vm.pretest(i) }
                        }
                    }
                    BottomButton(if (ui.pretestPicked == null) "Пропустить и читать" else "Читать урок", vm::read, if (ui.pretestPicked == null) Ink.Quiet else Ink.Teal)
                }
                LessonPhase.READ -> Column(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp)) {
                        vm.lesson.sections.forEach { SectionView(it) }
                    }
                    BottomButton("Проверить себя", vm::quiz)
                }
                LessonPhase.QUIZ -> {
                    val q = ui.current
                    Column(Modifier.fillMaxSize()) {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${ui.index + 1} из ${ui.questions.size}", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
                                Spacer(Modifier.width(12.dp))
                                InkBar((ui.index + if (ui.picked != null) 1 else 0).toFloat() / ui.questions.size)
                            }
                            Spacer(Modifier.height(16.dp))
                            if (q != null) QuestionBlock(q.source.text, q.options, q.correct, ui.picked, ui.confident, q.source.explanation) { i, c -> vm.pick(i, c) }
                        }
                        if (ui.picked != null) BottomButton(if (ui.index < ui.questions.lastIndex) "Дальше" else "Готово", vm::next)
                    }
                }
                LessonPhase.DONE -> {
                    val o = ui.outcome
                    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(40.dp))
                        if (o != null) {
                            Stamp(if (o.passed) "Изучено" else "Ещё раз", if (o.passed) dk.teal else dk.ochre)
                            Spacer(Modifier.height(24.dp))
                            Text("${o.correct} из ${o.total}", style = MaterialTheme.typography.displayLarge, color = dk.ink)
                            Text(
                                if (o.passed) "Вопросы из урока будут попадаться в сменах, чтобы не забылось." else "Нужно ${(o.total * XpRules.PASS_RATIO).toInt().coerceAtLeast(1)} правильных. Перечитайте и попробуйте снова.",
                                style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft, modifier = Modifier.padding(top = 8.dp)
                            )
                            if (o.xpGained > 0) Text("+${o.xpGained} XP", style = MaterialTheme.typography.titleLarge, color = dk.ochre, modifier = Modifier.padding(top = 12.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.navigationBarsPadding().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillButton("Ещё раз", vm::again, Modifier.weight(1f), ink = Ink.Quiet)
                            PillButton("К справочнику", onBack, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomButton(text: String, onClick: () -> Unit, ink: Ink = Ink.Teal) {
    PillButton(
        text, onClick, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        ink = ink, icon = Icons.AutoMirrored.Rounded.ArrowForward
    )
}

@Composable
private fun SectionView(s: Section) {
    val dk = desk
    when (s) {
        is Section.Text -> Column(Modifier.padding(bottom = 18.dp)) {
            s.title?.let {
                if (it == "Случай") Eyebrow("СЛУЧАЙ", color = dk.signal) else Text(it, style = MaterialTheme.typography.headlineSmall, color = dk.ink)
                Spacer(Modifier.height(6.dp))
            }
            Text(s.body, style = if (s.title == "Случай") ReadingStyle.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) else ReadingStyle, color = dk.ink)
        }
        is Section.Tip -> Note("Совет", s.body, dk.teal, dk.tealSoft)
        is Section.Warning -> Note("Запомните", s.body, dk.signal, dk.signalSoft)
        is Section.Code -> Text(s.code, style = com.tsitson.hexlore.ui.theme.DocMono, color = dk.ink, modifier = Modifier.padding(bottom = 18.dp))
    }
}

@Composable
private fun Note(label: String, body: String, color: androidx.compose.ui.graphics.Color, soft: androidx.compose.ui.graphics.Color) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 18.dp).clip(RoundedCornerShape(14.dp)).background(soft).padding(16.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
        Spacer(Modifier.height(4.dp))
        Text(body, style = ReadingStyle.copy(fontSize = ReadingStyle.fontSize * 0.94f), color = desk.ink)
    }
}

// ================================================================== повторение

@Composable
fun ReviewScreen(onBack: () -> Unit) {
    val vm: ReviewViewModel = viewModel(factory = HexViewModels.review())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val dk = desk
    Column(Modifier.fillMaxSize()) {
        TopBar("Повторение", onBack)
        if (ui.loading) return@Column
        if (ui.done) {
            Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(40.dp))
                Stamp("Повторено", dk.teal)
                Spacer(Modifier.height(20.dp))
                Text("${ui.correct} из ${ui.items.size}", style = MaterialTheme.typography.displayLarge, color = dk.ink)
                Text("Верные карточки вернутся позже, ошибки завтра.", style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft, modifier = Modifier.widthIn(max = 320.dp))
                Spacer(Modifier.weight(1f))
                PillButton("Готово", onBack, Modifier.fillMaxWidth().navigationBarsPadding())
            }
            return@Column
        }
        val q = ui.current ?: return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${ui.index + 1} из ${ui.items.size}", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
                Spacer(Modifier.width(12.dp))
                InkBar(ui.index.toFloat() / ui.items.size, color = dk.ochre)
            }
            Spacer(Modifier.height(16.dp))
            QuestionBlock(q.question.text, ui.options, ui.correctIdx, ui.picked, true, q.question.explanation) { i, c -> vm.pick(i, c) }
        }
        if (ui.picked != null) BottomButton("Дальше", vm::next)
    }
}
