package com.finnenglish.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.finnenglish.app.data.db.ChatMessageEntity
import com.finnenglish.app.data.db.CoachReportEntity
import com.finnenglish.app.data.db.DailyLogEntity
import com.finnenglish.app.data.db.DailyPhraseEntity
import com.finnenglish.app.data.db.ScenarioEntity
import com.finnenglish.app.data.db.StudyPackEntity
import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.data.model.PackWordDto
import com.finnenglish.app.data.model.RoadmapDto
import com.finnenglish.app.data.prefs.AppSettings
import com.finnenglish.app.di.AppContainer
import com.finnenglish.app.domain.DateKeys
import com.finnenglish.app.domain.OfflineChatResponder
import com.finnenglish.app.domain.OfflineCoachEngine
import com.finnenglish.app.domain.OfflineDiagnosisInput
import com.finnenglish.app.domain.OfflineQuizGenerator
import com.finnenglish.app.domain.QuizMode
import com.finnenglish.app.domain.QuizQuestion
import com.finnenglish.app.domain.ReviewRating
import com.finnenglish.app.domain.StudyMetrics
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeedState(
    val isReady: Boolean = false,
    val message: String = "正在准备离线学习资源…",
    val progress: Float = 0.05f
)

data class VocabCounts(
    val total: Int = 0,
    val mastered: Int = 0,
    val learning: Int = 0,
    val due: Int = 0,
    val dailyTotal: Int = 0,
    val dailyMastered: Int = 0,
    val cet4Total: Int = 0,
    val cet4Mastered: Int = 0,
    val cet6Total: Int = 0,
    val cet6Mastered: Int = 0,
    val customTotal: Int = 0
)

data class DashboardState(
    val counts: VocabCounts = VocabCounts(),
    val scenariosCompleted: Int = 0,
    val scenariosTotal: Int = 24,
    val streakDays: Int = 0,
    val daysElapsed: Int = 1,
    val todayLog: DailyLogEntity = DailyLogEntity(dateKey = ""),
    val recentLogs: List<DailyLogEntity> = emptyList(),
    val roadmap: RoadmapDto = RoadmapDto()
)

data class StudySessionState(
    val title: String = "日常核心",
    val words: List<WordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isAnswerVisible: Boolean = false,
    val sessionCompleted: Int = 0,
    val isLoading: Boolean = false
) {
    val currentWord: WordEntity? get() = words.getOrNull(currentIndex)
    val isFinished: Boolean get() = !isLoading && words.isNotEmpty() && currentIndex >= words.size
}

