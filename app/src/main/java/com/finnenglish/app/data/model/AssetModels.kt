package com.finnenglish.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PhraseGloss(
    val e: String = "",
    val z: String = ""
)

@Serializable
data class ExampleSentence(
    val e: String = "",
    val z: String = ""
)

@Serializable
data class WordAssetDto(
    val id: String,
    val w: String,
    val us: String = "",
    val uk: String = "",
    val p: String = "",
    val m: String,
    val l: String = "daily",
    val o: Int = 0,
    val ph: List<PhraseGloss> = emptyList(),
    val ex: List<ExampleSentence> = emptyList()
)

@Serializable
data class RoadmapDto(
    val dailyGoalDays: Int = 180,
    val vocabGoalDays: Int = 365,
    val phases: List<RoadmapPhaseDto> = emptyList()
)

@Serializable
data class RoadmapPhaseDto(
    val id: Int,
    val title: String,
    val monthRange: String,
    val targetDays: Int,
    val targetDailyNewWords: Int,
    val targetWordCount: Int,
    val vocabTier: String,
    val scenarioCount: Int,
    val focus: String,
    val milestoneCheck: String
)

@Serializable
data class DailyPhraseDto(
    val id: String,
    val category: String,
    val en: String,
    val zh: String,
    val note: String = ""
)

@Serializable
data class DialogChoiceDto(
    val en: String,
    val zh: String,
    val quality: Int = 2,
    val feedback: String = ""
)

@Serializable
data class DialogTurnDto(
    val speaker: String = "ai",
    val en: String = "",
    val zh: String = "",
    val tip: String = "",
    val choices: List<DialogChoiceDto> = emptyList()
)

@Serializable
data class KeyPatternDto(
    val en: String = "",
    val zh: String = ""
)

@Serializable
data class ScenarioAssetDto(
    val id: String,
    val titleZh: String,
    val titleEn: String,
    val phase: Int = 1,
    val targetDay: Int = 30,
    val category: String = "社交",
    val difficulty: Int = 1,
    val summary: String = "",
    val partnerName: String = "Alex",
    val partnerRole: String = "对话伙伴",
    val keyPatterns: List<KeyPatternDto> = emptyList(),
    val turns: List<DialogTurnDto> = emptyList()
)

// --- Remote Pack Sync & Backup DTOs ---

@Serializable
data class PackWordDto(
    val id: String = "",
    val word: String,
    val phoneticUs: String = "",
    val phoneticUk: String = "",
    val pos: String = "",
    val meaning: String,
    val level: String = "custom",
    val phrases: List<PhraseGloss> = emptyList(),
    val examples: List<ExampleSentence> = emptyList()
)

@Serializable
data class ContentPackDto(
    val id: String,
    val title: String,
    val description: String = "",
    val version: String = "1.0.0",
    val wordCount: Int = 0,
    val scenarioCount: Int = 0,
    val words: List<PackWordDto> = emptyList(),
    val scenarios: List<ScenarioAssetDto> = emptyList()
)

@Serializable
data class PackManifestDto(
    val version: String = "1.0.0",
    val updatedAt: String = "",
    val description: String = "",
    val packs: List<ContentPackDto> = emptyList()
)

@Serializable
data class WordProgressBackupDto(
    val wordId: String,
    val word: String,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val status: String = "new",
    val wrongCount: Int = 0,
    val correctCount: Int = 0,
    val isFavorite: Boolean = false
)

@Serializable
data class ScenarioProgressBackupDto(
    val id: String,
    val completedCount: Int = 0,
    val bestScore: Int = 0,
    val lastPracticedAt: Long = 0L
)

@Serializable
data class DailyLogBackupDto(
    val dateKey: String,
    val newWords: Int = 0,
    val reviewedWords: Int = 0,
    val quizCount: Int = 0,
    val quizCorrect: Int = 0,
    val dialogTurns: Int = 0,
    val minutesSpent: Int = 0
)

@Serializable
data class BackupPayloadDto(
    val app: String = "FinnEnglish",
    val schemaVersion: Int = 1,
    val exportedAt: Long = 0L,
    val wordProgress: List<WordProgressBackupDto> = emptyList(),
    val scenarioProgress: List<ScenarioProgressBackupDto> = emptyList(),
    val dailyLogs: List<DailyLogBackupDto> = emptyList(),
    val customPacks: List<ContentPackDto> = emptyList()
)

// --- AI structured outputs ---

@Serializable
data class AiQuizQuestionDto(
    val word: String = "",
    val question: String,
    val options: List<String>,
    val correctIndex: Int = 0,
    val explanation: String = ""
)

@Serializable
data class AiQuizResponseDto(
    val questions: List<AiQuizQuestionDto> = emptyList()
)

@Serializable
data class AiChatReplyDto(
    val replyEn: String = "",
    val replyZh: String = "",
    val correction: String = "",
    val betterExpression: String = "",
    val newVocab: List<PackWordDto> = emptyList()
)

@Serializable
data class AiCoachPlanDto(
    val summary: String = "",
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    val nextSteps: List<String> = emptyList(),
    val packTitle: String = "AI 定制强化包",
    val packDescription: String = "",
    val focusWords: List<PackWordDto> = emptyList(),
    val miniScenario: ScenarioAssetDto? = null
)
