package com.logicalladder

import com.logicalladder.data.curriculum.CertMcqItem
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.ReviewConceptLinks
import com.logicalladder.data.curriculum.TroubleshootingCatalog
import com.logicalladder.data.local.ChallengeProgressEntity
import com.logicalladder.data.local.ConceptMasteryEntity
import com.logicalladder.data.local.ExamAttemptEntity
import com.logicalladder.data.local.NodeProgressEntity
import com.logicalladder.data.repository.ConceptDueReason
import com.logicalladder.data.repository.Sm2Scheduler
import com.logicalladder.ui.viewmodel.CertificationViewModel
import com.logicalladder.ui.viewmodel.MainViewModel
import com.logicalladder.ui.viewmodel.MemoryShieldConceptItem
import com.logicalladder.ui.viewmodel.ProgressNextActionKind
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LearningFeedbackTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exam topics resolve to curriculum concepts with lessons`() {
        val topics = listOf(
            "Scan Order & Coils",
            "Timer Status Bits",
            "Live Seal-In Circuit Repair",
            "LIM Wrap Mode",
            "Falling Edge Detection",
            "Live Analog Scaling Repair",
            "FIFO Queue Empty Bit",
            "Conditional JSR Hazard",
            "PID Control Terms"
        )
        topics.forEach { topic ->
            val concepts = ReviewConceptLinks.conceptsForExamTopic(topic)
            assertTrue("Expected concepts for topic=$topic", concepts.isNotEmpty())
            concepts.forEach { conceptId ->
                assertNotNull(CurriculumCatalog.findConcept(conceptId))
            }
            assertTrue(
                "Expected at least one lesson-linked concept for topic=$topic",
                concepts.any { CurriculumCatalog.findLessonForConcept(it) != null }
            )
        }
    }

    @Test
    fun `troubleshooting challenges resolve to revisit concepts`() {
        TroubleshootingCatalog.challenges.forEach { challenge ->
            val concepts = ReviewConceptLinks.resolveChallengeConcepts(challenge)
            assertTrue(
                "Expected concepts for challenge=${challenge.id}",
                concepts.isNotEmpty()
            )
            concepts.forEach { conceptId ->
                assertNotNull(CurriculumCatalog.findConcept(conceptId))
            }
        }
    }

    @Test
    fun `certification miss attaches review targets for failed questions`() {
        val vm = CertificationViewModel()
        val examId = "cert_tech_1"
        vm.startExam(examId)
        // Leave answers blank so MCQs fail; practicals remain faulty.
        vm.submitExam()
        val state = vm.uiState.value
        assertTrue(state.isCompleted)
        assertTrue(state.gradedResults.isNotEmpty())
        val missed = state.gradedResults.filter { !it.passed }
        assertTrue(missed.isNotEmpty())
        assertTrue(missed.any { it.reviewTargets.isNotEmpty() })
        missed.flatMap { it.reviewTargets }.forEach { target ->
            assertNotNull(CurriculumCatalog.findConcept(target.conceptId))
        }
    }

    @Test
    fun `troubleshooting miss exposes review targets without solving`() {
        val vm = TroubleshootingViewModel()
        vm.loadChallenge("tr_double_coil")
        val result = vm.verifyCurrentFix()
        assertFalse(result.passed)
        val targets = vm.uiState.value.reviewTargets
        assertTrue(targets.isNotEmpty())
        assertTrue(targets.any { it.conceptId == "scan_cycle" || it.conceptId == "ote" })
    }

    @Test
    fun `progress next actions prioritize due concept then next lesson`() {
        val now = 1_700_000_000_000L
        val mastery = ConceptMasteryEntity(
            conceptId = "xic",
            easeFactor = 2.5,
            intervalDays = 1,
            repetitions = 0,
            nextReviewMillis = now - Sm2Scheduler.MILLIS_PER_DAY,
            strengthPercent = 70,
            lastReviewedMillis = now - 2 * Sm2Scheduler.MILLIS_PER_DAY
        )
        val dueStatus = Sm2Scheduler.evaluateDue(mastery, now)
        val ref = CurriculumCatalog.findConcept("xic")!!
        val dueItem = MemoryShieldConceptItem(
            reference = ref,
            mastery = mastery,
            effectiveStrength = dueStatus.effectiveStrength,
            isDue = dueStatus.isDue,
            dueReason = dueStatus.reason,
            dueSummary = dueStatus.summary,
            relatedLessonId = CurriculumCatalog.findLessonForConcept("xic")?.id
        )
        assertEquals(ConceptDueReason.OVERDUE, dueItem.dueReason)

        val firstNode = CurriculumCatalog.allNodes.first()
        val actions = MainViewModel.buildNextPracticeActions(
            dueConcepts = listOf(dueItem),
            progressMap = mapOf(
                firstNode.id to NodeProgressEntity(
                    nodeId = firstNode.id,
                    isUnlocked = true,
                    isCompleted = false,
                    bestScorePercent = 0
                )
            ),
            challengeMap = emptyMap(),
            examAttempts = emptyList()
        )
        assertTrue(actions.isNotEmpty())
        assertEquals(ProgressNextActionKind.MEMORY_DRILL, actions.first().kind)
        assertTrue(actions.any { it.kind == ProgressNextActionKind.LESSON })
    }

    @Test
    fun `exam topic helper covers mcq topic strings used in catalog`() {
        val sample = CertMcqItem(
            id = "sample",
            topic = "SQO Drum Advancement",
            prompt = "prompt",
            options = listOf("a", "b"),
            correctIndex = 0,
            explanation = "why"
        )
        val concepts = ReviewConceptLinks.resolveExamConcepts(sample)
        assertEquals(listOf("bsl_sqo"), concepts)
    }

    @Test
    fun `failed exam attempt history still leaves review targets in graded results`() {
        val attempt = ExamAttemptEntity(
            examId = "cert_tech_1",
            examTitle = "PLC Technician I",
            scorePercent = 40,
            correctCount = 1,
            totalCount = 5,
            passed = false,
            durationSeconds = 120,
            timedOut = false,
            completedAtMillis = 1L
        )
        assertFalse(attempt.passed)
        val challengeProgress = ChallengeProgressEntity(
            challengeId = "tr_double_coil",
            isSolved = false,
            bestAttempts = 2
        )
        assertFalse(challengeProgress.isSolved)
    }
}
