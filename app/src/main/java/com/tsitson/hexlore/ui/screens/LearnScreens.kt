package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.Section
import com.tsitson.hexlore.domain.Levels
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.QuizViewModel
import com.tsitson.hexlore.ui.components.GradientButton
import com.tsitson.hexlore.ui.components.HexCard
import com.tsitson.hexlore.ui.components.HexTopBar
import com.tsitson.hexlore.ui.components.MonoTag
import com.tsitson.hexlore.ui.components.ProgressBar
import com.tsitson.hexlore.ui.components.plural
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.Mono
import com.tsitson.hexlore.ui.theme.MonoLabel

// ------------------------------------------------------------------ Урок

@Composable
fun LessonScreen(vm: MainViewModel, lessonId: String, onBack: () -> Unit, startQuiz: (String) -> Unit) {
    val lesson = CourseCatalog.lesson(lessonId) ?: return
    val course = CourseCatalog.courseOfLesson(lessonId) ?: return
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val bookmarked = bookmarks.any { it.lessonId == lessonId }
    val index = course.lessons.indexOf(lesson)
    val p = progress[lessonId]

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HexTopBar(course.title, onBack) {
            IconButton(onClick = { vm.toggleBookmark(lessonId) }) {
                Icon(
                    if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Закладка",
                    tint = if (bookmarked) HexColors.Amber else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoTag("урок ${index + 1}/${course.lessons.size}")
                MonoTag("${lesson.minutes} мин", MaterialTheme.colorScheme.tertiary)
                if (p?.completed == true) MonoTag("пройден ✓", HexColors.Amber)
            }
            Spacer(Modifier.height(12.dp))
            Text(lesson.title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            lesson.sections.forEach { s ->
                SectionView(s)
                Spacer(Modifier.height(16.dp))
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(20.dp)) {
            GradientButton(
                if (p?.completed == true) "Пройти квиз ещё раз" else "Пройти квиз · ${plural(lesson.quiz.size, "вопрос", "вопроса", "вопросов")}",
                Modifier.fillMaxWidth(), icon = Icons.Filled.Quiz
            ) { startQuiz(lessonId) }
        }
    }
}

@Composable
private fun SectionView(s: Section) {
    when (s) {
        is Section.Text -> Column {
            if (s.title != null) {
                Text(s.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
            }
            Text(s.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp), color = MaterialTheme.colorScheme.onSurface.copy(0.9f))
        }
        is Section.Code -> Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF060A14))
                .border(1.dp, HexColors.Mint.copy(0.25f), RoundedCornerShape(16.dp))
        ) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF0D1426)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(HexColors.Danger, HexColors.Amber, HexColors.Mint).forEach {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(it)); Spacer(Modifier.width(5.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(s.caption, style = MonoLabel, color = Color(0xFF8A96B5), maxLines = 1)
            }
            Text(
                s.code, fontFamily = Mono, fontSize = 13.sp, lineHeight = 20.sp, color = HexColors.Mint,
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(14.dp)
            )
        }
        is Section.Tip -> Callout(Icons.Filled.Lightbulb, MaterialTheme.colorScheme.primary, s.body)
        is Section.Warning -> Callout(Icons.Filled.WarningAmber, HexColors.Amber, s.body)
    }
}

