package com.example.ui.viewmodel

import com.example.data.local.ConceptMasteryEntity
import com.example.data.repository.ConceptDueReason
import com.example.data.repository.Sm2Scheduler

/**
 * Plain-language copy for Memory Shield / Drills intro, skill list, and answer feedback.
 * Duration wording is an estimate only — sessions are question-count based, not timed.
 */
object MemoryDrillCopy {

    const val SESSION_QUESTION_COUNT = 4
    const val START_REVIEW_CTA = "Start review"
    const val CHECK_ANSWER_CTA = "Check answer"
    const val NEXT_QUESTION_CTA = "Next question"
    const val FINISH_CTA = "Finish"
    const val INTRO_TITLE = "Quick review"
    const val SCREEN_TITLE = "Memory Shield"
    const val PROMPT_HINT = "Select the best answer, then check."
    const val SKILLS_SECTION_TITLE = "Skills you're reviewing"
    const val STATUS_DUE = "Due"
    const val STATUS_NEEDS_PRACTICE = "Needs practice"
    const val STATUS_STRONG = "Strong"

    enum class SkillReviewStatus {
        DUE,
        NEEDS_PRACTICE,
        STRONG
    }

    fun durationEstimate(questionCount: Int = SESSION_QUESTION_COUNT): String {
        val countLabel = if (questionCount == 1) "1 question" else "$questionCount questions"
        return "$countLabel · about 1 minute"
    }

    fun introSubtitle(): String =
        "Spaced recall that prioritizes due skills"

    fun introStatusTitle(armedCount: Int, shieldPercent: Int): String {
        return if (armedCount == 0) {
            INTRO_TITLE
        } else {
            "$shieldPercent% Shield Integrity"
        }
    }

    fun introBody(dueCount: Int, armedCount: Int): String {
        val duration = durationEstimate()
        return when {
            armedCount == 0 ->
                "A short spaced-recall set covering core PLC skills. Due skills come first when you have them. $duration."
            dueCount > 0 ->
                "Practice the skills that need attention first. $dueCount due · $duration."
            else ->
                "All tracked skills look strong — a quick boost keeps them sharp. $duration."
        }
    }

    fun questionProgressLabel(currentIndex: Int, total: Int): String {
        val safeTotal = total.coerceAtLeast(1)
        val number = (currentIndex + 1).coerceIn(1, safeTotal)
        return "Quick review · Question $number of $safeTotal"
    }

    fun skillLabel(mnemonic: String, fullName: String): String = "$mnemonic — $fullName"

    fun skillsSectionHeading(count: Int): String = "$SKILLS_SECTION_TITLE ($count)"

    /**
     * Maps SM-2 due reason to learner-facing status without changing scheduling.
     * Calendar due → Due; weak recall → Needs practice; otherwise Strong.
     */
    fun skillReviewStatus(reason: ConceptDueReason): SkillReviewStatus = when (reason) {
        ConceptDueReason.OVERDUE,
        ConceptDueReason.SCHEDULED -> SkillReviewStatus.DUE
        ConceptDueReason.WEAK_STRENGTH -> SkillReviewStatus.NEEDS_PRACTICE
        ConceptDueReason.NOT_DUE -> SkillReviewStatus.STRONG
    }

    fun skillStatusLabel(status: SkillReviewStatus): String = when (status) {
        SkillReviewStatus.DUE -> STATUS_DUE
        SkillReviewStatus.NEEDS_PRACTICE -> STATUS_NEEDS_PRACTICE
        SkillReviewStatus.STRONG -> STATUS_STRONG
    }

    fun skillStatusLabel(reason: ConceptDueReason): String =
        skillStatusLabel(skillReviewStatus(reason))

    /** Plain description of what the instruction / skill does. */
    fun skillDescription(summary: String): String = summary.trim()

    /**
     * Strength percent as recall confidence. Higher is better.
     * Progress bars are omitted in the list — status + this line carry the decision.
     */
    fun skillStrengthLine(percent: Int): String {
        val clamped = percent.coerceIn(0, 100)
        return "Recall strength $clamped% · higher is better"
    }

    /**
     * Secondary detail under the status chip. Keeps timing context without shield jargon.
     */
    fun skillStatusDetail(
        reason: ConceptDueReason,
        mastery: ConceptMasteryEntity,
        nowMillis: Long
    ): String {
        val overdueDays = if (nowMillis > mastery.nextReviewMillis) {
            ((nowMillis - mastery.nextReviewMillis) / Sm2Scheduler.MILLIS_PER_DAY)
                .toInt()
                .coerceAtLeast(0)
        } else {
            0
        }
        return when (reason) {
            ConceptDueReason.OVERDUE -> {
                val dayLabel = if (overdueDays == 1) "1 day" else "$overdueDays days"
                "Overdue by $dayLabel — review soon"
            }
            ConceptDueReason.SCHEDULED -> "Ready for review now"
            ConceptDueReason.WEAK_STRENGTH -> "Recall is slipping — practice helps"
            ConceptDueReason.NOT_DUE -> {
                val hoursLeft = ((mastery.nextReviewMillis - nowMillis) / 3_600_000L)
                    .coerceAtLeast(0)
                if (hoursLeft < 24) {
                    "Next review in about ${hoursLeft}h"
                } else {
                    val daysLeft = (hoursLeft / 24).coerceAtLeast(1L)
                    val dayLabel = if (daysLeft == 1L) "1 day" else "$daysLeft days"
                    "Next review in about $dayLabel"
                }
            }
        }
    }

    fun feedbackHeading(wasCorrect: Boolean): String =
        if (wasCorrect) "Correct" else "Not quite"

    fun correctAnswerLine(optionText: String): String = "Correct answer: $optionText"

    /**
     * Scheduling line mirrors real SM-2 behavior after a review.
     * Incorrect answers that fall below the weak-strength threshold become due immediately.
     */
    fun schedulingLineAfterReview(
        previous: ConceptMasteryEntity?,
        conceptId: String,
        wasCorrect: Boolean,
        nowMillis: Long
    ): String {
        val updated = Sm2Scheduler.recordReview(
            existing = previous,
            conceptId = conceptId,
            wasCorrect = wasCorrect,
            nowMillis = nowMillis
        )
        val due = Sm2Scheduler.evaluateDue(updated, nowMillis)
        return when {
            due.isDue -> "We'll prioritize this skill again soon."
            updated.intervalDays <= 1 -> "Next review in about 1 day."
            else -> "Next review in about ${updated.intervalDays} days."
        }
    }
}
