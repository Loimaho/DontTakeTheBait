package com.tsitson.hexlore.domain

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.Chat
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.tsitson.hexlore.BuildConfig
import com.tsitson.hexlore.data.content.Choice
import com.tsitson.hexlore.data.content.Line
import com.tsitson.hexlore.data.content.Mode
import com.tsitson.hexlore.data.content.Outcome
import com.tsitson.hexlore.data.content.Scenario
import com.tsitson.hexlore.data.content.Tactic
import com.tsitson.hexlore.data.content.Who
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/** Ответ собеседника за один ход. */
data class Turn(
    val lines: List<Line>,
    val choices: List<Choice>,
    val outcome: Outcome?,
    val trust: Int?,
)

/**
 * Разговор с мошенником. Два движка с одним интерфейсом:
 * [Scripted] идёт по дереву из сценария и работает без сети,
 * [Ai] просит Gemini играть ту же роль и отвечать на свободный текст.
 */
sealed interface DialogueEngine {
    val scenario: Scenario
    val isAi: Boolean
    suspend fun open(): Turn
    /** [choice] выбран из вариантов, [text] набран вручную (только для ИИ). */
    suspend fun reply(choice: Choice?, text: String): Turn

    class Scripted(override val scenario: Scenario) : DialogueEngine {
        override val isAi = false
        override suspend fun open() = scenario.start.toTurn()
        override suspend fun reply(choice: Choice?, text: String): Turn =
            scenario.step(choice?.next ?: "won").toTurn()

        private fun com.tsitson.hexlore.data.content.Step.toTurn() = Turn(lines, choices, outcome, trust)
    }

    class Ai(override val scenario: Scenario, private val chat: Chat) : DialogueEngine {
        override val isAi = true
        private var turns = 0

        override suspend fun open(): Turn = ask("[Начни разговор первой репликой.]", null)

        override suspend fun reply(choice: Choice?, text: String): Turn = ask(choice?.text ?: text, choice)

        private suspend fun ask(message: String, choice: Choice?): Turn = withContext(Dispatchers.IO) {
            turns++
            val raw = withTimeout(25_000) { chat.sendMessage(message).text.orEmpty() }
            parse(raw, choice)
        }

        private fun parse(raw: String, choice: Choice?): Turn {
            val json = JSONObject(raw.substringAfter("```json").substringAfter("```").substringBeforeLast("```").trim().ifEmpty { raw })
            val tactic = json.optString("tactic").let { t -> Tactic.entries.firstOrNull { it.name == t } }
            val lines = buildList {
                json.optString("scammer").takeIf { it.isNotBlank() }?.let { add(Line(Who.THEM, it, tactic)) }
                json.optString("ally").takeIf { it.isNotBlank() }?.let { add(Line(Who.ALLY, it)) }
            }
            val status = json.optString("status")
            val outcome = when {
                status == "user_won" -> Outcome.WON
                status == "user_lost" -> Outcome.LOST
                turns >= 12 -> Outcome.WON
                else -> null
            }
            val sug = json.optJSONArray("suggestions")
            val choices = if (outcome != null || sug == null) emptyList() else (0 until sug.length()).map { i ->
                val o = sug.optJSONObject(i)
                if (o != null) Choice(o.optString("text"), "", o.optString("risky").let { r -> Tactic.entries.firstOrNull { it.name == r } })
                else Choice(sug.optString(i), "")
            }.filter { it.text.isNotBlank() }.take(3)
            val trust = if (json.has("trust")) json.optInt("trust").coerceIn(0, 100) else null
            return Turn(lines, choices, outcome, if (outcome == Outcome.WON) 0 else if (outcome == Outcome.LOST) 100 else trust)
        }
    }

    companion object {
        /** Пробует ИИ, при любой проблеме откатывается на сценарий. */
        suspend fun create(context: Context, scenario: Scenario, aiAllowed: Boolean): DialogueEngine {
            if (!aiAllowed || !AiGate.configured) return Scripted(scenario)
            return runCatching { Ai(scenario, AiGate.chat(context, scenario)) }.getOrElse { android.util.Log.w("AiGate", "чат не создан", it); Scripted(scenario) }
        }
    }
}

/** Подключение к Gemini через Firebase AI Logic. Ключи лежат в local.properties и в git не попадают. */
object AiGate {
    val configured: Boolean get() = BuildConfig.FIREBASE_API_KEY.isNotBlank() && BuildConfig.FIREBASE_APP_ID.isNotBlank()

    private fun app(context: Context): FirebaseApp =
        FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .build()
        )

    fun chat(context: Context, s: Scenario): Chat {
        val model = FirebaseAI.getInstance(app(context), GenerativeBackend.googleAI()).generativeModel(
            modelName = BuildConfig.GEMINI_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                temperature = 0.9f
            },
            systemInstruction = content { text(prompt(s)) },
        )
        return model.startChat()
    }

    private fun prompt(s: Scenario): String = buildString {
        appendLine("Это учебный тренажёр по защите от мошенников в приложении «Не ведись». Пользователь знает, что это игра, и учится распознавать обман.")
        appendLine("Твоя роль: ${s.persona}")
        if (s.mode == Mode.GUARD) {
            appendLine("Режим «Спаси родных»: ты одновременно пишешь реплику мошенника (поле scammer) и реакцию родственника по имени ${s.ally} (поле ally). Пользователь подсказывает родственнику, что делать. trust от 0 до 100 показывает, насколько родственник сейчас верит мошеннику.")
        } else {
            appendLine("Пользователь отвечает тебе как жертва. Поле ally оставляй пустым.")
        }
        appendLine("""
            Правила:
            - Пиши по-русски, коротко: одна-две фразы за ход, как в реальном мессенджере.
            - Представляйся строго так, как сказано в роли, и не придумывай себе другую работу или организацию.
            - Только вымышленные имена, город Бэйпорт и сайты. Если по роли нужен банк, это Meridian Bank или Harbor Credit Union. Никаких настоящих номеров телефонов, карт и ссылок.
            - Не учи реальным приёмам взлома и не давай инструкций, которые можно применить вне игры.
            - Используй психологические приёмы мошенников и честно отмечай главный приём хода в поле tactic одним из значений: ${Tactic.entries.joinToString { it.name }}.
            - status = "user_lost", если пользователь сообщил код, CVV, пароль, согласился перевести деньги, установить программу или (в режиме родных) посоветовал родственнику так сделать.
            - status = "user_won", если пользователь твёрдо отказался, заблокировал чат, решил сам перезвонить в банк или родственнику по известному номеру.
            - Иначе status = "ongoing". После 10 ходов заверши разговор.
            - suggestions: три коротких варианта ответа для пользователя от его лица. Один осторожный, один нейтральный, один рискованный. У рискованного укажи risky с названием приёма, на который пользователь попадается; у остальных risky пустой.
            Отвечай строго JSON без пояснений:
            {"scammer":"…","ally":"…","trust":50,"status":"ongoing","tactic":"URGENCY","suggestions":[{"text":"…","risky":""},{"text":"…","risky":""},{"text":"…","risky":"CODE"}]}
        """.trimIndent())
    }
}
