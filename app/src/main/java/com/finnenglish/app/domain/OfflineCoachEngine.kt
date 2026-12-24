package com.finnenglish.app.domain

import com.finnenglish.app.data.db.DailyLogEntity
import com.finnenglish.app.data.db.WordEntity

data class OfflineDiagnosisInput(
    val daysElapsed: Int,
    val streakDays: Int,
    val dailyGoal: Int,
    val studyFocus: String,
    val dailyTotal: Int,
    val dailyMastered: Int,
    val cet4Total: Int,
    val cet4Mastered: Int,
    val cet6Total: Int,
    val cet6Mastered: Int,
    val dueCount: Int,
    val scenariosCompleted: Int,
    val scenariosTotal: Int,
    val recentLogs: List<DailyLogEntity>,
    val weakWords: List<WordEntity>
)

data class OfflineDiagnosisResult(
    val summary: String,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val nextSteps: List<String>
)

/**
 * 纯离线规则诊断引擎：在无网络或未配置 AI Key 时，仍能给出客观、可执行的下一步学习处方。
 */
object OfflineCoachEngine {
    fun analyze(input: OfflineDiagnosisInput): OfflineDiagnosisResult {
        val totalMastered = input.dailyMastered + input.cet4Mastered + input.cet6Mastered
        val totalWords = input.dailyTotal + input.cet4Total + input.cet6Total
        val last7 = input.recentLogs.take(7)
        val quizAttempts = last7.sumOf { it.quizCount }
        val quizCorrect = last7.sumOf { it.quizCorrect }
        val quizAcc = if (quizAttempts > 0) (quizCorrect * 100 / quizAttempts) else -1
        val avgDailyActive = if (last7.isEmpty()) 0 else last7.sumOf { it.newWords + it.reviewedWords } / last7.size
        val remainingAll = (totalWords - totalMastered).coerceAtLeast(0)
        val etaDays = StudyMetrics.estimatedDaysToGoal(remainingAll, input.dailyGoal)

        val strengths = mutableListOf<String>()
        val weaknesses = mutableListOf<String>()
        val nextSteps = mutableListOf<String>()

        if (input.streakDays >= 7) {
            strengths += "已连续打卡 ${input.streakDays} 天，节奏非常稳定，是达成半年口语和一年六级目标的核心优势。"
        } else if (input.streakDays >= 3) {
            strengths += "已连续学习 ${input.streakDays} 天，习惯正在快速成型。"
        }
        if (quizAcc >= 80) {
            strengths += "近 7 天词汇检验正确率达到 $quizAcc%，记忆提取比较扎实。"
        }
        if (input.scenariosCompleted >= 8) {
            strengths += "已完成 ${input.scenariosCompleted}/${input.scenariosTotal} 个高频日常交流场景，基础沟通能力稳步提升。"
        }
        if (strengths.isEmpty()) {
            strengths += "已内置 ${totalWords} 个分层核心词与 ${input.scenariosTotal} 个日常对话场景，随时可以离线起跑。"
        }

        if (input.dueCount >= 25) {
            weaknesses += "当前有 ${input.dueCount} 个到期复习词待清理，堆积容易拉高遗忘率。"
            nextSteps += "今天优先完成至少 ${minOf(input.dueCount, 40)} 个到期复习词，再开新词。"
        }
        if (input.dailyMastered < (input.dailyTotal * 0.7).toInt()) {
            val pct = if (input.dailyTotal == 0) 0 else input.dailyMastered * 100 / input.dailyTotal
            weaknesses += "日常核心交流词掌握度为 $pct%（${input.dailyMastered}/${input.dailyTotal}），建议先把这一层打牢再猛冲六级。"
            nextSteps += "每天保持 ${input.dailyGoal} 个日常/四级高频新词，优先看例句并用 TTS 跟读发音。"
        } else if (input.cet4Mastered < (input.cet4Total * 0.75).toInt()) {
            weaknesses += "四级核心词仍在爬坡中（${input.cet4Mastered}/${input.cet4Total}），这是无障碍阅读与职场表达的关键底座。"
            nextSteps += "进入「四级核心」词库做 10 题例句填空自测，把错题自动沉淀到复习队列。"
        } else {
            weaknesses += "六级进阶词剩余 ${(input.cet6Total - input.cet6Mastered).coerceAtLeast(0)} 个，需要配合语境加深长难词记忆。"
            nextSteps += "切到「六级进阶」分层刷词，在线时让 AI 生成同义辨析与专属语境测验。"
        }

        if (input.scenariosCompleted < input.scenariosTotal) {
            val ratio = if (input.daysElapsed > 0) input.scenariosCompleted.toDouble() / input.daysElapsed else 0.0
            if (input.scenariosCompleted == 0 || ratio < 0.1) {
                weaknesses += "情景对话练习偏少（${input.scenariosCompleted}/${input.scenariosTotal}），容易变成“认得词但张不开嘴”。"
            }
            nextSteps += "每天通关 1 个情景对话（约 5 分钟）：先听一遍、再遮住中文复述一遍、最后完成分支回复自测。"
        }

        if (quizAcc in 0..74) {
            weaknesses += "近 7 天测验正确率偏低（$quizAcc%），说明新词输入偏快、巩固提取偏少。"
            nextSteps += "将每日新词暂时调到 ${(input.dailyGoal * 0.75).toInt().coerceAtLeast(10)} 个，连续 3 天多做「中译英 + 听音辨词」。"
        }

        if (input.weakWords.isNotEmpty()) {
            val sample = input.weakWords.take(4).joinToString("、") { it.word }
            nextSteps += "重点回看近期高频错词：$sample。"
        }

        if (nextSteps.size < 3) {
            nextSteps += "有网时点击「AI 深度诊断并生成离线包」，把薄弱词和定制微对话同步到手机里断网继续练。"
        }

        val summary = buildString {
            append("学习第 ${input.daysElapsed} 天 · 已掌握 $totalMastered/$totalWords 词")
            append("（日常 ${input.dailyMastered} / 四级 ${input.cet4Mastered} / 六级 ${input.cet6Mastered}），")
            append("场景通关 ${input.scenariosCompleted}/${input.scenariosTotal}。")
            append("按当前每日 ${input.dailyGoal} 新词估算，覆盖全部六级词库约需 $etaDays 天")
            if (avgDailyActive > 0) append("（近 7 天日均处理 $avgDailyActive 词）")
            append("。以下为离线引擎实时诊断建议。")
        }

        return OfflineDiagnosisResult(
            summary = summary,
            strengths = strengths,
            weaknesses = weaknesses.ifEmpty { listOf("当前各项指标非常均衡，继续保持每日输出即可。") },
            nextSteps = nextSteps.take(4)
        )
    }
}
