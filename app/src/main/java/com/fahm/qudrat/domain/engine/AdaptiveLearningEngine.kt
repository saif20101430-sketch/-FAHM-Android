package com.fahm.qudrat.domain.engine

import com.fahm.qudrat.data.local.entity.MasteryRecordEntity
import com.fahm.qudrat.data.local.entity.UserAttemptEntity
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

object AdaptiveLearningEngine {

    fun calculateNextIntervalDays(accuracy: Int, distinctCorrect: Int, previousInterval: Int = 1): Int {
        return when {
            accuracy >= 85 && distinctCorrect >= 3 -> 7
            accuracy >= 65 && distinctCorrect >= 2 -> if (previousInterval == 1) 3 else 7
            else -> 1
        }
    }

    fun computeMastery(
        topicId: String,
        attempts: List<UserAttemptEntity>,
        now: Instant = Instant.now(),
        previousInterval: Int = 1
    ): MasteryRecordEntity {
        val sorted = attempts.filter { it.topicId == topicId }.sortedBy { it.timestampIso }
        if (sorted.isEmpty()) {
            return MasteryRecordEntity(
                topicId = topicId,
                accuracy = 0,
                totalAttempts = 0,
                distinctQuestionsCorrect = 0,
                isMastered = false,
                intervalDays = 1,
                nextReviewAtIso = now.toString(),
                lastPracticedAtIso = ""
            )
        }

        val recent = sorted.takeLast(6)
        val correctRecent = recent.count { it.isCorrect }
        val accuracy = ((correctRecent.toDouble() / recent.size) * 100.0).roundToInt()
        val distinctCorrect = sorted.filter { it.isCorrect }.map { it.questionId }.toSet().size
        val isMastered = sorted.size >= 3 && distinctCorrect >= 3 && accuracy >= 80
        val interval = calculateNextIntervalDays(accuracy, distinctCorrect, previousInterval)
        val lastIso = sorted.last().timestampIso
        val nextReview = Instant.parse(lastIso).plus(interval.toLong(), ChronoUnit.DAYS).toString()

        return MasteryRecordEntity(
            topicId = topicId,
            accuracy = accuracy,
            totalAttempts = sorted.size,
            distinctQuestionsCorrect = distinctCorrect,
            isMastered = isMastered,
            intervalDays = interval,
            nextReviewAtIso = nextReview,
            lastPracticedAtIso = lastIso
        )
    }

    fun formatArabicDigits(input: String, useArabicNumerals: Boolean): String {
        if (!useArabicNumerals) return input
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }
}
