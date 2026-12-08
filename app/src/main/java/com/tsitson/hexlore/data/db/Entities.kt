package com.tsitson.hexlore.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["username"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val salt: String,
    val avatar: Int = 0,
    val xp: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Номер дня (LocalDate.toEpochDay) последней учебной активности. */
    val lastActiveDay: Long = 0,
    /** День, за который уже получен бонус «Задачи дня». */
    val dailyDoneDay: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** Соперники из локальной лиги: в них нельзя войти. */
    val isBot: Boolean = false
)

@Entity(tableName = "lesson_progress", primaryKeys = ["userId", "lessonId"])
data class LessonProgressEntity(
    val userId: Long,
    val lessonId: String,
    val bestCorrect: Int,
    val total: Int,
    val completed: Boolean,
    val completedAt: Long
)

@Entity(tableName = "quiz_attempts", indices = [Index("userId")])
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val lessonId: String,
    val correct: Int,
    val total: Int,
    val xpGained: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements", primaryKeys = ["userId", "achievementId"])
data class AchievementEntity(
    val userId: Long,
    val achievementId: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks", primaryKeys = ["userId", "lessonId"])
data class BookmarkEntity(
    val userId: Long,
    val lessonId: String,
    val createdAt: Long = System.currentTimeMillis()
)