@Composable
private fun Callout(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(color.copy(0.10f))
            .border(1.dp, color.copy(0.35f), RoundedCornerShape(16.dp)).padding(14.dp)
    ) {
        Icon(icon, null, tint = color)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

// ------------------------------------------------------------------ Квиз

@Composable
fun QuizScreen(main: MainViewModel, vm: QuizViewModel, title: String, onClose: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.outcome) {
        s.outcome?.unlocked?.forEach { main.announce(it) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Закрыть") }
            if (!s.finished) {
                ProgressBar((s.index + if (s.answered) 1 else 0).toFloat() / s.questions.size.coerceAtLeast(1), Modifier.weight(1f), height = 10.dp)
                Spacer(Modifier.width(12.dp))
                Text("${s.index + 1}/${s.questions.size}", style = MonoLabel.copy(fontSize = 13.sp))
                Spacer(Modifier.width(12.dp))
            } else {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
        }

        if (s.finished && s.outcome != null) {
            QuizResult(s.outcome!!, s.isDaily, onRetry = vm::restart, onClose = onClose)
            return@Column
        }
        val q = s.current ?: return@Column

        AnimatedContent(
            targetState = s.index,
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) },
            label = "question",
            modifier = Modifier.weight(1f)
        ) { _ ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                MonoTag(if (s.isDaily) "задача дня" else title)
                Spacer(Modifier.height(14.dp))
                Text(q.source.text, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(20.dp))
                q.options.forEachIndexed { i, opt ->
                    val state = when {
                        !s.answered -> if (s.selected == i) OptionState.Selected else OptionState.Idle
                        i == q.correct -> OptionState.Correct
                        s.selected == i -> OptionState.Wrong
                        else -> OptionState.Idle
                    }
                    OptionCard("ABCD"[i % 4], opt, state) { vm.select(i) }
                    Spacer(Modifier.height(10.dp))
                }
                AnimatedVisibility(s.answered) {
                    val right = s.selected == q.correct
                    Column(
                        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp))
                            .background((if (right) HexColors.Mint else HexColors.Danger).copy(0.12f)).padding(16.dp)
                    ) {
                        Text(if (right) "✓ Верно!" else "✗ Неверно", fontWeight = FontWeight.Bold, color = if (right) MaterialTheme.colorScheme.primary else HexColors.Danger)
                        Spacer(Modifier.height(4.dp))
                        Text(q.source.explanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        Box(Modifier.fillMaxWidth().padding(20.dp)) {
            when {
                s.saving -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !s.answered -> GradientButton("Проверить", Modifier.fillMaxWidth(), enabled = s.selected != null) { vm.check() }
                else -> GradientButton(if (s.index == s.questions.lastIndex) "Завершить" else "Далее", Modifier.fillMaxWidth()) { vm.next() }
            }
        }
    }
}

private enum class OptionState { Idle, Selected, Correct, Wrong }

@Composable
private fun OptionCard(letter: Char, text: String, state: OptionState, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val border by animateColorAsState(
        when (state) {
            OptionState.Idle -> MaterialTheme.colorScheme.outlineVariant
            OptionState.Selected -> HexColors.Cyan
            OptionState.Correct -> primary
            OptionState.Wrong -> HexColors.Danger
        }, label = "border"
    )
    val bg = when (state) {
        OptionState.Idle -> MaterialTheme.colorScheme.surfaceContainer
        OptionState.Selected -> HexColors.Cyan.copy(0.10f)
        OptionState.Correct -> primary.copy(0.14f)
        OptionState.Wrong -> HexColors.Danger.copy(0.12f)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg)
            .border(2.dp, border, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val letterColor = if (state == OptionState.Idle) MaterialTheme.colorScheme.onSurfaceVariant else border
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(letterColor.copy(0.15f)), contentAlignment = Alignment.Center) {
            Text(letter.toString(), fontFamily = Mono, fontWeight = FontWeight.Bold, color = letterColor)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun QuizResult(o: com.tsitson.hexlore.data.QuizOutcome, isDaily: Boolean, onRetry: () -> Unit, onClose: () -> Unit) {
    val ratio = o.correct.toFloat() / o.total
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(ratio, tween(1200)) }
    val perfect = o.correct == o.total

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            val track = MaterialTheme.colorScheme.onSurface.copy(0.08f)
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val inset = stroke / 2
                drawArc(track, -90f, 360f, false, Offset(inset, inset), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                drawArc(
                    Brush.sweepGradient(listOf(HexColors.Mint, HexColors.Cyan, HexColors.Violet, HexColors.Mint)),
                    -90f, 360f * anim.value, false, Offset(inset, inset), Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${(anim.value * 100).toInt()}%", style = MaterialTheme.typography.displaySmall)
                Text("${o.correct} из ${o.total}", style = MonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            when {
                perfect -> "Безупречно! 🎯"
                o.passed -> "Урок пройден! 🎉"
                isDaily -> "Почти! Загляните в уроки 📚"
                else -> "Нужно ещё немного практики"
            },
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                isDaily -> "Возвращайтесь завтра за новой задачей"
                o.passed -> "Следующий урок курса открыт"
                else -> "Для зачёта нужно не меньше 60% правильных ответов"
            },
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HexCard(Modifier.weight(1f)) {
                Text("+${o.xpGained}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text(if (o.xpGained == 0 && !isDaily) "XP (рекорд не побит)" else "XP получено", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (o.newLevel != null) HexCard(Modifier.weight(1f)) {
                Text("LVL ${o.newLevel}", style = MaterialTheme.typography.headlineSmall, color = HexColors.Violet)
                Text(Levels.title(o.newLevel), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (o.unlocked.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Новые достижения", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            o.unlocked.forEach { a ->
                HexCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.emoji, fontSize = 28.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(a.title, style = MaterialTheme.typography.titleSmall)
                            Text(a.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(if (isDaily) "На главную" else "Продолжить", Modifier.fillMaxWidth(), onClick = onClose)
        if (!isDaily) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Пройти заново")
            }
        }
    }
}
