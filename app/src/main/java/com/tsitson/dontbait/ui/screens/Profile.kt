package com.tsitson.dontbait.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.dontbait.BuildInfo
import com.tsitson.dontbait.data.BaitRepository
import com.tsitson.dontbait.data.ThemeMode
import com.tsitson.dontbait.domain.Achievement
import com.tsitson.dontbait.domain.AiGate
import com.tsitson.dontbait.domain.Levels
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.components.Avatar
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.InkBar
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.Stamp
import com.tsitson.dontbait.ui.components.StatCell
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.theme.desk

// ================================================================== профиль

@Composable
fun ProfileScreen(main: MainViewModel, pad: PaddingValues, openPassport: () -> Unit, openSettings: () -> Unit, openAbout: () -> Unit) {
    val dk = desk
    val user by main.user.collectAsStateWithLifecycle()
    val attempts by main.attempts.collectAsStateWithLifecycle()
    val achievements by main.achievements.collectAsStateWithLifecycle()
    val u = user ?: return
    val level = Levels.levelFor(u.xp)
    val shifts = attempts.count { it.lessonId == BaitRepository.SHIFT_ID }
    val won = main.wonScenarios(attempts).size
    var edit by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(pad).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 24.dp)
    ) {
        // жетон детектива
        Sheet(Modifier.fillMaxWidth(), onClick = { edit = true }, padding = PaddingValues(20.dp)) {
            Eyebrow("ПОЛИЦИЯ БЭЙПОРТА · ОТДЕЛ МОШЕННИЧЕСТВ")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(u.displayName, u.avatar, 72.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.displayName, style = MaterialTheme.typography.headlineSmall, color = dk.ink)
                    Text("@${u.username}", style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
                    Text(Levels.title(level), style = MaterialTheme.typography.titleSmall, color = dk.ochre)
                }
            }
            Spacer(Modifier.height(14.dp))
            InkBar(Levels.progress(u.xp), color = dk.ochre)
            Text("${u.xp} XP · до следующего звания ${Levels.xpToNext(u.xp)}", style = MaterialTheme.typography.labelSmall, color = dk.inkSoft, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth()) {
            StatCell("$shifts", "смен", Modifier.weight(1f))
            StatCell("$won", "переписок\nвыиграно", Modifier.weight(1f))
            StatCell("${u.streak}", "${days(u.streak)} подряд", Modifier.weight(1f), color = dk.ochre)
            StatCell("${u.bestStreak}", "рекорд\nсерии", Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        Sheet(Modifier.fillMaxWidth(), onClick = openPassport) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Паспорт отметок", style = MaterialTheme.typography.titleMedium, color = dk.ink)
                    Text("${achievements.count { Achievement.byId(it.achievementId) != null }} из ${Achievement.entries.size} штампов", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                }
                Text("→", style = MaterialTheme.typography.headlineSmall, color = dk.teal)
            }
        }
        Spacer(Modifier.height(10.dp))
        Sheet(Modifier.fillMaxWidth(), onClick = openSettings) { Text("Настройки", style = MaterialTheme.typography.titleMedium, color = dk.ink) }
        Spacer(Modifier.height(10.dp))
        Sheet(Modifier.fillMaxWidth(), onClick = openAbout) { Text("О приложении", style = MaterialTheme.typography.titleMedium, color = dk.ink) }
        Spacer(Modifier.height(20.dp))
        PillButton("Выйти из аккаунта", main::logout, Modifier.fillMaxWidth(), ink = Ink.Quiet)
    }

    if (edit) EditProfile(u.displayName, u.avatar, onDismiss = { edit = false }) { n, a -> main.updateProfile(n, a); edit = false }
}

@Composable
private fun EditProfile(name: String, avatar: Int, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    val dk = desk
    var n by remember { mutableStateOf(name) }
    var a by remember { mutableStateOf(avatar) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = dk.sheet,
        title = { Text("Жетон") },
        text = {
            Column {
                OutlinedTextField(n, { n = it }, label = { Text("Имя") }, singleLine = true)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..7).forEach { i ->
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(if (i == a) dk.tealSoft else Color.Transparent)
                                .clickableNoRipple { a = i }.padding(3.dp)
                        ) { Avatar(n, i, 28.dp) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(n, a) }) { Text("Сохранить", color = dk.teal) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = dk.inkSoft) } },
    )
}

// ================================================================== паспорт

