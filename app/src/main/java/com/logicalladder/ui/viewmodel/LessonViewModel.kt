package com.logicalladder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicalladder.data.curriculum.BenchTemplate
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.InteractiveLabStep
import com.logicalladder.data.curriculum.LessonNode
import com.logicalladder.data.curriculum.RecallQuizStep
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.LabExecutionHistory
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.ScanTicker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LessonSessionUiState(
    val node: LessonNode? = null,
    val currentStepIndex: Int = 0,
    val selectedQuizOption: Int? = null,
    val isQuizSubmitted: Boolean = false,
    val quizCorrectCount: Int = 0,
    val quizTotalCount: Int = 0,
    val labsSolvedCount: Int = 0,
    val isLabObjectiveMet: Boolean = false,
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val inputStates: Map<String, Boolean> = emptyMap(),
    val isLessonCompleted: Boolean = false,
    val unlockedNextNodeTitle: String? = null
)

data class BenchUiState(
    val template: BenchTemplate = CurriculumCatalog.benchTemplates.first(),
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val inputStates: Map<String, Boolean> = emptyMap(),
    val isScanning: Boolean = true
)

class LessonViewModel(
    private val repository: ProgressRepository
) : ViewModel() {

    private val _lessonState = MutableStateFlow(LessonSessionUiState())
    val lessonState: StateFlow<LessonSessionUiState> = _lessonState.asStateFlow()

    private val _benchState = MutableStateFlow(BenchUiState())
    val benchState: StateFlow<BenchUiState> = _benchState.asStateFlow()

    private var activeEngine: PlcScanEngine? = null
    private var scanJob: Job? = null
    private val pulses = MomentaryPulseGate(viewModelScope)
    private var labHistory = LabExecutionHistory()
    private var activeObjectiveId: String? = null
    private var activeIoControls: List<IoControlSpec> = emptyList()

    fun loadLesson(nodeId: String) {
        val node = CurriculumCatalog.findNode(nodeId) ?: return
        val totalQuizzes = node.steps.count { it is RecallQuizStep }
        _lessonState.value = LessonSessionUiState(
            node = node,
            currentStepIndex = 0,
            quizTotalCount = totalQuizzes
        )
        setupStepEngine(node, 0)
    }

    private fun setupStepEngine(node: LessonNode, index: Int) {
        stopScanLoop()
        val step = node.steps.getOrNull(index)
        if (step is InteractiveLabStep) {
            activeObjectiveId = step.objectiveId
            activeIoControls = step.ioControls
            startEngine(step.program, step.ioControls, isBench = false)
        } else {
            activeObjectiveId = null
            activeIoControls = emptyList()
        }
    }

    fun loadBench(templateId: String) {
        val template = CurriculumCatalog.findBenchTemplate(templateId)
        activeObjectiveId = null
        activeIoControls = template.ioControls
        _benchState.value = BenchUiState(
            template = template,
            isScanning = true
        )
        startEngine(template.program, template.ioControls, isBench = true)
    }

    fun toggleBenchScanning() {
        val next = !_benchState.value.isScanning
        _benchState.update { it.copy(isScanning = next) }
        if (next) {
            startScanLoop(isBench = true)
        } else {
            stopScanLoop()
        }
    }

    fun stepSingleBenchScan() {
        val engine = activeEngine ?: return
        val snap = engine.stepScan(50L)
        _benchState.update { it.copy(plcSnapshot = snap) }
    }

    fun resetActivePlc(isBench: Boolean) {
        val engine = activeEngine ?: return
        engine.reset(activeIoControls)
        labHistory = LabExecutionHistory()
        val initialInputs = activeIoControls.associate { it.tag to it.initialState }
        val snap = engine.stepScan(0L)
        if (isBench) {
            _benchState.update {
                it.copy(
                    plcSnapshot = snap,
                    inputStates = initialInputs
                )
            }
        } else {
            _lessonState.update {
                it.copy(
                    plcSnapshot = snap,
                    inputStates = initialInputs,
                    isLabObjectiveMet = false
                )
            }
        }
    }

    fun setIoState(tag: String, value: Boolean, isBench: Boolean) {
        pulses.cancel(tag)
        val engine = activeEngine ?: return
        engine.setInputTag(tag, value)
        if (isBench) {
            _benchState.update { it.copy(inputStates = it.inputStates + (tag to value)) }
        } else {
            _lessonState.update { it.copy(inputStates = it.inputStates + (tag to value)) }
        }
    }

    fun pulseIo(tag: String, activeValue: Boolean, isBench: Boolean) {
        pulses.pulse(
            tag = tag,
            holdMillis = 650L,
            press = { setIoState(tag, activeValue, isBench) },
            release = { setIoState(tag, !activeValue, isBench) }
        )
    }

    fun setBenchAnalogTag(tag: String, percent: Int) {
        val engine = activeEngine ?: return
        val clamped = percent.coerceIn(0, 100)
        engine.setAnalogTag(tag, clamped)
        val snap = engine.stepScan(0L)
        _benchState.update { it.copy(plcSnapshot = snap) }
    }

    fun setLessonAnalogTag(tag: String, percent: Int) {
        val engine = activeEngine ?: return
        val clamped = percent.coerceIn(0, 100)
        engine.setAnalogTag(tag, clamped)
        val snap = engine.stepScan(0L)
        updateHistoryAndCheckObjective(snap)
    }

    fun selectQuizOption(index: Int) {
        _lessonState.update { state ->
            if (state.isQuizSubmitted) state else state.copy(selectedQuizOption = index)
        }
    }

    fun submitQuizAnswer() {
        val state = _lessonState.value
        val node = state.node ?: return
        val quiz = node.steps.getOrNull(state.currentStepIndex) as? RecallQuizStep ?: return
        val selected = state.selectedQuizOption ?: return
        if (state.isQuizSubmitted) return

        val isCorrect = selected == quiz.correctIndex
        _lessonState.update {
            it.copy(
                isQuizSubmitted = true,
                quizCorrectCount = if (isCorrect) it.quizCorrectCount + 1 else it.quizCorrectCount
            )
        }
    }

    fun advanceStep() {
        val state = _lessonState.value
        val node = state.node ?: return
        val currentStep = node.steps.getOrNull(state.currentStepIndex)
        val solvedIncrement = if (currentStep is InteractiveLabStep && state.isLabObjectiveMet) 1 else 0
        val nextSolvedCount = state.labsSolvedCount + solvedIncrement

        if (state.currentStepIndex + 1 >= node.steps.size) {
            stopScanLoop()
            val scorePercent = if (state.quizTotalCount == 0) {
                100
            } else {
                ((state.quizCorrectCount.toFloat() / state.quizTotalCount) * 100f).toInt()
            }
            val nextNodeTitle = CurriculumCatalog.findNextNode(node.id)?.title
            _lessonState.update {
                it.copy(
                    labsSolvedCount = nextSolvedCount,
                    isLessonCompleted = true,
                    unlockedNextNodeTitle = nextNodeTitle
                )
            }
            viewModelScope.launch {
                repository.completeLesson(
                    nodeId = node.id,
                    scorePercent = scorePercent,
                    labsSolvedInLesson = nextSolvedCount
                )
            }
        } else {
            val nextIdx = state.currentStepIndex + 1
            _lessonState.update {
                it.copy(
                    currentStepIndex = nextIdx,
                    selectedQuizOption = null,
                    isQuizSubmitted = false,
                    isLabObjectiveMet = false,
                    labsSolvedCount = nextSolvedCount
                )
            }
            setupStepEngine(node, nextIdx)
        }
    }

    private fun startEngine(
        program: LadderProgram,
        ioControls: List<IoControlSpec>,
        isBench: Boolean
    ) {
        val engine = PlcScanEngine(program, ioControls)
        activeEngine = engine
        labHistory = LabExecutionHistory()
        val initialInputs = ioControls.associate { it.tag to it.initialState }
        val snap = engine.stepScan(0L)
        if (isBench) {
            _benchState.update {
                it.copy(plcSnapshot = snap, inputStates = initialInputs)
            }
        } else {
            _lessonState.update {
                it.copy(
                    plcSnapshot = snap,
                    inputStates = initialInputs,
                    isLabObjectiveMet = false
                )
            }
        }
        startScanLoop(isBench)
    }

    private fun startScanLoop(isBench: Boolean) {
        stopScanLoop()
        val ticker = ScanTicker()
        scanJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val engine = activeEngine ?: break
                val snap = engine.stepScan(ticker.deltaMs())
                if (isBench) {
                    _benchState.update { it.copy(plcSnapshot = snap) }
                } else {
                    updateHistoryAndCheckObjective(snap)
                }
            }
        }
    }

    private fun updateHistoryAndCheckObjective(snap: PlcSnapshot) {
        val trueTagsNow = snap.boolTags.filterValues { it }.keys
        val updatedEverTrue = labHistory.tagsEverTrue + trueTagsNow
        val newlyFalseAfterTrue = updatedEverTrue.filter { tag -> snap.boolTags[tag] == false }.toSet()

        val peakTimers = labHistory.peakTimerAccMs.toMutableMap()
        snap.timers.forEach { (tag, data) ->
            peakTimers[tag] = maxOf(peakTimers[tag] ?: 0L, data.accMs)
        }

        val peakCounters = labHistory.peakCounterAcc.toMutableMap()
        snap.counters.forEach { (tag, data) ->
            peakCounters[tag] = maxOf(peakCounters[tag] ?: 0, data.acc)
        }

        val sealedHold = labHistory.sealedWhileInputReleased ||
            (snap.boolTags["Motor_Run"] == true && snap.boolTags["Start_PB"] == false)

        labHistory = LabExecutionHistory(
            tagsEverTrue = updatedEverTrue,
            tagsEverFalseAfterTrue = labHistory.tagsEverFalseAfterTrue + newlyFalseAfterTrue,
            peakTimerAccMs = peakTimers,
            peakCounterAcc = peakCounters,
            sealedWhileInputReleased = sealedHold
        )

        val objectiveMetNow = _lessonState.value.isLabObjectiveMet || (
            activeObjectiveId?.let { id ->
                CurriculumCatalog.objectiveCheckerFor(id).isSatisfied(snap, labHistory)
            } ?: false
        )

        _lessonState.update {
            it.copy(
                plcSnapshot = snap,
                isLabObjectiveMet = objectiveMetNow
            )
        }
    }

    fun stopScanLoop() {
        scanJob?.cancel()
        scanJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopScanLoop()
    }
}
