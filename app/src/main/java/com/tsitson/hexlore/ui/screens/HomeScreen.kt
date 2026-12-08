package com.tsitson.hexlore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.domain.Achievement
import com.tsitson.hexlore.domain.Levels
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.components.Avatar
import com.tsitson.hexlore.ui.components.CourseBadge
import com.tsitson.hexlore.ui.components.HexCard
import com.tsitson.hexlore.ui.components.MonoTag
import com.tsitson.hexlore.ui.components.ProgressBar
import com.tsitson.hexlore.ui.components.SectionTitle
import com.tsitson.hexlore.ui.components.StatTile
import com.tsitson.hexlore.ui.components.brush
import com.tsitson.hexlore.ui.components.vector
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.MonoLabel
import java.time.LocalTime

@Composable
fun HomeScreen(
    vm: MainViewModel,
    padding: PaddingValues,
    openCourse: (String) -> Unit,
    openLesson: (String) -> Unit,
    openDaily: () -> Unit,
    openAchievements: () -> Unit,
    openCatalog: () -> Unit,
    openProfile: () -> Unit,
) {
    val user by vm.user.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val u = user ?: return
    val level = Levels.levelFor(u.xp)
    val completed = progress.values.count { it.completed }
    val next = vm.nextLesson(progress)
    val dailyDone = vm.dailyDoneToday()

    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$greeting,", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(u.displayName, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Avatar(u.avatar, 52.dp, Modifier.clickable(onClick = openProfile))
            }
        }
        // Карточка уровня
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0E3B2E), Color(0xFF1B1446))))
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("LVL $level", style = MonoLabel.copy(fontSize = 13.sp), color = HexColors.Mint)
                        Spacer(Modifier.width(8.dp))
                        Text("·  ${Levels.title(level)}", color = Color.White.copy(0.8f), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${u.xp}", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(" XP", style = MaterialTheme.typography.titleMedium, color = HexColors.Mint, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressBar(Levels.progress(u.xp), Modifier.fillMaxWidth(), height = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Text("До уровня ${level + 1}: ${Levels.xpToNext(u.xp)} XP", color = Color.White.copy(0.7f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("${u.streak}", "дней подряд", HexColors.Amber, Modifier.weight(1f), "🔥")
                StatTile("$completed/${CourseCatalog.allLessons.size}", "уроков", MaterialTheme.colorScheme.primary, Modifier.weight(1f), "📘")
                StatTile("${achievements.size}", "наград", HexColors.Violet, Modifier.weight(1f), "🏆")
            }
        }
        // Продолжить обучение
        if (next != null) item {
            val (course, idx) = next
            val lesson = course.lessons[idx]
            HexCard(onClick = { openLesson(lesson.id) }) {
                MonoTag(if (progress.isEmpty()) "начните здесь" else "продолжить")
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CourseBadge(course, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${course.title} · урок ${idx + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, "Начать", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ProgressBar(vm.completedCount(course, progress).toFloat() / course.lessons.size, Modifier.fillMaxWidth(), brush = course.brush())
            }
        }
        // Задача дня
        item {
            HexCard(onClick = if (dailyDone) null else openDaily) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (dailyDone) "✅" else "⚡", fontSize = 30.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Задача дня", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (dailyDone) "Выполнено! Новая задача появится завтра" else "Один вопрос — +30 XP и серия дней",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!dailyDone) Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.primary)
                    else Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { SectionTitle("Курсы", action = "Все", onAction = openCatalog) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(end = 8.dp)) {
                items(CourseCatalog.courses, key = { it.id }) { c ->
                    val done = vm.completedCount(c, progress)
                    Column(
                        Modifier.width(200.dp).height(176.dp).clip(RoundedCornerShape(22.dp))
                            .background(c.brush()).clickable { openCourse(c.id) }.padding(16.dp)
                    ) {
                        Icon(c.icon.vector(), null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.weight(1f))
                        Text(c.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2, lineHeight = 21.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("$done из ${c.lessons.size} уроков", color = Color.White.copy(0.85f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(0.25f))) {
                            Box(Modifier.fillMaxWidth(done.toFloat() / c.lessons.size).height(5.dp).clip(RoundedCornerShape(50)).background(Color.White))
                        }
                    }
                }
            }
        }
        item { SectionTitle("Достижения", action = "Все", onAction = openAchievements) }
        item {
            val unlocked = achievements.mapNotNull { Achievement.byId(it.achievementId) }
            if (unlocked.isEmpty()) {
                HexCard(onClick = openAchievements) {
                    Text("Пока нет достижений", style = MaterialTheme.typography.titleSmall)
                    Text("Пройдите первый урок, чтобы получить «Первый шаг» 🚀", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(unlocked) { a ->
                        HexCard(Modifier.width(120.dp), onClick = openAchievements, padding = 12.dp) {
                            Text(a.emoji, fontSize = 28.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(a.title, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}
