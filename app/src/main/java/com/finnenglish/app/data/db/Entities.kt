package com.finnenglish.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "words",
    indices = [
        Index(value = ["level"]),
        Index(value = ["status"]),
        Index(value = ["nextReviewAt"]),
        Index(value = ["packId"]),
        Index(value = ["word"])
    ]
)
data class WordEntity(
    @PrimaryKey val id: String,
    val word: String,
    val phoneticUs: String = "",
    val phoneticUk: String = "",
    val pos: String = "",
    val meaning: String,
    val level: String = "daily", // daily | cet4 | cet6 | custom
    val orderIndex: Int = 0,
    val phrasesJson: String = "[]",
    val examplesJson: String = "[]",
    val packId: String = "core",
    // SRS state
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val status: String = "new", // new | learning | mastered
    val wrongCount: Int = 0,
    val correctCount: Int = 0,
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "scenarios",
    indices = [Index(value = ["phase"]), Index(value = ["packId"])]
)
data class ScenarioEntity(
    @PrimaryKey val id: String,
    val titleZh: String,
    val titleEn: String,
    val phase: Int = 1,
    val targetDay: Int = 30,
    val category: String = "社交",
    val difficulty: Int = 1,
    val summary: String = "",
    val partnerName: String = "Alex",
    val partnerRole: String = "对话伙伴",
    val keyPatternsJson: String = "[]",
    val turnsJson: String = "[]",
    val packId: String = "core",
    val completedCount: Int = 0,
    val bestScore: Int = 0,
    val lastPracticedAt: Long = 0L
)

@Entity(
    tableName = "daily_phrases",
    indices = [Index(value = ["category"])]
)
data class DailyPhraseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val en: String,
    val zh: String,
    val note: String = "",
    val isFavorite: Boolean = false
)

@Entity(tableName = "study_packs")
data class StudyPackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val source: String = "builtin", // builtin | ai | remote | local
    val version: String = "1.0.0",
    val wordCount: Int = 0,
    val scenarioCount: Int = 0,
    val syncedAt: Long = 0L
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["sessionId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val role: String, // user | assistant
    val textEn: String,
    val textZh: String = "",
    val correction: String = "",
    val betterExpression: String = "",
    val suggestedVocabJson: String = "[]",
    val isOffline: Boolean = false,
    val createdAt: Long = 0L
)

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val newWords: Int = 0,
    val reviewedWords: Int = 0,
    val quizCount: Int = 0,
    val quizCorrect: Int = 0,
    val dialogTurns: Int = 0,
    val minutesSpent: Int = 0
)

@Entity(tableName = "coach_reports")
data class CoachReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val isAiGenerated: Boolean,
    val summary: String,
    val strengthsJson: String = "[]",
    val weaknessesJson: String = "[]",
    val nextStepsJson: String = "[]",
    val linkedPackId: String = ""
)
