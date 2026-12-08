package com.example

import com.example.data.repository.ConceptDueReason
import com.example.data.repository.Sm2Scheduler
import com.example.ui.viewmodel.MemoryDrillCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryDrillCopyTest {

    private val now = 1_700_000_000_000L

    @Test
    fun `duration estimate is question count based not a timer`() {
        assertEquals("4 questions · about 1 minute", MemoryDrillCopy.durationEstimate())
        assertEquals("1 question · about 1 minute", MemoryDrillCopy.durationEstimate(1))
        assertFalse(MemoryDrillCopy.durationEstimate().contains("60-second"))
        assertFalse(MemoryDrillCopy.durationEstimate().contains("60s"))
    }

    @Test
    fun `intro body covers empty due and strong states`() {
        val empty = MemoryDrillCopy.introBody(dueCount = 0, armedCount = 0)
        assertTrue(empty.contains("core PLC"))
        assertTrue(empty.contains("about 1 minute"))

        val due = MemoryDrillCopy.introBody(dueCount = 3, armedCount = 5)
        assertTrue(due.contains("3 due"))
        assertTrue(due.contains("about 1 minute"))

        val strong = MemoryDrillCopy.introBody(dueCount = 0, armedCount = 5)
        assertTrue(strong.contains("strong"))
        assertTrue(strong.contains("about 1 minute"))
    }

    @Test
    fun `primary CTA and feedback labels stay plain language`() {
        assertEquals("Start review", MemoryDrillCopy.START_REVIEW_CTA)
        assertEquals("Check answer", MemoryDrillCopy.CHECK_ANSWER_CTA)
        assertEquals("Next question", MemoryDrillCopy.NEXT_QUESTION_CTA)
        assertEquals("Correct", MemoryDrillCopy.feedbackHeading(true))
        assertEquals("Not quite", MemoryDrillCopy.feedbackHeading(false))
        assertEquals(
            "Correct answer: XIC is examine if closed",
            MemoryDrillCopy.correctAnswerLine("XIC is examine if closed")
        )
        assertEquals(
            "Quick review · Question 2 of 4",
            MemoryDrillCopy.questionProgressLabel(currentIndex = 1, total = 4)
        )
        assertEquals(
            "XIC — Examine If Closed",
            MemoryDrillCopy.skillLabel("XIC", "Examine If Closed")
        )
    }

    @Test
    fun `scheduling line after miss prioritizes weak skill soon`() {
        val strong = Sm2Scheduler.recordReview(
            existing = Sm2Scheduler.createInitial("xic", now),
            conceptId = "xic",
            wasCorrect = true,
            nowMillis = now
        )
        val line = MemoryDrillCopy.schedulingLineAfterReview(
            previous = strong,
            conceptId = "xic",
            wasCorrect = false,
            nowMillis = now
        )
        assertEquals("We'll prioritize this skill again soon.", line)
    }

    @Test
    fun `scheduling line after first correct uses one day interval`() {
        val initial = Sm2Scheduler.createInitial("ton", now)
        val line = MemoryDrillCopy.schedulingLineAfterReview(
            previous = initial,
            conceptId = "ton",
            wasCorrect = true,
            nowMillis = now
        )
        assertEquals("Next review in about 1 day.", line)
    }

    @Test
    fun `scheduling line after second correct uses three day interval`() {
        val first = Sm2Scheduler.recordReview(
            existing = Sm2Scheduler.createInitial("ote", now),
            conceptId = "ote",
            wasCorrect = true,
            nowMillis = now
        )
        val line = MemoryDrillCopy.schedulingLineAfterReview(
            previous = first,
            conceptId = "ote",
            wasCorrect = true,
            nowMillis = now
        )
        assertEquals("Next review in about 3 days.", line)
    }

    @Test
    fun `skill list section uses plain reviewing language`() {
        assertEquals("Skills you're reviewing", MemoryDrillCopy.SKILLS_SECTION_TITLE)
        assertEquals(
            "Skills you're reviewing (3)",
            MemoryDrillCopy.skillsSectionHeading(3)
        )
        assertFalse(MemoryDrillCopy.skillsSectionHeading(2).contains("Armed", ignoreCase = true))
    }

    @Test
    fun `skill review status maps due reasons to Due Needs practice Strong`() {
        assertEquals(
            MemoryDrillCopy.SkillReviewStatus.DUE,
            MemoryDrillCopy.skillReviewStatus(ConceptDueReason.SCHEDULED)
        )
        assertEquals(
            MemoryDrillCopy.SkillReviewStatus.DUE,
            MemoryDrillCopy.skillReviewStatus(ConceptDueReason.OVERDUE)
        )
        assertEquals(
            MemoryDrillCopy.SkillReviewStatus.NEEDS_PRACTICE,
            MemoryDrillCopy.skillReviewStatus(ConceptDueReason.WEAK_STRENGTH)
        )
        assertEquals(
            MemoryDrillCopy.SkillReviewStatus.STRONG,
            MemoryDrillCopy.skillReviewStatus(ConceptDueReason.NOT_DUE)
        )
        assertEquals("Due", MemoryDrillCopy.skillStatusLabel(ConceptDueReason.OVERDUE))
        assertEquals(
            "Needs practice",
            MemoryDrillCopy.skillStatusLabel(ConceptDueReason.WEAK_STRENGTH)
        )
        assertEquals("Strong", MemoryDrillCopy.skillStatusLabel(ConceptDueReason.NOT_DUE))
    }

    @Test
    fun `skill strength line explains higher is better`() {
        val line = MemoryDrillCopy.skillStrengthLine(72)
        assertEquals("Recall strength 72% · higher is better", line)
        assertTrue(line.contains("higher is better"))
        assertEquals(
            "Recall strength 0% · higher is better",
            MemoryDrillCopy.skillStrengthLine(-5)
        )
        assertEquals(
            "Recall strength 100% · higher is better",
            MemoryDrillCopy.skillStrengthLine(140)
        )
    }

    @Test
    fun `skill status detail stays plain language for each reason`() {
        val initial = Sm2Scheduler.createInitial("xic", now)
        assertEquals(
            "Ready for review now",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.SCHEDULED,
                mastery = initial.copy(nextReviewMillis = now),
                nowMillis = now
            )
        )
        assertEquals(
            "Overdue by 2 days — review soon",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.OVERDUE,
                mastery = initial.copy(nextReviewMillis = now - 2 * Sm2Scheduler.MILLIS_PER_DAY),
                nowMillis = now
            )
        )
        assertEquals(
            "Recall is slipping — practice helps",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.WEAK_STRENGTH,
                mastery = initial.copy(strengthPercent = 50),
                nowMillis = now
            )
        )
        assertEquals(
            "Next review in about 3 days",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.NOT_DUE,
                mastery = initial.copy(nextReviewMillis = now + 3 * Sm2Scheduler.MILLIS_PER_DAY),
                nowMillis = now
            )
        )
        assertFalse(
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.WEAK_STRENGTH,
                mastery = initial,
                nowMillis = now
            ).contains("shield", ignoreCase = true)
        )
    }

    @Test
    fun `skill description keeps concept summary`() {
        assertEquals(
            "Passes continuity when the tag is 1.",
            MemoryDrillCopy.skillDescription("  Passes continuity when the tag is 1.  ")
        )
    }
}
