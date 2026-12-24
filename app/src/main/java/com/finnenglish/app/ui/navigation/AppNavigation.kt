package com.finnenglish.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.finnenglish.app.ui.screens.AiChatScreen
import com.finnenglish.app.ui.screens.CoachScreen
import com.finnenglish.app.ui.screens.PhrasesScreen
import com.finnenglish.app.ui.screens.QuizScreen
import com.finnenglish.app.ui.screens.ScenarioPracticeScreen
import com.finnenglish.app.ui.screens.SettingsScreen
import com.finnenglish.app.ui.screens.SpeakingScreen
import com.finnenglish.app.ui.screens.StudyCardsScreen
import com.finnenglish.app.ui.screens.TodayScreen
import com.finnenglish.app.ui.screens.VocabScreen
import com.finnenglish.app.ui.viewmodel.MainViewModel

private sealed class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    data object Today : BottomTab("tab_today", "今日", Icons.Rounded.Home)
    data object Vocab : BottomTab("tab_vocab", "词汇", Icons.Rounded.MenuBook)
    data object Speaking : BottomTab("tab_speaking", "对话", Icons.Rounded.Forum)
    data object Coach : BottomTab("tab_coach", "AI教练", Icons.Rounded.AutoAwesome)
}

private object Routes {
    const val STUDY = "study"
    const val QUIZ = "quiz"
    const val PHRASES = "phrases"
    const val AI_CHAT = "ai_chat"
    const val SETTINGS = "settings"
    const val SCENARIO = "scenario/{scenarioId}"
    fun scenario(id: String) = "scenario/$id"
}

