package com.finnenglish.app.sync

import com.finnenglish.app.data.model.BackupPayloadDto
import com.finnenglish.app.data.model.ContentPackDto
import com.finnenglish.app.data.model.PackManifestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class ContentSyncService {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val maxBytes = 10 * 1024 * 1024L // 10MB safety cap

    private fun isAllowedUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("https://") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://10.0.2.2")
    }

    suspend fun fetchRemoteManifest(url: String): Result<PackManifestDto> = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先填写远端内容包清单地址（HTTPS JSON）。"))
        }
        if (!isAllowedUrl(trimmed)) {
            return@withContext Result.failure(IllegalArgumentException("出于安全考虑，仅支持 https:// 地址（或本地调试地址）。"))
        }
        try {
            val req = Request.Builder()
                .url(trimmed)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IOException("拉取同步清单失败（HTTP ${resp.code}）"))
                }
                val body = resp.body ?: return@withContext Result.failure(IOException("同步清单响应为空"))
                val length = body.contentLength()
                if (length > maxBytes) {
                    return@withContext Result.failure(IOException("内容包超出 10MB 安全限制"))
                }
                val text = body.string()
                if (text.length > maxBytes) {
                    return@withContext Result.failure(IOException("内容包超出 10MB 安全限制"))
                }
                val manifest = json.decodeFromString<PackManifestDto>(text)
                Result.success(manifest)
            }
        } catch (e: IOException) {
            Result.failure(IOException("同步失败，请检查网络：${e.message ?: "超时"}"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("同步清单格式错误：${e.message ?: "无法解析 JSON"}"))
        }
    }

    fun encodeBackup(payload: BackupPayloadDto): String {
        return json.encodeToString(payload)
    }

    fun decodeBackup(raw: String): Result<BackupPayloadDto> = runCatching {
        json.decodeFromString<BackupPayloadDto>(raw)
    }

    fun decodePackOrManifest(raw: String): Result<List<ContentPackDto>> = runCatching {
        val trimmed = raw.trim()
        if (trimmed.contains("\"packs\"")) {
            json.decodeFromString<PackManifestDto>(trimmed).packs
        } else {
            listOf(json.decodeFromString<ContentPackDto>(trimmed))
        }
    }
}
