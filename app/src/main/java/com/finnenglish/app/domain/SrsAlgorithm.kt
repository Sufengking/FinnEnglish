package com.finnenglish.app.domain

import kotlin.math.max
import kotlin.math.roundToInt

enum class ReviewRating(val score: Int, val label: String, val hint: String) {
    AGAIN(0, "不认识", "马上重学"),
    HARD(1, "模糊", "短期再练"),
    GOOD(2, "认识", "正常复习"),
    EASY(3, "太简单", "拉长间隔")
}

data class SrsState(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewAt: Long,
    val status: String // new | learning | mastered
)

/**
 * 基于 SM-2 改良的离线间隔重复算法：
 * - AGAIN: 重置连击，10 分钟后再次出现
 * - HARD: 短间隔复习，轻微降低易度系数
 * - GOOD: 1天 -> 6天 -> interval * easeFactor
 * - EASY: 更快拉长间隔并标记掌握
 */
object SrsAlgorithm {
    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 86_400_000L
    private const val MIN_EASE = 1.3

    fun next(
        currentRepetitions: Int,
        currentIntervalDays: Int,
        currentEase: Double,
        rating: ReviewRating,
        nowMillis: Long
    ): SrsState {
        val baseEase = if (currentEase < MIN_EASE) 2.5 else currentEase
        return when (rating) {
            ReviewRating.AGAIN -> {
                SrsState(
                    repetitions = 0,
                    intervalDays = 0,
                    easeFactor = max(MIN_EASE, baseEase - 0.2),
                    nextReviewAt = nowMillis + 10 * MINUTE_MS,
                    status = "learning"
                )
            }

            ReviewRating.HARD -> {
                val nextInterval = when {
                    currentIntervalDays <= 0 -> 1
                    else -> max(1, (currentIntervalDays * 1.2).roundToInt())
                }
                val nextEase = max(MIN_EASE, baseEase - 0.14)
                SrsState(
                    repetitions = max(1, currentRepetitions),
                    intervalDays = nextInterval,
                    easeFactor = nextEase,
                    nextReviewAt = nowMillis + nextInterval * DAY_MS,
                    status = if (nextInterval >= 7) "mastered" else "learning"
                )
            }

            ReviewRating.GOOD -> {
                val nextReps = currentRepetitions + 1
                val nextInterval = when (nextReps) {
                    1 -> 1
                    2 -> 6
                    else -> max(6, (max(1, currentIntervalDays) * baseEase).roundToInt())
                }
                val nextEase = max(MIN_EASE, baseEase)
                val status = if (nextInterval >= 6 || nextReps >= 2) "mastered" else "learning"
                SrsState(
                    repetitions = nextReps,
                    intervalDays = nextInterval,
                    easeFactor = nextEase,
                    nextReviewAt = nowMillis + nextInterval * DAY_MS,
                    status = status
                )
            }

            ReviewRating.EASY -> {
                val nextReps = currentRepetitions + 1
                val nextInterval = when {
                    nextReps <= 1 -> 4
                    nextReps == 2 -> 10
                    else -> max(10, (max(4, currentIntervalDays) * (baseEase + 0.15) * 1.25).roundToInt())
                }
                val nextEase = max(MIN_EASE, baseEase + 0.12)
                SrsState(
                    repetitions = nextReps,
                    intervalDays = nextInterval,
                    easeFactor = nextEase,
                    nextReviewAt = nowMillis + nextInterval * DAY_MS,
                    status = "mastered"
                )
            }
        }
    }
}
