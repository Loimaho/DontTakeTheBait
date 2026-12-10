package com.tsitson.dontbait.data

import androidx.room.withTransaction
import com.tsitson.dontbait.data.content.Clue
import com.tsitson.dontbait.data.content.Guide
import com.tsitson.dontbait.data.content.Investigation
import com.tsitson.dontbait.data.content.Mode
import com.tsitson.dontbait.data.content.Scenarios
import com.tsitson.dontbait.data.content.Tactic
import com.tsitson.dontbait.data.db.AchievementEntity
import com.tsitson.dontbait.data.db.BaitDatabase
import com.tsitson.dontbait.data.db.LessonProgressEntity
import com.tsitson.dontbait.data.db.QuizAttemptEntity
import com.tsitson.dontbait.data.db.ReviewCardEntity
import com.tsitson.dontbait.data.db.TacticStatEntity
import com.tsitson.dontbait.data.db.UserEntity
import com.tsitson.dontbait.domain.Achievement
import com.tsitson.dontbait.domain.Leitner
import com.tsitson.dontbait.domain.Levels
import com.tsitson.dontbait.domain.ShiftPlanner
import com.tsitson.dontbait.domain.ShiftPlan
import com.tsitson.dontbait.data.content.Story
import com.tsitson.dontbait.data.content.StoryDay
import com.tsitson.dontbait.domain.ShiftStep
import com.tsitson.dontbait.domain.StepResult
import com.tsitson.dontbait.domain.XpRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

/** Награда за любое действие: очки, новый уровень, открытые достижения. */
data class Reward(
    val xp: Int,
    val newLevel: Int?,
    val unlocked: List<Achievement>,
    val streak: Int = 0,
    val freezeUsed: Boolean = false,
)

data class QuizOutcome(
    val correct: Int,
    val total: Int,
    val xpGained: Int,
    val passed: Boolean,
    val newLevel: Int?,
    val unlocked: List<Achievement>
)

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

/** Единая точка доступа к данным: аккаунты, смены, повторения, приёмы, XP, серии, достижения. */
class BaitRepository(private val db: BaitDatabase, val prefs: Prefs) {

    private val users = db.users()
    private val progress = db.progress()
    private val achievements = db.achievements()
    private val reviews = db.reviews()
    private val tactics = db.tactics()

    private fun today() = LocalDate.now().toEpochDay()

    // ---------- аутентификация ----------

    suspend fun register(username: String, displayName: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val login = username.trim()
            when {
                !Regex("^[A-Za-z0-9_.]{3,20}$").matches(login) ->
                    AuthResult.Error("Логин: 3-20 символов, латиница, цифры, «_» и «.»")
                displayName.isBlank() -> AuthResult.Error("Введите имя")
                password.length < 8 -> AuthResult.Error("Пароль должен быть не короче 8 символов")
                users.byUsername(login) != null -> AuthResult.Error("Такой логин уже занят")
                else -> {
                    val salt = PasswordHasher.newSalt()
                    val user = UserEntity(
                        username = login,
                        displayName = displayName.trim(),
                        passwordHash = PasswordHasher.hash(password, salt),
                        salt = salt,
                        avatar = (0..7).random()
                    )
                    val id = users.insert(user)
                    prefs.setSession(id)
                    AuthResult.Success(user.copy(id = id))
                }
            }
        }

