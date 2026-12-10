package com.tsitson.hexlore.domain

import com.tsitson.hexlore.data.content.Cases
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.FlagCase
import com.tsitson.hexlore.data.content.Question
import com.tsitson.hexlore.data.content.Scenario
import com.tsitson.hexlore.data.content.Scenarios
import com.tsitson.hexlore.data.content.ScamCourse
import com.tsitson.hexlore.data.content.Tactic
import kotlin.random.Random

/** Один шаг смены. */
sealed interface ShiftStep {
    val cardId: String?

    /** Документ: найти флажки и поставить штамп. */
    data class Doc(val case: FlagCase) : ShiftStep {
        override val cardId get() = "f:${case.id}"
    }

    /** Вопрос из справочника, часто на повторение. */
    data class Ask(val lessonId: String, val index: Int, val question: Question, val review: Boolean) : ShiftStep {
        override val cardId get() = "q:$lessonId:$index"
    }

    /** Разговор с мошенником. */
    data class Talk(val scenario: Scenario) : ShiftStep {
        override val cardId: String? get() = null
    }
}

/** Итог шага: для отчёта, очков и статистики приёмов. */
data class StepResult(
    val step: ShiftStep,
    val correct: Boolean,
    val xp: Int,
    val caught: List<Tactic> = emptyList(),
    val missed: List<Tactic> = emptyList(),
    val confident: Boolean = true,
)

/**
 * Собирает смену. Принципы из исследований обучения:
 * чередование тем (документы, вопросы, разговор вперемешку), повторение того, что пора повторить,
 * и один яркий момент посередине (разговор), чтобы смена запомнилась.
 */
object ShiftPlanner {

    fun plan(level: Int, day: Long, dueCardIds: List<String>, firstEver: Boolean, extra: Int = 0, wanted: Set<String> = emptySet()): List<ShiftStep> {
        val rnd = Random(day * 31 + extra)
        val rank = Levels.docRank(level)
        val pool = Cases.all.filter { it.rank <= rank }

        // документы: сначала те, что пора повторить, потом новые, и обязательно хотя бы один честный
        val dueDocs = dueCardIds.filter { it.startsWith("f:") }.mapNotNull { Cases.byId(it.removePrefix("f:")) }
        // одна непройденная улика за смену: сюжет двигается, но не проглатывается за вечер
        val shuffled = pool.shuffled(rnd).filter { it !in dueDocs }
        val clueDoc = shuffled.firstOrNull { it.id in wanted }
        val fresh = listOfNotNull(clueDoc) + shuffled.filter { it != clueDoc && it.id !in wanted }
        val docs = (dueDocs + fresh).distinct().take(3).toMutableList()
        if (docs.none { !it.scam }) pool.filter { !it.scam }.randomOrNull(rnd)?.let { docs[docs.lastIndex] = it }
        if (firstEver) Cases.byId("sms-blocked")?.let { first -> docs.remove(first); docs.add(0, first) }

        // вопросы: на повторение, иначе из главного курса справочника
        val dueAsks = dueCardIds.filter { it.startsWith("q:") }.mapNotNull { parseAsk(it, review = true) }
        val freshAsks = ScamCourse.course.lessons.flatMap { l -> l.quiz.indices.map { ShiftStep.Ask(l.id, it, l.quiz[it], false) } }.shuffled(rnd)
        val asks = (dueAsks + freshAsks).distinctBy { it.cardId }.take(2)

        // разговор: в первую смену самый узнаваемый сценарий, дальше по кругу
        val wantedTalk = Scenarios.all.filter { it.id in wanted }
        val talk = when {
            firstEver -> Scenarios.byId("bank-call")!!
            wantedTalk.isNotEmpty() && (day + extra) % 2 == 0L -> wantedTalk[((day + extra) % wantedTalk.size).toInt()]
            else -> Scenarios.all[((day + extra) % Scenarios.all.size).toInt()]
        }

        return buildList {
            add(ShiftStep.Doc(docs[0]))
            asks.getOrNull(0)?.let(::add)
            docs.getOrNull(1)?.let { add(ShiftStep.Doc(it)) }
            add(ShiftStep.Talk(talk))
            docs.getOrNull(2)?.let { add(ShiftStep.Doc(it)) }
            asks.getOrNull(1)?.let(::add)
        }
    }

    fun parseAsk(cardId: String, review: Boolean): ShiftStep.Ask? {
        val parts = cardId.split(":")
        if (parts.size != 3) return null
        val lesson = CourseCatalog.lesson(parts[1]) ?: return null
        val i = parts[2].toIntOrNull() ?: return null
        val q = lesson.quiz.getOrNull(i) ?: return null
        return ShiftStep.Ask(lesson.id, i, q, review)
    }
}