@Composable
fun PassportScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val got by main.achievements.collectAsStateWithLifecycle()
    val ids = got.map { it.achievementId }.toSet()
    val colors = listOf(dk.teal, dk.signal, dk.ochre, Color(0xFF4F6D8A))
    Column(Modifier.fillMaxSize()) {
        TopBar("Паспорт отметок", onBack)
        Text(
            "Каждая отметка ставится за поступок, а не за время в приложении.",
            style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft, modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(Achievement.entries.toList()) { a ->
                val has = a.name in ids
                val c = colors[a.ordinal % colors.size]
                Column(
                    Modifier.fillMaxWidth().aspectRatio(0.95f).clip(RoundedCornerShape(16.dp)).background(dk.sheet)
                        .drawBehind {
                            if (!has) drawRoundRect(
                                dk.inkFaint, style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
                                cornerRadius = CornerRadius(16.dp.toPx())
                            )
                        }
                        .then(if (has) Modifier.border(1.dp, dk.sheetEdge, RoundedCornerShape(16.dp)) else Modifier)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    if (has) Stamp(a.title, c, angle = (a.ordinal % 5 - 2) * 4f, animate = false, seed = a.ordinal)
                    else Text(a.title, style = MaterialTheme.typography.titleSmall, color = dk.inkFaint, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(a.description, style = MaterialTheme.typography.bodySmall, color = if (has) dk.inkSoft else dk.inkFaint, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ================================================================== рейтинг

@Composable
fun RatingScreen(main: MainViewModel, pad: PaddingValues) {
    val dk = desk
    val board by main.leaderboard.collectAsStateWithLifecycle()
    val me by main.user.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(pad).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 24.dp)
    ) {
        Text("Рейтинг", style = MaterialTheme.typography.headlineLarge, color = dk.ink)
        Text("Детективы этого устройства и учебная лига", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
        Spacer(Modifier.height(16.dp))
        board.forEachIndexed { i, u ->
            val mine = u.id == me?.id
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (mine) dk.tealSoft else if (i < 3) dk.sheet else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${i + 1}", style = if (i < 3) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    color = if (i < 3) dk.ochre else dk.inkSoft, modifier = Modifier.width(36.dp)
                )
                Avatar(u.displayName, u.avatar, 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.displayName + if (mine) " (вы)" else "", style = MaterialTheme.typography.titleSmall, color = dk.ink, maxLines = 1)
                    Text(Levels.title(Levels.levelFor(u.xp)), style = MaterialTheme.typography.bodySmall, color = dk.inkSoft, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${u.xp}", style = MaterialTheme.typography.titleMedium, color = dk.ink)
                    Text("серия ${u.streak}", style = MaterialTheme.typography.labelSmall, color = dk.inkFaint)
                }
            }
        }
    }
}

// ================================================================== настройки

@Composable
fun SettingsScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val theme by main.theme.collectAsStateWithLifecycle()
    val prefs = main.repo.prefs
    var sound by remember { mutableStateOf(prefs.sound) }
    var haptics by remember { mutableStateOf(prefs.haptics) }
    var ai by remember { mutableStateOf(prefs.aiEnabled) }
    var reminder by remember { mutableStateOf(prefs.reminder) }
    val context = androidx.compose.ui.platform.LocalContext.current
    fun setReminder(on: Boolean) {
        reminder = on; prefs.reminder = on
        if (on) com.tsitson.dontbait.data.Reminder.schedule(context) else com.tsitson.dontbait.data.Reminder.cancel(context)
    }
    val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { ok -> if (ok) setReminder(true) else main.notify("Без разрешения на уведомления напоминание не придёт") }
    var confirm by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBar("Настройки", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Eyebrow("Оформление")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { m ->
                    PillButton(m.label, { main.setTheme(m) }, Modifier.weight(1f), ink = if (m == theme) Ink.Teal else Ink.Quiet)
                }
            }
            Spacer(Modifier.height(20.dp))
            Eyebrow("Ощущения")
            Toggle("Звуки", "Штамп, флажки, сообщения", sound) { sound = it; prefs.sound = it }
            Toggle("Вибрация", "Отклик на штамп и ответы", haptics) { haptics = it; prefs.haptics = it }
            Spacer(Modifier.height(12.dp))
            Eyebrow("Напоминание")
            Toggle("Вечерняя смена", "В 19:00, только если сегодня смена ещё не отработана", reminder) { on ->
                when {
                    !on -> setReminder(false)
                    com.tsitson.dontbait.data.Reminder.canNotify(context) -> setReminder(true)
                    else -> askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            Spacer(Modifier.height(12.dp))
            Eyebrow("Собеседник")
            Toggle(
                "ИИ-мошенник",
                if (AiGate.configured) "Gemini отвечает на любые ваши слова. Без сети включается сценарий."
                else "Ключи Firebase не заданы, переписки идут по сценарию.",
                ai && AiGate.configured, enabled = AiGate.configured
            ) { ai = it; prefs.aiEnabled = it }
            Spacer(Modifier.height(24.dp))
            Eyebrow("Данные")
            Spacer(Modifier.height(8.dp))
            PillButton("Сбросить прогресс", { confirm = "reset" }, Modifier.fillMaxWidth(), ink = Ink.Quiet)
            Spacer(Modifier.height(8.dp))
            PillButton("Удалить аккаунт", { confirm = "delete" }, Modifier.fillMaxWidth(), ink = Ink.Outline)
        }
    }
    confirm?.let { what ->
        AlertDialog(
            onDismissRequest = { confirm = null }, containerColor = dk.sheet,
            title = { Text(if (what == "reset") "Сбросить прогресс?" else "Удалить аккаунт?") },
            text = { Text(if (what == "reset") "Очки, серия, отметки и повторения обнулятся." else "Аккаунт и весь прогресс будут удалены с этого устройства.") },
            confirmButton = {
                TextButton(onClick = { if (what == "reset") main.resetProgress() else main.deleteAccount(); confirm = null }) {
                    Text(if (what == "reset") "Сбросить" else "Удалить", color = dk.signal)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена", color = dk.inkSoft) } }
        )
    }
}

@Composable
private fun Toggle(title: String, sub: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val dk = desk
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = dk.ink)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            value, onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = dk.teal, checkedThumbColor = dk.onTeal, uncheckedTrackColor = dk.shade, uncheckedBorderColor = dk.sheetEdge, uncheckedThumbColor = dk.inkSoft)
        )
    }
}

