package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.R
import com.tsitson.hexlore.ui.AuthViewModel
import com.tsitson.hexlore.ui.components.GradientButton
import com.tsitson.hexlore.ui.components.HexBackground
import com.tsitson.hexlore.ui.theme.HexColors
import com.tsitson.hexlore.ui.theme.Mono
import com.tsitson.hexlore.ui.theme.MonoLabel
import kotlinx.coroutines.launch

private data class OnboardingPage(val emoji: String, val tag: String, val title: String, val text: String)

private val pages = listOf(
    OnboardingPage("🛡️", "learn", "Кибербезопасность\nшаг за шагом", "6 курсов и 23 урока: от триады CIA до SQL-инъекций и криптографии. Коротко, по делу, на русском."),
    OnboardingPage("🎯", "practice", "Квизы и\nлаборатория", "Закрепляйте знания в квизах, шифруйте сообщения, считайте хеши и проверяйте стойкость паролей."),
    OnboardingPage("🔥", "level up", "XP, серии\nи достижения", "Набирайте опыт, держите серию дней, открывайте достижения и обгоняйте соперников в лиге."),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    HexBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("HEXLORE", style = MonoLabel.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                TextButton(onClick = onFinish) { Text("Пропустить") }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val p = pages[i]
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Box(
                        Modifier.size(132.dp).clip(RoundedCornerShape(40.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) { Text(p.emoji, fontSize = 64.sp) }
                    Spacer(Modifier.height(32.dp))
                    Text("> ${p.tag}_", style = MonoLabel.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(p.title, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(16.dp))
                    Text(p.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { i ->
                        val active = pager.currentPage == i
                        val w by animateDpAsState(if (active) 28.dp else 8.dp, label = "dot")
                        val c by animateColorAsState(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, label = "dotc")
                        Box(Modifier.height(8.dp).width(w).clip(RoundedCornerShape(50)).background(c))
                    }
                }
                val last = pager.currentPage == pages.lastIndex
                GradientButton(
                    if (last) "Начать" else "Далее",
                    icon = Icons.AutoMirrored.Filled.ArrowForward
                ) {
                    if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(vm: AuthViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var isLogin by rememberSaveable { mutableStateOf(true) }
    var username by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    HexBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(120.dp).clip(RoundedCornerShape(32.dp)).background(HexColors.Night))
            Spacer(Modifier.height(12.dp))
            Text("Hexlore", style = MaterialTheme.typography.headlineLarge)
            Text("академия кибербезопасности", style = MonoLabel, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(28.dp))

            // Переключатель Вход / Регистрация
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer).padding(4.dp)
            ) {
                listOf(true to "Вход", false to "Регистрация").forEach { (login, label) ->
                    val selected = isLogin == login
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { isLogin = login; vm.clearError() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontWeight = FontWeight.SemiBold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            HexField(username, { username = it; vm.clearError() }, "Логин", Icons.Filled.Person)
            AnimatedVisibility(!isLogin) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    HexField(name, { name = it }, "Имя (видно в рейтинге)", Icons.Filled.Badge)
                }
            }
            Spacer(Modifier.height(12.dp))
            HexField(password, { password = it; vm.clearError() }, "Пароль", Icons.Filled.Lock, isPassword = true)
            AnimatedVisibility(!isLogin) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    HexField(confirm, { confirm = it; vm.clearError() }, "Повторите пароль", Icons.Filled.Lock, isPassword = true)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Пароль хранится только в виде хеша PBKDF2 с солью — даже мы его не знаем.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(state.error != null) {
                Text(
                    state.error.orEmpty(), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            if (state.loading) {
                CircularProgressIndicator()
            } else {
                GradientButton(
                    if (isLogin) "Войти" else "Создать аккаунт",
                    Modifier.fillMaxWidth(),
                    icon = Icons.AutoMirrored.Filled.Login
                ) {
                    if (isLogin) vm.login(username, password) else vm.register(username, name, password, confirm)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("> secure_by_design", style = MonoLabel, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun HexField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    isPassword: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null) },
        trailingIcon = if (isPassword) {
            { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Показать пароль") } }
        } else null,
        singleLine = true,
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        textStyle = if (isPassword) MaterialTheme.typography.bodyLarge.copy(fontFamily = Mono) else MaterialTheme.typography.bodyLarge,
        modifier = modifier
    )
}
