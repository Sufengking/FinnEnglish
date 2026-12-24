package com.finnenglish.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WordEntity::class,
        ScenarioEntity::class,
        DailyPhraseEntity::class,
        StudyPackEntity::class,
        ChatMessageEntity::class,
        DailyLogEntity::class,
        CoachReportEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FinnDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun scenarioDao(): ScenarioDao
    abstract fun dailyPhraseDao(): DailyPhraseDao
    abstract fun studyPackDao(): StudyPackDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun coachReportDao(): CoachReportDao

    companion object {
        private const val DB_NAME = "finn_english.db"

        fun create(context: Context): FinnDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                FinnDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
