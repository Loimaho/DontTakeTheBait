package com.tsitson.dontbait.domain

import com.tsitson.dontbait.data.content.Cases
import com.tsitson.dontbait.data.content.FlagCase
import com.tsitson.dontbait.data.content.Question
import com.tsitson.dontbait.data.content.Scenario
import com.tsitson.dontbait.data.content.Scenarios
import com.tsitson.dontbait.data.content.StoryDay
import com.tsitson.dontbait.data.content.Guide
import com.tsitson.dontbait.data.content.Tactic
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

/** Что лежит на столе сегодня: день сюжета (или свободная смена после кампании) и шаги. */
data class ShiftPlan(val day: StoryDay?, val steps: List<ShiftStep>)

/**
 * Собирает смену. Пока идёт кампания, это следующий день сюжета: свои документы, своя переписка
 * и два новых вопроса, ничего не повторяется. После кампании идут свободные смены: пул документов
 * перемешан один раз и проходится окнами по три, так что повтор случается не раньше, чем через десять смен.
 * Ошибки возвращаются отдельно, в «Повторении».
 */
object ShiftPlanner {

    private val allAsks: List<ShiftStep.Ask> =
        Guide.lessons.flatMap { l -> l.quiz.indices.map { ShiftStep.Ask(l.id, it, l.quiz[it], false) } }

    fun story(day: StoryDay): ShiftPlan {
        val docs = day.docs.mapNotNull(Cases::byId)
        val asks = allAsks.drop((day.number - 1) * 2).take(2)
        return ShiftPlan(day, arrange(docs, asks, Scenarios.byId(day.talk)!!))
    }

    fun free(level: Int, n: Int): ShiftPlan {
        val rank = Levels.docRank(level)
        val pool = Cases.all.filter { it.rank <= rank }.shuffled(Random(17))
        val docs = (0 until 3).map { pool[(n * 3 + it) % pool.size] }.distinct()
        val asks = (0 until 2).map { allAsks[(n * 2 + it) % allAsks.size] }
        val talks = Scenarios.all.shuffled(Random(29))
        return ShiftPlan(null, arrange(docs, asks, talks[n % talks.size]))
    }

    private fun arrange(docs: List<FlagCase>, asks: List<ShiftStep.Ask>, talk: Scenario) = buildList {
        docs.getOrNull(0)?.let { add(ShiftStep.Doc(it)) }
        asks.getOrNull(0)?.let(::add)
        docs.getOrNull(1)?.let { add(ShiftStep.Doc(it)) }
        add(ShiftStep.Talk(talk))
        docs.getOrNull(2)?.let { add(ShiftStep.Doc(it)) }
        asks.getOrNull(1)?.let(::add)
    }

    fun parseAsk(cardId: String, review: Boolean): ShiftStep.Ask? {
        val parts = cardId.split(":")
        if (parts.size != 3) return null
        val lesson = Guide.lesson(parts[1]) ?: return null
        val i = parts[2].toIntOrNull() ?: return null
        val q = lesson.quiz.getOrNull(i) ?: return null
        return ShiftStep.Ask(lesson.id, i, q, review)
    }
}
