package com.finnenglish.app.di

import android.content.Context
import com.finnenglish.app.ai.OpenAiClient
import com.finnenglish.app.data.db.FinnDatabase
import com.finnenglish.app.data.prefs.AppSettingsStore
import com.finnenglish.app.data.repository.LearningRepository
import com.finnenglish.app.data.seed.SeedDataManager
import com.finnenglish.app.speech.SpeechManager
import com.finnenglish.app.sync.ContentSyncService

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: FinnDatabase by lazy { FinnDatabase.create(appContext) }
    val settingsStore: AppSettingsStore by lazy { AppSettingsStore(appContext) }
    val seedDataManager: SeedDataManager by lazy { SeedDataManager(appContext, database) }
    val repository: LearningRepository by lazy { LearningRepository(database) }
    val openAiClient: OpenAiClient by lazy { OpenAiClient() }
    val syncService: ContentSyncService by lazy { ContentSyncService() }
    val speechManager: SpeechManager by lazy { SpeechManager(appContext) }
}
