package com.finnenglish.app.ai

import com.finnenglish.app.data.model.AiChatReplyDto
import com.finnenglish.app.data.model.AiCoachPlanDto
import com.finnenglish.app.data.model.AiQuizResponseDto
import com.finnenglish.app.data.prefs.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
private data class ChatRoleMessage(
    val role: String,
    val content: String
)

@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatRoleMessage>,
    val temperature: Double = 0.6
)

class OpenAiClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun resolveEndpoint(baseUrl: String): String {
        val cleaned = baseUrl.trim().trimEnd('/')
        return when {
            cleaned.endsWith("/chat/completions") -> cleaned
            cleaned.endsWith("/v1") -> "$cleaned/chat/completions"
            cleaned.endsWith("/compatible-mode/v1") -> "$cleaned/chat/completions"
            else -> "$cleaned/chat/completions"
        }
    }

    fun extractJsonBlock(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)\\s*```", RegexOption.IGNORE_CASE)
        val fenced = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        if (!fenced.isNullOrBlank()) return fenced
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return trimmed
    }

    private suspend fun sendChatCompletion(
        settings: AppSettings,
        messages: List<ChatRoleMessage>,
        temperature: Double = 0.6
    ): Result<String> = withContext(Dispatchers.IO) {
        if (settings.offlineOnly) {
            return@withContext Result.failure(IllegalStateException("当前处于纯离线模式，请先关闭纯离线开关。"))
        }
        if (!settings.isAiConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「设置」中填写 AI 接口地址、模型名与 API Key。"))
        }
        val endpoint = resolveEndpoint(settings.aiBaseUrl)
        val bodyText = json.encodeToString(
            ChatCompletionRequest(
                model = settings.aiModel.trim(),
                messages = messages,
                temperature = temperature
            )
        )
        val builder = Request.Builder()
            .url(endpoint)
            .header("Content-Type", "application/json")
            .post(bodyText.toRequestBody(mediaType))
        if (settings.aiApiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${settings.aiApiKey.trim()}")
        }

        try {
            httpClient.newCall(builder.build()).execute().use { resp ->
                val rawResp = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val friendly = when (resp.code) {
                        401, 403 -> "API Key 无效或没有权限（HTTP ${resp.code}）"
                        404 -> "接口地址或模型名称不存在（HTTP 404）"
                        429 -> "请求过于频繁或额度不足（HTTP 429）"
                        else -> "AI 服务返回错误（HTTP ${resp.code}）"
                    }
                    return@withContext Result.failure(IOException(friendly))
                }
                val root = json.decodeFromString<JsonObject>(rawResp)
                val content = root["choices"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("message")
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonPrimitive
                    ?.content
                if (content.isNullOrBlank()) {
                    return@withContext Result.failure(IOException("AI 返回内容为空，请重试。"))
                }
                Result.success(content)
            }
        } catch (e: IOException) {
            Result.failure(IOException("网络连接失败，可切换离线模式继续学习：${e.message ?: "超时"}"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("解析 AI 响应失败：${e.message ?: "格式异常"}"))
        }
    }

    suspend fun testConnection(settings: AppSettings): Result<String> {
        val result = sendChatCompletion(
            settings = settings.copy(offlineOnly = false),
            messages = listOf(
                ChatRoleMessage("system", "Reply with a short greeting."),
                ChatRoleMessage("user", "Say OK in 3 words or fewer.")
            ),
            temperature = 0.2
        )
        return result.map { it.trim().take(60) }
    }

    suspend fun chatPractice(
        settings: AppSettings,
        scenarioTopic: String,
        history: List<Pair<String, String>>, // role to textEn
        userInput: String
    ): Result<AiChatReplyDto> {
        val systemPrompt = """
            You are Finn's friendly English speaking coach. Topic: "$scenarioTopic".
            Goal: Help the learner speak natural daily English (6-month fluency goal).
            Always reply in STRICT JSON only (no markdown):
            {
              "replyEn": "Natural conversational English reply (1-3 sentences) that asks a gentle follow-up question.",
              "replyZh": "简体中文翻译",
              "correction": "如果用户句子有明显语法/表达错误，用简体中文指出；没有则为空字符串",
              "betterExpression": "一句更地道的英文替换表达；没有则为空字符串",
              "newVocab": [
                {"word":"...","phoneticUs":"...","pos":"...","meaning":"...","level":"custom","examples":[{"e":"...","z":"..."}]}
              ]
            }
            Include 0 to 2 useful newVocab items only if truly helpful.
        """.trimIndent()

        val msgs = mutableListOf(ChatRoleMessage("system", systemPrompt))
        history.takeLast(8).forEach { (role, text) ->
            msgs += ChatRoleMessage(if (role == "user") "user" else "assistant", text)
        }
        msgs += ChatRoleMessage("user", userInput)

        return sendChatCompletion(settings, msgs, temperature = 0.7).mapCatching { raw ->
            val extracted = extractJsonBlock(raw)
            val parsed = json.decodeFromString<AiChatReplyDto>(extracted)
            if (parsed.replyEn.isBlank()) {
                AiChatReplyDto(replyEn = raw.trim(), replyZh = "")
            } else {
                parsed
            }
        }
    }

    suspend fun generateAiQuiz(
        settings: AppSettings,
        wordsSample: List<String>,
        weakWords: List<String>
    ): Result<AiQuizResponseDto> {
        val prompt = """
            Create 5 practical English vocabulary test questions tailored for a Chinese learner aiming for CET-6 and fluent daily speaking.
            Target words: ${wordsSample.joinToString(", ")}.
            Weak words to prioritize: ${weakWords.joinToString(", ").ifBlank { "none" }}.
            Return STRICT JSON only:
            {
              "questions": [
                {
                  "word": "target word",
                  "question": "Short realistic English sentence with ______ blank OR usage question",
                  "options": ["optA", "optB", "optC", "optD"],
                  "correctIndex": 0,
                  "explanation": "简明中文解析（包含搭配/词义辨析）"
                }
              ]
            }
            Each question must have exactly 4 options and correctIndex in 0..3.
        """.trimIndent()

        return sendChatCompletion(
            settings,
            listOf(
                ChatRoleMessage("system", "You are an expert CET-6 and daily English examiner. Output valid JSON only."),
                ChatRoleMessage("user", prompt)
            ),
            temperature = 0.5
        ).mapCatching { raw ->
            val dto = json.decodeFromString<AiQuizResponseDto>(extractJsonBlock(raw))
            dto.copy(
                questions = dto.questions.filter { it.options.size == 4 && it.correctIndex in 0..3 }
            )
        }
    }

    suspend fun analyzeAndBuildPack(
        settings: AppSettings,
        statsSummary: String,
        weakWords: List<String>,
        studyFocus: String
    ): Result<AiCoachPlanDto> {
        val prompt = """
            You are Finn's personal English learning strategist.
            Learner goal: Fluent barrier-free daily speaking in 6 months, CET-6 vocabulary (~5500-7000 words) in 1 year.
            Current focus preference: $studyFocus.
            Current metrics:
            $statsSummary
            Weak / frequently missed words: ${weakWords.joinToString(", ").ifBlank { "none yet" }}.

            Please analyze what the learner should do next AND create a compact offline study pack that can be saved locally for offline study.
            Return STRICT JSON only:
            {
              "summary": "中文整体诊断（2-3句）",
              "strengths": ["优势1", "优势2"],
              "weaknesses": ["薄弱点1", "薄弱点2"],
              "nextSteps": ["可执行步骤1", "可执行步骤2", "可执行步骤3"],
              "packTitle": "简短定制包名称（例如：四级高频动词与职场突破包）",
              "packDescription": "说明这个离线包针对什么问题",
              "focusWords": [
                {
                  "word": "example",
                  "phoneticUs": "ɪɡ'zæmpəl",
                  "pos": "n",
                  "meaning": "n. 例子；榜样",
                  "level": "custom",
                  "phrases": [{"e":"for example","z":"例如"}],
                  "examples": [{"e":"Can you give me a practical example?","z":"你能给我一个实际的例子吗？"}]
                }
              ],
              "miniScenario": {
                "id": "ai_sc_temp",
                "titleZh": "针对性微对话标题",
                "titleEn": "Targeted Mini Dialog",
                "phase": 2,
                "targetDay": 90,
                "category": "定制",
                "difficulty": 2,
                "summary": "简短说明",
                "partnerName": "Coach Mia",
                "partnerRole": "AI 陪练",
                "keyPatterns": [{"en":"...","zh":"..."}],
                "turns": [
                  {"speaker":"ai","en":"...","zh":"..."},
                  {"speaker":"user","en":"...","zh":"...","tip":"..."},
                  {"speaker":"ai","en":"...","zh":"..."},
                  {"speaker":"user","en":"...","zh":"..."}
                ]
              }
            }
            Generate 6 to 10 high-value focusWords (include some weak words if helpful, plus natural collocations). All Chinese text must be Simplified Chinese.
        """.trimIndent()

        return sendChatCompletion(
            settings,
            listOf(
                ChatRoleMessage("system", "You are a data-driven English coach. Return valid JSON only."),
                ChatRoleMessage("user", prompt)
            ),
            temperature = 0.55
        ).mapCatching { raw ->
            json.decodeFromString<AiCoachPlanDto>(extractJsonBlock(raw))
        }
    }
}
