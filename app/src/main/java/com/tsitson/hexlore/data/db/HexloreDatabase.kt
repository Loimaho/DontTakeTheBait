package com.tsitson.hexlore.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        LessonProgressEntity::class,
        QuizAttemptEntity::class,
        AchievementEntity::class,
        BookmarkEntity::class,
        ReviewCardEntity::class,
        TacticStatEntity::class,
    ],
    version = 2,
    exportSchema = true
)
abstract class HexloreDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun progress(): ProgressDao
    abstract fun achievements(): AchievementDao
    abstract fun bookmarks(): BookmarkDao
    abstract fun reviews(): ReviewDao
    abstract fun tactics(): TacticDao

    companion object {
        /** Версия 2.0: смены, интервальные повторения и статистика приёмов. Старые данные сохраняются. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN shiftDoneDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN freezes INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE TABLE IF NOT EXISTS review_cards (userId INTEGER NOT NULL, cardId TEXT NOT NULL, box INTEGER NOT NULL, dueDay INTEGER NOT NULL, lapses INTEGER NOT NULL, PRIMARY KEY(userId, cardId))")
                db.execSQL("CREATE TABLE IF NOT EXISTS tactic_stats (userId INTEGER NOT NULL, tactic TEXT NOT NULL, caught INTEGER NOT NULL, missed INTEGER NOT NULL, PRIMARY KEY(userId, tactic))")
            }
        }

        fun create(context: Context): HexloreDatabase =
            Room.databaseBuilder(context, HexloreDatabase::class.java, "hexlore.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