    suspend fun login(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val user = users.byUsername(username.trim())
        if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            AuthResult.Error("Неверный логин или пароль")
        } else {
            prefs.setSession(user.id)
            AuthResult.Success(user)
        }
    }

    fun logout() = prefs.setSession(null)

    /** Сессия указывает на аккаунт, которого нет в базе (например, после переустановки базы): выходим. */
    suspend fun dropStaleSession() = withContext(Dispatchers.IO) {
        val id = prefs.session.value ?: return@withContext
        if (users.byId(id) == null) prefs.setSession(null)
    }

    suspend fun updateProfile(userId: Long, displayName: String, avatar: Int) = withContext(Dispatchers.IO) {
        users.byId(userId)?.let { users.update(it.copy(displayName = displayName.trim().ifBlank { it.displayName }, avatar = avatar)) }
    }

    private suspend fun clearAll(userId: Long) {
        progress.clearProgress(userId); progress.clearAttempts(userId); achievements.clear(userId)
        reviews.clear(userId); tactics.clear(userId)
        prefs.clearUser(userId)
    }

    suspend fun deleteAccount(userId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction { clearAll(userId); users.delete(userId) }
        prefs.setSession(null)
    }

    suspend fun resetProgress(userId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            clearAll(userId)
            users.byId(userId)?.let { users.update(it.copy(xp = 0, streak = 0, lastActiveDay = 0, shiftDoneDay = 0, freezes = 1)) }
        }
    }

    // ---------- наблюдение ----------

    fun observeUser(id: Long): Flow<UserEntity?> = users.observe(id)
    fun observeProgress(userId: Long): Flow<List<LessonProgressEntity>> = progress.observeAll(userId)
    fun observeAttempts(userId: Long): Flow<List<QuizAttemptEntity>> = progress.allAttempts(userId)
    fun observeAchievements(userId: Long): Flow<List<AchievementEntity>> = achievements.observe(userId)
    fun observeTactics(userId: Long): Flow<List<TacticStatEntity>> = tactics.observe(userId)
    fun observeDueCount(userId: Long): Flow<Int> = reviews.dueCount(userId, today())
    fun leaderboard(): Flow<List<UserEntity>> = users.leaderboard()

    // ---------- смена ----------

    /** Следующий день сюжета, а после десятого дня свободная смена. */
    suspend fun planShift(userId: Long): ShiftPlan = withContext(Dispatchers.IO) {
        val user = users.byId(userId) ?: return@withContext ShiftPlan(null, emptyList())
        val next = Story.day(prefs.storyDay(userId) + 1)
        if (next != null) ShiftPlanner.story(next) else ShiftPlanner.free(Levels.levelFor(user.xp), prefs.freeShifts(userId))
    }

    /** Вопросы, которые пора повторить. */
    suspend fun dueAsks(userId: Long): List<ShiftStep.Ask> = withContext(Dispatchers.IO) {
        reviews.due(userId, today(), 8).mapNotNull { if (it.cardId.startsWith("q:")) ShiftPlanner.parseAsk(it.cardId, review = true) else null }
    }

    /** Закрыть смену. Ежедневная смена продлевает серию и даёт бонус, дополнительные только очки за шаги. */
    suspend fun finishShift(userId: Long, results: List<StepResult>, day: StoryDay?): Reward = withContext(Dispatchers.IO) {
        if (day != null) prefs.setStoryDay(userId, maxOf(prefs.storyDay(userId), day.number))
        else prefs.setFreeShifts(userId, prefs.freeShifts(userId) + 1)
        db.withTransaction {
            val today = today()
            val user = users.byId(userId)!!
            val daily = user.shiftDoneDay != today
            val clean = results.all { it.correct }
            var gain = results.sumOf { it.xp }
            if (daily) gain += XpRules.SHIFT_BONUS + if (clean) XpRules.CLEAN_SHIFT_BONUS else 0

            var updated = user.copy(xp = user.xp + gain)
            var freezeUsed = false
            if (daily) {
                val (u, used) = touchStreak(updated, today)
                updated = u.copy(shiftDoneDay = today); freezeUsed = used
            }
            users.update(updated)
            progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = SHIFT_ID, correct = results.count { it.correct }, total = results.size, xpGained = gain))

            val unlocked = mutableListOf<Achievement>()
            unlock(userId, Achievement.FIRST_SHIFT, unlocked)
            if (clean) unlock(userId, Achievement.CLEAN_SHIFT, unlocked)
            val hour = LocalTime.now().hour
            if (hour >= 23 || hour < 5) unlock(userId, Achievement.NIGHT_SHIFT, unlocked)
            checkGlobal(updated, unlocked)
            Reward(gain, levelUp(user.xp, updated.xp), unlocked, updated.streak, freezeUsed)
        }
    }

    /** Документ разобран: статистика приёмов, повторение и «зоркий глаз». */
    suspend fun recordDoc(userId: Long, caseId: String, verdictRight: Boolean, allFlags: Boolean, caught: List<Tactic>, missed: List<Tactic>): List<Achievement> =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                recordTactics(userId, caught, missed)
                val learned = recordCardInternal(userId, "f:$caseId", verdictRight && allFlags, confident = true)
                progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = DOC_ID, correct = if (allFlags && verdictRight) 1 else 0, total = 1, xpGained = 0))
                val unlocked = mutableListOf<Achievement>()
                if (learned) unlock(userId, Achievement.LEARNED, unlocked)
                if (progress.perfectCountFor(userId, DOC_ID) >= 10) unlock(userId, Achievement.EAGLE_EYE, unlocked)
                unlocked
            }
        }

    /** Ответ на вопрос (в смене или в повторении). */
    suspend fun recordAnswer(userId: Long, cardId: String, correct: Boolean, confident: Boolean): List<Achievement> =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val learned = recordCardInternal(userId, cardId, correct, confident)
                progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = CARD_ID, correct = if (correct) 1 else 0, total = 1, xpGained = 0))
                val unlocked = mutableListOf<Achievement>()
                if (learned) unlock(userId, Achievement.LEARNED, unlocked)
                if (progress.countFor(userId, CARD_ID) >= 20) unlock(userId, Achievement.MEMORY, unlocked)
                unlocked
            }
        }

    /** Разговор закончен. */
    suspend fun finishDialogue(userId: Long, scenarioId: String, won: Boolean, caught: List<Tactic>, fell: List<Tactic>, standalone: Boolean): Reward =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val user = users.byId(userId)!!
                val gain = if (!standalone) 0 else if (won) XpRules.DIALOGUE_WON else XpRules.DIALOGUE_LOST
                val updated = user.copy(xp = user.xp + gain)
                users.update(updated)
                recordTactics(userId, caught, fell)
                progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = "dlg:$scenarioId", correct = if (won) 1 else 0, total = 1, xpGained = gain))
                val unlocked = mutableListOf<Achievement>()
                if (won) when (Scenarios.byId(scenarioId)?.mode) {
                    Mode.CHAT -> unlock(userId, if (scenarioId == "bank-call") Achievement.HUNG_UP else Achievement.NOT_FOOLED, unlocked)
                    Mode.GUARD -> unlock(userId, Achievement.SAVED_FAMILY, unlocked)
                    null -> {}
                }
                if (progress.wonDialogues(userId).size >= Scenarios.all.size) unlock(userId, Achievement.ALL_SCENARIOS, unlocked)
                checkGlobal(updated, unlocked)
                Reward(gain, levelUp(user.xp, updated.xp), unlocked)
            }
        }

    // ---------- уроки справочника ----------

    suspend fun submitQuiz(userId: Long, lessonId: String, correct: Int, total: Int): QuizOutcome =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val user = users.byId(userId)!!
                val prev = progress.get(userId, lessonId)
                val passed = XpRules.passed(correct, total)

                // XP даём только за улучшение лучшего результата, чтобы нельзя было фармить один урок
                val prevValue = prev?.let { XpRules.quizValue(it.bestCorrect, it.total) } ?: 0
                val gain = (XpRules.quizValue(correct, total) - prevValue).coerceAtLeast(0)

                val best = maxOf(prev?.bestCorrect ?: 0, correct)
                progress.upsert(
                    LessonProgressEntity(
                        userId, lessonId, best, total,
                        completed = (prev?.completed == true) || passed,
                        completedAt = if (prev?.completed == true) prev.completedAt else System.currentTimeMillis()
                    )
                )
                progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = lessonId, correct = correct, total = total, xpGained = gain))
                val updated = user.copy(xp = user.xp + gain)
                users.update(updated)
                val unlocked = mutableListOf<Achievement>()
                checkGlobal(updated, unlocked)
                QuizOutcome(correct, total, gain, passed, levelUp(user.xp, updated.xp), unlocked)
            }
        }



    suspend fun markChecked(userId: Long): Achievement? = withContext(Dispatchers.IO) {
        val list = mutableListOf<Achievement>()
        unlock(userId, Achievement.CHECKER, list)
        list.firstOrNull()
    }

    // ---------- расследование и ночной завал ----------

    /** @return улику, если она найдена впервые. */
    suspend fun findClue(userId: Long, source: String): Clue? = withContext(Dispatchers.IO) {
        val clue = Investigation.bySource(source) ?: return@withContext null
        if (achievements.insert(AchievementEntity(userId, CLUE + clue.id)) == -1L) return@withContext null
        val list = mutableListOf<Achievement>()
        unlock(userId, Achievement.FIRST_CLUE, list)
        clue
    }

    suspend fun solveCase(userId: Long, suspectId: String): Reward = withContext(Dispatchers.IO) {
        db.withTransaction {
            val guilty = Investigation.suspects.first { it.id == suspectId }.guilty
            val user = users.byId(userId)!!
            val unlocked = mutableListOf<Achievement>()
            var gain = 0
            if (guilty && achievements.insert(AchievementEntity(userId, Achievement.CASE_CLOSED.name)) != -1L) {
                unlocked += Achievement.CASE_CLOSED; gain = 150
            }
            val updated = user.copy(xp = user.xp + gain)
            users.update(updated)
            checkGlobal(updated, unlocked)
            Reward(gain, levelUp(user.xp, updated.xp), unlocked)
        }
    }

    suspend fun finishRush(userId: Long, score: Int): Reward = withContext(Dispatchers.IO) {
        db.withTransaction {
            val user = users.byId(userId)!!
            val gain = (score / 40).coerceAtMost(80)
            val updated = user.copy(xp = user.xp + gain)
            users.update(updated)
            progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = RUSH_ID, correct = score, total = 0, xpGained = gain))
            val unlocked = mutableListOf<Achievement>()
            if (score >= 1500) unlock(userId, Achievement.RUSH, unlocked)
            checkGlobal(updated, unlocked)
            Reward(gain, levelUp(user.xp, updated.xp), unlocked)
        }
    }

    // ---------- соперники для локальной лиги ----------

    suspend fun seedRivalsIfNeeded() = withContext(Dispatchers.IO) {
        if (users.botCount() > 0) return@withContext
        val rivals = listOf(
            "Айгерим С." to 1240, "Данияр К." to 980, "Мадина Т." to 860, "Ерлан Б." to 640,
            "Алина Ж." to 420, "Тимур Н." to 310, "Сабина О." to 190, "Нурлан А." to 80
        )
        users.insertAll(rivals.mapIndexed { i, (name, xp) ->
            UserEntity(
                username = "bot_$i", displayName = name, passwordHash = "", salt = "",
                avatar = i % 8, xp = xp, streak = (xp / 150), isBot = true
            )
        })
    }

    // ---------- внутреннее ----------

    /** @return true, если это исправление прошлой ошибки (для «Век живи»). */
    private suspend fun recordCardInternal(userId: Long, cardId: String, correct: Boolean, confident: Boolean): Boolean {
        val prev = reviews.get(userId, cardId)
        val (box, due) = Leitner.next(prev?.box ?: 1, correct, confident, today())
        reviews.upsert(ReviewCardEntity(userId, cardId, box, due, (prev?.lapses ?: 0) + if (correct) 0 else 1))
        return correct && prev != null && prev.lapses > 0 && prev.box == 1
    }

    private suspend fun recordTactics(userId: Long, caught: List<Tactic>, missed: List<Tactic>) {
        (caught + missed).distinct().forEach { t ->
            val s = tactics.get(userId, t.name) ?: TacticStatEntity(userId, t.name, 0, 0)
            tactics.upsert(s.copy(caught = s.caught + caught.count { it == t }, missed = s.missed + missed.count { it == t }))
        }
    }

    /** Серия с «заморозкой»: один пропущенный день не обнуляет серию, если есть заморозка. */
    private fun touchStreak(u: UserEntity, today: Long): Pair<UserEntity, Boolean> {
        var freezes = u.freezes
        var used = false
        val streak = when (u.lastActiveDay) {
            today -> maxOf(u.streak, 1)
            today - 1 -> u.streak + 1
            today - 2 -> if (freezes > 0) { freezes--; used = true; u.streak + 1 } else 1
            else -> 1
        }
        // за каждые 7 дней серии выдаём заморозку, но держим не больше двух
        if (streak > 0 && streak % 7 == 0 && u.lastActiveDay != today) freezes = (freezes + 1).coerceAtMost(2)
        return u.copy(streak = streak, bestStreak = maxOf(u.bestStreak, streak), lastActiveDay = today, freezes = freezes) to used
    }

    private fun levelUp(oldXp: Int, newXp: Int): Int? =
        Levels.levelFor(newXp).takeIf { it > Levels.levelFor(oldXp) }

    private suspend fun unlock(userId: Long, a: Achievement, into: MutableList<Achievement>) {
        if (achievements.insert(AchievementEntity(userId, a.name)) != -1L) into += a
    }

    private suspend fun checkGlobal(u: UserEntity, into: MutableList<Achievement>) {
        if (u.streak >= 3) unlock(u.id, Achievement.STREAK_3, into)
        if (u.streak >= 7) unlock(u.id, Achievement.STREAK_7, into)
        if (u.xp >= 500) unlock(u.id, Achievement.XP_500, into)
        if (u.xp >= 1500) unlock(u.id, Achievement.XP_1500, into)
        val done = progress.all(u.id).filter { it.completed }.map { it.lessonId }.toSet()
        if (Guide.lessons.all { it.id in done }) unlock(u.id, Achievement.GRADUATE, into)
    }

    companion object {
        const val SHIFT_ID = "shift"
        const val DOC_ID = "doc"
        const val CARD_ID = "card"
        const val RUSH_ID = "rush"
        const val CLUE = "CLUE:"
    }
}
