package com.tsitson.hexlore.data.content

enum class Difficulty(val label: String) {
    BEGINNER("Новичок"),
    INTERMEDIATE("Средний"),
    ADVANCED("Продвинутый")
}

enum class Category(val label: String) {
    FUNDAMENTALS("Основы"),
    CRYPTO("Криптография"),
    NETWORK("Сети"),
    WEB("Веб"),
    HUMAN("Человек"),
    SYSTEMS("Системы")
}

/** Иконка курса. Ключ сопоставляется с векторной иконкой в UI. */
enum class CourseIcon { SHIELD, KEY, LAN, WEB, PSYCHOLOGY, TERMINAL, PHONE }

sealed interface Section {
    data class Text(val title: String?, val body: String) : Section
    data class Code(val caption: String, val code: String) : Section
    data class Tip(val body: String) : Section
    data class Warning(val body: String) : Section
}

data class Question(
    val text: String,
    val options: List<String>,
    val correct: Int,
    val explanation: String
)

data class Lesson(
    val id: String,
    val title: String,
    val minutes: Int,
    val sections: List<Section>,
    val quiz: List<Question>
)

data class Course(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: Category,
    val difficulty: Difficulty,
    val icon: CourseIcon,
    val colorA: Long,
    val colorB: Long,
    val lessons: List<Lesson>
) {
    val totalMinutes: Int get() = lessons.sumOf { it.minutes }
}
