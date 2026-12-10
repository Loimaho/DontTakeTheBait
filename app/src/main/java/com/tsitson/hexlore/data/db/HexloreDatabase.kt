package com.tsitson.hexlore.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        LessonProgressEntity::class,
        QuizAttemptEntity::class,
        AchievementEntity::class,
        ReviewCardEntity::class,
        TacticStatEntity::class,
    ],
    version = 1,
    exportSchema = true
)
abstract class HexloreDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun progress(): ProgressDao
    abstract fun achievements(): AchievementDao
    abstract fun reviews(): ReviewDao
    abstract fun tactics(): TacticDao

    companion object {
        fun create(context: Context): HexloreDatabase =
            Room.databaseBuilder(context, HexloreDatabase::class.java, "nevedis.db").build()
    }
}
