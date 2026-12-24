package com.finnenglish.app.domain

import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.data.model.ExampleSentence
import kotlinx.serialization.json.Json
import kotlin.random.Random

enum class QuizMode(val label: String, val desc: String) {
    EN_TO_ZH("英译中", "看英文选正确释义"),
    ZH_TO_EN("中译英", "看中文选正确单词"),
    CLOZE("例句填空", "结合语境选词填空"),
    LISTEN("听音辨词", "听发音辨别正确释义")
}

data class QuizQuestion(
    val wordId: String,
    val word: String,
    val phonetic: String,
    val prompt: String,
    val subPrompt: String = "",
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val mode: QuizMode,
    val shouldSpeakWord: Boolean = false
)

object OfflineQuizGenerator {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun generate(
        targetWords: List<WordEntity>,
        poolWords: List<WordEntity>,
        mode: QuizMode,
        count: Int = 10,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        if (targetWords.isEmpty() || poolWords.size < 4) return emptyList()
        val chosen = targetWords.distinctBy { it.id }.shuffled(random).take(count)

        return chosen.mapNotNull { target ->
            val distractors = poolWords
                .filter { it.id != target.id && it.word.lowercase() != target.word.lowercase() }
                .shuffled(random)
                .take(3)
            if (distractors.size < 3) return@mapNotNull null

            val effectiveMode = if (mode == QuizMode.CLOZE && parseFirstExample(target.examplesJson) == null) {
                QuizMode.EN_TO_ZH
            } else {
                mode
            }

            when (effectiveMode) {
                QuizMode.EN_TO_ZH -> {
                    val optionsWithFlag = (listOf(target to true) + distractors.map { it to false }).shuffled(random)
                    QuizQuestion(
                        wordId = target.id,
                        word = target.word,
                        phonetic = target.phoneticUs.ifBlank { target.phoneticUk },
                        prompt = target.word,
                        subPrompt = target.pos.takeIf { it.isNotBlank() }?.let { "词性：$it" } ?: "",
                        options = optionsWithFlag.map { shortMeaning(it.first.meaning) },
                        correctIndex = optionsWithFlag.indexOfFirst { it.second },
                        explanation = "${target.word}：${target.meaning}",
                        mode = effectiveMode,
                        shouldSpeakWord = true
                    )
                }

                QuizMode.ZH_TO_EN -> {
                    val optionsWithFlag = (listOf(target to true) + distractors.map { it to false }).shuffled(random)
                    QuizQuestion(
                        wordId = target.id,
                        word = target.word,
                        phonetic = target.phoneticUs.ifBlank { target.phoneticUk },
                        prompt = shortMeaning(target.meaning),
                        subPrompt = "请选择对应的英文单词",
                        options = optionsWithFlag.map { it.first.word },
                        correctIndex = optionsWithFlag.indexOfFirst { it.second },
                        explanation = "${target.word} [${target.phoneticUs.ifBlank { target.phoneticUk }}]：${target.meaning}",
                        mode = effectiveMode,
                        shouldSpeakWord = false
                    )
                }

                QuizMode.LISTEN -> {
                    val optionsWithFlag = (listOf(target to true) + distractors.map { it to false }).shuffled(random)
                    QuizQuestion(
                        wordId = target.id,
                        word = target.word,
                        phonetic = target.phoneticUs.ifBlank { target.phoneticUk },
                        prompt = "点击喇叭听发音，选出正确释义",
                        subPrompt = target.pos.takeIf { it.isNotBlank() }?.let { "提示词性：$it" } ?: "",
                        options = optionsWithFlag.map { shortMeaning(it.first.meaning) },
                        correctIndex = optionsWithFlag.indexOfFirst { it.second },
                        explanation = "${target.word}：${target.meaning}",
                        mode = effectiveMode,
                        shouldSpeakWord = true
                    )
                }

                QuizMode.CLOZE -> {
                    val example = parseFirstExample(target.examplesJson) ?: return@mapNotNull null
                    val blanked = blankWord(example.e, target.word)
                    val optionsWithFlag = (listOf(target to true) + distractors.map { it to false }).shuffled(random)
                    QuizQuestion(
                        wordId = target.id,
                        word = target.word,
                        phonetic = target.phoneticUs.ifBlank { target.phoneticUk },
                        prompt = blanked,
                        subPrompt = example.z,
                        options = optionsWithFlag.map { it.first.word },
                        correctIndex = optionsWithFlag.indexOfFirst { it.second },
                        explanation = "${example.e}\n${target.word}：${target.meaning}",
                        mode = effectiveMode,
                        shouldSpeakWord = false
                    )
                }
            }
        }
    }

    private fun shortMeaning(raw: String): String {
        val cleaned = raw.replace(Regex("\\s*\\|\\s*"), "；").trim()
        return if (cleaned.length <= 36) cleaned else cleaned.take(35).trimEnd('；', '，', '、') + "…"
    }

    private fun parseFirstExample(examplesJson: String): ExampleSentence? {
        return runCatching {
            json.decodeFromString<List<ExampleSentence>>(examplesJson).firstOrNull { it.e.isNotBlank() }
        }.getOrNull()
    }

    private fun blankWord(sentence: String, word: String): String {
        val pattern = Regex("\\b${Regex.escape(word)}\\w*\\b", RegexOption.IGNORE_CASE)
        return if (pattern.containsMatchIn(sentence)) {
            pattern.replaceFirst(sentence, "______")
        } else {
            "______ — $sentence"
        }
    }
}
