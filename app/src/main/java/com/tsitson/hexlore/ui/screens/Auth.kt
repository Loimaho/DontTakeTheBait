package com.tsitson.hexlore.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.hexlore.data.content.Cases
import com.tsitson.hexlore.ui.AuthViewModel
import com.tsitson.hexlore.ui.DocState
import com.tsitson.hexlore.ui.components.Ink
import com.tsitson.hexlore.ui.components.PillButton
import com.tsitson.hexlore.ui.components.Stamp
import com.tsitson.hexlore.ui.feel.Feel
import com.tsitson.hexlore.ui.feel.LocalFeel
import com.tsitson.hexlore.ui.theme.desk

/**
 * Знакомство без слайдов «добро пожаловать»: игрок сразу разбирает первый документ.
 * Сначала действие, объяснения потом: так новичок за 20 секунд понимает, во что играет.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val dk = desk
    val feel = LocalFeel.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    var doc by androidx.compose.runtime.remember { mutableStateOf(DocState(Cases.byId("sms-blocked")!!)) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 16.dp)) {
        AnimatedContent(page, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "ob", modifier = Modifier.weight(1f)) { p ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (p) {
                    0 -> {
                        Spacer(Modifier.height(8.dp))
                        com.tsitson.hexlore.ui.components.NoirCard(Modifier.fillMaxWidth()) {
                            Text("ПОЛИЦИЯ БЭЙПОРТА · ОТДЕЛ МОШЕННИЧЕСТВ", style = com.tsitson.hexlore.ui.theme.DocMono, color = com.tsitson.hexlore.ui.components.Noir.neon)
                            Spacer(Modifier.height(40.dp))
                            Text("Бэйпорт. Ночь.\nВаша смена началась.", style = MaterialTheme.typography.displaySmall, color = com.tsitson.hexlore.ui.components.Noir.cream)
                            Spacer(Modifier.height(30.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Дождь третий день. В отдел по борьбе с мошенничеством несут заявления пачками: сообщения, письма, сайты. Одни честные, другие работа жуликов. Ваше дело найти, что не так, и поставить штамп.",
                            style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
                        )
                        Spacer(Modifier.height(20.dp))
                        Text("Первое дело. Нажмите на всё подозрительное:", style = MaterialTheme.typography.titleSmall, color = dk.ink)
                        Spacer(Modifier.height(10.dp))
                        Box {
                            Document(doc) { i ->
                                if (doc.stamped || i in doc.marked) return@Document
                                if (i in doc.flagIdx) { doc = doc.copy(marked = doc.marked + i); feel?.play(Feel.Cue.FLAG) }
                                else { doc = doc.copy(misses = doc.misses + 1); feel?.play(Feel.Cue.TICK) }
                            }
                            if (doc.stamped) Stamp("Мошенники", dk.signal, Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = 22.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (doc.stamped) "Вот так. Банк никогда не присылает ссылки «для разблокировки»."
                            else "Найдено: ${doc.found} из ${doc.flagIdx.size}",
                            style = MaterialTheme.typography.bodyMedium, color = if (doc.stamped) dk.teal else dk.inkSoft
                        )
                    }
                    1 -> {
                        Spacer(Modifier.height(24.dp))
                        Text("Жулики напишут и вам", style = MaterialTheme.typography.displayMedium, color = dk.ink)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "«Служба безопасности», «сын с нового номера», вежливый покупатель. В переписке нужно не поддаться и заметить приёмы, которыми на вас давят.",
                            style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "А иногда звонят не вам, а бабушке. Тогда вы подсказываете ей, что делать, пока она не отдала деньги.",
                            style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
                        )
                    }
                    else -> {
                        Spacer(Modifier.height(24.dp))
                        Text("А за всем этим стоит Призрак", style = MaterialTheme.typography.displayMedium, color = dk.ink)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Его никто не видел, но его почерк везде: одни и те же кошельки, одни и те же маски. Улики прячутся в документах. Соберите их на доске и назовите его настоящее имя.",
                            style = MaterialTheme.typography.bodyLarge, color = dk.inkSoft
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Пять минут в день хватит, чтобы вас и ваших близких стало сложно обмануть.", style = MaterialTheme.typography.bodyLarge, color = dk.ink)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { i ->
                Box(Modifier.padding(4.dp).size(if (i == page) 22.dp else 8.dp, 8.dp).clip(CircleShape).background(if (i == page) dk.ink else dk.inkFaint))
            }
        }
        when {
            page == 0 && !doc.stamped -> PillButton(
                if (doc.found == doc.flagIdx.size) "Штамп: мошенники" else "Поставить штамп «Мошенники»",
                { doc = doc.copy(verdict = true) }, Modifier.fillMaxWidth(), ink = Ink.Signal, cue = Feel.Cue.POP
            )
            page < 2 -> PillButton("Дальше", { page++ }, Modifier.fillMaxWidth())
            else -> PillButton("Получить жетон", onDone, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun AuthScreen(vm: AuthViewModel) {
    val dk = desk
    val state by vm.state.collectAsStateWithLifecycle()
    var register by rememberSaveable { mutableStateOf(true) }
    var login by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = dk.teal, unfocusedBorderColor = dk.sheetEdge, focusedContainerColor = dk.sheet,
        unfocusedContainerColor = dk.sheet, focusedLabelColor = dk.teal
    )
    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Text("НЕ ВЕДИСЬ", style = MaterialTheme.typography.labelMedium, color = dk.teal)
        Text(if (register) "Жетон\nдетектива" else "С возвращением", style = MaterialTheme.typography.displayMedium, color = dk.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            if (register) "Аккаунт хранится только на этом устройстве. Пароль сохраняется в виде хеша PBKDF2."
            else "Ваша смена ждёт.",
            style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft
        )
        Spacer(Modifier.height(24.dp))
        if (register) {
            OutlinedTextField(name, { name = it; vm.clearError() }, Modifier.fillMaxWidth(), label = { Text("Как к вам обращаться") }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = colors)
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(login, { login = it; vm.clearError() }, Modifier.fillMaxWidth(), label = { Text("Логин") }, singleLine = true, shape = RoundedCornerShape(16.dp), colors = colors)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            password, { password = it; vm.clearError() }, Modifier.fillMaxWidth(), label = { Text("Пароль") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(16.dp), colors = colors
        )
        state.error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = dk.signal)
        }
        Spacer(Modifier.height(20.dp))
        PillButton(
            if (state.loading) "Секунду…" else if (register) "Выдать удостоверение" else "Войти",
            { if (register) vm.register(login, name, password) else vm.login(login, password) },
            Modifier.fillMaxWidth(), enabled = !state.loading
        )
        Spacer(Modifier.height(10.dp))
        PillButton(if (register) "У меня уже есть аккаунт" else "Создать аккаунт", { register = !register; vm.clearError() }, Modifier.fillMaxWidth(), ink = Ink.Quiet)
        Spacer(Modifier.width(1.dp))
    }
}
