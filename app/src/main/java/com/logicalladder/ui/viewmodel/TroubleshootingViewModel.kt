package com.logicalladder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.ReviewConceptLinks
import com.logicalladder.data.curriculum.TroubleshootingCatalog
import com.logicalladder.data.curriculum.TroubleshootingChallenge
import com.logicalladder.data.curriculum.TroubleshootingVerificationResult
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
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LadderValidationIssue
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
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.ScanTicker
import com.logicalladder.plc.ProcessPlantModel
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

enum class RepairOutputType(val mnemonic: String) {
    OTE("OTE"),
    OTL("OTL"),
    OTU("OTU"),
    TON("TON"),
    TOF("TOF"),
    RTO("RTO"),
    CTU("CTU"),
    CTD("CTD"),
    RES("RES"),
    MOV("MOV"),
    ADD("ADD"),
    SUB("SUB"),
    MUL("MUL"),
    DIV("DIV"),
    JSR("JSR")
}

data class TroubleshootingReviewTarget(
    val conceptId: String,
    val mnemonic: String,
    val fullName: String,
    val lessonId: String?,
    val lessonTitle: String?
)

data class TroubleshootingUiState(
    val challenges: List<TroubleshootingChallenge> = TroubleshootingCatalog.challenges,
    val activeChallenge: TroubleshootingChallenge = TroubleshootingCatalog.challenges.first(),
    val rungs: List<LadderRung> = TroubleshootingCatalog.challenges.first().faultyProgram.rungs,
    val subroutines: List<PlcRoutine> = TroubleshootingCatalog.challenges.first().faultyProgram.subroutines,
    val processModel: ProcessPlantModel = TroubleshootingCatalog.challenges.first().faultyProgram.processModel,
    val selectedRungIndex: Int = 0,
    val inputStates: Map<String, Boolean> = emptyMap(),
    val analogValues: Map<String, Int> = emptyMap(),
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val validationIssues: List<LadderValidationIssue> = emptyList(),
    val isScanning: Boolean = true,
    val hintVisible: Boolean = false,
    val attemptCount: Int = 0,
    val verificationResult: TroubleshootingVerificationResult? = null,
    val reviewTargets: List<TroubleshootingReviewTarget> = emptyList(),
    val solvedChallengeIds: Set<String> = emptySet(),
    val statusMessage: String? = null
)

