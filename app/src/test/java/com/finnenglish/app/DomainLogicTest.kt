package com.finnenglish.app

import com.finnenglish.app.ai.OpenAiClient
import com.finnenglish.app.data.db.DailyLogEntity
import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.domain.DateKeys
import com.finnenglish.app.domain.OfflineChatResponder
import com.finnenglish.app.domain.OfflineCoachEngine
import com.finnenglish.app.domain.OfflineDiagnosisInput
import com.finnenglish.app.domain.OfflineQuizGenerator
import com.finnenglish.app.domain.QuizMode
import com.finnenglish.app.domain.ReviewRating
import com.finnenglish.app.domain.SrsAlgorithm
import com.finnenglish.app.domain.StudyMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DomainLogicTest {

    @Test
    fun srsAlgorithm_goodProgression_and_againReset() {
        val now = 1_700_000_000_000L
        val step1 = SrsAlgorithm.next(0, 0, 2.5, ReviewRating.GOOD, now)
        assertEquals(1, step1.repetitions)
        assertEquals(1, step1.intervalDays)
        assertEquals("learning", step1.status)

        val step2 = SrsAlgorithm.next(step1.repetitions, step1.intervalDays, step1.easeFactor, ReviewRating.GOOD, now)
        assertEquals(2, step2.repetitions)
        assertEquals(6, step2.intervalDays)
        assertEquals("mastered", step2.status)

        val reset = SrsAlgorithm.next(step2.repetitions, step2.intervalDays, step2.easeFactor, ReviewRating.AGAIN, now)
        assertEquals(0, reset.repetitions)
        assertEquals(0, reset.intervalDays)
        assertEquals("learning", reset.status)
        assertTrue(reset.nextReviewAt > now)
    }

    @Test
    fun srsAlgorithm_easyIncreasesEaseAndMarksMastered() {
        val now = 1_700_000_000_000L
        val res = SrsAlgorithm.next(0, 0, 2.5, ReviewRating.EASY, now)
        assertEquals("mastered", res.status)
        assertTrue(res.intervalDays >= 4)
        assertTrue(res.easeFactor > 2.5)
    }

    @Test
    fun studyMetrics_calculatesStreakProperly() {
        val now = 1_700_000_000_000L
        val logs = listOf(
            DailyLogEntity(DateKeys.keyOffsetFromToday(0, now), newWords = 15),
            DailyLogEntity(DateKeys.keyOffsetFromToday(1, now), reviewedWords = 10),
            DailyLogEntity(DateKeys.keyOffsetFromToday(2, now), quizCount = 5),
            DailyLogEntity(DateKeys.keyOffsetFromToday(4, now), newWords = 20)
        )
        assertEquals(3, StudyMetrics.calculateStreak(logs, now))
        assertEquals(50, StudyMetrics.estimatedDaysToGoal(1000, 20))
    }

    @Test
    fun offlineQuizGenerator_buildsFourOptionsPerQuestion() {
        val words = listOf(
            WordEntity(
                id = "w1", word = "ability", meaning = "n. 能力", level = "daily",
                examplesJson = """[{"e":"She has the ability to lead.","z":"她有领导能力。"}]"""
            ),
            WordEntity(id = "w2", word = "enable", meaning = "v. 使能够", level = "cet4"),
            WordEntity(id = "w3", word = "access", meaning = "n. 入口；通道", level = "cet4"),
            WordEntity(id = "w4", word = "reconcile", meaning = "v. 使和解", level = "cet6"),
            WordEntity(id = "w5", word = "resolute", meaning = "adj. 坚定的", level = "cet6")
        )
        val enToZh = OfflineQuizGenerator.generate(words, words, QuizMode.EN_TO_ZH, count = 4, random = Random(7))
        assertEquals(4, enToZh.size)
        enToZh.forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.correctIndex in 0..3)
        }

        val cloze = OfflineQuizGenerator.generate(listOf(words.first()), words, QuizMode.CLOZE, count = 1, random = Random(7))
        assertEquals(1, cloze.size)
        assertTrue(cloze.first().prompt.contains("______"))
    }

    @Test
    fun offlineCoachEngine_prioritizesBacklogAndWeakWords() {
        val res = OfflineCoachEngine.analyze(
            OfflineDiagnosisInput(
                daysElapsed = 12,
                streakDays = 8,
                dailyGoal = 20,
                studyFocus = "balanced",
                dailyTotal = 1984,
                dailyMastered = 200,
                cet4Total = 3105,
                cet4Mastered = 40,
                cet6Total = 2061,
                cet6Mastered = 0,
                dueCount = 42,
                scenariosCompleted = 2,
                scenariosTotal = 24,
                recentLogs = listOf(DailyLogEntity(DateKeys.todayKey(), newWords = 20, quizCount = 10, quizCorrect = 6)),
                weakWords = listOf(WordEntity(id = "x", word = "reconcile", meaning = "v. 使和解", wrongCount = 3))
            )
        )
        assertTrue(res.strengths.any { it.contains("8") })
        assertTrue(res.weaknesses.any { it.contains("42") })
        assertTrue(res.nextSteps.any { it.contains("reconcile") })
    }

    @Test
    fun offlineChatResponder_givesFriendlyReplyAndTip() {
        val r = OfflineChatResponder.reply("I very like it", "咖啡馆点单")
        assertTrue(r.replyEn.isNotBlank())
        assertTrue(r.correction.contains("really like"))
    }

    @Test
    fun openAiClient_normalizesEndpointAndExtractsJsonBlock() {
        val client = OpenAiClient()
        assertEquals("https://api.deepseek.com/v1/chat/completions", client.resolveEndpoint("https://api.deepseek.com/v1"))
        assertEquals("https://api.deepseek.com/v1/chat/completions", client.resolveEndpoint("https://api.deepseek.com/v1/"))
        assertEquals("https://example.com/v1/chat/completions", client.resolveEndpoint("https://example.com/v1/chat/completions"))

        val fenced = "Here is the JSON:\n```json\n{\"replyEn\":\"Hi\",\"replyZh\":\"嗨\"}\n```"
        assertEquals("{\"replyEn\":\"Hi\",\"replyZh\":\"嗨\"}", client.extractJsonBlock(fenced))
    }
}
