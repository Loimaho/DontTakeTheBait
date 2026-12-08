package com.tsitson.hexlore.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.BuildInfo
import com.tsitson.hexlore.R
import com.tsitson.hexlore.data.ThemeMode
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.domain.Achievement
import com.tsitson.hexlore.domain.Levels
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.components.Avatar
import com.tsitson.hexlore.ui.components.AvatarEmojis
import com.tsitson.hexlore.ui.components.CourseBadge
import com.tsitson.hexlore.ui.components.EmptyState
import com.tsitson.hexlore.ui.components.GradientButton
import com.tsitson.hexlore.ui.components.HexCard
import com.tsitson.hexlore.ui.components.HexTopBar
import com.tsitson.hexlore.ui.components.MonoTag
import com.tsitson.hexlore.ui.components.ProgressBar
import com.tsitson.hexlore.ui.components.StatTile
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.MonoLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

// ------------------------------------------------------------------ Рейтинг

@Composable
fun LeaderboardScreen(vm: MainViewModel, padding: PaddingValues) {
    val board by vm.leaderboard.collectAsStateWithLifecycle()
    val me by vm.user.collectAsStateWithLifecycle()
    val myRank = board.indexOfFirst { it.id == me?.id } + 1

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Рейтинг", style = MaterialTheme.typography.headlineLarge)
            Text("> лига «Кибер-степь» · сезон 1", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }
        if (board.size >= 3) item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                listOf(1, 0, 2).forEach { i ->
                    val u = board[i]
                    val h = listOf(130.dp, 100.dp, 80.dp)[i]
                    val medal = listOf("🥇", "🥈", "🥉")[i]
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(u.avatar, if (i == 0) 64.dp else 52.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(u.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (u.id == me?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        Text("${u.xp} XP", style = MonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(h)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                .background(Brush.verticalGradient(listOf(
                                    listOf(HexColors.Amber, Color(0xFFC0C7D6), Color(0xFFCD7F32))[i].copy(0.55f),
                                    Color.Transparent
                                ))),
                            contentAlignment = Alignment.TopCenter
                        ) { Text(medal, fontSize = 28.sp, modifier = Modifier.padding(top = 10.dp)) }
                    }
                }
            }
        }
        if (myRank > 0) item {
            HexCard(Modifier.fillMaxWidth()) {
                Text("Ваше место: #$myRank из ${board.size}", style = MaterialTheme.typography.titleMedium)
                val above = board.getOrNull(myRank - 2)
                Text(
                    if (above != null) "До ${above.displayName}: ${above.xp - (me?.xp ?: 0) + 1} XP" else "Вы лидер лиги! 👑",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        itemsIndexed(board, key = { _, u -> u.id }) { i, u ->
            val mine = u.id == me?.id
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (mine) MaterialTheme.colorScheme.primary.copy(0.14f) else MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#${i + 1}", style = MonoLabel.copy(fontSize = 14.sp), modifier = Modifier.width(40.dp),
                    color = if (i < 3) HexColors.Amber else MaterialTheme.colorScheme.onSurfaceVariant)
                Avatar(u.avatar, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.displayName + if (mine) " (вы)" else "", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("LVL ${Levels.levelFor(u.xp)} · ${Levels.title(Levels.levelFor(u.xp))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${u.xp}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("🔥 ${u.streak}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Профиль

@Composable
fun ProfileScreen(
    vm: MainViewModel,
    padding: PaddingValues,
    openAchievements: () -> Unit,
    openBookmarks: () -> Unit,
    openSettings: () -> Unit,
    openAbout: () -> Unit,
) {
    val user by vm.user.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val attempts by vm.attempts.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val u = user ?: return
    val level = Levels.levelFor(u.xp)
    val totalQ = attempts.sumOf { it.total }
    val accuracy = if (totalQ == 0) 0 else attempts.sumOf { it.correct } * 100 / totalQ

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(108.dp).clip(CircleShape).background(Brush.sweepGradient(listOf(HexColors.Mint, HexColors.Cyan, HexColors.Violet, HexColors.Mint))).padding(4.dp)) {
                    Avatar(u.avatar, 100.dp)
                }
                Spacer(Modifier.height(10.dp))
                Text(u.displayName, style = MaterialTheme.typography.headlineSmall)
                Text("@${u.username}", style = MonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                MonoTag("LVL $level · ${Levels.title(level)}")
                Spacer(Modifier.height(12.dp))
                ProgressBar(Levels.progress(u.xp), Modifier.fillMaxWidth(0.7f))
                Spacer(Modifier.height(4.dp))
                Text("${u.xp} XP · ещё ${Levels.xpToNext(u.xp)} до LVL ${level + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("${u.streak}", "серия дней", HexColors.Amber, Modifier.weight(1f), "🔥")
                    StatTile("${u.bestStreak}", "рекорд серии", HexColors.Amber, Modifier.weight(1f), "🏅")
                    StatTile("$accuracy%", "точность", HexColors.Cyan, Modifier.weight(1f), "🎯")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("${progress.values.count { it.completed }}", "уроков", MaterialTheme.colorScheme.primary, Modifier.weight(1f), "📘")
                    StatTile("${attempts.size}", "квизов", MaterialTheme.colorScheme.primary, Modifier.weight(1f), "📝")
                    StatTile("${achievements.size}/${Achievement.entries.size}", "наград", HexColors.Violet, Modifier.weight(1f), "🏆")
                }
            }
        }
        item {
            HexCard(Modifier.fillMaxWidth()) {
                Text("Активность за неделю", style = MaterialTheme.typography.titleMedium)
                Text("XP по дням", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                WeekChart(attempts.map { it.timestamp to it.xpGained })
            }
        }
        item {
            HexCard(Modifier.fillMaxWidth(), padding = 4.dp) {
                MenuRow(Icons.Filled.EmojiEvents, "Достижения", "${achievements.size} из ${Achievement.entries.size}", openAchievements)
                MenuRow(Icons.Filled.Bookmark, "Закладки", "${bookmarks.size}", openBookmarks)
                MenuRow(Icons.Filled.Settings, "Настройки", null, openSettings)
                MenuRow(Icons.Filled.Info, "О приложении", null, openAbout)
                MenuRow(Icons.AutoMirrored.Filled.Logout, "Выйти из аккаунта", null, vm::logout, danger = true)
            }
        }
    }
}

@Composable
private fun WeekChart(points: List<Pair<Long, Int>>) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val values = days.map { d -> points.filter { Instant.ofEpochMilli(it.first).atZone(zone).toLocalDate() == d }.sumOf { it.second } }
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(10)
    val track = MaterialTheme.colorScheme.onSurface.copy(0.06f)
    Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        days.forEachIndexed { i, d ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (values[i] > 0) "${values[i]}" else "", style = MonoLabel.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(Modifier.width(22.dp).height(90.dp)) {
                    drawRoundRect(track, cornerRadius = CornerRadius(8.dp.toPx()))
                    val h = size.height * values[i] / max
                    if (h > 0) drawRoundRect(
                        Brush.verticalGradient(listOf(HexColors.Cyan, HexColors.Mint)),
                        topLeft = Offset(0f, size.height - h), size = Size(size.width, h), cornerRadius = CornerRadius(8.dp.toPx())
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru")),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, value: String?, onClick: () -> Unit, danger: Boolean = false) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (danger) color else MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = MonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!danger) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ------------------------------------------------------------------ Достижения

@Composable
fun AchievementsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val list by vm.achievements.collectAsStateWithLifecycle()
    val unlocked = list.associateBy { it.achievementId }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HexTopBar("Достижения", onBack)
        Text(
            "Открыто ${unlocked.size} из ${Achievement.entries.size}",
            style = MonoLabel, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyVerticalGrid(
            GridCells.Fixed(2),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.navigationBarsPadding()
        ) {
            items(Achievement.entries) { a ->
                val got = unlocked[a.name]
                HexCard(Modifier.height(168.dp).alpha(if (got != null) 1f else 0.45f)) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (got != null) HexColors.Amber.copy(0.18f) else MaterialTheme.colorScheme.onSurface.copy(0.06f)),
                        contentAlignment = Alignment.Center
                    ) { Text(if (got != null) a.emoji else "🔒", fontSize = 26.sp) }
                    Spacer(Modifier.height(10.dp))
                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                    Text(a.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                    if (got != null) {
                        Spacer(Modifier.weight(1f))
                        val d = Instant.ofEpochMilli(got.unlockedAt).atZone(ZoneId.systemDefault()).toLocalDate()
                        Text("✓ ${d.dayOfMonth}.${"%02d".format(d.monthValue)}.${d.year}", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Закладки

@Composable
fun BookmarksScreen(vm: MainViewModel, onBack: () -> Unit, openLesson: (String) -> Unit) {
    val list by vm.bookmarks.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HexTopBar("Закладки", onBack)
        if (list.isEmpty()) {
            EmptyState("🔖", "Закладок пока нет", "Нажмите на значок закладки в уроке, чтобы вернуться к нему позже")
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.lessonId }) { b ->
                val lesson = CourseCatalog.lesson(b.lessonId) ?: return@items
                val course = CourseCatalog.courseOfLesson(b.lessonId) ?: return@items
                HexCard(Modifier.fillMaxWidth(), onClick = { openLesson(b.lessonId) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CourseBadge(course, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                            Text(course.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.Bookmark, null, tint = HexColors.Amber)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Настройки

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val user by vm.user.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val u = user ?: return
    var name by rememberSaveable(u.id) { mutableStateOf(u.displayName) }
    var avatar by rememberSaveable(u.id) { mutableIntStateOf(u.avatar) }
    var confirm by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HexTopBar("Настройки", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HexCard(Modifier.fillMaxWidth()) {
                Text("Профиль", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                HexField(name, { name = it }, "Имя", Icons.Filled.Badge)
                Spacer(Modifier.height(12.dp))
                Text("Аватар", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarEmojis.indices.forEach { i ->
                        Box(
                            Modifier.clip(CircleShape)
                                .border(3.dp, if (avatar == i) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                                .clickable { avatar = i }.padding(3.dp)
                        ) { Avatar(i, 48.dp) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                GradientButton("Сохранить", Modifier.fillMaxWidth()) { vm.updateProfile(name, avatar) }
            }
            HexCard(Modifier.fillMaxWidth()) {
                Text("Тема оформления", style = MaterialTheme.typography.titleMedium)
                ThemeMode.entries.forEach { m ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { vm.setTheme(m) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(theme == m, { vm.setTheme(m) })
                        Text(m.label)
                    }
                }
            }
            HexCard(Modifier.fillMaxWidth(), padding = 4.dp) {
                MenuRow(Icons.Filled.RestartAlt, "Сбросить прогресс", null, { confirm = "reset" })
                MenuRow(Icons.Filled.DeleteForever, "Удалить аккаунт", null, { confirm = "delete" }, danger = true)
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    confirm?.let { action ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (action == "reset") "Сбросить прогресс?" else "Удалить аккаунт?") },
            text = {
                Text(
                    if (action == "reset") "XP, пройденные уроки, серия и достижения будут обнулены. Действие нельзя отменить."
                    else "Аккаунт и все данные будут удалены с устройства без возможности восстановления."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (action == "reset") vm.resetProgress() else vm.deleteAccount()
                    confirm = null
                }) { Text(if (action == "reset") "Сбросить" else "Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } }
        )
    }
}

// ------------------------------------------------------------------ О приложении

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HexTopBar("О приложении", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(128.dp).clip(RoundedCornerShape(36.dp)).background(HexColors.Night))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Hexlore", style = MaterialTheme.typography.headlineLarge)
                Text("версия ${BuildInfo.VERSION}", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                "Hexlore — мобильная учебная платформа по кибербезопасности. Курсы с теорией и квизами, интерактивная лаборатория, система опыта, серий и достижений помогают изучать информационную безопасность регулярно и с удовольствием.",
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HexCard(Modifier.fillMaxWidth()) {
                Text("Автор", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(0, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(BuildInfo.AUTHOR, style = MaterialTheme.typography.titleMedium)
                        Text("Разработка, дизайн, контент", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                InfoLine("Преподаватель", BuildInfo.TEACHER)
                InfoLine("Дисциплина", "Разработка мобильных приложений")
                InfoLine("Кафедра", "Кибербезопасность")
                InfoLine("Университет", "Satbayev University, Алматы")
                InfoLine("Год", "2026")
            }
            HexCard(Modifier.fillMaxWidth()) {
                Text("Технологии", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Kotlin", "Jetpack Compose", "Material 3", "Room", "KSP", "Navigation Compose", "ViewModel + StateFlow", "Coroutines", "SplashScreen API", "PBKDF2").forEach {
                        MonoTag(it, MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
            HexCard(Modifier.fillMaxWidth(), onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, BuildInfo.REPO_URL.toUri()))
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Code, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Исходный код на GitHub", style = MaterialTheme.typography.titleSmall)
                        Text(BuildInfo.REPO_URL.removePrefix("https://"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, null, Modifier.size(14.dp))
                }
            }
            Text("© 2026 ${BuildInfo.AUTHOR}\nСделано с 💚 и чашкой кофе", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(130.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
