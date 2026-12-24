package com.finnenglish.app.data.repository

import androidx.room.withTransaction
import com.finnenglish.app.data.db.ChatMessageEntity
import com.finnenglish.app.data.db.CoachReportEntity
import com.finnenglish.app.data.db.DailyLogEntity
import com.finnenglish.app.data.db.DailyPhraseEntity
import com.finnenglish.app.data.db.FinnDatabase
import com.finnenglish.app.data.db.ScenarioEntity
import com.finnenglish.app.data.db.StudyPackEntity
import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.data.model.AiChatReplyDto
import com.finnenglish.app.data.model.AiCoachPlanDto
import com.finnenglish.app.data.model.BackupPayloadDto
import com.finnenglish.app.data.model.ContentPackDto
import com.finnenglish.app.data.model.DailyLogBackupDto
import com.finnenglish.app.data.model.ExampleSentence
import com.finnenglish.app.data.model.PackWordDto
import com.finnenglish.app.data.model.PhraseGloss
import com.finnenglish.app.data.model.ScenarioAssetDto
import com.finnenglish.app.data.model.ScenarioProgressBackupDto
import com.finnenglish.app.data.model.WordProgressBackupDto
import com.finnenglish.app.domain.DateKeys
import com.finnenglish.app.domain.OfflineDiagnosisResult
import com.finnenglish.app.domain.ReviewRating
import com.finnenglish.app.domain.SrsAlgorithm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LearningRepository(private val db: FinnDatabase) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val wordDao = db.wordDao()
    val scenarioDao = db.scenarioDao()
    val phraseDao = db.dailyPhraseDao()
    val packDao = db.studyPackDao()
    val chatDao = db.chatMessageDao()
    val logDao = db.dailyLogDao()
    val reportDao = db.coachReportDao()

    fun observeTotalWords(): Flow<Int> = wordDao.observeTotalCount()
    fun observeMasteredWords(): Flow<Int> = wordDao.observeMasteredCount()
    fun observeLearningWords(): Flow<Int> = wordDao.observeLearningCount()
    fun observeDueWords(now: Long): Flow<Int> = wordDao.observeDueCount(now)
    fun observeDailyTotal(): Flow<Int> = wordDao.observeDailyTotal()
    fun observeDailyMastered(): Flow<Int> = wordDao.observeDailyMastered()
    fun observeCet4Total(): Flow<Int> = wordDao.observeCet4Total()
    fun observeCet4Mastered(): Flow<Int> = wordDao.observeCet4Mastered()
    fun observeCet6Total(): Flow<Int> = wordDao.observeCet6Total()
    fun observeCet6Mastered(): Flow<Int> = wordDao.observeCet6Mastered()
    fun observeCustomTotal(): Flow<Int> = wordDao.observeCustomTotal()

    fun observeFavorites(): Flow<List<WordEntity>> = wordDao.observeFavorites()
    fun observeWrongWords(): Flow<List<WordEntity>> = wordDao.observeWrongWords()
    fun searchWords(level: String, query: String): Flow<List<WordEntity>> = wordDao.searchWords(level, query.trim())

    fun observeScenarios(): Flow<List<ScenarioEntity>> = scenarioDao.observeAll()
    fun observeCompletedScenarios(): Flow<Int> = scenarioDao.observeCompletedCount()
    fun observePhrases(): Flow<List<DailyPhraseEntity>> = phraseDao.observeAll()
    fun observePacks(): Flow<List<StudyPackEntity>> = packDao.observeAll()
    fun observeRecentLogs(limit: Int = 30): Flow<List<DailyLogEntity>> = logDao.observeRecent(limit)
    fun observeCoachReports(): Flow<List<CoachReportEntity>> = reportDao.observeRecent()
    fun observeChat(sessionId: String): Flow<List<ChatMessageEntity>> = chatDao.observeBySession(sessionId)

    suspend fun getStudyQueue(level: String, dailyNewLimit: Int): List<WordEntity> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val due = wordDao.getDueWords(now, 40)
        val newList = when (level) {
            "all" -> wordDao.getNextNewWords(dailyNewLimit)
            "custom" -> wordDao.getWordsByLevel("custom", 60).filter { it.status == "new" }.ifEmpty {
                wordDao.getWordsByLevel("custom", 40)
            }
            else -> wordDao.getNewWordsByLevel(level, dailyNewLimit)
        }
        val combined = (due + newList).distinctBy { it.id }
        if (combined.isNotEmpty()) combined else wordDao.getWordsByLevel(if (level == "all") "daily" else level, 20)
    }

    suspend fun getPackStudyQueue(packId: String): List<WordEntity> = withContext(Dispatchers.IO) {
        wordDao.getWordsByPack(packId, 100)
    }

    suspend fun getQuizWords(level: String, count: Int = 10): Pair<List<WordEntity>, List<WordEntity>> =
        withContext(Dispatchers.IO) {
            val pool = wordDao.getRandomWords(80)
            val targets = when (level) {
                "weak" -> wordDao.getWeakWords(count * 2).ifEmpty { wordDao.getStudiedWords(count * 2) }
                "daily", "cet4", "cet6", "custom" -> {
                    val studied = wordDao.getWordsByLevel(level, 60).filter { it.status != "new" }
                    if (studied.size >= 4) studied else wordDao.getWordsByLevel(level, 60)
                }
                else -> wordDao.getStudiedWords(60).ifEmpty { pool }
            }
            val finalTargets = if (targets.isNotEmpty()) targets else pool
            val finalPool = (pool + finalTargets).distinctBy { it.id }
            finalTargets to finalPool
        }

    suspend fun rateWord(wordId: String, rating: ReviewRating): WordEntity? = withContext(Dispatchers.IO) {
        val current = wordDao.getById(wordId) ?: return@withContext null
        val wasNew = current.status == "new"
        val now = System.currentTimeMillis()
        val next = SrsAlgorithm.next(
            currentRepetitions = current.repetitions,
            currentIntervalDays = current.intervalDays,
            currentEase = current.easeFactor,
            rating = rating,
            nowMillis = now
        )
        val updated = current.copy(
            repetitions = next.repetitions,
            intervalDays = next.intervalDays,
            easeFactor = next.easeFactor,
            nextReviewAt = next.nextReviewAt,
            lastReviewedAt = now,
            status = next.status,
            wrongCount = if (rating == ReviewRating.AGAIN) current.wrongCount + 1 else current.wrongCount,
            correctCount = if (rating == ReviewRating.GOOD || rating == ReviewRating.EASY) current.correctCount + 1 else current.correctCount
        )
        db.withTransaction {
            wordDao.update(updated)
            incrementDailyLog(
                newWords = if (wasNew) 1 else 0,
                reviewedWords = if (!wasNew) 1 else 0,
                minutesDelta = 0
            )
        }
        updated
    }

    suspend fun recordQuizAnswer(wordId: String, isCorrect: Boolean) = withContext(Dispatchers.IO) {
        val current = wordDao.getById(wordId)
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (current != null) {
                val rating = if (isCorrect) ReviewRating.GOOD else ReviewRating.AGAIN
                val next = SrsAlgorithm.next(
                    currentRepetitions = current.repetitions,
                    currentIntervalDays = current.intervalDays,
                    currentEase = current.easeFactor,
                    rating = rating,
                    nowMillis = now
                )
                wordDao.update(
                    current.copy(
                        repetitions = next.repetitions,
                        intervalDays = next.intervalDays,
                        easeFactor = next.easeFactor,
                        nextReviewAt = next.nextReviewAt,
                        lastReviewedAt = now,
                        status = if (isCorrect && current.status == "new") "learning" else next.status,
                        wrongCount = if (isCorrect) current.wrongCount else current.wrongCount + 1,
                        correctCount = if (isCorrect) current.correctCount + 1 else current.correctCount
                    )
                )
            }
            incrementDailyLog(quizCount = 1, quizCorrect = if (isCorrect) 1 else 0)
        }
    }

    suspend fun toggleWordFavorite(wordId: String, favorite: Boolean) = withContext(Dispatchers.IO) {
        wordDao.setFavorite(wordId, favorite)
    }

    suspend fun togglePhraseFavorite(phraseId: String, favorite: Boolean) = withContext(Dispatchers.IO) {
        phraseDao.setFavorite(phraseId, favorite)
    }

    suspend fun completeScenario(scenarioId: String, score: Int) = withContext(Dispatchers.IO) {
        val current = scenarioDao.getById(scenarioId) ?: return@withContext
        db.withTransaction {
            scenarioDao.update(
                current.copy(
                    completedCount = current.completedCount + 1,
                    bestScore = maxOf(current.bestScore, score),
                    lastPracticedAt = System.currentTimeMillis()
                )
            )
            incrementDailyLog(dialogTurns = 6, minutesDelta = 3)
        }
    }

    suspend fun saveChatTurn(
        sessionId: String,
        userText: String,
        aiReply: AiChatReplyDto,
        isOffline: Boolean
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            chatDao.insert(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    textEn = userText,
                    isOffline = isOffline,
                    createdAt = now
                )
            )
            chatDao.insert(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "assistant",
                    textEn = aiReply.replyEn,
                    textZh = aiReply.replyZh,
                    correction = aiReply.correction,
                    betterExpression = aiReply.betterExpression,
                    suggestedVocabJson = json.encodeToString(aiReply.newVocab),
                    isOffline = isOffline,
                    createdAt = now + 1
                )
            )
            incrementDailyLog(dialogTurns = 1, minutesDelta = 1)
        }
    }

    suspend fun clearChatSession(sessionId: String) = withContext(Dispatchers.IO) {
        chatDao.clearSession(sessionId)
    }

    suspend fun saveVocabFromAi(vocab: PackWordDto): Boolean = withContext(Dispatchers.IO) {
        val existing = wordDao.getBySpelling(vocab.word.trim())
        if (existing != null) {
            wordDao.setFavorite(existing.id, true)
            return@withContext false
        }
        val id = "ai_${vocab.word.lowercase().replace(Regex("[^a-z0-9]"), "_")}_${System.currentTimeMillis() % 100000}"
        val entity = WordEntity(
            id = id,
            word = vocab.word.trim(),
            phoneticUs = vocab.phoneticUs,
            phoneticUk = vocab.phoneticUk.ifBlank { vocab.phoneticUs },
            pos = vocab.pos,
            meaning = vocab.meaning,
            level = "custom",
            orderIndex = 0,
            phrasesJson = json.encodeToString(vocab.phrases),
            examplesJson = json.encodeToString(vocab.examples),
            packId = "ai_saved",
            status = "learning",
            isFavorite = true
        )
        db.withTransaction {
            wordDao.upsert(entity)
            packDao.upsert(
                StudyPackEntity(
                    id = "ai_saved",
                    title = "AI 对话生词本",
                    description = "从互动对话中一键收藏并离线缓存的生词。",
                    source = "ai",
                    wordCount = wordDao.countByPack("ai_saved"),
                    syncedAt = System.currentTimeMillis()
                )
            )
        }
        true
    }

    suspend fun saveOfflineDiagnosis(result: OfflineDiagnosisResult) = withContext(Dispatchers.IO) {
        reportDao.insert(
            CoachReportEntity(
                createdAt = System.currentTimeMillis(),
                isAiGenerated = false,
                summary = result.summary,
                strengthsJson = json.encodeToString(result.strengths),
                weaknessesJson = json.encodeToString(result.weaknesses),
                nextStepsJson = json.encodeToString(result.nextSteps)
            )
        )
    }

    suspend fun saveAiCoachPlan(plan: AiCoachPlanDto): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val packId = "ai_pack_$now"
        val wordEntities = plan.focusWords
            .filter { it.word.isNotBlank() && it.meaning.isNotBlank() }
            .distinctBy { it.word.lowercase().trim() }
            .mapIndexed { idx, dto ->
                WordEntity(
                    id = "${packId}_w_$idx",
                    word = dto.word.trim(),
                    phoneticUs = dto.phoneticUs,
                    phoneticUk = dto.phoneticUk.ifBlank { dto.phoneticUs },
                    pos = dto.pos,
                    meaning = dto.meaning,
                    level = "custom",
                    orderIndex = idx + 1,
                    phrasesJson = json.encodeToString(dto.phrases),
                    examplesJson = json.encodeToString(dto.examples),
                    packId = packId,
                    status = "new"
                )
            }

        val scenarioEntity = plan.miniScenario?.takeIf { it.turns.isNotEmpty() }?.let { sc ->
            toScenarioEntity(
                sc.copy(id = "${packId}_sc_1"),
                packId = packId
            )
        }

        db.withTransaction {
            if (wordEntities.isNotEmpty()) {
                wordDao.insertAllIgnore(wordEntities)
            }
            if (scenarioEntity != null) {
                scenarioDao.upsert(scenarioEntity)
            }
            if (wordEntities.isNotEmpty() || scenarioEntity != null) {
                packDao.upsert(
                    StudyPackEntity(
                        id = packId,
                        title = plan.packTitle.ifBlank { "AI 定制强化包" },
                        description = plan.packDescription.ifBlank { plan.summary.take(60) },
                        source = "ai",
                        version = "1.0",
                        wordCount = wordEntities.size,
                        scenarioCount = if (scenarioEntity != null) 1 else 0,
                        syncedAt = now
                    )
                )
            }
            reportDao.insert(
                CoachReportEntity(
                    createdAt = now,
                    isAiGenerated = true,
                    summary = plan.summary,
                    strengthsJson = json.encodeToString(plan.strengths),
                    weaknessesJson = json.encodeToString(plan.weaknesses),
                    nextStepsJson = json.encodeToString(plan.nextSteps),
                    linkedPackId = if (wordEntities.isNotEmpty() || scenarioEntity != null) packId else ""
                )
            )
        }
        packId
    }

    suspend fun importContentPacks(packs: List<ContentPackDto>, source: String): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            var importedWords = 0
            var importedScenarios = 0
            val now = System.currentTimeMillis()
            db.withTransaction {
                packs.forEach { pack ->
                    val safePackId = pack.id.ifBlank { "${source}_${now}" }
                    val wordEntities = pack.words
                        .filter { it.word.isNotBlank() && it.meaning.isNotBlank() }
                        .mapIndexed { idx, w ->
                            WordEntity(
                                id = w.id.ifBlank { "${safePackId}_w_$idx" },
                                word = w.word.trim(),
                                phoneticUs = w.phoneticUs,
                                phoneticUk = w.phoneticUk.ifBlank { w.phoneticUs },
                                pos = w.pos,
                                meaning = w.meaning,
                                level = if (w.level in listOf("daily", "cet4", "cet6", "custom")) w.level else "custom",
                                orderIndex = idx + 1,
                                phrasesJson = json.encodeToString(w.phrases),
                                examplesJson = json.encodeToString(w.examples),
                                packId = safePackId
                            )
                        }
                    if (wordEntities.isNotEmpty()) {
                        wordDao.insertAllIgnore(wordEntities)
                        importedWords += wordEntities.size
                    }
                    pack.scenarios.filter { it.turns.isNotEmpty() }.forEachIndexed { idx, sc ->
                        scenarioDao.upsert(
                            toScenarioEntity(
                                sc.copy(id = sc.id.ifBlank { "${safePackId}_sc_$idx" }),
                                packId = safePackId
                            )
                        )
                        importedScenarios++
                    }
                    packDao.upsert(
                        StudyPackEntity(
                            id = safePackId,
                            title = pack.title.ifBlank { "扩展内容包" },
                            description = pack.description,
                            source = source,
                            version = pack.version,
                            wordCount = wordEntities.size,
                            scenarioCount = pack.scenarios.count { it.turns.isNotEmpty() },
                            syncedAt = now
                        )
                    )
                }
            }
            importedWords to importedScenarios
        }

    suspend fun deleteCustomPack(packId: String) = withContext(Dispatchers.IO) {
        packDao.deleteCustom(packId)
    }

    suspend fun buildBackupPayload(): BackupPayloadDto = withContext(Dispatchers.IO) {
        val progressed = wordDao.getAllProgressedWords().map {
            WordProgressBackupDto(
                wordId = it.id,
                word = it.word,
                repetitions = it.repetitions,
                intervalDays = it.intervalDays,
                easeFactor = it.easeFactor,
                nextReviewAt = it.nextReviewAt,
                lastReviewedAt = it.lastReviewedAt,
                status = it.status,
                wrongCount = it.wrongCount,
                correctCount = it.correctCount,
                isFavorite = it.isFavorite
            )
        }
        val scenarios = scenarioDao.getAll().filter { it.completedCount > 0 }.map {
            ScenarioProgressBackupDto(
                id = it.id,
                completedCount = it.completedCount,
                bestScore = it.bestScore,
                lastPracticedAt = it.lastPracticedAt
            )
        }
        val logs = logDao.getAll().map {
            DailyLogBackupDto(
                dateKey = it.dateKey,
                newWords = it.newWords,
                reviewedWords = it.reviewedWords,
                quizCount = it.quizCount,
                quizCorrect = it.quizCorrect,
                dialogTurns = it.dialogTurns,
                minutesSpent = it.minutesSpent
            )
        }
        val customPacks = packDao.getCustomPacks().map { pack ->
            val words = wordDao.getWordsByPack(pack.id, 500).map {
                PackWordDto(
                    id = it.id,
                    word = it.word,
                    phoneticUs = it.phoneticUs,
                    phoneticUk = it.phoneticUk,
                    pos = it.pos,
                    meaning = it.meaning,
                    level = it.level,
                    phrases = runCatching { json.decodeFromString<List<PhraseGloss>>(it.phrasesJson) }.getOrDefault(emptyList()),
                    examples = runCatching { json.decodeFromString<List<ExampleSentence>>(it.examplesJson) }.getOrDefault(emptyList())
                )
            }
            ContentPackDto(
                id = pack.id,
                title = pack.title,
                description = pack.description,
                version = pack.version,
                wordCount = words.size,
                words = words
            )
        }
        BackupPayloadDto(
            exportedAt = System.currentTimeMillis(),
            wordProgress = progressed,
            scenarioProgress = scenarios,
            dailyLogs = logs,
            customPacks = customPacks
        )
    }

    suspend fun restoreBackup(payload: BackupPayloadDto): String = withContext(Dispatchers.IO) {
        if (payload.customPacks.isNotEmpty()) {
            importContentPacks(payload.customPacks, source = "local")
        }
        var restoredWords = 0
        var restoredScenarios = 0
        db.withTransaction {
            payload.wordProgress.forEach { wp ->
                val target = wordDao.getById(wp.wordId) ?: wordDao.getBySpelling(wp.word)
                if (target != null) {
                    wordDao.update(
                        target.copy(
                            repetitions = wp.repetitions,
                            intervalDays = wp.intervalDays,
                            easeFactor = wp.easeFactor,
                            nextReviewAt = wp.nextReviewAt,
                            lastReviewedAt = wp.lastReviewedAt,
                            status = wp.status,
                            wrongCount = wp.wrongCount,
                            correctCount = wp.correctCount,
                            isFavorite = wp.isFavorite
                        )
                    )
                    restoredWords++
                }
            }
            payload.scenarioProgress.forEach { sp ->
                val sc = scenarioDao.getById(sp.id)
                if (sc != null) {
                    scenarioDao.update(
                        sc.copy(
                            completedCount = maxOf(sc.completedCount, sp.completedCount),
                            bestScore = maxOf(sc.bestScore, sp.bestScore),
                            lastPracticedAt = maxOf(sc.lastPracticedAt, sp.lastPracticedAt)
                        )
                    )
                    restoredScenarios++
                }
            }
            payload.dailyLogs.forEach { dl ->
                logDao.upsert(
                    DailyLogEntity(
                        dateKey = dl.dateKey,
                        newWords = dl.newWords,
                        reviewedWords = dl.reviewedWords,
                        quizCount = dl.quizCount,
                        quizCorrect = dl.quizCorrect,
                        dialogTurns = dl.dialogTurns,
                        minutesSpent = dl.minutesSpent
                    )
                )
            }
        }
        "已恢复 $restoredWords 条词卡进度、$restoredScenarios 个场景记录与 ${payload.dailyLogs.size} 天打卡日志"
    }

    private suspend fun incrementDailyLog(
        newWords: Int = 0,
        reviewedWords: Int = 0,
        quizCount: Int = 0,
        quizCorrect: Int = 0,
        dialogTurns: Int = 0,
        minutesDelta: Int = 0
    ) {
        val key = DateKeys.todayKey()
        val existing = logDao.getByDate(key) ?: DailyLogEntity(dateKey = key)
        logDao.upsert(
            existing.copy(
                newWords = existing.newWords + newWords,
                reviewedWords = existing.reviewedWords + reviewedWords,
                quizCount = existing.quizCount + quizCount,
                quizCorrect = existing.quizCorrect + quizCorrect,
                dialogTurns = existing.dialogTurns + dialogTurns,
                minutesSpent = existing.minutesSpent + minutesDelta
            )
        )
    }

    private fun toScenarioEntity(dto: ScenarioAssetDto, packId: String): ScenarioEntity {
        return ScenarioEntity(
            id = dto.id,
            titleZh = dto.titleZh,
            titleEn = dto.titleEn,
            phase = dto.phase,
            targetDay = dto.targetDay,
            category = dto.category,
            difficulty = dto.difficulty,
            summary = dto.summary,
            partnerName = dto.partnerName,
            partnerRole = dto.partnerRole,
            keyPatternsJson = json.encodeToString(dto.keyPatterns),
            turnsJson = json.encodeToString(dto.turns),
            packId = packId
        )
    }
}
