package com.example.ui.viewmodel

import com.example.data.curriculum.CurriculumCatalog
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

    /**
     * Primary intro heading stays plain-language "Quick review".
     * Overall strength belongs in [introStrengthLine], not the title.
     */
    fun introStatusTitle(armedCount: Int, shieldPercent: Int): String {
        // Parameters kept for call-site stability; title no longer varies by strength.
        return INTRO_TITLE
    }

    /**
     * Secondary line under the intro title when skills are tracked.
     * Explains the aggregate % the same way as per-skill strength.
     */
    fun introStrengthLine(armedCount: Int, shieldPercent: Int): String? {
        if (armedCount == 0) return null
        val clamped = shieldPercent.coerceIn(0, 100)
        return "Average recall strength $clamped% · higher is better"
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

    // --- Completion summary (session end) ---

    const val COMPLETION_TITLE = "Review complete"
    const val BACK_TO_DRILLS_CTA = "Back to drills"
    const val RETURN_TO_PATHWAY_CTA = "Return to pathway"
    const val OPEN_RELATED_LESSON_CTA = "Open related lesson"

    enum class CompletionNextStepKind {
        OPEN_LESSON,
        RETURN_TO_PATHWAY,
        BACK_TO_DRILLS
    }

    data class CompletionSkill(
        val conceptId: String,
        val label: String,
        val relatedLessonId: String?
    )

    data class CompletionNextStep(
        val kind: CompletionNextStepKind,
        val label: String,
        val detail: String,
        val lessonId: String? = null
    )

    data class CompletionSummary(
        val title: String,
        val scoreLine: String,
        val practicedSkills: List<CompletionSkill>,
        val practicedLine: String,
        val revisitSkills: List<CompletionSkill>,
        val revisitLine: String,
        val recommendedNextStep: CompletionNextStep
    )

    data class CompletionAnswer(
        val conceptId: String,
        val wasCorrect: Boolean
    )

    fun scoreLine(correctCount: Int, totalCount: Int): String {
        val safeTotal = totalCount.coerceAtLeast(0)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        return if (safeTotal == 1) {
            "$safeCorrect of 1 question correct"
        } else {
            "$safeCorrect of $safeTotal questions correct"
        }
    }

    fun practicedLine(skills: List<CompletionSkill>): String {
        if (skills.isEmpty()) return "No skills practiced this round."
        val names = skills.joinToString(", ") { it.label.substringBefore(" —").ifBlank { it.label } }
        return if (skills.size == 1) {
            "Skill practiced: $names"
        } else {
            "Skills practiced: $names"
        }
    }

    fun revisitLine(skills: List<CompletionSkill>): String {
        if (skills.isEmpty()) return "Nothing to revisit — keep this streak going."
        val names = skills.joinToString(", ") { it.label.substringBefore(" —").ifBlank { it.label } }
        return if (skills.size == 1) {
            "Revisit: $names"
        } else {
            "Revisit: $names"
        }
    }

    /**
     * Builds end-of-session summary from answered questions.
     * Does not change SM-2 scheduling — presentation only.
     * Next-step kinds are limited to actions the Memory Shield screen can navigate:
     * open a related lesson, return to pathway, or close back to drills.
     */
    fun buildCompletionSummary(
        answers: List<CompletionAnswer>,
        resolveSkill: (conceptId: String) -> CompletionSkill?
    ): CompletionSummary {
        val correctCount = answers.count { it.wasCorrect }
        val totalCount = answers.size

        val practicedIds = answers.map { it.conceptId }.distinct()
        val practicedSkills = practicedIds.mapNotNull(resolveSkill)

        val missedIds = answers
            .filter { !it.wasCorrect }
            .map { it.conceptId }
            .distinct()
        val revisitSkills = missedIds.mapNotNull(resolveSkill)

        val recommended = recommendedNextStep(revisitSkills)

        return CompletionSummary(
            title = COMPLETION_TITLE,
            scoreLine = scoreLine(correctCount, totalCount),
            practicedSkills = practicedSkills,
            practicedLine = practicedLine(practicedSkills),
            revisitSkills = revisitSkills,
            revisitLine = revisitLine(revisitSkills),
            recommendedNextStep = recommended
        )
    }

    fun recommendedNextStep(revisitSkills: List<CompletionSkill>): CompletionNextStep {
        val lessonTarget = revisitSkills.firstOrNull { !it.relatedLessonId.isNullOrBlank() }
        if (lessonTarget != null) {
            val lessonId = lessonTarget.relatedLessonId!!
            return CompletionNextStep(
                kind = CompletionNextStepKind.OPEN_LESSON,
                label = OPEN_RELATED_LESSON_CTA,
                detail = "Review ${lessonTarget.label.substringBefore(" —").ifBlank { lessonTarget.label }} in its lesson",
                lessonId = lessonId
            )
        }
        if (revisitSkills.isNotEmpty()) {
            return CompletionNextStep(
                kind = CompletionNextStepKind.BACK_TO_DRILLS,
                label = BACK_TO_DRILLS_CTA,
                detail = "Practice the missed skills again when you're ready"
            )
        }
        return CompletionNextStep(
            kind = CompletionNextStepKind.RETURN_TO_PATHWAY,
            label = RETURN_TO_PATHWAY_CTA,
            detail = "Continue your learning pathway"
        )
    }

    fun completionSkillFromCatalog(conceptId: String): CompletionSkill? {
        val concept = CurriculumCatalog.findConcept(conceptId) ?: return null
        return CompletionSkill(
            conceptId = concept.id,
            label = skillLabel(concept.mnemonic, concept.fullName),
            relatedLessonId = CurriculumCatalog.findLessonForConcept(concept.id)?.id
        )
    }
}
