package com.tsitson.hexlore.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(users: List<UserEntity>)

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun byId(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE username = :username COLLATE NOCASE AND isBot = 0 LIMIT 1")
    suspend fun byUsername(username: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY xp DESC, displayName ASC")
    fun leaderboard(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE isBot = 1")
    suspend fun botCount(): Int

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress WHERE userId = :userId")
    fun observeAll(userId: Long): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE userId = :userId AND lessonId = :lessonId")
    suspend fun get(userId: Long, lessonId: String): LessonProgressEntity?

    @Query("SELECT * FROM lesson_progress WHERE userId = :userId")
    suspend fun all(userId: Long): List<LessonProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LessonProgressEntity)

    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM quiz_attempts WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    fun recentAttempts(userId: Long, limit: Int): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE userId = :userId")
    fun allAttempts(userId: Long): Flow<List<QuizAttemptEntity>>

    @Query("SELECT COUNT(*) FROM quiz_attempts WHERE userId = :userId AND correct = total")
    suspend fun perfectCount(userId: Long): Int

    @Query("SELECT COUNT(*) FROM quiz_attempts WHERE userId = :userId AND lessonId = :lessonId AND correct = total")
    suspend fun perfectCountFor(userId: Long, lessonId: String): Int

    @Query("SELECT COUNT(*) FROM quiz_attempts WHERE userId = :userId AND lessonId = :lessonId")
    suspend fun countFor(userId: Long, lessonId: String): Int

    @Query("SELECT DISTINCT lessonId FROM quiz_attempts WHERE userId = :userId AND lessonId LIKE 'dlg:%' AND correct = 1")
    suspend fun wonDialogues(userId: Long): List<String>

    @Query("DELETE FROM lesson_progress WHERE userId = :userId")
    suspend fun clearProgress(userId: Long)

    @Query("DELETE FROM quiz_attempts WHERE userId = :userId")
    suspend fun clearAttempts(userId: Long)
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY unlockedAt DESC")
    fun observe(userId: Long): Flow<List<AchievementEntity>>

    @Query("SELECT achievementId FROM achievements WHERE userId = :userId")
    suspend fun ids(userId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(a: AchievementEntity): Long

    @Query("DELETE FROM achievements WHERE userId = :userId")
    suspend fun clear(userId: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE userId = :userId ORDER BY createdAt DESC")
    fun observe(userId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE userId = :userId")
    suspend fun count(userId: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE userId = :userId AND lessonId = :lessonId)")
    suspend fun exists(userId: Long, lessonId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(b: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE userId = :userId AND lessonId = :lessonId")
    suspend fun delete(userId: Long, lessonId: String)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM review_cards WHERE userId = :userId AND cardId = :cardId")
    suspend fun get(userId: Long, cardId: String): ReviewCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: ReviewCardEntity)

    @Query("SELECT * FROM review_cards WHERE userId = :userId AND dueDay <= :today ORDER BY dueDay, box LIMIT :limit")
    suspend fun due(userId: Long, today: Long, limit: Int): List<ReviewCardEntity>

    @Query("SELECT COUNT(*) FROM review_cards WHERE userId = :userId AND dueDay <= :today")
    fun dueCount(userId: Long, today: Long): Flow<Int>

    @Query("SELECT * FROM review_cards WHERE userId = :userId")
    fun observe(userId: Long): Flow<List<ReviewCardEntity>>

    @Query("DELETE FROM review_cards WHERE userId = :userId")
    suspend fun clear(userId: Long)
}

@Dao
interface TacticDao {
    @Query("SELECT * FROM tactic_stats WHERE userId = :userId")
    fun observe(userId: Long): Flow<List<TacticStatEntity>>

    @Query("SELECT * FROM tactic_stats WHERE userId = :userId AND tactic = :tactic")
    suspend fun get(userId: Long, tactic: String): TacticStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: TacticStatEntity)

    @Query("DELETE FROM tactic_stats WHERE userId = :userId")
    suspend fun clear(userId: Long)
}
