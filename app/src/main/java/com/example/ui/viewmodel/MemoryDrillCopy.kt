package com.example.ui.viewmodel

import com.example.data.local.ConceptMasteryEntity
import com.example.data.repository.Sm2Scheduler

/**
 * Plain-language copy for Memory Shield / Drills intro and answer feedback.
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