// ================================================================== о приложении

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val dk = desk
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopBar("О приложении", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Не ведись", style = MaterialTheme.typography.displayMedium, color = dk.ink)
            Text("версия ${BuildInfo.VERSION}", style = MaterialTheme.typography.labelMedium, color = dk.teal)
            Spacer(Modifier.height(10.dp))
            Text(
                "Игра-тренажёр: вы детектив отдела по борьбе с мошенничеством в вымышленном Бэйпорте. Разбираете сообщения, письма и сайты, переписываетесь с мошенниками, спасаете родных и ловите Призрака.",
                style = MaterialTheme.typography.bodyLarge, color = dk.ink
            )
            Spacer(Modifier.height(20.dp))
            Sheet(Modifier.fillMaxWidth()) {
                Eyebrow("Автор")
                Text(BuildInfo.AUTHOR, style = MaterialTheme.typography.titleMedium, color = dk.ink)
                Text("Разработка, дизайн, сценарии", style = MaterialTheme.typography.bodySmall, color = dk.inkSoft)
                Spacer(Modifier.height(12.dp))
                Info("Преподаватель", BuildInfo.TEACHER)
                Info("Дисциплина", "Разработка мобильных приложений")
                Info("Программа", "6B06102 Computer Science")
                Info("Университет", "Satbayev University, Алматы")
                Info("Год", "2026")
            }
            Spacer(Modifier.height(12.dp))
            Sheet(Modifier.fillMaxWidth()) {
                Eyebrow("Технологии")
                Text(
                    "Kotlin, Jetpack Compose, Material 3 Expressive, Room, Navigation, Firebase AI Logic (Gemini), SoundPool и тактильный отклик.",
                    style = MaterialTheme.typography.bodyMedium, color = dk.ink
                )
            }
            Spacer(Modifier.height(12.dp))
            PillButton("Исходный код на GitHub", {
                context.startActivity(Intent(Intent.ACTION_VIEW, BuildInfo.REPO_URL.toUri()))
            }, Modifier.fillMaxWidth(), ink = Ink.Quiet)
            Spacer(Modifier.height(16.dp))
            Text(
                "Бэйпорт, его банки, магазины, люди и сайты выдуманы, совпадения случайны. Схемы обмана настоящие, а советы в разделе «Меня обманули» даны для Казахстана.",
                style = MaterialTheme.typography.bodySmall, color = dk.inkFaint
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = desk.inkSoft, modifier = Modifier.width(130.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = desk.ink, modifier = Modifier.weight(1f))
    }
}
