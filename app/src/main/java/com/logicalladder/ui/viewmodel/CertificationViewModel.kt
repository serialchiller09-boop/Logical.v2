package com.logicalladder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicalladder.data.curriculum.CertMcqItem
import com.logicalladder.data.curriculum.CertPracticalItem
import com.logicalladder.data.curriculum.CertificationCatalog
import com.logicalladder.data.curriculum.CertificationExamSpec
import com.logicalladder.data.curriculum.CertificationQuestionItem
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.ReviewConceptLinks
import com.logicalladder.data.local.ExamAttemptEntity
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.OutputInstruction
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.ScanTicker
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CertReviewTarget(
    val conceptId: String,
    val mnemonic: String,
    val fullName: String,
    val lessonId: String?,
    val lessonTitle: String?
)

data class CertGradedQuestionResult(
    val question: CertificationQuestionItem,
    val passed: Boolean,
    val candidateSummary: String,
    val reviewTargets: List<CertReviewTarget> = emptyList()
)

data class CertificationUiState(
    val exams: List<CertificationExamSpec> = CertificationCatalog.exams,
    val activeExam: CertificationExamSpec? = null,
    val currentQuestionIndex: Int = 0,
    val mcqAnswers: Map<String, Int> = emptyMap(),
    val practicalPrograms: Map<String, LadderProgram> = emptyMap(),
    val inputStates: Map<String, Boolean> = emptyMap(),
    val analogValues: Map<String, Int> = emptyMap(),
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val timedOut: Boolean = false,
    val scorePercent: Int = 0,
    val correctCount: Int = 0,
    val passed: Boolean = false,
    val gradedResults: List<CertGradedQuestionResult> = emptyList(),
    val attemptHistory: List<ExamAttemptEntity> = emptyList()
)

