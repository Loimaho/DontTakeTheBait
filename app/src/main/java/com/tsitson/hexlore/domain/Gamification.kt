package com.tsitson.hexlore.domain

/**
 * Звания детектива. Порог уровня L: 50 * L * (L - 1) XP (0, 100, 300, 600, 1000, …).
 * С каждым званием в смены попадают новые типы документов, как в играх про проверку документов.
 */
object Levels {
    private val titles = listOf(
        "Стажёр", "Младший детектив", "Детектив", "Старший детектив",
        "Сержант", "Лейтенант", "Капитан", "Легенда Бэйпорта"
    )

    fun threshold(level: Int): Int = 50 * level * (level - 1)

    fun levelFor(xp: Int): Int {
        var level = 1
        while (xp >= threshold(level + 1)) level++
        return level
    }

    fun title(level: Int): String = titles[(level - 1).coerceIn(0, titles.lastIndex)]

    /** Доля прогресса внутри текущего уровня, 0..1. */
    fun progress(xp: Int): Float {
        val l = levelFor(xp)
        val start = threshold(l)
        val end = threshold(l + 1)
        return (xp - start).toFloat() / (end - start)
    }

    fun xpToNext(xp: Int): Int = threshold(levelFor(xp) + 1) - xp

    /** Какие документы открываются на каком звании: 1 СМС и мессенджеры, 2 письма, 3 сайты, 4 посты и QR. */
    fun docRank(level: Int): Int = level.coerceIn(1, 4)
}

object XpRules {
    const val FLAG_FOUND = 5
    const val VERDICT_RIGHT = 10
    const val QUESTION_RIGHT = 10
    const val DIALOGUE_WON = 60
    const val DIALOGUE_LOST = 10
    const val SHIFT_BONUS = 30
    const val CLEAN_SHIFT_BONUS = 30
    const val PER_CORRECT = 10
    const val PERFECT_BONUS = 20
    /** Урок засчитан при 60% правильных ответов. */
    const val PASS_RATIO = 0.6

    fun quizValue(correct: Int, total: Int): Int =
        correct * PER_CORRECT + if (correct == total && total > 0) PERFECT_BONUS else 0

    fun passed(correct: Int, total: Int): Boolean = total > 0 && correct >= total * PASS_RATIO
}

/**
 * Интервальные повторения по Лейтнеру: коробки 1..5 и через сколько дней карточка вернётся.
 * Повторение с промежутками и самопроверка это две техники с самой сильной доказательной базой.
 */
object Leitner {
    private val intervals = intArrayOf(1, 3, 7, 16, 35)

    fun next(box: Int, correct: Boolean, confident: Boolean, today: Long): Pair<Int, Long> = when {
        // уверенная ошибка: вернётся уже завтра (эффект гиперкоррекции: такие ошибки запоминаются лучше всего)
        !correct && confident -> 1 to today + 1
        !correct -> 1 to today + 1
        // правильный, но наугад: в той же коробке, повтор чуть позже
        !confident -> box to today + intervals[(box - 1).coerceIn(0, 4)]
        else -> (box + 1).coerceAtMost(5).let { it to today + intervals[it - 1] }
    }
}

enum class Achievement(val title: String, val description: String) {
    FIRST_SHIFT("Первая смена", "Закройте первую смену"),
    CLEAN_SHIFT("Чистая смена", "Закройте смену без единой ошибки"),
    HUNG_UP("Код при себе", "Не отдайте код «службе безопасности»"),
    NOT_FOOLED("Не повёлся", "Выиграйте переписку с мошенником"),
    SAVED_FAMILY("Спас родных", "Остановите мошенника, который обманывает родственника"),
    ALL_SCENARIOS("Видел всё", "Выиграйте каждый сценарий хотя бы раз"),
    EAGLE_EYE("Зоркий глаз", "Найдите все флажки в 10 документах"),
    LEARNED("Век живи", "Исправьте ошибку, в которой были уверены"),
    MEMORY("Память", "Повторите 20 карточек"),
    STREAK_3("В ритме", "Заступайте на смену 3 дня подряд"),
    STREAK_7("Железная воля", "Заступайте на смену 7 дней подряд"),
    XP_500("Набираю обороты", "Наберите 500 очков"),
    XP_1500("Опытный", "Наберите 1500 очков"),
    GRADUATE("Выпускник", "Пройдите любой курс справочника полностью"),
    NIGHT_SHIFT("Ночная смена", "Закройте смену между 23:00 и 5:00"),
    CHECKER("Проверил сам", "Проверьте настоящее сообщение из своего телефона"),
    FIRST_CLUE("Первая нить", "Найдите первую улику в деле «Призрак»"),
    CASE_CLOSED("Дело закрыто", "Назовите организатора сети"),
    RUSH("Конвейер", "Наберите 1500 очков в конвейере");

    companion object {
        fun byId(id: String): Achievement? = entries.firstOrNull { it.name == id }
    }
}