data class QuizSessionState(
    val title: String = "词汇检验",
    val isAiQuiz: Boolean = false,
    val mode: QuizMode = QuizMode.EN_TO_ZH,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val correctCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
    val isFinished: Boolean get() = !isLoading && questions.isNotEmpty() && currentIndex >= questions.size
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val settingsStore = container.settingsStore
    private val aiClient = container.openAiClient
    private val syncService = container.syncService
    val speechManager = container.speechManager

    private val _seedState = MutableStateFlow(SeedState())
    val seedState: StateFlow<SeedState> = _seedState.asStateFlow()

    private val _roadmap = MutableStateFlow(RoadmapDto())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val ttsStatus: StateFlow<String> = speechManager.ttsStatus
    val isListening: StateFlow<Boolean> = speechManager.isListening

    private val coreCountsFlow: Flow<VocabCounts> = combine(
        repo.observeTotalWords(),
        repo.observeMasteredWords(),
        repo.observeLearningWords(),
        repo.observeDueWords(System.currentTimeMillis() + 60_000L),
        repo.observeCustomTotal()
    ) { total, mastered, learning, due, custom ->
        VocabCounts(
            total = total,
            mastered = mastered,
            learning = learning,
            due = due,
            customTotal = custom
        )
    }

    private val tierPart1Flow = combine(
        repo.observeDailyTotal(),
        repo.observeDailyMastered(),
        repo.observeCet4Total(),
        repo.observeCet4Mastered()
    ) { dt, dm, c4t, c4m ->
        intArrayOf(dt, dm, c4t, c4m)
    }

    private val tierPart2Flow = combine(
        repo.observeCet6Total(),
        repo.observeCet6Mastered()
    ) { c6t, c6m ->
        intArrayOf(c6t, c6m)
    }

    val vocabCounts: StateFlow<VocabCounts> = combine(
        coreCountsFlow,
        tierPart1Flow,
        tierPart2Flow
    ) { base, t1, t2 ->
        base.copy(
            dailyTotal = t1[0],
            dailyMastered = t1[1],
            cet4Total = t1[2],
            cet4Mastered = t1[3],
            cet6Total = t2[0],
            cet6Mastered = t2[1]
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VocabCounts())

    val scenarios: StateFlow<List<ScenarioEntity>> = repo.observeScenarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val phrases: StateFlow<List<DailyPhraseEntity>> = repo.observePhrases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyPacks: StateFlow<List<StudyPackEntity>> = repo.observePacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coachReports: StateFlow<List<CoachReportEntity>> = repo.observeCoachReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteWords: StateFlow<List<WordEntity>> = repo.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wrongWords: StateFlow<List<WordEntity>> = repo.observeWrongWords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboard: StateFlow<DashboardState> = combine(
        vocabCounts,
        scenarios,
        repo.observeRecentLogs(30),
        settings,
        _roadmap
    ) { counts, scList, logs, curSettings, roadmap ->
        val today = DateKeys.todayKey()
        val todayLog = logs.firstOrNull { it.dateKey == today } ?: DailyLogEntity(dateKey = today)
        DashboardState(
            counts = counts,
            scenariosCompleted = scList.count { it.completedCount > 0 },
            scenariosTotal = scList.size.coerceAtLeast(24),
            streakDays = StudyMetrics.calculateStreak(logs),
            daysElapsed = StudyMetrics.daysSinceStart(curSettings.startDateEpochDay),
            todayLog = todayLog,
            recentLogs = logs,
            roadmap = roadmap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())

    // --- Word search ---
    private val _vocabFilterLevel = MutableStateFlow("daily")
    val vocabFilterLevel: StateFlow<String> = _vocabFilterLevel.asStateFlow()

    private val _vocabSearchQuery = MutableStateFlow("")
    val vocabSearchQuery: StateFlow<String> = _vocabSearchQuery.asStateFlow()

    val searchedWords: StateFlow<List<WordEntity>> = combine(
        _vocabFilterLevel,
        _vocabSearchQuery
    ) { lvl, q -> lvl to q }
        .flatMapLatest { (lvl, q) -> repo.searchWords(lvl, q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Study card session ---
    private val _studyState = MutableStateFlow(StudySessionState())
    val studyState: StateFlow<StudySessionState> = _studyState.asStateFlow()

    // --- Quiz session ---
    private val _quizState = MutableStateFlow(QuizSessionState())
    val quizState: StateFlow<QuizSessionState> = _quizState.asStateFlow()

    // --- AI Chat ---
    private val _chatSessionId = MutableStateFlow("free_talk")
    val chatSessionId: StateFlow<String> = _chatSessionId.asStateFlow()

    private val _chatTopic = MutableStateFlow("日常自由交流")
    val chatTopic: StateFlow<String> = _chatTopic.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessageEntity>> = _chatSessionId
        .flatMapLatest { id -> repo.observeChat(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    // --- Busy flags for Coach & Sync & Settings ---
    private val _isCoachBusy = MutableStateFlow(false)
    val isCoachBusy: StateFlow<Boolean> = _isCoachBusy.asStateFlow()

    private val _isSyncBusy = MutableStateFlow(false)
    val isSyncBusy: StateFlow<Boolean> = _isSyncBusy.asStateFlow()

    private val _aiTestResult = MutableStateFlow<String?>(null)
    val aiTestResult: StateFlow<String?> = _aiTestResult.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.ensureStartDate(DateKeys.epochDay())
            runCatching {
                _roadmap.value = container.seedDataManager.loadRoadmap()
                container.seedDataManager.ensureSeeded { msg, p ->
                    _seedState.value = SeedState(isReady = false, message = msg, progress = p)
                }
            }.onFailure { err ->
                showToast("初始化离线资源出错：${err.message}")
            }
            _seedState.value = SeedState(isReady = true, message = "已就绪", progress = 1f)
        }
        viewModelScope.launch {
            settings.collect { s ->
                speechManager.updateConfig(s.accent, s.speechRate)
            }
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun setVocabFilterLevel(level: String) {
        _vocabFilterLevel.value = level
    }

    fun setVocabSearchQuery(query: String) {
        _vocabSearchQuery.value = query
    }

    fun speak(text: String) {
        speechManager.speak(text)
    }

    fun openInstallTtsData() {
        speechManager.openInstallTtsData()
    }

    // --- Study Cards ---
    fun startStudySession(level: String, title: String) {
        viewModelScope.launch {
            _studyState.value = StudySessionState(title = title, isLoading = true)
            val list = repo.getStudyQueue(level, settings.value.dailyNewGoal)
            _studyState.value = StudySessionState(
                title = title,
                words = list,
                currentIndex = 0,
                isAnswerVisible = false,
                sessionCompleted = 0,
                isLoading = false
            )
            list.firstOrNull()?.word?.let { speechManager.speak(it) }
        }
    }

    fun startPackStudySession(packId: String, title: String) {
        viewModelScope.launch {
            _studyState.value = StudySessionState(title = title, isLoading = true)
            val list = repo.getPackStudyQueue(packId)
            _studyState.value = StudySessionState(
                title = title,
                words = list,
                currentIndex = 0,
                isAnswerVisible = false,
                sessionCompleted = 0,
                isLoading = false
            )
            list.firstOrNull()?.word?.let { speechManager.speak(it) }
        }
    }

    fun revealStudyAnswer() {
        _studyState.update { it.copy(isAnswerVisible = true) }
    }

    fun rateCurrentWord(rating: ReviewRating) {
        val state = _studyState.value
        val current = state.currentWord ?: return
        viewModelScope.launch {
            val updated = repo.rateWord(current.id, rating)
            val mutable = state.words.toMutableList()
            if (updated != null && state.currentIndex < mutable.size) {
                mutable[state.currentIndex] = updated
            }
            if (rating == ReviewRating.AGAIN && mutable.size < 80) {
                // 当次会话稍后再重现一次加深印象
                mutable.add(updated ?: current)
            }
            val nextIdx = state.currentIndex + 1
            _studyState.value = state.copy(
                words = mutable,
                currentIndex = nextIdx,
                isAnswerVisible = false,
                sessionCompleted = state.sessionCompleted + 1
            )
            mutable.getOrNull(nextIdx)?.word?.let { speechManager.speak(it) }
        }
    }

    fun toggleWordFavorite(wordId: String, currentFavorite: Boolean) {
        viewModelScope.launch {
            repo.toggleWordFavorite(wordId, !currentFavorite)
            _studyState.update { st ->
                st.copy(
                    words = st.words.map { if (it.id == wordId) it.copy(isFavorite = !currentFavorite) else it }
                )
            }
        }
    }

    fun togglePhraseFavorite(phraseId: String, currentFavorite: Boolean) {
        viewModelScope.launch {
            repo.togglePhraseFavorite(phraseId, !currentFavorite)
        }
    }

    // --- Quiz ---
    fun startOfflineQuiz(level: String, mode: QuizMode, count: Int = 10) {
        viewModelScope.launch {
            _quizState.value = QuizSessionState(title = "离线${mode.label}", mode = mode, isLoading = true)
            val (targets, pool) = repo.getQuizWords(level, count)
            val questions = OfflineQuizGenerator.generate(targets, pool, mode, count)
            _quizState.value = QuizSessionState(
                title = "离线${mode.label}",
                isAiQuiz = false,
                mode = mode,
                questions = questions,
                isLoading = false,
                error = if (questions.isEmpty()) "当前词库词数不足以出题" else null
            )
            questions.firstOrNull()?.takeIf { it.shouldSpeakWord }?.word?.let { speechManager.speak(it) }
        }
    }

    fun startAiQuiz(level: String) {
        viewModelScope.launch {
            val cur = settings.value
            if (cur.offlineOnly || !cur.isAiConfigured) {
                showToast("未开启在线 AI，已自动切换为离线语境填空测验")
                startOfflineQuiz(level, QuizMode.CLOZE, 8)
                return@launch
            }
            _quizState.value = QuizSessionState(title = "AI 语境检验", isAiQuiz = true, mode = QuizMode.CLOZE, isLoading = true)
            val (targets, _) = repo.getQuizWords(level, 10)
            val weak = wrongWords.value.take(5).map { it.word }
            val sampleWords = targets.shuffled().take(8).map { it.word }
            val result = aiClient.generateAiQuiz(cur, sampleWords, weak)
            result.onSuccess { resp ->
                val qs = resp.questions.map { q ->
                    val matched = targets.firstOrNull { it.word.equals(q.word, ignoreCase = true) }
                    QuizQuestion(
                        wordId = matched?.id ?: "",
                        word = q.word,
                        phonetic = matched?.phoneticUs.orEmpty(),
                        prompt = q.question,
                        subPrompt = if (q.word.isNotBlank()) "AI 动态命题 · 目标词：${q.word}" else "AI 动态命题",
                        options = q.options,
                        correctIndex = q.correctIndex,
                        explanation = q.explanation,
                        mode = QuizMode.CLOZE,
                        shouldSpeakWord = false
                    )
                }
                if (qs.isEmpty()) {
                    _quizState.value = QuizSessionState(
                        title = "AI 语境检验",
                        isAiQuiz = true,
                        isLoading = false,
                        error = "AI 未生成有效题目，请重试或改用离线测验。"
                    )
                } else {
                    _quizState.value = QuizSessionState(
                        title = "AI 语境检验",
                        isAiQuiz = true,
                        mode = QuizMode.CLOZE,
                        questions = qs,
                        isLoading = false
                    )
                }
            }.onFailure { err ->
                _quizState.value = QuizSessionState(
                    title = "AI 语境检验",
                    isAiQuiz = true,
                    isLoading = false,
                    error = err.message ?: "AI 出题失败"
                )
            }
        }
    }

    fun selectQuizOption(index: Int) {
        val st = _quizState.value
        val q = st.currentQuestion ?: return
        if (st.selectedOption != null) return
        val correct = index == q.correctIndex
        _quizState.value = st.copy(
            selectedOption = index,
            correctCount = if (correct) st.correctCount + 1 else st.correctCount
        )
        viewModelScope.launch {
            if (q.wordId.isNotBlank()) {
                repo.recordQuizAnswer(q.wordId, correct)
            }
        }
    }

    fun nextQuizQuestion() {
        val st = _quizState.value
        val next = st.currentIndex + 1
        _quizState.value = st.copy(currentIndex = next, selectedOption = null)
        st.questions.getOrNull(next)?.takeIf { it.shouldSpeakWord }?.word?.let { speechManager.speak(it) }
    }

    // --- Scenarios ---
    fun markScenarioCompleted(scenarioId: String, score: Int) {
        viewModelScope.launch {
            repo.completeScenario(scenarioId, score)
            showToast("场景通关！已计入今日口语打卡")
        }
    }

    // --- AI / Offline Chat ---
    fun openChatSession(sessionId: String, topic: String) {
        _chatSessionId.value = sessionId
        _chatTopic.value = topic
    }

    fun sendChatMessage(inputText: String) {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return
        val sessionId = _chatSessionId.value
        val topic = _chatTopic.value
        val curSettings = settings.value

        viewModelScope.launch {
            _isChatSending.value = true
            val canUseAi = !curSettings.offlineOnly && curSettings.isAiConfigured
            if (canUseAi) {
                val history = chatMessages.value.map { it.role to it.textEn }
                val res = aiClient.chatPractice(curSettings, topic, history, trimmed)
                res.onSuccess { reply ->
                    repo.saveChatTurn(sessionId, trimmed, reply, isOffline = false)
                    speechManager.speak(reply.replyEn)
                }.onFailure { err ->
                    val fallback = OfflineChatResponder.reply(trimmed, topic)
                    repo.saveChatTurn(
                        sessionId,
                        trimmed,
                        fallback.copy(correction = "（在线 AI 暂不可用：${err.message}，已切换离线陪练）\n${fallback.correction}".trim()),
                        isOffline = true
                    )
                    speechManager.speak(fallback.replyEn)
                }
            } else {
                val offlineReply = OfflineChatResponder.reply(trimmed, topic)
                repo.saveChatTurn(sessionId, trimmed, offlineReply, isOffline = true)
                speechManager.speak(offlineReply.replyEn)
            }
            _isChatSending.value = false
        }
    }

    fun clearCurrentChat() {
        viewModelScope.launch {
            repo.clearChatSession(_chatSessionId.value)
            showToast("已清空当前对话记录")
        }
    }

    fun saveVocabFromAi(vocab: PackWordDto) {
        viewModelScope.launch {
            val inserted = repo.saveVocabFromAi(vocab)
            showToast(if (inserted) "已保存「${vocab.word}」到离线 AI 生词本" else "「${vocab.word}」已在词库中，已标为收藏")
        }
    }

    // --- Coach Diagnosis & Offline Pack Generation ---
    fun runOfflineDiagnosis() {
        viewModelScope.launch {
            _isCoachBusy.value = true
            val d = dashboard.value
            val result = OfflineCoachEngine.analyze(
                OfflineDiagnosisInput(
                    daysElapsed = d.daysElapsed,
                    streakDays = d.streakDays,
                    dailyGoal = settings.value.dailyNewGoal,
                    studyFocus = settings.value.studyFocus,
                    dailyTotal = d.counts.dailyTotal,
                    dailyMastered = d.counts.dailyMastered,
                    cet4Total = d.counts.cet4Total,
                    cet4Mastered = d.counts.cet4Mastered,
                    cet6Total = d.counts.cet6Total,
                    cet6Mastered = d.counts.cet6Mastered,
                    dueCount = d.counts.due,
                    scenariosCompleted = d.scenariosCompleted,
                    scenariosTotal = d.scenariosTotal,
                    recentLogs = d.recentLogs,
                    weakWords = wrongWords.value.take(10)
                )
            )
            repo.saveOfflineDiagnosis(result)
            _isCoachBusy.value = false
            showToast("离线学习诊断已生成")
        }
    }

    fun runAiDiagnosisAndPack() {
        val cur = settings.value
        if (cur.offlineOnly || !cur.isAiConfigured) {
            showToast("请先在设置中配置 AI API 并关闭纯离线模式")
            runOfflineDiagnosis()
            return
        }
        viewModelScope.launch {
            _isCoachBusy.value = true
            val d = dashboard.value
            val statsSummary = """
                - Days elapsed: ${d.daysElapsed} (Goals: 180d daily speaking, 365d CET-6 vocab)
                - Streak: ${d.streakDays} days
                - Daily goal: ${cur.dailyNewGoal} new words/day
                - Daily vocab mastered: ${d.counts.dailyMastered}/${d.counts.dailyTotal}
                - CET-4 vocab mastered: ${d.counts.cet4Mastered}/${d.counts.cet4Total}
                - CET-6 vocab mastered: ${d.counts.cet6Mastered}/${d.counts.cet6Total}
                - Due reviews right now: ${d.counts.due}
                - Speaking scenarios completed: ${d.scenariosCompleted}/${d.scenariosTotal}
                - Recent 7d quiz accuracy: ${computeRecentQuizAccuracy(d.recentLogs)}
            """.trimIndent()
            val weak = wrongWords.value.take(12).map { it.word }
            val res = aiClient.analyzeAndBuildPack(cur, statsSummary, weak, cur.studyFocus)
            res.onSuccess { plan ->
                repo.saveAiCoachPlan(plan)
                showToast("AI 诊断完成！已将定制离线包「${plan.packTitle}」保存到本地")
            }.onFailure { err ->
                showToast("AI 诊断失败：${err.message}")
            }
            _isCoachBusy.value = false
        }
    }

    private fun computeRecentQuizAccuracy(logs: List<DailyLogEntity>): String {
        val l7 = logs.take(7)
        val total = l7.sumOf { it.quizCount }
        if (total == 0) return "no quizzes yet"
        val correct = l7.sumOf { it.quizCorrect }
        return "${correct * 100 / total}% ($correct/$total)"
    }

    // --- Sync & Backup ---
    fun syncFromRemoteManifest(url: String) {
        if (settings.value.offlineOnly) {
            showToast("当前处于纯离线模式，请先关闭纯离线开关")
            return
        }
        viewModelScope.launch {
            _isSyncBusy.value = true
            settingsStore.setRemoteManifestUrl(url)
            val res = syncService.fetchRemoteManifest(url)
            res.onSuccess { manifest ->
                val (w, s) = repo.importContentPacks(manifest.packs, source = "remote")
                settingsStore.setLastSyncAt(System.currentTimeMillis())
                showToast("同步成功：更新 ${manifest.packs.size} 个扩展包（+$w 词，+$s 场景）")
            }.onFailure { err ->
                showToast(err.message ?: "同步失败")
            }
            _isSyncBusy.value = false
        }
    }

    fun deleteCustomPack(packId: String) {
        viewModelScope.launch {
            repo.deleteCustomPack(packId)
            showToast("已删除该扩展包记录")
        }
    }

    suspend fun exportBackupJson(): String {
        val payload = repo.buildBackupPayload()
        return syncService.encodeBackup(payload)
    }

    fun importJsonContent(raw: String) {
        viewModelScope.launch {
            _isSyncBusy.value = true
            val backupRes = syncService.decodeBackup(raw)
            if (backupRes.isSuccess && raw.contains("wordProgress")) {
                val msg = repo.restoreBackup(backupRes.getOrThrow())
                showToast(msg)
            } else {
                val packRes = syncService.decodePackOrManifest(raw)
                packRes.onSuccess { packs ->
                    val (w, s) = repo.importContentPacks(packs, source = "local")
                    showToast("已导入 ${packs.size} 个本地离线包（$w 词，$s 场景）")
                }.onFailure { err ->
                    showToast("无法识别 JSON 文件：${err.message}")
                }
            }
            _isSyncBusy.value = false
        }
    }

    // --- Settings ---
    fun setOfflineOnly(offline: Boolean) {
        viewModelScope.launch {
            settingsStore.setOfflineOnly(offline)
            showToast(if (offline) "已切到纯离线模式（零网络请求）" else "已切到离线/在线共存模式")
        }
    }

    fun setDailyNewGoal(goal: Int) {
        viewModelScope.launch { settingsStore.setDailyNewGoal(goal) }
    }

    fun setStudyFocus(focus: String) {
        viewModelScope.launch { settingsStore.setStudyFocus(focus) }
    }

    fun setSpeechConfig(accent: String, rate: Float) {
        viewModelScope.launch { settingsStore.setSpeechConfig(accent, rate) }
    }

    fun setDarkMode(mode: String) {
        viewModelScope.launch { settingsStore.setDarkMode(mode) }
    }

    fun saveAiConfig(baseUrl: String, model: String, apiKey: String) {
        viewModelScope.launch {
            settingsStore.setAiConfig(baseUrl, model, apiKey)
            showToast("AI 接口配置已加密保存")
        }
    }

    fun testAiConnection(baseUrl: String, model: String, apiKey: String) {
        viewModelScope.launch {
            _aiTestResult.value = "正在测试连接…"
            val temp = settings.value.copy(
                offlineOnly = false,
                aiBaseUrl = baseUrl.trim(),
                aiModel = model.trim(),
                aiApiKey = apiKey.trim()
            )
            val res = aiClient.testConnection(temp)
            _aiTestResult.value = res.fold(
                onSuccess = { "连接成功！响应：$it" },
                onFailure = { "连接失败：${it.message}" }
            )
        }
    }

    fun clearAiTestResult() {
        _aiTestResult.value = null
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.shutdown()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