class CertificationViewModel(
    private val progressRepository: ProgressRepository? = null,
    private val clockNanos: () -> Long = System::nanoTime
) : ViewModel() {

    private val _uiState = MutableStateFlow(CertificationUiState())
    val uiState: StateFlow<CertificationUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var scanJob: Job? = null
    private var activeEngine: PlcScanEngine? = null
    private val pulses = MomentaryPulseGate(viewModelScope)
    private var examInForeground = true
    private var clockStartedAtNanos = 0L
    private var clockStartedRemaining = 0

    init {
        progressRepository?.let { repo ->
            viewModelScope.launch {
                repo.examAttempts.collect { history ->
                    _uiState.update { it.copy(attemptHistory = history) }
                }
            }
        }
    }

    fun startExam(examId: String) {
        val exam = CertificationCatalog.findExam(examId) ?: return
        stopAllLoops()
        val initialPrograms = exam.questions
            .filterIsInstance<CertPracticalItem>()
            .associate { it.id to it.faultyProgram }

        _uiState.update { state ->
            state.copy(
                activeExam = exam,
                currentQuestionIndex = 0,
                mcqAnswers = emptyMap(),
                practicalPrograms = initialPrograms,
                inputStates = emptyMap(),
                analogValues = emptyMap(),
                plcSnapshot = PlcSnapshot(),
                remainingSeconds = exam.timeLimitSeconds,
                isRunning = true,
                isCompleted = false,
                timedOut = false,
                scorePercent = 0,
                correctCount = 0,
                passed = false,
                gradedResults = emptyList()
            )
        }
        setupEngineForCurrentQuestion()
        startCountdownTimer()
    }

    fun exitToHub() {
        stopAllLoops()
        _uiState.update { state ->
            state.copy(
                activeExam = null,
                isRunning = false,
                isCompleted = false,
                timedOut = false,
                gradedResults = emptyList()
            )
        }
    }

    fun goToQuestion(index: Int) {
        val exam = _uiState.value.activeExam ?: return
        if (_uiState.value.isCompleted) return
        val clamped = index.coerceIn(0, (exam.questions.size - 1).coerceAtLeast(0))
        _uiState.update { it.copy(currentQuestionIndex = clamped) }
        setupEngineForCurrentQuestion()
    }

    fun nextQuestion() {
        goToQuestion(_uiState.value.currentQuestionIndex + 1)
    }

    fun previousQuestion() {
        goToQuestion(_uiState.value.currentQuestionIndex - 1)
    }

    fun selectMcqOption(questionId: String, optionIndex: Int) {
        if (_uiState.value.isCompleted) return
        _uiState.update { state ->
            state.copy(mcqAnswers = state.mcqAnswers + (questionId to optionIndex))
        }
    }

    fun setPracticalIo(tag: String, value: Boolean) {
        pulses.cancel(tag)
        _uiState.update { it.copy(inputStates = it.inputStates + (tag to value)) }
        activeEngine?.setInputTag(tag, value)
    }

    fun pulsePracticalIo(tag: String, activeValue: Boolean) {
        pulses.pulse(
            tag = tag,
            holdMillis = 200L,
            press = { setPracticalIo(tag, activeValue) },
            release = { setPracticalIo(tag, !activeValue) }
        )
    }

    fun setPracticalAnalog(tag: String, percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _uiState.update { it.copy(analogValues = it.analogValues + (tag to clamped)) }
        activeEngine?.setAnalogTag(tag, clamped)
    }

    fun resetPracticalProgram(questionId: String) {
        val exam = _uiState.value.activeExam ?: return
        val item = exam.questions.filterIsInstance<CertPracticalItem>().firstOrNull { it.id == questionId } ?: return
        _uiState.update { state ->
            state.copy(practicalPrograms = state.practicalPrograms + (questionId to item.faultyProgram))
        }
        setupEngineForCurrentQuestion()
    }

    fun flipPracticalContactPolarity(questionId: String, rungIndex: Int, nodeId: String) {
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(inputs = mapInputs(rung.inputs) { node ->
                    when (node) {
                        is XicNode -> if (node.id == nodeId) XioNode(node.id, node.tag, node.label) else node
                        is XioNode -> if (node.id == nodeId) XicNode(node.id, node.tag, node.label) else node
                        else -> node
                    }
                })
            })
        }
    }

    fun updatePracticalInputTag(questionId: String, rungIndex: Int, nodeId: String, newTag: String) {
        val clean = newTag.trim()
        if (clean.isEmpty()) return
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(inputs = mapInputs(rung.inputs) { node ->
                    if (node.id != nodeId) node
                    else when (node) {
                        is XicNode -> node.copy(tag = clean, label = clean)
                        is XioNode -> node.copy(tag = clean, label = clean)
                        is GrtNode -> node.copy(tag = clean)
                        is LesNode -> node.copy(tag = clean)
                        is EquNode -> node.copy(tag = clean)
                        is LimNode -> node.copy(tag = clean)
                        is OsrNode -> node.copy(outputBitTag = clean)
                        is OsfNode -> node.copy(outputBitTag = clean)
                        is OnsNode -> node.copy(tag = clean)
                        is ParallelBranchNode, is OutputInstruction -> node
                    }
                })
            })
        }
    }

    fun updatePracticalCompareValue(
        questionId: String,
        rungIndex: Int,
        nodeId: String,
        value: Int,
        highLimit: Int? = null
    ) {
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(inputs = mapInputs(rung.inputs) { node ->
                    if (node.id != nodeId) node
                    else when (node) {
                        is GrtNode -> node.copy(threshold = value)
                        is LesNode -> node.copy(threshold = value)
                        is EquNode -> node.copy(compareValue = value)
                        is LimNode -> node.copy(lowLimit = value, highLimit = highLimit ?: node.highLimit)
                        else -> node
                    }
                })
            })
        }
    }

    fun updatePracticalMovLiteral(questionId: String, rungIndex: Int, outputId: String, literal: Int) {
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(outputs = rung.outputs.map { out ->
                    if (out.id == outputId && out is MovNode) {
                        out.copy(sourceTag = null, sourceLiteral = literal)
                    } else out
                })
            })
        }
    }

    fun updatePracticalMathOp(questionId: String, rungIndex: Int, outputId: String, op: MathOp) {
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(outputs = rung.outputs.map { out ->
                    if (out.id == outputId && out is MathNode) out.copy(op = op) else out
                })
            })
        }
    }

    fun retargetPracticalOutput(questionId: String, rungIndex: Int, outputId: String, newTag: String) {
        val clean = newTag.trim()
        if (clean.isEmpty()) return
        updatePracticalProgram(questionId) { prog ->
            prog.copy(rungs = prog.rungs.mapIndexed { idx, rung ->
                if (idx != rungIndex) rung
                else rung.copy(outputs = rung.outputs.map { out ->
                    if (out.id != outputId) out
                    else when (out) {
                        is OteNode -> out.copy(tag = clean)
                        is OtlNode -> out.copy(tag = clean)
                        is OtuNode -> out.copy(tag = clean)
                        is TonNode -> out.copy(tag = clean)
                        is TofNode -> out.copy(tag = clean)
                        is RtoNode -> out.copy(tag = clean)
                        is CtuNode -> out.copy(tag = clean)
                        is CtdNode -> out.copy(tag = clean)
                        is ResNode -> out.copy(tag = clean)
                        is MovNode -> out.copy(destTag = clean)
                        is MathNode -> out.copy(destTag = clean)
                        is JsrNode -> {
                            val matched = prog.subroutines.firstOrNull {
                                it.id.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
                            }
                            out.copy(targetRoutineId = matched?.id ?: clean, targetRoutineName = matched?.name ?: clean)
                        }
                        is SbrNode -> out.copy(routineName = clean)
                        is LblNode -> out.copy(labelName = clean)
                        is JmpNode -> out.copy(targetLabel = clean)
                        is BslNode -> out.copy(arrayTag = clean)
                        is SqoNode -> out.copy(destTag = clean)
                        is FflNode -> out.copy(fifoTag = clean)
                        is FfuNode -> out.copy(fifoTag = clean)
                        is PidNode -> out.copy(loopTag = clean)
                    }
                })
            })
        }
    }

    fun submitExam(timedOut: Boolean = false) {
        val state = _uiState.value
        val exam = state.activeExam ?: return
        if (state.isCompleted) return
        stopAllLoops()

        val graded = exam.questions.map { q ->
            when (q) {
                is CertMcqItem -> {
                    val chosen = state.mcqAnswers[q.id]
                    val ok = chosen == q.correctIndex
                    val summary = chosen?.let { q.options.getOrNull(it) } ?: "No answer selected"
                    CertGradedQuestionResult(
                        question = q,
                        passed = ok,
                        candidateSummary = summary,
                        reviewTargets = if (ok) emptyList() else reviewTargetsFor(q)
                    )
                }
                is CertPracticalItem -> {
                    val edited = state.practicalPrograms[q.id] ?: q.faultyProgram
                    val ok = q.evaluateProgram(edited, q.ioControls)
                    val summary = if (ok) "Live PLC scan checks passed" else "Circuit failed live verification"
                    CertGradedQuestionResult(
                        question = q,
                        passed = ok,
                        candidateSummary = summary,
                        reviewTargets = if (ok) emptyList() else reviewTargetsFor(q)
                    )
                }
            }
        }

        val total = graded.size.coerceAtLeast(1)
        val correct = graded.count { it.passed }
        val pct = ((correct.toFloat() / total) * 100f).toInt()
        val passed = pct >= exam.passingPercent
        val elapsedSeconds = (exam.timeLimitSeconds - state.remainingSeconds).coerceIn(1, exam.timeLimitSeconds)
        val missedConceptIds = graded
            .filter { !it.passed }
            .flatMap { it.reviewTargets.map { target -> target.conceptId } }
            .distinct()

        _uiState.update {
            it.copy(
                isRunning = false,
                isCompleted = true,
                timedOut = timedOut,
                scorePercent = pct,
                correctCount = correct,
                passed = passed,
                gradedResults = graded
            )
        }

        progressRepository?.let { repo ->
            viewModelScope.launch {
                repo.recordExamAttempt(
                    examId = exam.id,
                    examTitle = exam.title,
                    scorePercent = pct,
                    correctCount = correct,
                    totalCount = total,
                    passed = passed,
                    durationSeconds = elapsedSeconds,
                    timedOut = timedOut,
                    xpReward = exam.xpReward
                )
                if (missedConceptIds.isNotEmpty()) {
                    repo.flagConceptsForReview(missedConceptIds)
                }
            }
        }
    }

    private fun reviewTargetsFor(question: CertificationQuestionItem): List<CertReviewTarget> {
        return ReviewConceptLinks.resolveExamConcepts(question).mapNotNull { conceptId ->
            val concept = CurriculumCatalog.findConcept(conceptId) ?: return@mapNotNull null
            val lesson = CurriculumCatalog.findLessonForConcept(conceptId)
            CertReviewTarget(
                conceptId = concept.id,
                mnemonic = concept.mnemonic,
                fullName = concept.fullName,
                lessonId = lesson?.id,
                lessonTitle = lesson?.title
            )
        }
    }

    private fun updatePracticalProgram(questionId: String, transform: (LadderProgram) -> LadderProgram) {
        if (_uiState.value.isCompleted) return
        val existing = _uiState.value.practicalPrograms[questionId] ?: return
        val updated = transform(existing)
        _uiState.update { state ->
            state.copy(practicalPrograms = state.practicalPrograms + (questionId to updated))
        }
        setupEngineForCurrentQuestion()
    }

    private fun mapInputs(nodes: List<LadderNode>, mapper: (LadderNode) -> LadderNode): List<LadderNode> {
        return nodes.map { node ->
            when (node) {
                is ParallelBranchNode -> node.copy(branches = node.branches.map { mapInputs(it, mapper) })
                else -> mapper(node)
            }
        }
    }

    private fun setupEngineForCurrentQuestion() {
        scanJob?.cancel()
        val state = _uiState.value
        val exam = state.activeExam ?: return
        val question = exam.questions.getOrNull(state.currentQuestionIndex)
        if (question !is CertPracticalItem) {
            activeEngine = null
            return
        }
        val prog = state.practicalPrograms[question.id] ?: question.faultyProgram
        val initInputs = question.ioControls.associate { it.tag to it.initialState }
        val initAnalogs = question.analogValues.ifEmpty { prog.initialAnalogTags }
        val engine = PlcScanEngine(prog, question.ioControls)
        initInputs.forEach { (tag, v) -> engine.setInputTag(tag, v) }
        initAnalogs.forEach { (tag, pct) -> engine.setAnalogTag(tag, pct) }
        activeEngine = engine
        val snap = engine.stepScan(0L)
        _uiState.update {
            it.copy(
                inputStates = initInputs,
                analogValues = initAnalogs,
                plcSnapshot = snap
            )
        }
        scanJob = viewModelScope.launch {
            val ticker = ScanTicker()
            while (isActive && _uiState.value.isRunning && !_uiState.value.isCompleted) {
                delay(50L)
                val stepSnap = activeEngine?.stepScan(ticker.deltaMs()) ?: break
                _uiState.update { it.copy(plcSnapshot = stepSnap) }
            }
        }
    }

    fun setExamForeground(foreground: Boolean) {
        if (examInForeground == foreground) return
        examInForeground = foreground
        if (!_uiState.value.isRunning || _uiState.value.isCompleted) return
        if (foreground) {
            startCountdownTimer()
        } else {
            freezeExamClock()
            timerJob?.cancel()
            timerJob = null
        }
    }

    private fun startCountdownTimer() {
        timerJob?.cancel()
        clockStartedAtNanos = clockNanos()
        clockStartedRemaining = _uiState.value.remainingSeconds
        val startedAt = clockStartedAtNanos
        val startedRemaining = clockStartedRemaining
        timerJob = viewModelScope.launch {
            while (isActive && examInForeground && _uiState.value.isRunning && !_uiState.value.isCompleted) {
                delay(250L)
                val elapsedSec = ((clockNanos() - startedAt) / 1_000_000_000L).toInt()
                val nextRemaining = (startedRemaining - elapsedSec).coerceAtLeast(0)
                if (nextRemaining != _uiState.value.remainingSeconds) {
                    _uiState.update { it.copy(remainingSeconds = nextRemaining) }
                }
                if (nextRemaining == 0) {
                    submitExam(timedOut = true)
                    break
                }
            }
        }
    }

    private fun freezeExamClock() {
        if (clockStartedAtNanos == 0L) return
        val elapsedSec = ((clockNanos() - clockStartedAtNanos) / 1_000_000_000L).toInt()
        val nextRemaining = (clockStartedRemaining - elapsedSec).coerceAtLeast(0)
        _uiState.update { it.copy(remainingSeconds = nextRemaining) }
        clockStartedAtNanos = 0L
    }

    private fun stopAllLoops() {
        timerJob?.cancel()
        timerJob = null
        scanJob?.cancel()
        scanJob = null
        activeEngine = null
    }

    override fun onCleared() {
        super.onCleared()
        stopAllLoops()
    }
}
