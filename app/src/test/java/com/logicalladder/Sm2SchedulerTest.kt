package com.logicalladder

import com.logicalladder.data.repository.ConceptDueReason
import com.logicalladder.data.repository.Sm2Scheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {

    private val now = 1_700_000_000_000L

    @Test
    fun `createInitial arms concept without making it immediately due`() {
        val initial = Sm2Scheduler.createInitial("xic", now)
        assertEquals(0, initial.repetitions)
        assertEquals(1, initial.intervalDays)
        assertEquals(80, initial.strengthPercent)
        assertEquals(now + 12 * 3_600_000L, initial.nextReviewMillis)

        val due = Sm2Scheduler.evaluateDue(initial, now)
        assertFalse(due.isDue)
        assertEquals(ConceptDueReason.NOT_DUE, due.reason)
    }

    @Test
    fun `first correct review uses one-day interval then grows on second success`() {
        val initial = Sm2Scheduler.createInitial("ton", now)
        val first = Sm2Scheduler.recordReview(initial, "ton", wasCorrect = true, nowMillis = now)
        assertEquals(1, first.repetitions)
        assertEquals(1, first.intervalDays)
        assertEquals(now + Sm2Scheduler.MILLIS_PER_DAY, first.nextReviewMillis)
        assertEquals(100, first.strengthPercent)

        val second = Sm2Scheduler.recordReview(first, "ton", wasCorrect = true, nowMillis = now)
        assertEquals(2, second.repetitions)
        assertEquals(3, second.intervalDays)
        assertTrue(second.easeFactor > first.easeFactor)
    }

    @Test
    fun `incorrect review resets interval and schedules due in one day`() {
        val strong = Sm2Scheduler.recordReview(
            existing = Sm2Scheduler.createInitial("seal_in", now),
            conceptId = "seal_in",
            wasCorrect = true,
            nowMillis = now
        ).let {
            Sm2Scheduler.recordReview(it, "seal_in", wasCorrect = true, nowMillis = now)
        }

        val missed = Sm2Scheduler.recordReview(strong, "seal_in", wasCorrect = false, nowMillis = now)
        assertEquals(0, missed.repetitions)
        assertEquals(1, missed.intervalDays)
        assertTrue(missed.easeFactor < strong.easeFactor)
        assertTrue(missed.strengthPercent < strong.strengthPercent)
        assertEquals(now + Sm2Scheduler.MILLIS_PER_DAY, missed.nextReviewMillis)

        // Misses drop below the shield threshold, so the concept is due immediately for recharge.
        val dueNow = Sm2Scheduler.evaluateDue(missed, now)
        assertTrue(dueNow.isDue)
        assertEquals(ConceptDueReason.WEAK_STRENGTH, dueNow.reason)

        val dueTomorrow = Sm2Scheduler.evaluateDue(missed, now + Sm2Scheduler.MILLIS_PER_DAY)
        assertTrue(dueTomorrow.isDue)
        assertEquals(ConceptDueReason.SCHEDULED, dueTomorrow.reason)
    }

    @Test
    fun `null existing still applies review result immediately`() {
        val reinforced = Sm2Scheduler.recordReview(
            existing = null,
            conceptId = "ote",
            wasCorrect = true,
            nowMillis = now
        )
        assertEquals(1, reinforced.repetitions)
        assertEquals(1, reinforced.intervalDays)

        val missed = Sm2Scheduler.recordReview(
            existing = null,
            conceptId = "ote",
            wasCorrect = false,
            nowMillis = now
        )
        assertEquals(0, missed.repetitions)
        assertEquals(1, missed.intervalDays)
        assertTrue(missed.strengthPercent <= 80)
    }

    @Test
    fun `effective strength decays after overdue and marks overdue reason`() {
        val entity = Sm2Scheduler.createInitial("lim", now).copy(
            nextReviewMillis = now - 2 * Sm2Scheduler.MILLIS_PER_DAY,
            strengthPercent = 90
        )
        val due = Sm2Scheduler.evaluateDue(entity, now)
        assertTrue(due.isDue)
        assertEquals(ConceptDueReason.OVERDUE, due.reason)
        assertEquals(2, due.overdueDays)
        assertEquals(66, due.effectiveStrength) // 90 - min(50, 2*12)
        assertTrue(due.summary.contains("Overdue"))
    }

    @Test
    fun `weak strength marks due even before schedule`() {
        val entity = Sm2Scheduler.createInitial("fifo_queue", now).copy(
            strengthPercent = 55,
            nextReviewMillis = now + Sm2Scheduler.MILLIS_PER_DAY
        )
        val due = Sm2Scheduler.evaluateDue(entity, now)
        assertTrue(due.isDue)
        assertEquals(ConceptDueReason.WEAK_STRENGTH, due.reason)
        assertTrue(due.summary.contains("Weak recall"))
    }
}