class TroubleshootingViewModel(
    private val progressRepository: ProgressRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TroubleshootingUiState())
    val uiState: StateFlow<TroubleshootingUiState> = _uiState.asStateFlow()

    private var scanEngine: PlcScanEngine? = null
    private var scanJob: Job? = null
    private val pulses = MomentaryPulseGate(viewModelScope)
    private var nextNodeCounter = 100

    init {
        progressRepository?.let { repo ->
            viewModelScope.launch {
                repo.challengeProgressMap.collect { map ->
                    val solvedIds = map.values.filter { it.isSolved }.map { it.challengeId }.toSet()
                    _uiState.update { it.copy(solvedChallengeIds = it.solvedChallengeIds + solvedIds) }
                }
            }
        }
        loadChallenge(TroubleshootingCatalog.challenges.first().id)
    }

    fun loadChallenge(challengeId: String) {
        val challenge = TroubleshootingCatalog.findChallenge(challengeId)
            ?: TroubleshootingCatalog.challenges.first()
        val initialRungs = challenge.faultyProgram.rungs.mapIndexed { idx, rung ->
            rung.copy(index = idx)
        }
        val initialInputs = challenge.ioControls.associate { it.tag to it.initialState }
        val programForValidation = LadderProgram(
            title = challenge.faultyProgram.title,
            rungs = initialRungs,
            subroutines = challenge.faultyProgram.subroutines,
            processModel = challenge.faultyProgram.processModel
        )
        _uiState.update { state ->
            state.copy(
                activeChallenge = challenge,
                rungs = initialRungs,
                subroutines = challenge.faultyProgram.subroutines,
                processModel = challenge.faultyProgram.processModel,
                selectedRungIndex = 0,
                inputStates = initialInputs,
                analogValues = challenge.analogValues,
                validationIssues = LadderLogicValidator.validateProgram(programForValidation),
                isScanning = true,
                hintVisible = false,
                attemptCount = 0,
                verificationResult = null,
                reviewTargets = emptyList(),
                statusMessage = null
            )
        }
        rebuildEngine()
        startScanLoop()
    }

    fun resetCircuitToFaulty() {
        val challenge = _uiState.value.activeChallenge
        val initialRungs = challenge.faultyProgram.rungs.mapIndexed { idx, rung ->
            rung.copy(index = idx)
        }
        val initialInputs = challenge.ioControls.associate { it.tag to it.initialState }
        val programForValidation = LadderProgram(
            title = challenge.faultyProgram.title,
            rungs = initialRungs,
            subroutines = challenge.faultyProgram.subroutines,
            processModel = challenge.faultyProgram.processModel
        )
        _uiState.update { state ->
            state.copy(
                rungs = initialRungs,
                subroutines = challenge.faultyProgram.subroutines,
                processModel = challenge.faultyProgram.processModel,
                selectedRungIndex = 0,
                inputStates = initialInputs,
                analogValues = challenge.analogValues,
                validationIssues = LadderLogicValidator.validateProgram(programForValidation),
                verificationResult = null,
                reviewTargets = emptyList(),
                statusMessage = "Restored original faulty circuit"
            )
        }
        rebuildEngine()
    }

    fun selectRung(index: Int) {
        val maxIdx = (_uiState.value.rungs.size - 1).coerceAtLeast(0)
        _uiState.update { it.copy(selectedRungIndex = index.coerceIn(0, maxIdx)) }
    }

    fun toggleScanning() {
        val next = !_uiState.value.isScanning
        _uiState.update { it.copy(isScanning = next) }
        if (next) {
            startScanLoop()
        } else {
            scanJob?.cancel()
        }
    }

    fun stepSingleScan() {
        if (_uiState.value.isScanning) {
            scanJob?.cancel()
            _uiState.update { it.copy(isScanning = false) }
        }
        val snapshot = scanEngine?.stepScan(50L) ?: return
        _uiState.update { it.copy(plcSnapshot = snapshot) }
    }

    fun resetSimulation() {
        val challenge = _uiState.value.activeChallenge
        val resetInputs = challenge.ioControls.associate { it.tag to it.initialState }
        _uiState.update {
            it.copy(
                inputStates = resetInputs,
                analogValues = challenge.analogValues
            )
        }
        rebuildEngine()
    }

    fun setIoState(tag: String, value: Boolean) {
        pulses.cancel(tag)
        _uiState.update { state ->
            state.copy(inputStates = state.inputStates + (tag to value))
        }
        scanEngine?.setInputTag(tag, value)
        if (!_uiState.value.isScanning) {
            stepSingleScan()
        }
    }

    fun setAnalogValue(tag: String, percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _uiState.update { state ->
            state.copy(analogValues = state.analogValues + (tag to clamped))
        }
        scanEngine?.setAnalogTag(tag, clamped)
        if (!_uiState.value.isScanning) {
            stepSingleScan()
        }
    }

    fun pulseIo(tag: String, activeValue: Boolean) {
        pulses.pulse(
            tag = tag,
            holdMillis = 180L,
            press = { setIoState(tag, activeValue) },
            release = { setIoState(tag, !activeValue) }
        )
    }

    fun toggleHint() {
        _uiState.update { it.copy(hintVisible = !it.hintVisible) }
    }

    fun toggleContactPolarity(rungIndex: Int, nodeId: String) {
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(inputs = mapInputNodes(rung.inputs) { node ->
                        when (node) {
                            is XicNode -> if (node.id == nodeId) XioNode(node.id, node.tag, node.label) else node
                            is XioNode -> if (node.id == nodeId) XicNode(node.id, node.tag, node.label) else node
                            else -> node
                        }
                    })
                }
            },
            status = "Toggled contact polarity"
        )
    }

    fun updateInputTag(rungIndex: Int, nodeId: String, newTag: String) {
        val cleanTag = newTag.trim()
        if (cleanTag.isEmpty()) return
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(inputs = mapInputNodes(rung.inputs) { node ->
                        if (node.id != nodeId) {
                            node
                        } else {
                            when (node) {
                                is XicNode -> node.copy(tag = cleanTag, label = cleanTag)
                                is XioNode -> node.copy(tag = cleanTag, label = cleanTag)
                                is GrtNode -> node.copy(tag = cleanTag)
                                is LesNode -> node.copy(tag = cleanTag)
                                is EquNode -> node.copy(tag = cleanTag)
                                is LimNode -> node.copy(tag = cleanTag)
                                is OsrNode -> node.copy(outputBitTag = cleanTag)
                                is OsfNode -> node.copy(outputBitTag = cleanTag)
                                is OnsNode -> node.copy(tag = cleanTag)
                                is ParallelBranchNode, is OutputInstruction -> node
                            }
                        }
                    })
                }
            },
            status = "Updated contact tag to $cleanTag"
        )
    }

    fun updateCompareParams(
        rungIndex: Int,
        nodeId: String,
        value: Int,
        highLimit: Int? = null
    ) {
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(inputs = mapInputNodes(rung.inputs) { node ->
                        if (node.id != nodeId) {
                            node
                        } else {
                            when (node) {
                                is GrtNode -> node.copy(threshold = value)
                                is LesNode -> node.copy(threshold = value)
                                is EquNode -> node.copy(compareValue = value)
                                is LimNode -> node.copy(
                                    lowLimit = value,
                                    highLimit = highLimit ?: node.highLimit
                                )
                                else -> node
                            }
                        }
                    })
                }
            },
            status = if (highLimit != null) "Updated limits to $value..$highLimit" else "Updated compare value to $value"
        )
    }

    fun updateMovParams(
        rungIndex: Int,
        outputId: String,
        sourceTag: String?,
        sourceLiteral: Int
    ) {
        val cleanSource = sourceTag?.trim()?.takeIf { it.isNotEmpty() }
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(outputs = rung.outputs.map { out ->
                        if (out.id == outputId && out is MovNode) {
                            out.copy(sourceTag = cleanSource, sourceLiteral = sourceLiteral)
                        } else {
                            out
                        }
                    })
                }
            },
            status = "Updated MOV source to ${cleanSource ?: sourceLiteral.toString()}"
        )
    }

    fun updateMathParams(
        rungIndex: Int,
        outputId: String,
        op: MathOp,
        sourceATag: String?,
        sourceALiteral: Int,
        sourceBTag: String?,
        sourceBLiteral: Int
    ) {
        val cleanA = sourceATag?.trim()?.takeIf { it.isNotEmpty() }
        val cleanB = sourceBTag?.trim()?.takeIf { it.isNotEmpty() }
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(outputs = rung.outputs.map { out ->
                        if (out.id == outputId && out is MathNode) {
                            out.copy(
                                op = op,
                                sourceATag = cleanA,
                                sourceALiteral = sourceALiteral,
                                sourceBTag = cleanB,
                                sourceBLiteral = sourceBLiteral
                            )
                        } else {
                            out
                        }
                    })
                }
            },
            status = "Updated ${op.mnemonic}: ${cleanA ?: sourceALiteral} ${op.symbol} ${cleanB ?: sourceBLiteral}"
        )
    }

    fun addContactToRung(rungIndex: Int, isXic: Boolean, tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isEmpty()) return
        val newId = nextId("fix_in")
        val newNode: LadderNode = if (isXic) XicNode(newId, cleanTag) else XioNode(newId, cleanTag)
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung else rung.copy(inputs = rung.inputs + newNode)
                }
            },
            status = "Added ${if (isXic) "XIC" else "XIO"}($cleanTag)"
        )
    }

    fun addParallelBranchToRung(
        rungIndex: Int,
        branchATag: String,
        branchBTag: String,
        replaceExistingInputs: Boolean = false
    ) {
        val tagA = branchATag.trim()
        val tagB = branchBTag.trim()
        if (tagA.isEmpty() || tagB.isEmpty()) return
        val branch = ParallelBranchNode(
            id = nextId("fix_br"),
            branches = listOf(
                listOf(XicNode(nextId("fix_ba"), tagA)),
                listOf(XicNode(nextId("fix_bb"), tagB))
            )
        )
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) {
                        rung
                    } else {
                        val nextInputs = if (replaceExistingInputs) listOf(branch) else rung.inputs + branch
                        rung.copy(inputs = nextInputs)
                    }
                }
            },
            status = "Created OR branch ($tagA || $tagB)"
        )
    }

    fun removeInputNode(rungIndex: Int, nodeId: String) {
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(inputs = removeInputRecursive(rung.inputs, nodeId))
                }
            },
            status = "Removed input instruction"
        )
    }

    fun changeOutputType(rungIndex: Int, outputId: String, newType: RepairOutputType) {
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) {
                        rung
                    } else {
                        rung.copy(outputs = rung.outputs.map { out ->
                            if (out.id != outputId) out else convertOutputType(out, newType)
                        })
                    }
                }
            },
            status = "Changed output to ${newType.mnemonic}"
        )
    }

    fun updateOutputTag(rungIndex: Int, outputId: String, newTag: String) {
        val cleanTag = newTag.trim()
        if (cleanTag.isEmpty()) return
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) {
                        rung
                    } else {
                        rung.copy(outputs = rung.outputs.map { out ->
                            if (out.id != outputId) out else retargetOutput(out, cleanTag)
                        })
                    }
                }
            },
            status = "Retargeted output to $cleanTag"
        )
    }

    fun addOutputToRung(rungIndex: Int, type: RepairOutputType, tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isEmpty()) return
        val newOut = createOutput(nextId("fix_out"), type, cleanTag)
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung else rung.copy(outputs = rung.outputs + newOut)
                }
            },
            status = "Added ${type.mnemonic}($cleanTag)"
        )
    }

    fun removeOutputNode(rungIndex: Int, outputId: String) {
        updateRungs(
            transform = { rungs ->
                rungs.mapIndexed { idx, rung ->
                    if (idx != rungIndex) rung
                    else rung.copy(outputs = rung.outputs.filterNot { it.id == outputId })
                }
            },
            status = "Removed output instruction"
        )
    }

    fun deleteRung(rungIndex: Int) {
        val current = _uiState.value.rungs
        if (current.size <= 1) return
        val reindexed = current
            .filterIndexed { idx, _ -> idx != rungIndex }
            .mapIndexed { idx, rung -> rung.copy(index = idx) }
        val nextSelected = rungIndex.coerceIn(0, reindexed.lastIndex)
        _uiState.update { state ->
            val validatedProgram = LadderProgram(
                title = state.activeChallenge.faultyProgram.title,
                rungs = reindexed,
                subroutines = state.subroutines,
                processModel = state.processModel
            )
            state.copy(
                rungs = reindexed,
                selectedRungIndex = nextSelected,
                validationIssues = LadderLogicValidator.validateProgram(validatedProgram),
                verificationResult = null,
                reviewTargets = emptyList(),
                statusMessage = "Deleted Rung ${rungIndex.toString().padStart(4, '0')}"
            )
        }
        rebuildEngine()
    }

    fun verifyCurrentFix(): TroubleshootingVerificationResult {
        val state = _uiState.value
        val challenge = state.activeChallenge
        val result = challenge.verifyProgram?.invoke(
            LadderProgram(
                title = challenge.faultyProgram.title,
                rungs = state.rungs,
                subroutines = state.subroutines,
                initialBoolTags = challenge.faultyProgram.initialBoolTags,
                initialTimers = challenge.faultyProgram.initialTimers,
                initialCounters = challenge.faultyProgram.initialCounters,
                initialAnalogTags = challenge.faultyProgram.initialAnalogTags,
                initialIntTags = challenge.faultyProgram.initialIntTags,
                processModel = state.processModel
            ),
            challenge.ioControls
        ) ?: challenge.verifyFix(state.rungs, challenge.ioControls)
        val nextAttempts = state.attemptCount + 1

        val reviewTargets = if (result.passed) {
            emptyList()
        } else {
            reviewTargetsFor(challenge)
        }

        _uiState.update { current ->
            val updatedSolved = if (result.passed) {
                current.solvedChallengeIds + challenge.id
            } else {
                current.solvedChallengeIds
            }
            current.copy(
                attemptCount = nextAttempts,
                verificationResult = result,
                reviewTargets = reviewTargets,
                solvedChallengeIds = updatedSolved,
                statusMessage = result.summary
            )
        }

        progressRepository?.let { repo ->
            viewModelScope.launch {
                if (result.passed) {
                    repo.completeChallenge(
                        challengeId = challenge.id,
                        xpReward = challenge.xpReward,
                        attempts = nextAttempts
                    )
                } else if (reviewTargets.isNotEmpty()) {
                    repo.flagConceptsForReview(reviewTargets.map { it.conceptId })
                }
            }
        }
        return result
    }

    private fun reviewTargetsFor(challenge: TroubleshootingChallenge): List<TroubleshootingReviewTarget> {
        return ReviewConceptLinks.resolveChallengeConcepts(challenge).mapNotNull { conceptId ->
            val concept = CurriculumCatalog.findConcept(conceptId) ?: return@mapNotNull null
            val lesson = CurriculumCatalog.findLessonForConcept(conceptId)
            TroubleshootingReviewTarget(
                conceptId = concept.id,
                mnemonic = concept.mnemonic,
                fullName = concept.fullName,
                lessonId = lesson?.id,
                lessonTitle = lesson?.title
            )
        }
    }

    fun dismissVerificationResult() {
        _uiState.update { it.copy(verificationResult = null, reviewTargets = emptyList()) }
    }

    private fun updateRungs(
        transform: (List<LadderRung>) -> List<LadderRung>,
        status: String
    ) {
        val updated = transform(_uiState.value.rungs).mapIndexed { idx, r -> r.copy(index = idx) }
        _uiState.update { state ->
            val validatedProgram = LadderProgram(
                title = state.activeChallenge.faultyProgram.title,
                rungs = updated,
                subroutines = state.subroutines,
                processModel = state.processModel
            )
            state.copy(
                rungs = updated,
                validationIssues = LadderLogicValidator.validateProgram(validatedProgram),
                verificationResult = null,
                reviewTargets = emptyList(),
                statusMessage = status
            )
        }
        rebuildEngine()
    }

    private fun mapInputNodes(nodes: List<LadderNode>, mapper: (LadderNode) -> LadderNode): List<LadderNode> {
        return nodes.map { node ->
            when (node) {
                is ParallelBranchNode -> node.copy(
                    branches = node.branches.map { branch -> mapInputNodes(branch, mapper) }
                )
                else -> mapper(node)
            }
        }
    }

    private fun removeInputRecursive(nodes: List<LadderNode>, targetId: String): List<LadderNode> {
        return nodes.mapNotNull { node ->
            when {
                node.id == targetId -> null
                node is ParallelBranchNode -> {
                    val updatedBranches = node.branches.map { branch ->
                        removeInputRecursive(branch, targetId)
                    }
                    if (updatedBranches.all { it.isEmpty() }) null
                    else node.copy(branches = updatedBranches)
                }
                else -> node
            }
        }
    }

    private fun convertOutputType(existing: OutputInstruction, newType: RepairOutputType): OutputInstruction {
        val presetMs = when (existing) {
            is TonNode -> existing.presetMs
            is TofNode -> existing.presetMs
            is RtoNode -> existing.presetMs
            else -> 1000L
        }
        val presetCount = when (existing) {
            is CtuNode -> existing.presetCount
            is CtdNode -> existing.presetCount
            else -> 3
        }
        val targetMathOp = when (newType) {
            RepairOutputType.ADD -> MathOp.ADD
            RepairOutputType.SUB -> MathOp.SUB
            RepairOutputType.MUL -> MathOp.MUL
            RepairOutputType.DIV -> MathOp.DIV
            else -> null
        }
        if (existing is MathNode && targetMathOp != null) {
            return existing.copy(op = targetMathOp)
        }
        return createOutput(existing.id, newType, existing.tag, presetMs, presetCount)
    }

    private fun retargetOutput(existing: OutputInstruction, newTag: String): OutputInstruction {
        return when (existing) {
            is OteNode -> existing.copy(tag = newTag)
            is OtlNode -> existing.copy(tag = newTag)
            is OtuNode -> existing.copy(tag = newTag)
            is TonNode -> existing.copy(tag = newTag)
            is TofNode -> existing.copy(tag = newTag)
            is RtoNode -> existing.copy(tag = newTag)
            is CtuNode -> existing.copy(tag = newTag)
            is CtdNode -> existing.copy(tag = newTag)
            is ResNode -> existing.copy(tag = newTag)
            is MovNode -> existing.copy(destTag = newTag)
            is MathNode -> existing.copy(destTag = newTag)
            is JsrNode -> {
                val matched = _uiState.value.subroutines.firstOrNull {
                    it.id.equals(newTag, ignoreCase = true) || it.name.equals(newTag, ignoreCase = true)
                }
                existing.copy(
                    targetRoutineId = matched?.id ?: newTag,
                    targetRoutineName = matched?.name ?: newTag
                )
            }
            is SbrNode -> existing.copy(routineName = newTag)
            is LblNode -> existing.copy(labelName = newTag)
            is JmpNode -> existing.copy(targetLabel = newTag)
            is BslNode -> existing.copy(arrayTag = newTag)
            is SqoNode -> existing.copy(destTag = newTag)
            is FflNode -> existing.copy(fifoTag = newTag)
            is FfuNode -> existing.copy(fifoTag = newTag)
            is PidNode -> existing.copy(loopTag = newTag)
        }
    }

    private fun createOutput(
        id: String,
        type: RepairOutputType,
        tag: String,
        presetMs: Long = 1000L,
        presetCount: Int = 3
    ): OutputInstruction = when (type) {
        RepairOutputType.OTE -> OteNode(id, tag)
        RepairOutputType.OTL -> OtlNode(id, tag)
        RepairOutputType.OTU -> OtuNode(id, tag)
        RepairOutputType.TON -> TonNode(id, tag, presetMs)
        RepairOutputType.TOF -> TofNode(id, tag, presetMs)
        RepairOutputType.RTO -> RtoNode(id, tag, presetMs)
        RepairOutputType.CTU -> CtuNode(id, tag, presetCount)
        RepairOutputType.CTD -> CtdNode(id, tag, presetCount)
        RepairOutputType.RES -> ResNode(id, tag)
        RepairOutputType.MOV -> MovNode(id, sourceTag = null, sourceLiteral = 10, destTag = tag)
        RepairOutputType.ADD -> MathNode(id, MathOp.ADD, sourceATag = "AO_Pot_1", sourceALiteral = 0, sourceBTag = null, sourceBLiteral = 10, destTag = tag)
        RepairOutputType.SUB -> MathNode(id, MathOp.SUB, sourceATag = "AO_Pot_1", sourceALiteral = 0, sourceBTag = null, sourceBLiteral = 10, destTag = tag)
        RepairOutputType.MUL -> MathNode(id, MathOp.MUL, sourceATag = "AO_Pot_1", sourceALiteral = 0, sourceBTag = null, sourceBLiteral = 2, destTag = tag)
        RepairOutputType.DIV -> MathNode(id, MathOp.DIV, sourceATag = "AO_Pot_1", sourceALiteral = 0, sourceBTag = null, sourceBLiteral = 2, destTag = tag)
        RepairOutputType.JSR -> {
            val matched = _uiState.value.subroutines.firstOrNull {
                it.id.equals(tag, ignoreCase = true) || it.name.equals(tag, ignoreCase = true)
            }
            JsrNode(id, targetRoutineId = matched?.id ?: tag, targetRoutineName = matched?.name ?: tag)
        }
    }

    private fun rebuildEngine() {
        val state = _uiState.value
        val challenge = state.activeChallenge
        val effectiveAnalogs = state.analogValues.ifEmpty { challenge.analogValues }
        val program = LadderProgram(
            title = challenge.faultyProgram.title,
            rungs = state.rungs,
            subroutines = state.subroutines,
            initialBoolTags = challenge.faultyProgram.initialBoolTags,
            initialTimers = challenge.faultyProgram.initialTimers,
            initialCounters = challenge.faultyProgram.initialCounters,
            initialAnalogTags = effectiveAnalogs,
            initialIntTags = challenge.faultyProgram.initialIntTags,
            processModel = state.processModel
        )
        val engine = PlcScanEngine(program, challenge.ioControls)
        state.inputStates.forEach { (tag, value) -> engine.setInputTag(tag, value) }
        effectiveAnalogs.forEach { (tag, pct) -> engine.setAnalogTag(tag, pct) }
        scanEngine = engine
        val snap = engine.stepScan(0L)
        _uiState.update { it.copy(plcSnapshot = snap) }
    }

    private fun startScanLoop() {
        scanJob?.cancel()
        val ticker = ScanTicker()
        scanJob = viewModelScope.launch {
            while (isActive && _uiState.value.isScanning) {
                delay(50L)
                val snap = scanEngine?.stepScan(ticker.deltaMs())
                if (snap != null) {
                    _uiState.update { it.copy(plcSnapshot = snap) }
                }
            }
        }
    }

    private fun nextId(prefix: String): String {
        nextNodeCounter += 1
        return "${prefix}_$nextNodeCounter"
    }
}