@Composable
fun FinnEnglishRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
    LaunchedEffect(toast) {
        val msg = toast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val tabs = listOf(BottomTab.Today, BottomTab.Vocab, BottomTab.Speaking, BottomTab.Coach)
    val showBottomBar = tabs.any { it.route == currentRoute }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val vocabCounts by viewModel.vocabCounts.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.vocabFilterLevel.collectAsStateWithLifecycle()
    val searchQuery by viewModel.vocabSearchQuery.collectAsStateWithLifecycle()
    val searchedWords by viewModel.searchedWords.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteWords.collectAsStateWithLifecycle()
    val wrongWords by viewModel.wrongWords.collectAsStateWithLifecycle()
    val scenarios by viewModel.scenarios.collectAsStateWithLifecycle()
    val phrases by viewModel.phrases.collectAsStateWithLifecycle()
    val packs by viewModel.studyPacks.collectAsStateWithLifecycle()
    val reports by viewModel.coachReports.collectAsStateWithLifecycle()
    val studyState by viewModel.studyState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val chatTopic by viewModel.chatTopic.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isCoachBusy by viewModel.isCoachBusy.collectAsStateWithLifecycle()
    val isSyncBusy by viewModel.isSyncBusy.collectAsStateWithLifecycle()
    val ttsStatus by viewModel.ttsStatus.collectAsStateWithLifecycle()
    val aiTestResult by viewModel.aiTestResult.collectAsStateWithLifecycle()

    val isAiOnline = !settings.offlineOnly && settings.isAiConfigured

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier) {
            NavHost(
                navController = navController,
                startDestination = BottomTab.Today.route
            ) {
                composable(BottomTab.Today.route) {
                    TodayScreen(
                        dashboard = dashboard,
                        settings = settings,
                        onToggleOfflineMode = { viewModel.setOfflineOnly(!settings.offlineOnly) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onStartStudy = { lvl, title ->
                            viewModel.startStudySession(lvl, title)
                            navController.navigate(Routes.STUDY)
                        },
                        onStartQuiz = {
                            navController.navigate(BottomTab.Vocab.route)
                        },
                        onOpenSpeaking = {
                            navController.navigate(BottomTab.Speaking.route)
                        },
                        onOpenCoach = {
                            navController.navigate(BottomTab.Coach.route)
                        },
                        onOpenAiChat = {
                            viewModel.openChatSession("free_talk", "日常自由交流")
                            navController.navigate(Routes.AI_CHAT)
                        }
                    )
                }

                composable(BottomTab.Vocab.route) {
                    VocabScreen(
                        counts = vocabCounts,
                        selectedLevel = selectedLevel,
                        searchQuery = searchQuery,
                        words = searchedWords,
                        favorites = favorites,
                        wrongWords = wrongWords,
                        isAiReady = isAiOnline,
                        accent = settings.accent,
                        onSelectLevel = viewModel::setVocabFilterLevel,
                        onQueryChange = viewModel::setVocabSearchQuery,
                        onStartStudy = { lvl, title ->
                            viewModel.startStudySession(lvl, title)
                            navController.navigate(Routes.STUDY)
                        },
                        onStartOfflineQuiz = { lvl, mode ->
                            viewModel.startOfflineQuiz(lvl, mode)
                            navController.navigate(Routes.QUIZ)
                        },
                        onStartAiQuiz = { lvl ->
                            viewModel.startAiQuiz(lvl)
                            navController.navigate(Routes.QUIZ)
                        },
                        onSpeak = viewModel::speak,
                        onToggleFavorite = { viewModel.toggleWordFavorite(it.id, it.isFavorite) }
                    )
                }

                composable(BottomTab.Speaking.route) {
                    SpeakingScreen(
                        scenarios = scenarios,
                        phraseCount = phrases.size,
                        isAiReady = isAiOnline,
                        onOpenScenario = { sc -> navController.navigate(Routes.scenario(sc.id)) },
                        onOpenPhrases = { navController.navigate(Routes.PHRASES) },
                        onOpenFreeAiChat = {
                            viewModel.openChatSession("free_talk", "日常自由交流")
                            navController.navigate(Routes.AI_CHAT)
                        }
                    )
                }

                composable(BottomTab.Coach.route) {
                    CoachScreen(
                        settings = settings,
                        reports = reports,
                        packs = packs,
                        isCoachBusy = isCoachBusy,
                        isSyncBusy = isSyncBusy,
                        onRunOfflineDiagnosis = viewModel::runOfflineDiagnosis,
                        onRunAiDiagnosisAndPack = viewModel::runAiDiagnosisAndPack,
                        onSyncRemote = viewModel::syncFromRemoteManifest,
                        onOpenPackStudy = { pack ->
                            if (pack.id == "core") {
                                viewModel.startStudySession("all", "核心词库")
                            } else {
                                viewModel.startPackStudySession(pack.id, pack.title)
                            }
                            navController.navigate(Routes.STUDY)
                        },
                        onDeletePack = viewModel::deleteCustomPack,
                        onExportBackup = viewModel::exportBackupJson,
                        onImportJson = viewModel::importJsonContent,
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onToast = viewModel::showToast
                    )
                }

                composable(Routes.STUDY) {
                    StudyCardsScreen(
                        state = studyState,
                        accent = settings.accent,
                        onBack = { navController.popBackStack() },
                        onSpeak = viewModel::speak,
                        onReveal = viewModel::revealStudyAnswer,
                        onRate = viewModel::rateCurrentWord,
                        onToggleFavorite = viewModel::toggleWordFavorite
                    )
                }

                composable(Routes.QUIZ) {
                    QuizScreen(
                        state = quizState,
                        onBack = { navController.popBackStack() },
                        onSpeak = viewModel::speak,
                        onSelectOption = viewModel::selectQuizOption,
                        onNext = viewModel::nextQuizQuestion
                    )
                }

                composable(Routes.PHRASES) {
                    PhrasesScreen(
                        phrases = phrases,
                        onBack = { navController.popBackStack() },
                        onSpeak = viewModel::speak,
                        onToggleFavorite = { viewModel.togglePhraseFavorite(it.id, it.isFavorite) }
                    )
                }

                composable(
                    route = Routes.SCENARIO,
                    arguments = listOf(navArgument("scenarioId") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("scenarioId").orEmpty()
                    val sc = scenarios.firstOrNull { it.id == id }
                    if (sc != null) {
                        ScenarioPracticeScreen(
                            scenario = sc,
                            onBack = { navController.popBackStack() },
                            onSpeak = viewModel::speak,
                            onComplete = { score ->
                                viewModel.markScenarioCompleted(sc.id, score)
                                navController.popBackStack()
                            },
                            onOpenAiRoleplay = {
                                viewModel.openChatSession("sc_${sc.id}", "${sc.titleZh} (${sc.titleEn})")
                                navController.navigate(Routes.AI_CHAT)
                            }
                        )
                    }
                }

                composable(Routes.AI_CHAT) {
                    AiChatScreen(
                        topic = chatTopic,
                        messages = chatMessages,
                        isAiOnline = isAiOnline,
                        isSending = isChatSending,
                        isListening = isListening,
                        speechManager = viewModel.speechManager,
                        onBack = { navController.popBackStack() },
                        onSend = viewModel::sendChatMessage,
                        onClear = viewModel::clearCurrentChat,
                        onSaveVocab = viewModel::saveVocabFromAi,
                        onToast = viewModel::showToast
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        ttsStatus = ttsStatus,
                        aiTestResult = aiTestResult,
                        onBack = {
                            viewModel.clearAiTestResult()
                            navController.popBackStack()
                        },
                        onSetOfflineOnly = viewModel::setOfflineOnly,
                        onSetDailyGoal = viewModel::setDailyNewGoal,
                        onSetStudyFocus = viewModel::setStudyFocus,
                        onSetSpeech = viewModel::setSpeechConfig,
                        onSetDarkMode = viewModel::setDarkMode,
                        onSaveAi = viewModel::saveAiConfig,
                        onTestAi = viewModel::testAiConnection,
                        onSpeakSample = { viewModel.speak("Consistency beats intensity. Welcome to Finn English!") },
                        onOpenInstallTts = viewModel::openInstallTtsData
                    )
                }
            }
        }
    }
}
