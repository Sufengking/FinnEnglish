package com.finnenglish.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "finn_english_settings")

data class AiProviderPreset(
    val id: String,
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val hint: String
)

val AI_PROVIDER_PRESETS = listOf(
    AiProviderPreset(
        id = "deepseek",
        label = "DeepSeek",
        baseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        hint = "性价比高，中文解析与英语纠错自然"
    ),
    AiProviderPreset(
        id = "qwen",
        label = "通义千问",
        baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-plus",
        hint = "阿里云百炼 OpenAI 兼容接口"
    ),
    AiProviderPreset(
        id = "siliconflow",
        label = "硅基流动",
        baseUrl = "https://api.siliconflow.cn/v1",
        defaultModel = "Qwen/Qwen2.5-7B-Instruct",
        hint = "国内访问稳定，多款免费/低价模型可选"
    ),
    AiProviderPreset(
        id = "openai",
        label = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        hint = "原生 OpenAI 接口，需要可用网络环境"
    ),
    AiProviderPreset(
        id = "ollama",
        label = "本地 Ollama",
        baseUrl = "http://127.0.0.1:11434/v1",
        defaultModel = "qwen2.5:7b",
        hint = "本机/模拟器调试用，无需 API Key"
    )
)

data class AppSettings(
    val offlineOnly: Boolean = false,
    val dailyNewGoal: Int = 20,
    val studyFocus: String = "balanced", // speaking | balanced | cet6
    val accent: String = "us", // us | uk
    val speechRate: Float = 0.95f,
    val aiBaseUrl: String = "https://api.deepseek.com/v1",
    val aiModel: String = "deepseek-chat",
    val aiApiKey: String = "",
    val remoteManifestUrl: String = "",
    val lastSyncAt: Long = 0L,
    val startDateEpochDay: Long = 0L,
    val darkMode: String = "system" // system | light | dark
) {
    val isAiConfigured: Boolean
        get() = aiBaseUrl.isNotBlank() && aiModel.isNotBlank() &&
            (aiApiKey.isNotBlank() || aiBaseUrl.contains("127.0.0.1") || aiBaseUrl.contains("localhost") || aiBaseUrl.contains("10.0.2.2"))
}

class AppSettingsStore(private val context: Context) {
    private object Keys {
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
        val DAILY_NEW_GOAL = intPreferencesKey("daily_new_goal")
        val STUDY_FOCUS = stringPreferencesKey("study_focus")
        val ACCENT = stringPreferencesKey("accent")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_API_KEY_ENC = stringPreferencesKey("ai_api_key_enc")
        val REMOTE_MANIFEST_URL = stringPreferencesKey("remote_manifest_url")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val START_DATE_EPOCH_DAY = longPreferencesKey("start_date_epoch_day")
        val DARK_MODE = stringPreferencesKey("dark_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            offlineOnly = prefs[Keys.OFFLINE_ONLY] ?: false,
            dailyNewGoal = (prefs[Keys.DAILY_NEW_GOAL] ?: 20).coerceIn(5, 100),
            studyFocus = prefs[Keys.STUDY_FOCUS] ?: "balanced",
            accent = prefs[Keys.ACCENT] ?: "us",
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 0.95f).coerceIn(0.6f, 1.5f),
            aiBaseUrl = prefs[Keys.AI_BASE_URL] ?: "https://api.deepseek.com/v1",
            aiModel = prefs[Keys.AI_MODEL] ?: "deepseek-chat",
            aiApiKey = KeystoreCipher.decrypt(prefs[Keys.AI_API_KEY_ENC] ?: ""),
            remoteManifestUrl = prefs[Keys.REMOTE_MANIFEST_URL] ?: "",
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            startDateEpochDay = prefs[Keys.START_DATE_EPOCH_DAY] ?: 0L,
            darkMode = prefs[Keys.DARK_MODE] ?: "system"
        )
    }

    suspend fun ensureStartDate(todayEpochDay: Long) {
        context.settingsDataStore.edit { prefs ->
            if ((prefs[Keys.START_DATE_EPOCH_DAY] ?: 0L) == 0L) {
                prefs[Keys.START_DATE_EPOCH_DAY] = todayEpochDay
            }
        }
    }

    suspend fun setOfflineOnly(offline: Boolean) {
        context.settingsDataStore.edit { it[Keys.OFFLINE_ONLY] = offline }
    }

    suspend fun setDailyNewGoal(goal: Int) {
        context.settingsDataStore.edit { it[Keys.DAILY_NEW_GOAL] = goal.coerceIn(5, 100) }
    }

    suspend fun setStudyFocus(focus: String) {
        context.settingsDataStore.edit { it[Keys.STUDY_FOCUS] = focus }
    }

    suspend fun setSpeechConfig(accent: String, rate: Float) {
        context.settingsDataStore.edit {
            it[Keys.ACCENT] = accent
            it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f)
        }
    }

    suspend fun setAiConfig(baseUrl: String, model: String, apiKey: String) {
        context.settingsDataStore.edit {
            it[Keys.AI_BASE_URL] = baseUrl.trim()
            it[Keys.AI_MODEL] = model.trim()
            it[Keys.AI_API_KEY_ENC] = KeystoreCipher.encrypt(apiKey.trim())
        }
    }

    suspend fun setRemoteManifestUrl(url: String) {
        context.settingsDataStore.edit { it[Keys.REMOTE_MANIFEST_URL] = url.trim() }
    }

    suspend fun setLastSyncAt(timestamp: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_SYNC_AT] = timestamp }
    }

    suspend fun setDarkMode(mode: String) {
        context.settingsDataStore.edit { it[Keys.DARK_MODE] = mode }
    }
}
