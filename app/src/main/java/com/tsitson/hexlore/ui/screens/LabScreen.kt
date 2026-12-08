package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tsitson.hexlore.domain.LabTools
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.components.HexCard
import com.tsitson.hexlore.ui.components.ProgressBar
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.Mono
import com.tsitson.hexlore.ui.theme.MonoLabel
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor

private enum class LabTool(val title: String, val emoji: String, val hint: String) {
    PASSWORD("Пароль", "🔐", "Оценка энтропии и времени перебора"),
    GENERATOR("Генератор", "🎲", "Криптостойкие случайные пароли"),
    CAESAR("Цезарь", "🏛️", "Шифр сдвига, латиница и кириллица"),
    VIGENERE("Виженер", "📜", "Полиалфавитный шифр с ключом"),
    HASH("Хеши", "#️⃣", "MD5, SHA-1, SHA-256, SHA-512"),
    BASE64("Base64", "🔁", "Кодирование — это не шифрование!")
}

@Composable
fun LabScreen(vm: MainViewModel, padding: PaddingValues) {
    var tool by rememberSaveable { mutableStateOf(LabTool.PASSWORD) }
    var reported by remember { mutableStateOf(false) }
    val used = { if (!reported) { reported = true; vm.labUsed() } }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 12.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Лаборатория", style = MaterialTheme.typography.headlineLarge)
            Text("> практика без риска_", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LabTool.entries) { t ->
                    val selected = t == tool
                    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "b")
                    Column(
                        Modifier.width(112.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(0.12f) else MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.5.dp, border, RoundedCornerShape(18.dp))
                            .clickable { tool = t }.padding(12.dp)
                    ) {
                        Text(t.emoji, fontSize = 24.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(t.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        item {
            Text(tool.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            AnimatedContent(tool, label = "tool") { t ->
                when (t) {
                    LabTool.PASSWORD -> PasswordTool(used)
                    LabTool.GENERATOR -> GeneratorTool(used)
                    LabTool.CAESAR -> CaesarTool(used)
                    LabTool.VIGENERE -> VigenereTool(used)
                    LabTool.HASH -> HashTool(used)
                    LabTool.BASE64 -> Base64Tool(used)
                }
            }
        }
    }
}

@Composable
private fun LabInput(value: String, onChange: (String) -> Unit, label: String, mono: Boolean = false) {
    // Простое поле без лишних рамок — в стиле терминала.
    androidx.compose.material3.OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = if (mono) Mono else null),
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun OutputBox(label: String, value: String) {
    val clipboard = LocalClipboardManager.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF060A14))
            .border(1.dp, HexColors.Mint.copy(0.3f), RoundedCornerShape(14.dp)).padding(start = 14.dp, top = 10.dp, bottom = 12.dp, end = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = MonoLabel, color = Color(0xFF8A96B5), modifier = Modifier.weight(1f))
            IconButton(onClick = { clipboard.setText(AnnotatedString(value)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.ContentCopy, "Копировать", tint = Color(0xFF8A96B5), modifier = Modifier.size(16.dp))
            }
        }
        SelectionContainer {
            Text(value.ifEmpty { "—" }, fontFamily = Mono, color = HexColors.Mint, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(end = 10.dp))
        }
    }
}

