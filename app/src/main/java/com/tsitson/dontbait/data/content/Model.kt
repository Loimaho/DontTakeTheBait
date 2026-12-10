package com.tsitson.dontbait.data.content

/** Кусок урока справочника. */
sealed interface Section {
    data class Text(val title: String?, val body: String) : Section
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
