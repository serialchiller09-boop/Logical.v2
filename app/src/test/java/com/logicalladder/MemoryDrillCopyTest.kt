package com.logicalladder

import com.logicalladder.data.repository.ConceptDueReason
import com.logicalladder.data.repository.Sm2Scheduler
import com.logicalladder.ui.viewmodel.MemoryDrillCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryDrillCopyTest {

    private val now = 1_700_000_000_000L

    @Test
    fun `duration estimate is question count only`() {
        assertEquals("4 questions", MemoryDrillCopy.durationEstimate())
        assertEquals("1 question", MemoryDrillCopy.durationEstimate(1))
        assertFalse(MemoryDrillCopy.durationEstimate().contains("minute"))
        assertFalse(MemoryDrillCopy.durationEstimate().contains("about"))
        assertFalse(MemoryDrillCopy.durationEstimate().contains("60s"))
    }

    @Test
    fun `intro body is omitted as filler`() {
        assertEquals(null, MemoryDrillCopy.introBody(dueCount = 0, armedCount = 0))
        assertEquals(null, MemoryDrillCopy.introBody(dueCount = 3, armedCount = 5))
        assertEquals(null, MemoryDrillCopy.introBody(dueCount = 0, armedCount = 5))
    }

    @Test
    fun `intro title stays Quick review and strength line is percent only`() {
        assertEquals(
            "Quick review",
            MemoryDrillCopy.introStatusTitle(armedCount = 0, shieldPercent = 100)
        )
        assertEquals(
            "Quick review",
            MemoryDrillCopy.introStatusTitle(armedCount = 4, shieldPercent = 72)
        )
        assertFalse(
            MemoryDrillCopy.introStatusTitle(armedCount = 4, shieldPercent = 72)
                .contains("Shield", ignoreCase = true)
        )
        assertEquals(null, MemoryDrillCopy.introStrengthLine(armedCount = 0, shieldPercent = 100))
        assertEquals(
            "Average recall strength 72%",
            MemoryDrillCopy.introStrengthLine(armedCount = 4, shieldPercent = 72)
        )
        assertEquals(
            "Average recall strength 0%",
            MemoryDrillCopy.introStrengthLine(armedCount = 1, shieldPercent = -3)
        )
        assertEquals(
            "Average recall strength 100%",
            MemoryDrillCopy.introStrengthLine(armedCount = 2, shieldPercent = 140)
        )
        assertFalse(
            MemoryDrillCopy.introStrengthLine(armedCount = 4, shieldPercent = 72)!!
                .contains("higher is better")
        )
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
        assertEquals("We'll prioritize this skill soon.", line)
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
        assertEquals("Next review in 1 day.", line)
        assertFalse(line.contains("about"))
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
        assertEquals("Next review in 3 days.", line)
        assertFalse(line.contains("about"))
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
    fun `skill strength line is percent only`() {
        val line = MemoryDrillCopy.skillStrengthLine(72)
        assertEquals("Recall strength 72%", line)
        assertFalse(line.contains("higher is better"))
        assertEquals("Recall strength 0%", MemoryDrillCopy.skillStrengthLine(-5))
        assertEquals("Recall strength 100%", MemoryDrillCopy.skillStrengthLine(140))
    }

    @Test
    fun `skill status detail stays plain language for each reason`() {
        val initial = Sm2Scheduler.createInitial("xic", now)
        assertEquals(
            "Ready for review",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.SCHEDULED,
                mastery = initial.copy(nextReviewMillis = now),
                nowMillis = now
            )
        )
        assertEquals(
            "Overdue by 2 days",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.OVERDUE,
                mastery = initial.copy(nextReviewMillis = now - 2 * Sm2Scheduler.MILLIS_PER_DAY),
                nowMillis = now
            )
        )
        assertEquals(
            "Recall is slipping",
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.WEAK_STRENGTH,
                mastery = initial.copy(strengthPercent = 50),
                nowMillis = now
            )
        )
        assertEquals(
            "Next review in 3 days",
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
        assertFalse(
            MemoryDrillCopy.skillStatusDetail(
                reason = ConceptDueReason.NOT_DUE,
                mastery = initial.copy(nextReviewMillis = now + 3 * Sm2Scheduler.MILLIS_PER_DAY),
                nowMillis = now
            ).contains("about")
        )
    }

    @Test
    fun `skill description keeps concept summary`() {
        assertEquals(
            "Passes continuity when the tag is 1.",
            MemoryDrillCopy.skillDescription("  Passes continuity when the tag is 1.  ")
        )
    }

    @Test
    fun `completion score line uses plain question count language`() {
        assertEquals("3 of 4 questions correct", MemoryDrillCopy.scoreLine(3, 4))
        assertEquals("1 of 1 question correct", MemoryDrillCopy.scoreLine(1, 1))
        assertEquals("0 of 4 questions correct", MemoryDrillCopy.scoreLine(0, 4))
        assertFalse(MemoryDrillCopy.scoreLine(4, 4).contains("Shield", ignoreCase = true))
    }

    @Test
    fun `completion practiced and revisit lines name skills`() {
        val xic = MemoryDrillCopy.CompletionSkill(
            conceptId = "xic",
            label = "XIC — Examine If Closed",
            relatedLessonId = "lesson_xic"
        )
        val ton = MemoryDrillCopy.CompletionSkill(
            conceptId = "ton",
            label = "TON — Timer On Delay",
            relatedLessonId = null
        )
        assertEquals("Skills practiced: XIC, TON", MemoryDrillCopy.practicedLine(listOf(xic, ton)))
        assertEquals("Skill practiced: XIC", MemoryDrillCopy.practicedLine(listOf(xic)))
        assertEquals("No skills practiced this round.", MemoryDrillCopy.practicedLine(emptyList()))
        assertEquals("Revisit: XIC", MemoryDrillCopy.revisitLine(listOf(xic)))
        assertEquals("Nothing to revisit.", MemoryDrillCopy.revisitLine(emptyList()))
        assertFalse(MemoryDrillCopy.revisitLine(emptyList()).contains("streak"))
        assertFalse(MemoryDrillCopy.revisitLine(emptyList()).contains("Shield", ignoreCase = true))
    }

    @Test
    fun `completion next step prefers related lesson for missed skills`() {
        val missedWithLesson = MemoryDrillCopy.CompletionSkill(
            conceptId = "xic",
            label = "XIC — Examine If Closed",
            relatedLessonId = "node_bit_basics"
        )
        val step = MemoryDrillCopy.recommendedNextStep(listOf(missedWithLesson))
        assertEquals(MemoryDrillCopy.CompletionNextStepKind.OPEN_LESSON, step.kind)
        assertEquals("Open related lesson", step.label)
        assertEquals("node_bit_basics", step.lessonId)
        assertTrue(step.detail.contains("XIC"))
    }

    @Test
    fun `completion next step returns to pathway when all answers correct`() {
        val step = MemoryDrillCopy.recommendedNextStep(emptyList())
        assertEquals(MemoryDrillCopy.CompletionNextStepKind.RETURN_TO_PATHWAY, step.kind)
        assertEquals("Return to pathway", step.label)
        assertEquals("Continue pathway", step.detail)
        assertFalse(step.label.contains("Shield", ignoreCase = true))
    }

    @Test
    fun `completion next step falls back to drills when miss has no lesson`() {
        val missed = MemoryDrillCopy.CompletionSkill(
            conceptId = "custom",
            label = "CUSTOM — Unknown",
            relatedLessonId = null
        )
        val step = MemoryDrillCopy.recommendedNextStep(listOf(missed))
        assertEquals(MemoryDrillCopy.CompletionNextStepKind.BACK_TO_DRILLS, step.kind)
        assertEquals("Back to drills", step.label)
        assertEquals("Practice missed skills again", step.detail)
    }

    @Test
    fun `completion next step skips blank lesson ids without crashing`() {
        val blankLesson = MemoryDrillCopy.CompletionSkill(
            conceptId = "blank",
            label = "BLANK — Missing Link",
            relatedLessonId = "   "
        )
        val withLesson = MemoryDrillCopy.CompletionSkill(
            conceptId = "xic",
            label = "XIC — Examine If Closed",
            relatedLessonId = "node_bit_basics"
        )

        val blankOnly = MemoryDrillCopy.recommendedNextStep(listOf(blankLesson))
        assertEquals(MemoryDrillCopy.CompletionNextStepKind.BACK_TO_DRILLS, blankOnly.kind)
        assertEquals(null, blankOnly.lessonId)

        val prefersRealLesson = MemoryDrillCopy.recommendedNextStep(listOf(blankLesson, withLesson))
        assertEquals(MemoryDrillCopy.CompletionNextStepKind.OPEN_LESSON, prefersRealLesson.kind)
        assertEquals("node_bit_basics", prefersRealLesson.lessonId)
    }

    @Test
    fun `buildCompletionSummary aggregates score practiced revisit and next step`() {
        val skills = mapOf(
            "xic" to MemoryDrillCopy.CompletionSkill(
                conceptId = "xic",
                label = "XIC — Examine If Closed",
                relatedLessonId = "lesson_xic"
            ),
            "ton" to MemoryDrillCopy.CompletionSkill(
                conceptId = "ton",
                label = "TON — Timer On Delay",
                relatedLessonId = "lesson_ton"
            )
        )
        val summary = MemoryDrillCopy.buildCompletionSummary(
            answers = listOf(
                MemoryDrillCopy.CompletionAnswer("xic", wasCorrect = true),
                MemoryDrillCopy.CompletionAnswer("ton", wasCorrect = false),
                MemoryDrillCopy.CompletionAnswer("xic", wasCorrect = true)
            ),
            resolveSkill = { skills[it] }
        )
        assertEquals("Review complete", summary.title)
        assertFalse(summary.title.contains("Shield", ignoreCase = true))
        assertEquals("2 of 3 questions correct", summary.scoreLine)
        assertEquals(listOf("xic", "ton"), summary.practicedSkills.map { it.conceptId })
        assertEquals(listOf("ton"), summary.revisitSkills.map { it.conceptId })
        assertEquals("Skills practiced: XIC, TON", summary.practicedLine)
        assertEquals("Revisit: TON", summary.revisitLine)
        assertEquals(
            MemoryDrillCopy.CompletionNextStepKind.OPEN_LESSON,
            summary.recommendedNextStep.kind
        )
        assertEquals("lesson_ton", summary.recommendedNextStep.lessonId)
    }

    @Test
    fun `completionSkillFromCatalog resolves known concept with lesson when available`() {
        val skill = MemoryDrillCopy.completionSkillFromCatalog("xic")
        assertTrue(skill != null)
        assertEquals("xic", skill!!.conceptId)
        assertTrue(skill.label.startsWith("XIC"))
        // Lesson link is optional in catalog; when present it must be non-blank.
        skill.relatedLessonId?.let { assertTrue(it.isNotBlank()) }
    }

    @Test
    fun `intro subtitle stays short`() {
        assertEquals("Spaced recall for due skills", MemoryDrillCopy.introSubtitle())
        assertFalse(MemoryDrillCopy.introSubtitle().contains("prioritizes"))
    }
}