@Composable
private fun ModeSwitch(decrypt: Boolean, onChange: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf(false to "Зашифровать", true to "Расшифровать").forEachIndexed { i, (d, label) ->
            SegmentedButton(selected = decrypt == d, onClick = { onChange(d) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
        }
    }
}

@Composable
private fun PasswordTool(used: () -> Unit) {
    var pwd by rememberSaveable { mutableStateOf("") }
    val r = LabTools.analyzePassword(pwd)
    val colors = listOf(HexColors.Danger, Color(0xFFFF8A3D), HexColors.Amber, HexColors.Mint, HexColors.Cyan)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabInput(pwd, { pwd = it; used() }, "Введите пароль для проверки", mono = true)
        Text("Пароль никуда не отправляется и не сохраняется.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HexCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (pwd.isEmpty()) "—" else r.verdict, style = MaterialTheme.typography.titleLarge, color = if (pwd.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else colors[r.score], modifier = Modifier.weight(1f))
                Text("${r.entropyBits.toInt()} бит", style = MonoLabel.copy(fontSize = 14.sp))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(5) { i ->
                    Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(if (pwd.isNotEmpty() && i <= r.score) colors[r.score] else MaterialTheme.colorScheme.onSurface.copy(0.08f)))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Время офлайн-перебора на GPU-ферме:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (pwd.isEmpty()) "—" else r.crackTime, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        HexCard(Modifier.fillMaxWidth()) {
            r.checks.forEach { (label, ok) ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun GeneratorTool(used: () -> Unit) {
    var length by rememberSaveable { mutableIntStateOf(16) }
    var upper by rememberSaveable { mutableStateOf(true) }
    var digits by rememberSaveable { mutableStateOf(true) }
    var symbols by rememberSaveable { mutableStateOf(true) }
    var result by rememberSaveable { mutableStateOf(LabTools.generatePassword(16, true, true, true)) }
    val regen = { result = LabTools.generatePassword(length, upper, digits, symbols); used() }
    val report = LabTools.analyzePassword(result)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutputBox("Пароль", result)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Стойкость: ${report.verdict} · ${report.entropyBits.toInt()} бит", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = regen) { Icon(Icons.Filled.Autorenew, "Сгенерировать", tint = MaterialTheme.colorScheme.primary) }
        }
        HexCard(Modifier.fillMaxWidth()) {
            Text("Длина: $length", style = MaterialTheme.typography.titleSmall)
            Slider(value = length.toFloat(), onValueChange = { length = it.toInt(); regen() }, valueRange = 6f..40f, steps = 33)
            ToggleRow("Заглавные буквы A–Z", upper) { upper = it; regen() }
            ToggleRow("Цифры 0–9", digits) { digits = it; regen() }
            ToggleRow("Символы !@#%…", symbols) { symbols = it; regen() }
        }
        Text("Используется java.security.SecureRandom — криптостойкий генератор случайных чисел.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(value, onChange)
    }
}

@Composable
private fun CaesarTool(used: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("Hexlore — привет, хакер!") }
    var shift by rememberSaveable { mutableIntStateOf(3) }
    var decrypt by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModeSwitch(decrypt) { decrypt = it; used() }
        LabInput(text, { text = it; used() }, "Текст")
        HexCard(Modifier.fillMaxWidth()) {
            Text("Сдвиг k = $shift", style = MaterialTheme.typography.titleSmall)
            Slider(value = shift.toFloat(), onValueChange = { shift = it.toInt(); used() }, valueRange = 1f..32f, steps = 30)
        }
        OutputBox(if (decrypt) "Открытый текст" else "Шифртекст", LabTools.caesar(text, shift, decrypt))
        Text("Попробуйте вручную перебрать сдвиги и «взломать» шифр — ровно так его и ломают.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VigenereTool(used: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("Attack at dawn") }
    var key by rememberSaveable { mutableStateOf("LEMON") }
    var decrypt by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModeSwitch(decrypt) { decrypt = it; used() }
        LabInput(text, { text = it; used() }, "Текст")
        LabInput(key, { key = it; used() }, "Ключ (слово)", mono = true)
        OutputBox(if (decrypt) "Открытый текст" else "Шифртекст", LabTools.vigenere(text, key, decrypt))
    }
}

@Composable
private fun HashTool(used: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("hexlore") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabInput(text, { text = it; used() }, "Входные данные")
        OutputBox("MD5 · устарел", LabTools.hash(text, "MD5"))
        OutputBox("SHA-1 · устарел", LabTools.hash(text, "SHA-1"))
        OutputBox("SHA-256", LabTools.hash(text, "SHA-256"))
        OutputBox("SHA-512", LabTools.hash(text, "SHA-512"))
        Text("Измените одну букву и посмотрите на лавинный эффект: хеш меняется полностью.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Base64Tool(used: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("secret") }
    var decode by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(false to "Кодировать", true to "Декодировать").forEachIndexed { i, (d, label) ->
                SegmentedButton(selected = decode == d, onClick = { decode = d; used() }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }
        LabInput(text, { text = it; used() }, if (decode) "Строка Base64" else "Текст", mono = decode)
        OutputBox("Результат", if (decode) LabTools.base64Decode(text) else LabTools.base64Encode(text))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(HexColors.Amber.copy(0.12f)).padding(12.dp)
        ) {
            Text("⚠", fontSize = 18.sp); Spacer(Modifier.width(10.dp))
            Text("Base64 не защищает данные: любой может декодировать строку без ключа.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
