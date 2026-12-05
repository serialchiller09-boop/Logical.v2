package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.ConceptCategory
import com.example.data.curriculum.ConceptReference
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.curriculum.Pathway
import com.example.data.curriculum.RecallQuizStep
import com.example.data.local.ChallengeProgressEntity
import com.example.data.local.ConceptMasteryEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.NodeProgressEntity
import com.example.data.local.UserStatsEntity
import com.example.data.repository.ProgressRepository
import com.example.data.repository.SandboxProgramRepository
import com.example.data.repository.Sm2Scheduler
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
    val isDue: Boolean
)

data class MemorySessionState(
    val isActive: Boolean = false,
    val questions: List<RecallQuizStep> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val isSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val isCompleted: Boolean = false
)

data class MainUiState(
    val pathways: List<Pathway> = CurriculumCatalog.pathways,
    val nodeProgress: Map<String, NodeProgressEntity> = emptyMap(),
    val challengeProgress: Map<String, ChallengeProgressEntity> = emptyMap(),
    val examAttempts: List<ExamAttemptEntity> = emptyList(),
    val userStats: UserStatsEntity = UserStatsEntity(),
    val armedConcepts: List<MemoryShieldConceptItem> = emptyList(),
    val dueConceptsCount: Int = 0,
    val overallShieldPercent: Int = 100,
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
            val effStrength = Sm2Scheduler.effectiveStrength(entity, now)
            MemoryShieldConceptItem(
                reference = ref,
                mastery = entity,
                effectiveStrength = effStrength,
                isDue = now >= entity.nextReviewMillis || effStrength < 80
            )
        }
        val dueCount = armed.count { it.isDue }
        val avgStrength = if (armed.isEmpty()) 100 else armed.map { it.effectiveStrength }.average().toInt()

        MainUiState(
            pathways = CurriculumCatalog.pathways,
            nodeProgress = progressMap,
            challengeProgress = challengeMap,
            examAttempts = examAttempts,
            userStats = stats,
            armedConcepts = armed,
            dueConceptsCount = dueCount,
            overallShieldPercent = avgStrength,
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
            .sortedBy { it.effectiveStrength }
            .map { it.reference.id }

        val pool = if (prioritizedConceptIds.isEmpty()) {
            CurriculumCatalog.allQuizzes.take(4)
        } else {
            val matching = CurriculumCatalog.allQuizzes
                .filter { it.conceptId in prioritizedConceptIds }
                .sortedBy { quiz -> prioritizedConceptIds.indexOf(quiz.conceptId) }
            (matching + CurriculumCatalog.allQuizzes).distinctBy { it.id }.take(4)
        }

        memorySession.value = MemorySessionState(
            isActive = true,
            questions = pool,
            currentIndex = 0
        )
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
        memorySession.update {
            it.copy(
                isSubmitted = true,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount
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
                    isSubmitted = false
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
