package com.tsitson.dontbait.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.components.Eyebrow
import com.tsitson.dontbait.ui.components.Ink
import com.tsitson.dontbait.ui.components.PillButton
import com.tsitson.dontbait.ui.components.Sheet
import com.tsitson.dontbait.ui.components.TopBar
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.DocMono
import com.tsitson.dontbait.ui.theme.desk

/** Слова подобраны так, чтобы их не было в соцсетях: не клички, не даты, не имена. */
private val first = listOf(
    "синий", "колючий", "ленивый", "медный", "сонный", "кривой", "звонкий", "мятный",
    "картонный", "хромой", "весёлый", "лунный", "ржавый", "пушистый", "бумажный", "солёный",
)
private val second = listOf(
    "кактус", "трамвай", "чайник", "барсук", "маяк", "компас", "пельмень", "зонтик",
    "якорь", "пингвин", "утюг", "фонарь", "бублик", "ёжик", "рояль", "самокат",
)

private fun newWord() = "${first.random()} ${second.random()}"

/**
 * Семейное кодовое слово: если звонит «внук из полиции» или «дочь с чужого номера»,
 * родные спрашивают слово. Мошенник его не знает, даже если подделал голос.
 */
@Composable
fun FamilyScreen(main: MainViewModel, onBack: () -> Unit) {
    val dk = desk
    val prefs = main.repo.prefs
    val context = LocalContext.current
    val feel = LocalFeel.current
    var word by remember { mutableStateOf(prefs.familyWord ?: newWord()) }
    var saved by remember { mutableStateOf(prefs.familyWord) }
    fun save() { prefs.familyWord = word; saved = word }

    Column(Modifier.fillMaxSize()) {
        TopBar("Кодовое слово", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Пароль для своих", style = MaterialTheme.typography.headlineSmall, color = dk.ink)
            Text(
                "Мошенники звонят от имени родственника: авария, полиция, срочно нужны деньги. Голос сейчас можно подделать за минуту. " +
                    "Договоритесь с семьёй о слове, которое знают только свои, и спрашивайте его при любой просьбе о деньгах.",
                style = MaterialTheme.typography.bodyMedium, color = dk.inkSoft
            )
            Spacer(Modifier.height(20.dp))
            Sheet(Modifier.fillMaxWidth()) {
                Text("ВАШЕ СЛОВО", style = DocMono, color = dk.inkSoft, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                AnimatedContent(word, label = "word") {
                    Text(it, style = MaterialTheme.typography.displaySmall, color = dk.ink, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (saved == word) "Сохранено на этом телефоне" else "Не нравится? Возьмите другое или придумайте своё вместе",
                    style = MaterialTheme.typography.labelMedium, color = dk.inkFaint, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            PillButton("Другое слово", { word = newWord(); feel?.play(Feel.Cue.TICK) }, Modifier.fillMaxWidth(), ink = Ink.Quiet)
            Spacer(Modifier.height(20.dp))
            Eyebrow("Как пользоваться")
            listOf(
                "Скажите слово родным лично или голосом. Не пишите его в общий чат и не публикуйте.",
                "Звонят с просьбой о деньгах, даже знакомым голосом? Спросите слово.",
                "Не знают или «забыли»? Положите трубку и перезвоните человеку на его обычный номер.",
                "Слово никогда не называют первым: его спрашивают у того, кто звонит.",
            ).forEachIndexed { i, t ->
                Text("${i + 1}. $t", style = MaterialTheme.typography.bodyMedium, color = dk.ink, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp).navigationBarsPadding()) {
            PillButton("Разослать правило родным", {
                save()
                // само слово в сообщение не попадает: его передают голосом
                val text = "Давай договоримся: если тебе позвонят или напишут от моего имени и попросят денег, " +
                    "спроси наше кодовое слово. Скажу его при встрече или по телефону. Не знает слова, значит, не я. " +
                    "Положи трубку и перезвони мне на обычный номер."
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Отправить родным"))
            }, Modifier.fillMaxWidth(), cue = Feel.Cue.POP)
            Spacer(Modifier.height(8.dp))
            PillButton("Запомнить это слово", { save(); feel?.play(Feel.Cue.GOOD); main.notify("Слово сохранено только на этом телефоне") }, Modifier.fillMaxWidth(), ink = Ink.Outline)
        }
    }
}
