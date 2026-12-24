package com.finnenglish.app.data.seed

import android.content.Context
import androidx.room.withTransaction
import com.finnenglish.app.data.db.DailyPhraseEntity
import com.finnenglish.app.data.db.FinnDatabase
import com.finnenglish.app.data.db.ScenarioEntity
import com.finnenglish.app.data.db.StudyPackEntity
import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.data.model.DailyPhraseDto
import com.finnenglish.app.data.model.RoadmapDto
import com.finnenglish.app.data.model.ScenarioAssetDto
import com.finnenglish.app.data.model.WordAssetDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.zip.GZIPInputStream

class SeedDataManager(
    private val context: Context,
    private val database: FinnDatabase
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var cachedRoadmap: RoadmapDto? = null

    suspend fun loadRoadmap(): RoadmapDto = withContext(Dispatchers.IO) {
        cachedRoadmap?.let { return@withContext it }
        val raw = context.assets.open("data/roadmap.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val dto = json.decodeFromString<RoadmapDto>(raw)
        cachedRoadmap = dto
        dto
    }

    suspend fun ensureSeeded(onProgress: (String, Float) -> Unit = { _, _ -> }) = withContext(Dispatchers.IO) {
        val wordDao = database.wordDao()
        val scenarioDao = database.scenarioDao()
        val phraseDao = database.dailyPhraseDao()
        val packDao = database.studyPackDao()

        val needWords = wordDao.countAll() < 100
        val needScenarios = scenarioDao.countAll() == 0
        val needPhrases = phraseDao.countAll() == 0

        if (!needWords && !needScenarios && !needPhrases) {
            return@withContext
        }

        val now = System.currentTimeMillis()

        if (needWords) {
            onProgress("正在初始化 7,150 个离线核心词汇…", 0.15f)
            val raw = context.assets.open("data/vocab_core.json.gz").use { input ->
                GZIPInputStream(input).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val items = json.decodeFromString<List<WordAssetDto>>(raw)
            val entities = items.map { dto ->
                WordEntity(
                    id = dto.id,
                    word = dto.w,
                    phoneticUs = dto.us,
                    phoneticUk = dto.uk,
                    pos = dto.p,
                    meaning = dto.m,
                    level = dto.l,
                    orderIndex = dto.o,
                    phrasesJson = if (dto.ph.isEmpty()) "[]" else json.encodeToString(dto.ph),
                    examplesJson = if (dto.ex.isEmpty()) "[]" else json.encodeToString(dto.ex),
                    packId = "core"
                )
            }
            val chunks = entities.chunked(500)
            chunks.forEachIndexed { idx, batch ->
                database.withTransaction {
                    wordDao.insertAllIgnore(batch)
                }
                val p = 0.2f + 0.55f * ((idx + 1).toFloat() / chunks.size.coerceAtLeast(1))
                onProgress("已载入 ${((idx + 1) * 500).coerceAtMost(entities.size)} / ${entities.size} 词…", p.coerceAtMost(0.75f))
            }
        }

        if (needScenarios) {
            onProgress("正在导入 24 个日常交流场景…", 0.82f)
            val raw = context.assets.open("data/scenarios.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val items = json.decodeFromString<List<ScenarioAssetDto>>(raw)
            val entities = items.map { dto ->
                ScenarioEntity(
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
                    packId = "core"
                )
            }
            database.withTransaction {
                scenarioDao.insertAllIgnore(entities)
            }
        }

        if (needPhrases) {
            onProgress("正在准备 120 句生存口语金句…", 0.92f)
            val raw = context.assets.open("data/phrases.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val items = json.decodeFromString<List<DailyPhraseDto>>(raw)
            val entities = items.map { dto ->
                DailyPhraseEntity(
                    id = dto.id,
                    category = dto.category,
                    en = dto.en,
                    zh = dto.zh,
                    note = dto.note
                )
            }
            database.withTransaction {
                phraseDao.insertAllIgnore(entities)
            }
        }

        database.withTransaction {
            val totalWords = wordDao.countAll()
            val totalScenarios = scenarioDao.countAll()
            packDao.upsert(
                StudyPackEntity(
                    id = "core",
                    title = "内置核心包（日常 + 四级 + 六级）",
                    description = "包含 7,150 个精选分级词条、24 个互动交流场景与 120 句生存口语，100% 离线可用。",
                    source = "builtin",
                    version = "1.0.0",
                    wordCount = totalWords,
                    scenarioCount = totalScenarios,
                    syncedAt = now
                )
            )
        }
        onProgress("准备就绪！", 1.0f)
    }
}
