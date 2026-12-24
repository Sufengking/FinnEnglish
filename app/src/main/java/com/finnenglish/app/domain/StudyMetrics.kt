package com.finnenglish.app.domain

import com.finnenglish.app.data.db.DailyLogEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * 兼容 minSdk 24 的日期工具（不使用需要 desugaring 的 java.time）。
 */
object DateKeys {
    private const val DAY_MS = 86_400_000L

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMillis))
    }

    fun epochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis / DAY_MS
    }

    fun keyOffsetFromToday(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "尚未同步"
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return fmt.format(Date(millis))
    }
}

object StudyMetrics {
    fun calculateStreak(logs: List<DailyLogEntity>, nowMillis: Long = System.currentTimeMillis()): Int {
        val activeDates = logs
            .filter { it.newWords + it.reviewedWords + it.quizCount + it.dialogTurns > 0 }
            .map { it.dateKey }
            .toSet()
        if (activeDates.isEmpty()) return 0

        var streak = 0
        var startOffset = 0
        val today = DateKeys.keyOffsetFromToday(0, nowMillis)
        if (today !in activeDates) {
            val yesterday = DateKeys.keyOffsetFromToday(1, nowMillis)
            if (yesterday !in activeDates) return 0
            startOffset = 1
        }
        while (DateKeys.keyOffsetFromToday(startOffset + streak, nowMillis) in activeDates) {
            streak++
            if (streak > 3650) break
        }
        return streak
    }

    fun daysSinceStart(startEpochDay: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        if (startEpochDay <= 0L) return 1
        val diff = DateKeys.epochDay(nowMillis) - startEpochDay
        return max(1, diff.toInt() + 1)
    }

    fun estimatedDaysToGoal(remainingWords: Int, dailyGoal: Int): Int {
        if (remainingWords <= 0) return 0
        val pace = max(1, dailyGoal)
        return ceil(remainingWords.toDouble() / pace).toInt()
    }

    fun speakingReadinessPercent(
        dailyMastered: Int,
        dailyTarget: Int,
        scenariosCompleted: Int,
        scenariosTarget: Int
    ): Int {
        val vocabPart = if (dailyTarget <= 0) 0.0 else (dailyMastered.toDouble() / dailyTarget).coerceIn(0.0, 1.0)
        val dialogPart = if (scenariosTarget <= 0) 0.0 else (scenariosCompleted.toDouble() / scenariosTarget).coerceIn(0.0, 1.0)
        return ((vocabPart * 0.55 + dialogPart * 0.45) * 100.0).toInt().coerceIn(0, 100)
    }
}
