package com.logicalladder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.logicalladder.data.curriculum.ConceptCategory
import com.logicalladder.data.curriculum.ConceptReference
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.Pathway
import com.logicalladder.data.curriculum.RecallQuizStep
import com.logicalladder.data.local.ChallengeProgressEntity
import com.logicalladder.data.local.ConceptMasteryEntity
import com.logicalladder.data.local.ExamAttemptEntity
import com.logicalladder.data.local.NodeProgressEntity
import com.logicalladder.data.local.UserStatsEntity
import com.logicalladder.data.repository.ConceptDueReason
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.data.repository.SandboxProgramRepository
import com.logicalladder.data.repository.Sm2Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemoryShieldConceptItem(
    val reference: ConceptReference,
    val mastery: ConceptMasteryEntity,
    val effectiveStrength: Int,
    val isDue: Boolean,
    val dueReason: ConceptDueReason,
    val dueSummary: String,
    val relatedLessonId: String?
)

data class ProgressNextAction(
    val title: String,
    val detail: String,
    val kind: ProgressNextActionKind,
    val targetId: String? = null
)

enum class ProgressNextActionKind {
    MEMORY_DRILL,
    LESSON,
    TROUBLESHOOTING,
    CERTIFICATION
}

data class MemorySessionState(
    val isActive: Boolean = false,
    val questions: List<RecallQuizStep> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val isSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val isCompleted: Boolean = false,
    /** Set after Check answer; cleared when moving to the next question. */
    val lastWasCorrect: Boolean? = null,
    val lastSchedulingLine: String? = null,
    /** One entry per answered question, in session order. Used for completion summary. */
    val answerResults: List<MemoryDrillCopy.CompletionAnswer> = emptyList()
)

data class MainUiState(
    val pathways: List<Pathway> = CurriculumCatalog.pathways,
    val nodeProgress: Map<String, NodeProgressEntity> = emptyMap(),
    val challengeProgress: Map<String, ChallengeProgressEntity> = emptyMap(),
    val examAttempts: List<ExamAttemptEntity> = emptyList(),
    val userStats: UserStatsEntity = UserStatsEntity(),
    val armedConcepts: List<MemoryShieldConceptItem> = emptyList(),
    val dueConcepts: List<MemoryShieldConceptItem> = emptyList(),
    val dueConceptsCount: Int = 0,
    val overallShieldPercent: Int = 100,
    val nextPracticeActions: List<ProgressNextAction> = emptyList(),
    val selectedCategory: ConceptCategory? = null,
    val memorySession: MemorySessionState = MemorySessionState()
)

