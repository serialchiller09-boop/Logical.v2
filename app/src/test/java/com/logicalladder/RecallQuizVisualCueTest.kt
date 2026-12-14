package com.logicalladder

import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.RecallQuizStep
import com.logicalladder.ui.components.visualCueForRecallQuiz
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallQuizVisualCueTest {

    @Test
    fun `every catalog quiz resolves a non-blank visual cue`() {
        val quizzes = CurriculumCatalog.allQuizzes
        assertTrue(quizzes.isNotEmpty())
        quizzes.forEach { quiz ->
            val cue = visualCueForRecallQuiz(quiz)
            assertFalse("blank cue for ${quiz.id}", cue.isBlank())
        }
    }

    @Test
    fun `ladder snippet wins over concept symbol`() {
        val quiz = RecallQuizStep(
            id = "visual_cue_test",
            title = "Cue",
            question = "What happens?",
            ladderSnippet = "──] [ Test ──( ) Out──",
            options = listOf("A", "B"),
            correctIndex = 0,
            explanation = "Because.",
            conceptId = "ote"
        )
        assertTrue(visualCueForRecallQuiz(quiz).contains("Test"))
    }
}
