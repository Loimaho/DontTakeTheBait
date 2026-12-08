package com.tsitson.hexlore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.data.content.Category
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.Difficulty
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.components.CourseBadge
import com.tsitson.hexlore.ui.components.EmptyState
import com.tsitson.hexlore.ui.components.HexCard
import com.tsitson.hexlore.ui.components.MonoTag
import com.tsitson.hexlore.ui.components.ProgressBar
import com.tsitson.hexlore.ui.components.plural
import com.tsitson.hexlore.ui.components.brush
import com.tsitson.hexlore.ui.components.vector
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.MonoLabel

fun Difficulty.color(): Color = when (this) {
    Difficulty.BEGINNER -> HexColors.Mint
    Difficulty.INTERMEDIATE -> HexColors.Amber
    Difficulty.ADVANCED -> HexColors.Danger
}

@Composable
fun CatalogScreen(vm: MainViewModel, padding: PaddingValues, openCourse: (String) -> Unit) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }

    val q = query.trim().lowercase()
    val filtered = CourseCatalog.courses.filter { c ->
        (category == null || c.category == category) &&
            (q.isEmpty() || c.title.lowercase().contains(q) || c.description.lowercase().contains(q) ||
                c.lessons.any { it.title.lowercase().contains(q) })
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Каталог", style = MaterialTheme.typography.headlineLarge)
            Text("${plural(CourseCatalog.courses.size, "курс", "курса", "курсов")} · ${plural(CourseCatalog.allLessons.size, "урок", "урока", "уроков")} · ${plural(CourseCatalog.allQuestions.size, "вопрос", "вопроса", "вопросов")}",
                style = MonoLabel, color = MaterialTheme.colorScheme.primary)
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Поиск курсов и уроков") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = if (query.isNotEmpty()) { { IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Очистить") } } } else null,
                singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(category == null, { category = null }, { Text("Все") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                }
                items(Category.entries) { cat ->
                    FilterChip(category == cat, { category = if (category == cat) null else cat }, { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                }
            }
        }
        if (filtered.isEmpty()) item { EmptyState("🔍", "Ничего не найдено", "Попробуйте другой запрос или категорию") }
        items(filtered, key = { it.id }) { c ->
            val done = vm.completedCount(c, progress)
            HexCard(onClick = { openCourse(c.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CourseBadge(c, 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                        Text(c.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(c.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoTag(c.difficulty.label, c.difficulty.color())
                    MonoTag(c.category.label, MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.weight(1f))
                    Text("$done/${c.lessons.size}", style = MonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                ProgressBar(done.toFloat() / c.lessons.size, Modifier.fillMaxWidth(), height = 6.dp, brush = c.brush())
            }
        }
    }
}

@Composable
fun CourseDetailScreen(vm: MainViewModel, courseId: String, onBack: () -> Unit, openLesson: (String) -> Unit) {
    val course = CourseCatalog.course(courseId) ?: return
    val progress by vm.progress.collectAsStateWithLifecycle()
    val done = vm.completedCount(course, progress)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box(Modifier.fillMaxWidth().background(course.brush()).statusBarsPadding().padding(bottom = 24.dp)) {
                Icon(course.icon.vector(), null, tint = Color.White.copy(alpha = 0.15f), modifier = Modifier.size(180.dp).align(Alignment.TopEnd).padding(top = 8.dp))
                Column(Modifier.padding(horizontal = 20.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(course.category.label.uppercase(), style = MonoLabel, color = Color.White.copy(0.8f))
                    Text(course.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(course.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(0.9f))
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        HeaderStat("${course.lessons.size}", "уроков")
                        HeaderStat("${course.totalMinutes} мин", "длительность")
                        HeaderStat(course.difficulty.label, "уровень")
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(0.25f))) {
                        Box(Modifier.fillMaxWidth(done.toFloat() / course.lessons.size).height(8.dp).clip(RoundedCornerShape(50)).background(Color.White))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Пройдено $done из ${course.lessons.size}", color = Color.White.copy(0.85f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Программа курса", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp))
        }
        itemsIndexed(course.lessons, key = { _, l -> l.id }) { i, lesson ->
            val p = progress[lesson.id]
            val unlocked = vm.isUnlocked(course, i, progress)
            val completed = p?.completed == true
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, if (completed) MaterialTheme.colorScheme.primary.copy(0.5f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .clickable(enabled = unlocked) { openLesson(lesson.id) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(
                        when {
                            completed -> MaterialTheme.colorScheme.primary
                            unlocked -> MaterialTheme.colorScheme.primary.copy(0.15f)
                            else -> MaterialTheme.colorScheme.onSurface.copy(0.08f)
                        }
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        completed -> Icon(Icons.Filled.Check, "Пройден", tint = MaterialTheme.colorScheme.onPrimary)
                        unlocked -> Text("${i + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        else -> Icon(Icons.Filled.Lock, "Закрыт", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text("${lesson.minutes} мин · ${plural(lesson.quiz.size, "вопрос", "вопроса", "вопросов")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (p != null) {
                    Text("${p.bestCorrect}/${p.total}", style = MonoLabel.copy(fontSize = 13.sp), color = if (p.bestCorrect == p.total) HexColors.Amber else MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Text(
                "Следующий урок открывается, когда вы ответите правильно хотя бы на 60% вопросов квиза.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp).navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun HeaderStat(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White.copy(0.75f), style = MaterialTheme.typography.bodySmall)
    }
}