class MainViewModel(
    private val repository: ProgressRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<ConceptCategory?>(null)
    private val memorySession = MutableStateFlow(MemorySessionState())

    private val coreDataFlow = combine(
        repository.nodeProgressMap,
        repository.conceptMasteryList,
        repository.userStats,
        repository.challengeProgressMap
    ) { progressMap, masteryList, stats, challengeMap ->
        Triple(progressMap, masteryList, stats to challengeMap)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreDataFlow,
        repository.examAttempts,
        selectedCategory,
        memorySession
    ) { core, examAttempts, category, session ->
        val progressMap = core.first
        val masteryList = core.second
        val (stats, challengeMap) = core.third
        val now = System.currentTimeMillis()
        val armed = masteryList.mapNotNull { entity ->
            val ref = CurriculumCatalog.findConcept(entity.conceptId) ?: return@mapNotNull null
            val due = Sm2Scheduler.evaluateDue(entity, now)
            MemoryShieldConceptItem(
                reference = ref,
                mastery = entity,
                effectiveStrength = due.effectiveStrength,
                isDue = due.isDue,
                dueReason = due.reason,
                dueSummary = due.summary,
                relatedLessonId = CurriculumCatalog.findLessonForConcept(ref.id)?.id
            )
        }.sortedWith(
            compareByDescending<MemoryShieldConceptItem> { it.isDue }
                .thenBy { it.effectiveStrength }
                .thenBy { it.mastery.nextReviewMillis }
        )
        val dueConcepts = armed.filter { it.isDue }
        val dueCount = dueConcepts.size
        val avgStrength = if (armed.isEmpty()) 100 else armed.map { it.effectiveStrength }.average().toInt()
        val nextActions = buildNextPracticeActions(
            dueConcepts = dueConcepts,
            progressMap = progressMap,
            challengeMap = challengeMap,
            examAttempts = examAttempts
        )

        MainUiState(
            pathways = CurriculumCatalog.pathways,
            nodeProgress = progressMap,
            challengeProgress = challengeMap,
            examAttempts = examAttempts,
            userStats = stats,
            armedConcepts = armed,
            dueConcepts = dueConcepts,
            dueConceptsCount = dueCount,
            overallShieldPercent = avgStrength,
            nextPracticeActions = nextActions,
            selectedCategory = category,
            memorySession = session
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun selectBankCategory(category: ConceptCategory?) {
        selectedCategory.value = category
    }

    fun startMemoryShieldSession() {
        val armed = uiState.value.armedConcepts
        val prioritizedConceptIds = armed
            .sortedWith(
                compareByDescending<MemoryShieldConceptItem> { it.isDue }
                    .thenBy { it.effectiveStrength }
            )
            .map { it.reference.id }

        val pool = if (prioritizedConceptIds.isEmpty()) {
            CurriculumCatalog.allQuizzes.take(MemoryDrillCopy.SESSION_QUESTION_COUNT)
        } else {
            val matching = CurriculumCatalog.allQuizzes
                .filter { it.conceptId in prioritizedConceptIds }
                .sortedBy { quiz -> prioritizedConceptIds.indexOf(quiz.conceptId) }
            (matching + CurriculumCatalog.allQuizzes)
                .distinctBy { it.id }
                .take(MemoryDrillCopy.SESSION_QUESTION_COUNT)
        }

        memorySession.value = MemorySessionState(
            isActive = true,
            questions = pool,
            currentIndex = 0
        )
    }

    companion object {
        internal fun buildNextPracticeActions(
            dueConcepts: List<MemoryShieldConceptItem>,
            progressMap: Map<String, NodeProgressEntity>,
            challengeMap: Map<String, ChallengeProgressEntity>,
            examAttempts: List<ExamAttemptEntity>
        ): List<ProgressNextAction> {
            val actions = mutableListOf<ProgressNextAction>()

            if (dueConcepts.isNotEmpty()) {
                val top = dueConcepts.first()
                actions += ProgressNextAction(
                    title = "Recharge ${top.reference.mnemonic}",
                    detail = top.dueSummary,
                    kind = ProgressNextActionKind.MEMORY_DRILL,
                    targetId = top.reference.id
                )
                top.relatedLessonId?.let { lessonId ->
                    val lesson = CurriculumCatalog.findNode(lessonId)
                    if (lesson != null) {
                        actions += ProgressNextAction(
                            title = "Revisit ${lesson.title}",
                            detail = "Lesson linked to ${top.reference.mnemonic}",
                            kind = ProgressNextActionKind.LESSON,
                            targetId = lesson.id
                        )
                    }
                }
            }

            val nextLesson = CurriculumCatalog.allNodes.firstOrNull { node ->
                val progress = progressMap[node.id]
                val unlocked = progress?.isUnlocked == true ||
                    (node.id == CurriculumCatalog.allNodes.firstOrNull()?.id)
                unlocked && progress?.isCompleted != true
            }
            if (nextLesson != null && actions.none { it.kind == ProgressNextActionKind.LESSON && it.targetId == nextLesson.id }) {
                actions += ProgressNextAction(
                    title = "Continue ${nextLesson.title}",
                    detail = "Next unlocked mission",
                    kind = ProgressNextActionKind.LESSON,
                    targetId = nextLesson.id
                )
            }

            val unsolvedChallenge = com.logicalladder.data.curriculum.TroubleshootingCatalog.challenges
                .firstOrNull { challengeMap[it.id]?.isSolved != true }
            if (unsolvedChallenge != null && actions.size < 3) {
                actions += ProgressNextAction(
                    title = "Troubleshoot ${unsolvedChallenge.title}",
                    detail = unsolvedChallenge.category,
                    kind = ProgressNextActionKind.TROUBLESHOOTING,
                    targetId = unsolvedChallenge.id
                )
            }

            val passedExamIds = examAttempts.filter { it.passed }.map { it.examId }.toSet()
            val nextExam = com.logicalladder.data.curriculum.CertificationCatalog.exams
                .firstOrNull { it.id !in passedExamIds }
            if (nextExam != null && actions.size < 3) {
                actions += ProgressNextAction(
                    title = "Sit ${nextExam.title}",
                    detail = "Timed certification • ${nextExam.tierLabel}",
                    kind = ProgressNextActionKind.CERTIFICATION,
                    targetId = nextExam.id
                )
            }

            return actions.take(3)
        }
    }

    fun selectMemoryOption(index: Int) {
        memorySession.update { state ->
            if (state.isSubmitted) state else state.copy(selectedOption = index)
        }
    }

    fun submitMemoryAnswer() {
        val state = memorySession.value
        val question = state.questions.getOrNull(state.currentIndex) ?: return
        val selected = state.selectedOption ?: return
        if (state.isSubmitted) return

        val isCorrect = selected == question.correctIndex
        val previousMastery = uiState.value.armedConcepts
            .firstOrNull { it.reference.id == question.conceptId }
            ?.mastery
        val now = System.currentTimeMillis()
        val schedulingLine = MemoryDrillCopy.schedulingLineAfterReview(
            previous = previousMastery,
            conceptId = question.conceptId,
            wasCorrect = isCorrect,
            nowMillis = now
        )

        memorySession.update {
            it.copy(
                isSubmitted = true,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                lastWasCorrect = isCorrect,
                lastSchedulingLine = schedulingLine,
                answerResults = it.answerResults + MemoryDrillCopy.CompletionAnswer(
                    conceptId = question.conceptId,
                    wasCorrect = isCorrect
                )
            )
        }

        viewModelScope.launch {
            repository.recordMemoryShieldReview(
                conceptId = question.conceptId,
                wasCorrect = isCorrect
            )
        }
    }

    fun nextMemoryQuestion() {
        memorySession.update { state ->
            if (state.currentIndex + 1 >= state.questions.size) {
                state.copy(isCompleted = true)
            } else {
                state.copy(
                    currentIndex = state.currentIndex + 1,
                    selectedOption = null,
                    isSubmitted = false,
                    lastWasCorrect = null,
                    lastSchedulingLine = null
                )
            }
        }
    }

    fun closeMemorySession() {
        memorySession.value = MemorySessionState()
    }
}

class LogicalViewModelFactory(
    private val repository: ProgressRepository,
    private val sandboxRepository: SandboxProgramRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(repository) as T
            modelClass.isAssignableFrom(LessonViewModel::class.java) -> LessonViewModel(repository) as T
            modelClass.isAssignableFrom(SandboxViewModel::class.java) -> SandboxViewModel(sandboxRepository, repository) as T
            modelClass.isAssignableFrom(TroubleshootingViewModel::class.java) -> TroubleshootingViewModel(repository) as T
            modelClass.isAssignableFrom(CertificationViewModel::class.java) -> CertificationViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
