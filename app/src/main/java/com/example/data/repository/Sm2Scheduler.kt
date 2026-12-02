package com.example.data.repository

import com.example.data.local.ConceptMasteryEntity
import kotlin.math.max
import kotlin.math.roundToInt

object Sm2Scheduler {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun createInitial(conceptId: String, nowMillis: Long): ConceptMasteryEntity {
        return ConceptMasteryEntity(
            conceptId = conceptId,
            easeFactor = 2.5,
            intervalDays = 1,
            repetitions = 1,
            nextReviewMillis = nowMillis + 12 * 3_600_000L, // First shield check in 12h (or due soon)
            strengthPercent = 75,
            lastReviewedMillis = nowMillis
        )
    }

    /**
     * Updates SM-2 parameters based on recall correctness.
     * quality = 5 for clean recall, 2 for missed recall.
     */
    fun recordReview(
        existing: ConceptMasteryEntity?,
        conceptId: String,
        wasCorrect: Boolean,
        nowMillis: Long
    ): ConceptMasteryEntity {
        val current = existing ?: createInitial(conceptId, nowMillis)
        val quality = if (wasCorrect) 5 else 2

        val nextEase = max(
            1.3,
            current.easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))
        )

        val nextReps: Int
        val nextIntervalDays: Int
        val nextStrength: Int

        if (wasCorrect) {
            nextReps = current.repetitions + 1
            nextIntervalDays = when (nextReps) {
                1 -> 1
                2 -> 3
                else -> (current.intervalDays * nextEase).roundToInt().coerceAtLeast(4)
            }
            nextStrength = (current.strengthPercent + 20).coerceAtMost(100)
        } else {
            nextReps = 0
            nextIntervalDays = 1
            nextStrength = (current.strengthPercent - 25).coerceAtLeast(30)
        }

        return ConceptMasteryEntity(
            conceptId = conceptId,
            easeFactor = nextEase,
            intervalDays = nextIntervalDays,
            repetitions = nextReps,
            nextReviewMillis = nowMillis + nextIntervalDays * MILLIS_PER_DAY,
            strengthPercent = nextStrength,
            lastReviewedMillis = nowMillis
        )
    }

    fun effectiveStrength(entity: ConceptMasteryEntity, nowMillis: Long): Int {
        if (nowMillis <= entity.nextReviewMillis) return entity.strengthPercent
        val overdueDays = ((nowMillis - entity.nextReviewMillis) / MILLIS_PER_DAY).toInt()
        val decay = (overdueDays * 12).coerceAtMost(50)
        return (entity.strengthPercent - decay).coerceAtLeast(20)
    }
}
