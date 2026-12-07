package com.example.data.repository

import com.example.data.local.ConceptMasteryEntity
import kotlin.math.max
import kotlin.math.roundToInt

enum class ConceptDueReason {
    SCHEDULED,
    WEAK_STRENGTH,
    OVERDUE,
    NOT_DUE
}

data class ConceptDueStatus(
    val isDue: Boolean,
    val reason: ConceptDueReason,
    val effectiveStrength: Int,
    val overdueDays: Int,
    val summary: String
)

object Sm2Scheduler {

    const val MILLIS_PER_DAY = 86_400_000L
    const val WEAK_STRENGTH_THRESHOLD = 80

    fun createInitial(conceptId: String, nowMillis: Long): ConceptMasteryEntity {
        return ConceptMasteryEntity(
            conceptId = conceptId,
            easeFactor = 2.5,
            intervalDays = 1,
            repetitions = 0,
            // First shield check lands after a short arming window, not immediately.
            nextReviewMillis = nowMillis + 12 * 3_600_000L,
            strengthPercent = 80,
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

    fun evaluateDue(entity: ConceptMasteryEntity, nowMillis: Long): ConceptDueStatus {
        val strength = effectiveStrength(entity, nowMillis)
        val overdueDays = if (nowMillis > entity.nextReviewMillis) {
            ((nowMillis - entity.nextReviewMillis) / MILLIS_PER_DAY).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val scheduleDue = nowMillis >= entity.nextReviewMillis
        val weak = strength < WEAK_STRENGTH_THRESHOLD

        val reason = when {
            scheduleDue && overdueDays > 0 -> ConceptDueReason.OVERDUE
            scheduleDue -> ConceptDueReason.SCHEDULED
            weak -> ConceptDueReason.WEAK_STRENGTH
            else -> ConceptDueReason.NOT_DUE
        }

        val summary = when (reason) {
            ConceptDueReason.OVERDUE -> {
                val dayLabel = if (overdueDays == 1) "1 day" else "$overdueDays days"
                "Overdue by $dayLabel • strength $strength%"
            }
            ConceptDueReason.SCHEDULED -> "Review window open • strength $strength%"
            ConceptDueReason.WEAK_STRENGTH -> "Below shield threshold ($strength% < $WEAK_STRENGTH_THRESHOLD%)"
            ConceptDueReason.NOT_DUE -> {
                val hoursLeft = ((entity.nextReviewMillis - nowMillis) / 3_600_000L)
                    .coerceAtLeast(0)
                if (hoursLeft < 24) {
                    "Next review in ${hoursLeft}h • strength $strength%"
                } else {
                    val daysLeft = (hoursLeft / 24).coerceAtLeast(1)
                    "Next review in ${daysLeft}d • strength $strength%"
                }
            }
        }

        return ConceptDueStatus(
            isDue = reason != ConceptDueReason.NOT_DUE,
            reason = reason,
            effectiveStrength = strength,
            overdueDays = overdueDays,
            summary = summary
        )
    }
}
