package com.tsitson.hexlore.data.content

/** Справочник. В нём только то, что нужно в сменах и переписках: как устроены схемы мошенников. */
object CourseCatalog {

    val courses: List<Course> = listOf(ScamCourse.course)

    private val lessonIndex: Map<String, Pair<Course, Lesson>> =
        courses.flatMap { c -> c.lessons.map { it.id to (c to it) } }.toMap()

    val allLessons: List<Lesson> = courses.flatMap { it.lessons }
    val allQuestions: List<Pair<Lesson, Question>> = allLessons.flatMap { l -> l.quiz.map { l to it } }

    fun course(id: String): Course? = courses.firstOrNull { it.id == id }
    fun lesson(id: String): Lesson? = lessonIndex[id]?.second
    fun courseOfLesson(lessonId: String): Course? = lessonIndex[lessonId]?.first
}
