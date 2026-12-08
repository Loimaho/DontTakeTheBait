package com.tsitson.hexlore.domain

/** Уровни и звания. Порог уровня L: 50 * L * (L - 1) XP (0, 100, 300, 600, 1000, …). */
object Levels {
    private val titles = listOf(
        "Скрипт-кидди", "Стажёр SOC", "Аналитик", "Охотник за багами",
        "Пентестер", "Red Team", "Архитектор ИБ", "Легенда Hexlore"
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
}

object XpRules {
    const val PER_CORRECT = 10
    const val PERFECT_BONUS = 20
    const val DAILY_BONUS = 30
    /** Урок засчитан при 60% правильных ответов. */
    const val PASS_RATIO = 0.6

    fun quizValue(correct: Int, total: Int): Int =
        correct * PER_CORRECT + if (correct == total && total > 0) PERFECT_BONUS else 0

    fun passed(correct: Int, total: Int): Boolean = total > 0 && correct >= total * PASS_RATIO
}

enum class Achievement(val title: String, val description: String, val emoji: String) {
    FIRST_STEP("Первый шаг", "Завершите первый урок", "🚀"),
    PERFECTIONIST("Перфекционист", "Пройдите квиз без единой ошибки", "🎯"),
    SHARPSHOOTER("Снайпер", "Пройдите 5 квизов без ошибок", "🏹"),
    STREAK_3("В ритме", "Занимайтесь 3 дня подряд", "🔥"),
    STREAK_7("Железная воля", "Занимайтесь 7 дней подряд", "⚡"),
    XP_500("Набираю обороты", "Наберите 500 XP", "💎"),
    XP_1500("Эрудит", "Наберите 1500 XP", "🧠"),
    GRADUATE("Выпускник", "Завершите любой курс полностью", "🎓"),
    GRANDMASTER("Гранд-мастер", "Завершите все курсы", "👑"),
    LAB_RAT("Лаборант", "Воспользуйтесь инструментом из «Лаборатории»", "🧪"),
    NIGHT_OWL("Ночная сова", "Завершите урок между 23:00 и 5:00", "🦉"),
    DAILY("Задача дня", "Решите задачу дня", "📅"),
    COLLECTOR("Коллекционер", "Добавьте 5 уроков в закладки", "🔖");

    companion object {
        fun byId(id: String): Achievement? = entries.firstOrNull { it.name == id }
    }
}
