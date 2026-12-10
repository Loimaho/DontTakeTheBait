package com.tsitson.dontbait.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.desk

private val steps = listOf(
    "Заблокируйте карту" to "В приложении банка или по номеру с обратной стороны карты. Это первое и самое срочное.",
    "Позвоните в банк" to "Сообщите о мошеннической операции. Чем раньше, тем больше шансов остановить перевод.",
    "Удалите чужие программы" to "Если ставили приложение по просьбе звонящего, удалите его и отключите телефон от интернета.",
    "Смените пароли" to "От онлайн-банка, eGov и почты. Выйдите из всех сессий на других устройствах.",
    "Включите «Стоп-кредит»" to "В eGov, если сообщали код от госпортала. Так на вас не оформят займ.",
    "Подайте заявление" to "Позвоните в полицию по 102 или придите в отделение. Сохраните переписку и номера.",
    "Предупредите близких" to "Мошенники могут писать им от вашего имени.",
    "Не платите «за возврат»" to "Тех, кто обещает вернуть деньги за вознаграждение, тоже присылают мошенники.",
)

/** Экстренная помощь: что делать прямо сейчас, если вас обманули. Работает без входа в игру и без сети. */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    val dk = desk
    val context = LocalContext.current
    val feel = LocalFeel.current
    val done = remember { mutableStateListOf<Int>() }
    fun dial(n: String) = context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$n".toUri()))

    Column(Modifier.fillMaxSize()) {
        TopBar("Меня обманули", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Спокойно. Идите по шагам сверху вниз", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
            Text("Это уже не игра, а реальная памятка для Казахстана. Первые 15 минут важнее всего, отмечайте, что уже сделали.", style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
            Spacer(Modifier.height(16.dp))
            steps.forEachIndexed { i, (title, body) ->
                val on = i in done
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                        .background(if (on) dk.tealSoft else dk.sheet)
                        .clickableNoRipple { if (on) done.remove(i) else { done.add(i); feel?.play(Feel.Cue.GOOD) } }
                        .padding(14.dp)
                ) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(if (on) dk.teal else Color.Transparent)
                            .border(1.5.dp, if (on) dk.teal else dk.inkFaint, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = dk.inkSoft)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            title, style = MaterialTheme.typography.titleSmall, color = dk.ink,
                            textDecoration = if (on) TextDecoration.LineThrough else null
                        )
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillButton("Полиция 102", { dial("102") }, Modifier.weight(1f), ink = Ink.Signal, icon = Icons.Rounded.Call)
            PillButton("eGov 1414", { dial("1414") }, Modifier.weight(1f), ink = Ink.Outline, icon = Icons.Rounded.Call)
        }
    }
}
