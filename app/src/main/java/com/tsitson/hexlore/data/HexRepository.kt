package com.tsitson.hexlore.data

import androidx.room.withTransaction
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.Lesson
import com.tsitson.hexlore.data.content.Question
import com.tsitson.hexlore.data.db.AchievementEntity
import com.tsitson.hexlore.data.db.BookmarkEntity
import com.tsitson.hexlore.data.db.HexloreDatabase
import com.tsitson.hexlore.data.db.LessonProgressEntity
import com.tsitson.hexlore.data.db.QuizAttemptEntity
import com.tsitson.hexlore.data.db.UserEntity
import com.tsitson.hexlore.domain.Achievement
import com.tsitson.hexlore.domain.Levels
import com.tsitson.hexlore.domain.XpRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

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

/** Единая точка доступа к данным: аккаунты, прогресс, XP, серии, достижения, закладки. */
class HexRepository(private val db: HexloreDatabase, val prefs: Prefs) {

    companion object {
        /** Идентификатор «урока» для попыток «Задачи дня» в истории. */
        const val DAILY_ID = "daily"
    }

    private val users = db.users()
    private val progress = db.progress()
    private val achievements = db.achievements()
    private val bookmarks = db.bookmarks()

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

    suspend fun updateProfile(userId: Long, displayName: String, avatar: Int) = withContext(Dispatchers.IO) {
        users.byId(userId)?.let { users.update(it.copy(displayName = displayName.trim().ifBlank { it.displayName }, avatar = avatar)) }
    }

    suspend fun deleteAccount(userId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            progress.clearProgress(userId); progress.clearAttempts(userId); achievements.clear(userId)
            users.delete(userId)
        }
        prefs.setSession(null)
    }

    suspend fun resetProgress(userId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            progress.clearProgress(userId); progress.clearAttempts(userId); achievements.clear(userId)
            users.byId(userId)?.let { users.update(it.copy(xp = 0, streak = 0, lastActiveDay = 0, dailyDoneDay = 0)) }
        }
    }

    // ---------- наблюдение ----------

    fun observeUser(id: Long): Flow<UserEntity?> = users.observe(id)
    fun observeProgress(userId: Long): Flow<List<LessonProgressEntity>> = progress.observeAll(userId)
    fun observeAttempts(userId: Long): Flow<List<QuizAttemptEntity>> = progress.allAttempts(userId)
    fun observeRecentAttempts(userId: Long): Flow<List<QuizAttemptEntity>> = progress.recentAttempts(userId, 20)
    fun observeAchievements(userId: Long): Flow<List<AchievementEntity>> = achievements.observe(userId)
    fun observeBookmarks(userId: Long): Flow<List<BookmarkEntity>> = bookmarks.observe(userId)
    fun leaderboard(): Flow<List<UserEntity>> = users.leaderboard()

    // ---------- задача дня ----------

    fun dailyQuestion(day: Long = LocalDate.now().toEpochDay()): Pair<Lesson, Question> {
        val all = CourseCatalog.allQuestions
        return all[((day * 7919) % all.size).toInt()]
    }

    suspend fun submitDaily(userId: Long, correct: Boolean): QuizOutcome = withContext(Dispatchers.IO) {
        db.withTransaction {
            val today = LocalDate.now().toEpochDay()
            val user = users.byId(userId)!!
            if (user.dailyDoneDay == today) return@withTransaction QuizOutcome(if (correct) 1 else 0, 1, 0, correct, null, emptyList())
            val gain = if (correct) XpRules.DAILY_BONUS else 5
            val updated = touchStreak(user.copy(xp = user.xp + gain, dailyDoneDay = today), today)
            users.update(updated)
            progress.insertAttempt(QuizAttemptEntity(userId = userId, lessonId = DAILY_ID, correct = if (correct) 1 else 0, total = 1, xpGained = gain))
            val unlocked = mutableListOf<Achievement>()
            if (correct) unlock(userId, Achievement.DAILY, unlocked)
            checkGlobal(updated, unlocked)
            QuizOutcome(if (correct) 1 else 0, 1, gain, correct, levelUp(user.xp, updated.xp), unlocked)
        }
    }

    // ---------- квизы ----------

    suspend fun submitQuiz(userId: Long, lessonId: String, correct: Int, total: Int): QuizOutcome =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val today = LocalDate.now().toEpochDay()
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

                var updated = user.copy(xp = user.xp + gain)
                if (passed) updated = touchStreak(updated, today)
                users.update(updated)

                val unlocked = mutableListOf<Achievement>()
                if (passed) {
                    unlock(userId, Achievement.FIRST_STEP, unlocked)
                    val hour = LocalTime.now().hour
                    if (hour >= 23 || hour < 5) unlock(userId, Achievement.NIGHT_OWL, unlocked)
                }
                if (correct == total) {
                    unlock(userId, Achievement.PERFECTIONIST, unlocked)
                    if (progress.perfectCount(userId) >= 5) unlock(userId, Achievement.SHARPSHOOTER, unlocked)
                }
                checkGlobal(updated, unlocked)
                QuizOutcome(correct, total, gain, passed, levelUp(user.xp, updated.xp), unlocked)
            }
        }

    // ---------- закладки и лаборатория ----------

    suspend fun isBookmarked(userId: Long, lessonId: String) = bookmarks.exists(userId, lessonId)

    /** @return новое состояние закладки и, если есть, открытое достижение. */
    suspend fun toggleBookmark(userId: Long, lessonId: String): Pair<Boolean, Achievement?> = withContext(Dispatchers.IO) {
        if (bookmarks.exists(userId, lessonId)) {
            bookmarks.delete(userId, lessonId); false to null
        } else {
            bookmarks.insert(BookmarkEntity(userId, lessonId))
            val list = mutableListOf<Achievement>()
            if (bookmarks.count(userId) >= 5) unlock(userId, Achievement.COLLECTOR, list)
            true to list.firstOrNull()
        }
    }

    suspend fun markLabUsed(userId: Long): Achievement? = withContext(Dispatchers.IO) {
        val list = mutableListOf<Achievement>()
        unlock(userId, Achievement.LAB_RAT, list)
        list.firstOrNull()
    }

    // ---------- соперники для локальной лиги ----------

    suspend fun seedRivalsIfNeeded() = withContext(Dispatchers.IO) {
        if (users.botCount() > 0) return@withContext
        val rivals = listOf(
            "n0va" to 1240, "ByteWolf" to 980, "Zer0Day_Aru" to 860, "Cipher_Ai" to 640,
            "root_dana" to 420, "PacketSnail" to 310, "h4ck_almaty" to 190, "NullPointer" to 80
        )
        users.insertAll(rivals.mapIndexed { i, (name, xp) ->
            UserEntity(
                username = "bot_$i", displayName = name, passwordHash = "", salt = "",
                avatar = i % 8, xp = xp, streak = (xp / 150), isBot = true
            )
        })
    }

    // ---------- внутреннее ----------

    private fun touchStreak(u: UserEntity, today: Long): UserEntity {
        val streak = when (u.lastActiveDay) {
            today -> maxOf(u.streak, 1)
            today - 1 -> u.streak + 1
            else -> 1
        }
        return u.copy(streak = streak, bestStreak = maxOf(u.bestStreak, streak), lastActiveDay = today)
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
        val finished = CourseCatalog.courses.count { c -> c.lessons.all { it.id in done } }
        if (finished >= 1) unlock(u.id, Achievement.GRADUATE, into)
        if (finished == CourseCatalog.courses.size) unlock(u.id, Achievement.GRANDMASTER, into)
    }
}
