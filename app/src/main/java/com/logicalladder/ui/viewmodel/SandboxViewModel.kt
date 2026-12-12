package com.logicalladder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.KnowledgeTemplate
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.data.repository.SandboxProgramRepository
import com.logicalladder.data.repository.SavedProgramSummary
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.GuidedMissionEvaluation
import com.logicalladder.plc.GuidedSandboxMissionCatalog
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderPattern
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LadderValidationIssue
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MachineScenario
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
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SandboxDecodeResult
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.components.ScanWaveformSample
import com.logicalladder.ui.components.WaveformChannelExtractor
import com.logicalladder.ui.components.WaveformChannelSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SandboxTagKind(val label: String, val shortCode: String) {
    INPUT_NO("Momentary NO Pushbutton", "PB-NO"),
    INPUT_NC("Momentary NC Pushbutton", "PB-NC"),
    SELECTOR("Maintained Selector Switch", "SEL"),
    COIL_BOOL("Internal Coil Bit", "BOOL"),
    LED_GREEN("Green Indicator LED", "LED-G"),
    LED_AMBER("Amber Indicator LED", "LED-A"),
    ANALOG_POT("Analog Out Potentiometer", "AO-POT"),
    INT_REG("Integer Register (DINT/INT)", "INT")
}

data class SandboxTagDef(
    val name: String,
    val kind: SandboxTagKind
)

enum class SandboxInputType(val mnemonic: String, val title: String) {
    XIC("XIC", "Examine If Closed ] ["),
    XIO("XIO", "Examine If Open ]/["),
    OSR("OSR", "One-Shot Rising [OSR]"),
    OSF("OSF", "One-Shot Falling [OSF]"),
    ONS("ONS", "One-Shot Contact [ONS]"),
    GRT("GRT", "Greater Than >"),
    LES("LES", "Less Than <"),
    EQU("EQU", "Equal To =="),
    LIM("LIM", "Limit Test (Lo..Hi)")
}

enum class SandboxOutputType(val mnemonic: String, val title: String) {
    OTE("OTE", "Output Energize ( )"),
    OTL("OTL", "Output Latch (L)"),
    OTU("OTU", "Output Unlatch (U)"),
    TON("TON", "Timer On Delay"),
    TOF("TOF", "Timer Off Delay"),
    RTO("RTO", "Retentive Timer On"),
    CTU("CTU", "Count Up Counter"),
    CTD("CTD", "Count Down Counter"),
    RES("RES", "Reset Timer / Loop"),
    MOV("MOV", "Move Integer Value"),
    ADD("ADD", "Add (A + B -> Dest)"),
    SUB("SUB", "Subtract (A - B -> Dest)"),
    MUL("MUL", "Multiply (A × B -> Dest)"),
    DIV("DIV", "Divide (A ÷ B -> Dest)"),
    JSR("JSR", "Jump to Subroutine"),
    SBR("SBR", "Subroutine Entry Header"),
    LBL("LBL", "Jump Target Label"),
    JMP("JMP", "Jump to Label"),
    BSL("BSL", "Bit Shift Left Array"),
    SQO("SQO", "Sequencer Output"),
    FFL("FFL", "FIFO Queue Load"),
    FFU("FFU", "FIFO Queue Unload"),
    PID("PID", "Closed-Loop PID")
}

data class SandboxUiState(
    val programTitle: String = "Custom I/O Sandbox",
    val tags: List<SandboxTagDef> = emptyList(),
    val mainRungs: List<LadderRung> = emptyList(),
    val subroutines: List<PlcRoutine> = emptyList(),
    val activeRoutineId: String = LadderProgram.MAIN_ROUTINE_ID,
    val processModel: ProcessPlantModel = ProcessPlantModel.NONE,
    val ultraCompactMode: Boolean = false,
    val highlightedRungIndex: Int? = null,
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val inputStates: Map<String, Boolean> = emptyMap(),
    val analogValues: Map<String, Int> = emptyMap(),
    val intValues: Map<String, Int> = emptyMap(),
    val forcedTags: Map<String, Boolean> = emptyMap(),
    val trendChannels: List<WaveformChannelSpec> = emptyList(),
    val trendSamples: List<ScanWaveformSample> = emptyList(),
    val isScanning: Boolean = true,
    val selectedRungIndex: Int = 0,
    val statusMessage: String? = null,
    val savedPrograms: List<SavedProgramSummary> = emptyList(),
    val activeSavedProgramId: Long? = null,
    val activeSavedDescription: String = "",
    val hasUnsavedChanges: Boolean = false,
    val validationIssues: List<LadderValidationIssue> = emptyList(),
    val activeMissionId: String? = null,
    val missionEvaluation: GuidedMissionEvaluation? = null,
    val awardedMilestoneKeys: Set<String> = emptySet(),
    val sessionBonusXp: Int = 0,
    val recentXpBanner: String? = null,
    val technicianTotalXp: Int = 0
) {
    val rungs: List<LadderRung>
        get() = if (activeRoutineId == LadderProgram.MAIN_ROUTINE_ID) {
            mainRungs
        } else {
            subroutines.firstOrNull { it.id == activeRoutineId }?.rungs ?: mainRungs
        }

    val allProgramRungs: List<LadderRung>
        get() = mainRungs + subroutines.flatMap { it.rungs }

    val ioControls: List<IoControlSpec>
        get() = tags.mapNotNull { def ->
            when (def.kind) {
                SandboxTagKind.INPUT_NO -> IoControlSpec(def.name, def.name, IoControlType.MOMENTARY_NO, false)
                SandboxTagKind.INPUT_NC -> IoControlSpec(def.name, def.name, IoControlType.MOMENTARY_NC, true)
                SandboxTagKind.SELECTOR -> IoControlSpec(def.name, def.name, IoControlType.SELECTOR_SWITCH, false)
                else -> null
            }
        }

    val analogPotTags: List<String>
        get() = tags.filter { it.kind == SandboxTagKind.ANALOG_POT }.map { it.name }

    val intRegisterTags: List<String>
        get() = buildList {
            tags.filter { it.kind == SandboxTagKind.INT_REG }.forEach { add(it.name) }
            allProgramRungs.flatMap { it.outputs }.forEach { out ->
                val refs = when (out) {
                    is MovNode -> listOf(out.destTag)
                    is MathNode -> listOf(out.destTag)
                    is SqoNode -> listOf(out.destTag)
                    is FflNode -> listOf(out.sourceTag)
                    is FfuNode -> listOf(out.destTag)
                    is PidNode -> listOf(out.pvTag, out.cvTag)
                    else -> emptyList()
                }
                refs.forEach { dest ->
                    if (dest.isNotBlank() && dest !in this && tags.none { it.name == dest && it.kind == SandboxTagKind.ANALOG_POT }) {
                        add(dest)
                    }
                }
            }
        }

    val numericTags: List<String>
        get() = buildList {
            addAll(intRegisterTags)
            addAll(analogPotTags)
            timerAndCounterTags.forEach { tc ->
                if (tc !in plcSnapshot.shiftRegisters &&
                    tc !in plcSnapshot.sequencers &&
                    tc !in plcSnapshot.fifos &&
                    tc !in plcSnapshot.pidLoops
                ) {
                    add("$tc.ACC")
                }
            }
            allProgramRungs.flatMap { it.outputs }.forEach { out ->
                when (out) {
                    is BslNode -> add(out.arrayTag)
                    is SqoNode -> addAll(listOf("${out.sequencerTag}.POS", "${out.sequencerTag}.OUT"))
                    is FflNode -> add("${out.fifoTag}.LEN")
                    is FfuNode -> addAll(listOf("${out.fifoTag}.LEN", "${out.fifoTag}.VAL"))
                    is PidNode -> addAll(listOf("${out.loopTag}.PV", "${out.loopTag}.SP", "${out.loopTag}.CV"))
                    else -> Unit
                }
            }
        }.distinct()

    val program: LadderProgram
        get() = LadderProgram(
            title = programTitle,
            rungs = mainRungs,
            initialBoolTags = tags
                .filter { it.kind != SandboxTagKind.ANALOG_POT && it.kind != SandboxTagKind.INT_REG }
                .associate { def -> def.name to (def.kind == SandboxTagKind.INPUT_NC) },
            initialAnalogTags = tags
                .filter { it.kind == SandboxTagKind.ANALOG_POT }
                .associate { def -> def.name to (analogValues[def.name] ?: 0) },
            initialIntTags = intRegisterTags.associateWith { intValues[it] ?: 0 },
            subroutines = subroutines,
            processModel = processModel
        )

    val addressableBoolTags: List<String>
        get() {
            val base = tags
                .filter { it.kind != SandboxTagKind.ANALOG_POT && it.kind != SandboxTagKind.INT_REG }
                .map { it.name }
                .toMutableList()
            fun collectEdgeBits(nodes: List<LadderNode>) {
                nodes.forEach { node ->
                    when (node) {
                        is OsrNode -> {
                            base += node.outputBitTag
                            base += node.storageTag
                        }
                        is OsfNode -> {
                            base += node.outputBitTag
                            base += node.storageTag
                        }
                        is OnsNode -> base += node.tag
                        is ParallelBranchNode -> node.branches.forEach(::collectEdgeBits)
                        else -> Unit
                    }
                }
            }
            allProgramRungs.forEach { rung ->
                collectEdgeBits(rung.inputs)
                rung.outputs.forEach { out ->
                    when (out) {
                        is TonNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is TofNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is RtoNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is CtuNode -> base += listOf("${out.tag}.DN", "${out.tag}.CU")
                        is CtdNode -> base += listOf("${out.tag}.DN", "${out.tag}.CD", "${out.tag}.CU")
                        is BslNode -> base += listOf("${out.arrayTag}.UL", "${out.arrayTag}.0", "${out.arrayTag}.1", "${out.arrayTag}.2", "${out.arrayTag}.3")
                        is SqoNode -> base += "${out.sequencerTag}.DN"
                        is FflNode -> base += listOf("${out.fifoTag}.EM", "${out.fifoTag}.DN")
                        is FfuNode -> base += listOf("${out.fifoTag}.EM", "${out.fifoTag}.DN")
                        else -> Unit
                    }
                }
            }
            return base.distinct()
        }

    val writableCoilTags: List<String>
        get() = tags.filter {
            it.kind in setOf(
                SandboxTagKind.COIL_BOOL,
                SandboxTagKind.LED_GREEN,
                SandboxTagKind.LED_AMBER
            )
        }.map { it.name }

    val timerAndCounterTags: List<String>
        get() = allProgramRungs.flatMap { it.outputs }.mapNotNull { out ->
            when (out) {
                is TonNode -> out.tag
                is TofNode -> out.tag
                is RtoNode -> out.tag
                is CtuNode -> out.tag
                is CtdNode -> out.tag
                is BslNode -> out.arrayTag
                is SqoNode -> out.sequencerTag
                is FflNode -> out.fifoTag
                is FfuNode -> out.fifoTag
                is PidNode -> out.loopTag
                else -> null
            }
        }.distinct()
}

data class SandboxLiveScan(
    val snapshot: PlcSnapshot = PlcSnapshot(),
    val trendChannels: List<WaveformChannelSpec> = emptyList(),
    val trendSamples: List<ScanWaveformSample> = emptyList()
)

class SandboxViewModel(
    private val sandboxRepository: SandboxProgramRepository? = null,
    private val progressRepository: ProgressRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SandboxUiState())
    val uiState: StateFlow<SandboxUiState> = _uiState.asStateFlow()

    private val _liveScan = MutableStateFlow(SandboxLiveScan())
    val liveScan: StateFlow<SandboxLiveScan> = _liveScan.asStateFlow()

    private var engine: PlcScanEngine? = null
    private var scanJob: Job? = null
    private var draftSaveJob: Job? = null
    private val pulses = MomentaryPulseGate(viewModelScope)
    private var nodeIdCounter = 100
    private var hasUserEditedSinceInit = false

    init {
        loadBlankStarter(saveDraft = false)
        if (sandboxRepository != null) {
            viewModelScope.launch {
                sandboxRepository.savedPrograms.collect { savedList ->
                    _uiState.update { it.copy(savedPrograms = savedList) }
                }
            }
            viewModelScope.launch {
                val draft = sandboxRepository.loadDraft()
                if (draft != null && !hasUserEditedSinceInit) {
                    applyWorkspaceSnapshot(
                        workspace = draft.workspace,
                        activeSavedProgramId = draft.activeSavedProgramId,
                        description = _uiState.value.savedPrograms
                            .firstOrNull { it.id == draft.activeSavedProgramId }
                            ?.description
                            .orEmpty(),
                        hasUnsavedChanges = draft.hasUnsavedChanges,
                        statusMessage = null,
                        saveDraft = false
                    )
                }
            }
        }
        if (progressRepository != null) {
            viewModelScope.launch {
                progressRepository.challengeProgressMap.collect { map ->
                    val existingSandboxKeys = map.entries
                        .filter { it.key.startsWith("sandbox_rung_") && it.value.isSolved }
                        .map { it.key }
                        .toSet()
                    if (existingSandboxKeys.isNotEmpty()) {
                        _uiState.update { cur ->
                            cur.copy(awardedMilestoneKeys = cur.awardedMilestoneKeys + existingSandboxKeys)
                        }
                    }
                }
            }
            viewModelScope.launch {
                progressRepository.userStats.collect { stats ->
                    _uiState.update { it.copy(technicianTotalXp = stats.totalXp) }
                }
            }
        }
    }

    private fun nextId(prefix: String): String {
        nodeIdCounter += 1
        return "${prefix}_$nodeIdCounter"
    }

    private fun defaultHardwareRackTags(): List<SandboxTagDef> = listOf(
        SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
        SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
        SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
        SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_G3", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_G4", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_G5", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_G6", SandboxTagKind.LED_GREEN),
        SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER),
        SandboxTagDef("LED_A2", SandboxTagKind.LED_AMBER),
        SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
        SandboxTagDef("AO_Pot_2", SandboxTagKind.ANALOG_POT),
        SandboxTagDef("Step_No", SandboxTagKind.INT_REG)
    )

    fun loadBlankStarter() = loadBlankStarter(saveDraft = true)

    private fun loadBlankStarter(saveDraft: Boolean) {
        if (saveDraft) hasUserEditedSinceInit = true
        val starterRungs = listOf(
            LadderRung(
                index = 0,
                comment = "Push Start_PB to light Green LED_G1",
                inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
            ),
            LadderRung(
                index = 1,
                comment = "Amber LED_A1 warns when AO_Pot_1 > 50%",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 50)),
                outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
            )
        )
        _uiState.update { current ->
            current.copy(
                programTitle = "Custom I/O Sandbox",
                tags = defaultHardwareRackTags(),
                mainRungs = starterRungs,
                subroutines = emptyList(),
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = ProcessPlantModel.NONE,
                highlightedRungIndex = null,
                analogValues = mapOf("AO_Pot_1" to 25, "AO_Pot_2" to 40),
                intValues = mapOf("Step_No" to 0),
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = if (saveDraft) "Loaded Starter Rung" else null
            )
        }
        rebuildEngine(preserveInputs = false)
        if (saveDraft) scheduleDraftSave()
    }

    fun startGuidedMission(missionId: String) {
        hasUserEditedSinceInit = true
        val mission = GuidedSandboxMissionCatalog.findMission(missionId)
        val blankRung = LadderRung(
            index = 0,
            comment = mission.starterComment,
            inputs = emptyList(),
            outputs = emptyList()
        )
        _uiState.update { current ->
            current.copy(
                programTitle = "Mission: ${mission.title}",
                tags = defaultHardwareRackTags(),
                mainRungs = listOf(blankRung),
                subroutines = emptyList(),
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = ProcessPlantModel.NONE,
                highlightedRungIndex = null,
                analogValues = mapOf("AO_Pot_1" to 25, "AO_Pot_2" to 25),
                intValues = emptyMap(),
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = mission.id,
                recentXpBanner = null,
                statusMessage = "Mission started: ${mission.title}"
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    fun exitGuidedMission() {
        _uiState.update {
            it.copy(
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null
            )
        }
    }

    fun dismissXpBanner() {
        _uiState.update { it.copy(recentXpBanner = null) }
    }

    fun loadAnalogLedDemo() {
        hasUserEditedSinceInit = true
        val demoRungs = listOf(
            LadderRung(
                index = 0,
                comment = "AO_Pot_1 > 20% lights LED_G1",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 20)),
                outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
            ),
            LadderRung(
                index = 1,
                comment = "AO_Pot_1 > 50% lights LED_G2",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 50)),
                outputs = listOf(OteNode(nextId("ote"), "LED_G2"))
            ),
            LadderRung(
                index = 2,
                comment = "AO_Pot_1 > 80% trips Amber LED_A1",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 80)),
                outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
            ),
            LadderRung(
                index = 3,
                comment = "AO_Pot_2 > 25% lights LED_G3",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_2", 25)),
                outputs = listOf(OteNode(nextId("ote"), "LED_G3"))
            ),
            LadderRung(
                index = 4,
                comment = "AO_Pot_2 > 60% lights LED_G4",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_2", 60)),
                outputs = listOf(OteNode(nextId("ote"), "LED_G4"))
            ),
            LadderRung(
                index = 5,
                comment = "AO_Pot_2 > 85% trips Amber LED_A2",
                inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_2", 85)),
                outputs = listOf(OteNode(nextId("ote"), "LED_A2"))
            ),
            LadderRung(
                index = 6,
                comment = "Stop_NC healthy lights LED_G5",
                inputs = listOf(XicNode(nextId("xic"), "Stop_NC")),
                outputs = listOf(OteNode(nextId("ote"), "LED_G5"))
            ),
            LadderRung(
                index = 7,
                comment = "Aux_Switch lights LED_G6",
                inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                outputs = listOf(OteNode(nextId("ote"), "LED_G6"))
            )
        )
        _uiState.update { current ->
            current.copy(
                programTitle = "LEDs & Analog Pots",
                tags = defaultHardwareRackTags(),
                mainRungs = demoRungs,
                subroutines = emptyList(),
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = ProcessPlantModel.NONE,
                highlightedRungIndex = null,
                analogValues = mapOf("AO_Pot_1" to 55, "AO_Pot_2" to 70),
                intValues = emptyMap(),
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = "Loaded LEDs & Analog Pots demo"
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    fun loadScenarioDemo(scenario: MachineScenario) {
        hasUserEditedSinceInit = true
        val demo = when (scenario) {
            MachineScenario.SORTING_DIVERTER -> QuadrupleDemo(
                title = "Sorting Diverter Rig",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Start/Stop seal-in runs main belt (LED_G1)",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = nextId("br"),
                                branches = listOf(
                                    listOf(XicNode(nextId("xic"), "Start_PB")),
                                    listOf(XicNode(nextId("xic"), "LED_G1"))
                                )
                            ),
                            XicNode(nextId("xic"), "Stop_NC")
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Aux_Switch or AO_Pot_1 > 50% diverts to Lane B (LED_G2)",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = nextId("br"),
                                branches = listOf(
                                    listOf(XicNode(nextId("xic"), "Aux_Switch")),
                                    listOf(GrtNode(nextId("grt"), "AO_Pot_1", 50))
                                )
                            )
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G2"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 25, "AO_Pot_2" to 40),
                status = "Loaded Sorting Diverter demo"
            )

            MachineScenario.BOTTLING_LINE -> QuadrupleDemo(
                title = "Bottling Line Rig",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Hold Start_PB to run 1.5s bottle fill timer",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB"), XicNode(nextId("xic"), "Stop_NC")),
                        outputs = listOf(TonNode(nextId("ton"), "Fill_Tmr", 1500L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Count each completed bottle into 4-pack batch",
                        inputs = listOf(XicNode(nextId("xic"), "Fill_Tmr.DN")),
                        outputs = listOf(CtuNode(nextId("ctu"), "Bottle_Cnt", 4))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Aux_Switch resets batch counter",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(ResNode(nextId("res"), "Bottle_Cnt"))
                    ),
                    LadderRung(
                        index = 3,
                        comment = "AO_Pot_1 > 80% triggers overflow alarm (LED_A1)",
                        inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 80)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 40, "AO_Pot_2" to 20),
                status = "Loaded Bottling Line demo"
            )

            MachineScenario.TRAFFIC_SIGNAL -> QuadrupleDemo(
                title = "Intersection Traffic Signal",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Aux_Switch + Stop_NC enable Green phase (LED_G1)",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch"), XicNode(nextId("xic"), "Stop_NC")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Press Start_PB for Amber caution override (LED_A1)",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 50, "AO_Pot_2" to 50),
                status = "Loaded Traffic Signal demo"
            )

            MachineScenario.PALLETIZER -> QuadrupleDemo(
                title = "Palletizer Station Rig",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Each Start_PB pulse loads 1 crate onto pallet (PRE 4)",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Start_PB"),
                            OsrNode(nextId("osr"), "OSR_Crate_Mem", "OSR_Crate_Bit")
                        ),
                        outputs = listOf(CtuNode(nextId("ctu"), "Batch_Cnt", 4))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Light LED_G1 when pallet is full",
                        inputs = listOf(XicNode(nextId("xic"), "Batch_Cnt.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Flip Aux_Switch to clear pallet counter",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(ResNode(nextId("res"), "Batch_Cnt"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 55, "AO_Pot_2" to 30),
                status = "Loaded Palletizer demo"
            )

            MachineScenario.TIMED_PRESS -> QuadrupleDemo(
                title = "Retentive Hydraulic Press",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Hold Start_PB to accumulate 2.0s press stroke",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB"), XicNode(nextId("xic"), "Stop_NC")),
                        outputs = listOf(RtoNode(nextId("rto"), "Press_Tmr", 2000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Press_Tmr.DN energizes clamp ready LED_G1",
                        inputs = listOf(XicNode(nextId("xic"), "Press_Tmr.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Aux_Switch resets retentive press timer",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(ResNode(nextId("res"), "Press_Tmr"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 60, "AO_Pot_2" to 35),
                status = "Loaded Hydraulic Press demo"
            )

            MachineScenario.TANK_FILL -> QuadrupleDemo(
                title = "PID Tank Level Control",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Start/Stop seal-in enables PID Tank loop (LED_G1)",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = nextId("br"),
                                branches = listOf(
                                    listOf(XicNode(nextId("xic"), "Start_PB")),
                                    listOf(XicNode(nextId("xic"), "LED_G1"))
                                )
                            ),
                            XicNode(nextId("xic"), "Stop_NC")
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "PID maintains Tank_Level_PV at AO_Pot_1 setpoint",
                        inputs = listOf(XicNode(nextId("xic"), "LED_G1")),
                        outputs = listOf(
                            PidNode(
                                id = nextId("pid"),
                                loopTag = "Tank_PID",
                                pvTag = "Tank_Level_PV",
                                spTag = "AO_Pot_1",
                                cvTag = "Valve_CV",
                                kp = 2.1f,
                                ki = 0.45f,
                                kd = 0.22f
                            )
                        )
                    ),
                    LadderRung(
                        index = 2,
                        comment = "High-level tank warning (>85%) triggers LED_A1",
                        inputs = listOf(GrtNode(nextId("grt"), "Tank_Level_PV", 85)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    ),
                    LadderRung(
                        index = 3,
                        comment = "Aux_Switch resets Tank_PID integral accumulator",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(ResNode(nextId("res"), "Tank_PID"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 65, "AO_Pot_2" to 25),
                status = "Loaded PID Tank Fill closed-loop rig",
                processModel = ProcessPlantModel.TANK_FILL,
                extraTags = listOf(
                    SandboxTagDef("Tank_Level_PV", SandboxTagKind.INT_REG),
                    SandboxTagDef("Valve_CV", SandboxTagKind.INT_REG)
                ),
                intValues = mapOf("Tank_Level_PV" to 12, "Valve_CV" to 0)
            )

            MachineScenario.CNC_STATION -> QuadrupleDemo(
                title = "CNC Spindle & Tool Changer",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Aux_Switch + Stop_NC enable Spindle (LED_G1)",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch"), XicNode(nextId("xic"), "Stop_NC")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Press Start_PB to call ToolChange subroutine (JSR)",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(
                            JsrNode(
                                id = nextId("jsr"),
                                targetRoutineId = "sub_toolchange",
                                targetRoutineName = "ToolChange"
                            )
                        )
                    )
                ),
                subroutines = listOf(
                    PlcRoutine(
                        id = "sub_toolchange",
                        name = "ToolChange",
                        kind = RoutineKind.SUBROUTINE,
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "SQO steps Tool_Cmd through pockets 1..4",
                                inputs = emptyList(),
                                outputs = listOf(
                                    SbrNode(nextId("sbr"), "ToolChange"),
                                    SqoNode(
                                        id = nextId("sqo"),
                                        sequencerTag = "Turret_SQO",
                                        destTag = "Tool_Cmd",
                                        mask = 0xFF,
                                        steps = listOf(1, 2, 3, 4)
                                    )
                                )
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Coolant_On (LED_G2) activates when Tool_Cmd > 1",
                                inputs = listOf(GrtNode(nextId("grt"), "Tool_Cmd", 1)),
                                outputs = listOf(OteNode(nextId("ote"), "LED_G2"))
                            )
                        )
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 70, "AO_Pot_2" to 40),
                status = "Loaded CNC Station with JSR ToolChange",
                processModel = ProcessPlantModel.CNC_AXIS,
                extraTags = listOf(SandboxTagDef("Tool_Cmd", SandboxTagKind.INT_REG)),
                intValues = mapOf("Tool_Cmd" to 1)
            )

            MachineScenario.CONVEYOR, MachineScenario.AUTO -> QuadrupleDemo(
                title = "Conveyor Seal-In Rig",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Start_PB seals in LED_G1; Stop_NC stops belt",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = nextId("br"),
                                branches = listOf(
                                    listOf(XicNode(nextId("xic"), "Start_PB")),
                                    listOf(XicNode(nextId("xic"), "LED_G1"))
                                )
                            ),
                            XicNode(nextId("xic"), "Stop_NC")
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "AO_Pot_1 > 75% simulates conveyor jam fault (LED_A1)",
                        inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_1", 75)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    )
                ),
                analogs = mapOf("AO_Pot_1" to 45, "AO_Pot_2" to 30),
                status = "Loaded Conveyor Seal-In demo"
            )
        }

        val combinedTags = defaultHardwareRackTags().toMutableList().apply {
            demo.extraTags.forEach { extra ->
                if (none { it.name.equals(extra.name, ignoreCase = true) }) add(extra)
            }
        }
        _uiState.update { current ->
            current.copy(
                programTitle = demo.title,
                tags = combinedTags,
                mainRungs = demo.rungs,
                subroutines = demo.subroutines,
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = demo.processModel,
                highlightedRungIndex = null,
                analogValues = demo.analogs,
                intValues = demo.intValues,
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = demo.status
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    private data class QuadrupleDemo(
        val title: String,
        val rungs: List<LadderRung>,
        val analogs: Map<String, Int>,
        val status: String,
        val subroutines: List<PlcRoutine> = emptyList(),
        val processModel: ProcessPlantModel = ProcessPlantModel.NONE,
        val extraTags: List<SandboxTagDef> = emptyList(),
        val intValues: Map<String, Int> = emptyMap()
    )

    fun loadPresetTemplate(templateId: String) {
        hasUserEditedSinceInit = true
        val template = CurriculumCatalog.findBenchTemplate(templateId)
        val combinedTags = defaultHardwareRackTags().toMutableList()
        template.ioControls.forEach { ctrl ->
            if (combinedTags.none { it.name == ctrl.tag }) {
                val kind = when (ctrl.controlType) {
                    IoControlType.MOMENTARY_NO -> SandboxTagKind.INPUT_NO
                    IoControlType.MOMENTARY_NC -> SandboxTagKind.INPUT_NC
                    IoControlType.SELECTOR_SWITCH -> SandboxTagKind.SELECTOR
                }
                combinedTags += SandboxTagDef(ctrl.tag, kind)
            }
        }
        template.program.rungs.flatMap { it.outputs }.forEach { out ->
            if (out is OteNode || out is OtlNode || out is OtuNode) {
                if (combinedTags.none { it.name == out.tag }) {
                    combinedTags += SandboxTagDef(out.tag, SandboxTagKind.COIL_BOOL)
                }
            }
        }
        _uiState.update { current ->
            current.copy(
                programTitle = template.title,
                tags = combinedTags,
                mainRungs = template.program.rungs,
                subroutines = template.program.subroutines,
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = template.program.processModel,
                highlightedRungIndex = null,
                analogValues = mapOf("AO_Pot_1" to 0, "AO_Pot_2" to 0),
                intValues = template.program.initialIntTags,
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = "Loaded preset: ${template.title}"
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    fun loadKnowledgeTemplate(template: KnowledgeTemplate) {
        hasUserEditedSinceInit = true
        val combinedTags = defaultHardwareRackTags().toMutableList()
        template.tagGuide.forEach { info ->
            if (combinedTags.none { it.name.equals(info.tag, ignoreCase = true) }) {
                combinedTags += SandboxTagDef(info.tag, info.kind)
            }
        }
        template.ioControls.forEach { ctrl ->
            if (combinedTags.none { it.name.equals(ctrl.tag, ignoreCase = true) }) {
                val kind = when (ctrl.controlType) {
                    IoControlType.MOMENTARY_NO -> SandboxTagKind.INPUT_NO
                    IoControlType.MOMENTARY_NC -> SandboxTagKind.INPUT_NC
                    IoControlType.SELECTOR_SWITCH -> SandboxTagKind.SELECTOR
                }
                combinedTags += SandboxTagDef(ctrl.tag, kind)
            }
        }
        template.program.allRoutines().flatMap { it.rungs }.flatMap { it.outputs }.forEach { out ->
            if (out is OteNode || out is OtlNode || out is OtuNode) {
                if (combinedTags.none { it.name.equals(out.tag, ignoreCase = true) }) {
                    combinedTags += SandboxTagDef(out.tag, SandboxTagKind.COIL_BOOL)
                }
            }
        }
        val initialAnalogs = mutableMapOf("AO_Pot_1" to 0, "AO_Pot_2" to 0)
        initialAnalogs.putAll(template.analogValues)

        bumpNodeCounterPast(template.program.allRoutines().flatMap { it.rungs })
        _uiState.update { current ->
            current.copy(
                programTitle = template.title,
                tags = combinedTags,
                mainRungs = template.program.rungs.mapIndexed { idx, rung -> rung.copy(index = idx) },
                subroutines = template.program.subroutines,
                activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                processModel = template.program.processModel,
                highlightedRungIndex = null,
                analogValues = initialAnalogs,
                intValues = template.program.initialIntTags,
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = "Loaded Knowledge Bank template: ${template.title}"
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    fun saveProgram(name: String, description: String = "", saveAsNew: Boolean = false) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Enter a program name to save") }
            return
        }
        val cleanDesc = description.trim()
        val current = _uiState.value
        val existingId = current.activeSavedProgramId
        val isUpdate = !saveAsNew && existingId != null
        val snapshot = current.toWorkspaceSnapshot().copy(programTitle = cleanName)

        _uiState.update {
            it.copy(
                programTitle = cleanName,
                activeSavedDescription = cleanDesc,
                hasUnsavedChanges = false,
                statusMessage = if (isUpdate) "Updated '$cleanName'" else "Saved '$cleanName'"
            )
        }

        val repo = sandboxRepository ?: return
        viewModelScope.launch {
            val savedId = if (isUpdate && existingId != null) {
                repo.updateProgram(
                    id = existingId,
                    name = cleanName,
                    description = cleanDesc,
                    workspace = snapshot
                )
                existingId
            } else {
                repo.saveNewProgram(
                    name = cleanName,
                    description = cleanDesc,
                    workspace = snapshot
                )
            }
            _uiState.update { it.copy(activeSavedProgramId = savedId, hasUnsavedChanges = false) }
            repo.saveDraft(
                workspace = snapshot,
                activeSavedProgramId = savedId,
                hasUnsavedChanges = false
            )
        }
    }

    fun loadSavedProgram(id: Long) {
        val repo = sandboxRepository ?: return
        hasUserEditedSinceInit = true
        viewModelScope.launch {
            val loaded = repo.loadProgram(id)
            if (loaded == null) {
                _uiState.update { it.copy(statusMessage = "Could not load saved program") }
                return@launch
            }
            applyWorkspaceSnapshot(
                workspace = loaded.workspace,
                activeSavedProgramId = loaded.summary.id,
                description = loaded.summary.description,
                hasUnsavedChanges = false,
                statusMessage = "Loaded '${loaded.summary.name}'",
                saveDraft = true
            )
        }
    }

    fun deleteSavedProgram(id: Long) {
        val repo = sandboxRepository ?: return
        viewModelScope.launch {
            repo.deleteProgram(id)
            _uiState.update { current ->
                val clearedActive = current.activeSavedProgramId == id
                current.copy(
                    activeSavedProgramId = if (clearedActive) null else current.activeSavedProgramId,
                    activeSavedDescription = if (clearedActive) "" else current.activeSavedDescription,
                    hasUnsavedChanges = if (clearedActive) true else current.hasUnsavedChanges,
                    statusMessage = "Deleted saved program"
                )
            }
            scheduleDraftSave()
        }
    }

    fun exportCurrentWorkspaceJson(): String =
        SandboxSerializer.encode(_uiState.value.toWorkspaceSnapshot())

    suspend fun exportSavedProgramJson(id: Long): Pair<String, String>? {
        val repo = sandboxRepository ?: return null
        val loaded = repo.loadProgram(id) ?: return null
        val json = SandboxSerializer.encode(loaded.workspace)
        return loaded.summary.name to json
    }

    fun importProgramJson(json: String, saveToLibrary: Boolean = true): Boolean {
        return when (val parsed = SandboxSerializer.evaluateImport(json)) {
            is SandboxDecodeResult.Failure -> {
                _uiState.update { it.copy(statusMessage = parsed.reason.userMessage) }
                false
            }
            is SandboxDecodeResult.Success -> {
                val decoded = parsed.snapshot
                hasUserEditedSinceInit = true
                if (saveToLibrary && sandboxRepository != null) {
                    viewModelScope.launch {
                        val savedId = sandboxRepository.saveNewProgram(
                            name = decoded.programTitle,
                            description = "Imported JSON circuit",
                            workspace = decoded
                        )
                        applyWorkspaceSnapshot(
                            workspace = decoded,
                            activeSavedProgramId = savedId,
                            description = "Imported JSON circuit",
                            hasUnsavedChanges = false,
                            statusMessage = "Imported '${decoded.programTitle}'",
                            saveDraft = true
                        )
                    }
                } else {
                    applyWorkspaceSnapshot(
                        workspace = decoded,
                        activeSavedProgramId = null,
                        description = "",
                        hasUnsavedChanges = true,
                        statusMessage = "Imported '${decoded.programTitle}'",
                        saveDraft = true
                    )
                }
                true
            }
        }
    }

    private fun applyWorkspaceSnapshot(
        workspace: SandboxWorkspaceSnapshot,
        activeSavedProgramId: Long?,
        description: String,
        hasUnsavedChanges: Boolean,
        statusMessage: String?,
        saveDraft: Boolean
    ) {
        bumpNodeCounterPast(workspace.rungs + workspace.subroutines.flatMap { it.rungs })
        val normalizedTags = workspace.tags.ifEmpty { defaultHardwareRackTags() }
        val normalizedRungs = workspace.rungs.ifEmpty {
            listOf(
                LadderRung(
                    index = 0,
                    comment = "Starter rung",
                    inputs = listOf(XicNode(nextId("xic"), normalizedTags.first().name)),
                    outputs = listOf(OteNode(nextId("ote"), normalizedTags.last().name))
                )
            )
        }.mapIndexed { idx, rung -> rung.copy(index = idx) }
        val normalizedSubs = workspace.subroutines.map { sub ->
            sub.copy(rungs = sub.rungs.mapIndexed { idx, r -> r.copy(index = idx) })
        }
        val validActiveRoutine = if (
            workspace.activeRoutineId == LadderProgram.MAIN_ROUTINE_ID ||
            normalizedSubs.any { it.id == workspace.activeRoutineId }
        ) {
            workspace.activeRoutineId
        } else {
            LadderProgram.MAIN_ROUTINE_ID
        }

        _uiState.update { current ->
            current.copy(
                programTitle = workspace.programTitle,
                tags = normalizedTags,
                mainRungs = normalizedRungs,
                subroutines = normalizedSubs,
                activeRoutineId = validActiveRoutine,
                processModel = workspace.processModel,
                highlightedRungIndex = null,
                analogValues = workspace.analogValues,
                intValues = workspace.intValues,
                inputStates = workspace.inputStates,
                forcedTags = workspace.forcedTags,
                trendSamples = emptyList(),
                selectedRungIndex = 0,
                activeSavedProgramId = activeSavedProgramId,
                activeSavedDescription = description,
                hasUnsavedChanges = hasUnsavedChanges,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = statusMessage
            )
        }
        rebuildEngine(preserveInputs = true)
        if (saveDraft) scheduleDraftSave()
    }

    private fun bumpNodeCounterPast(rungs: List<LadderRung>) {
        fun visitNode(node: LadderNode) {
            val suffix = node.id.substringAfterLast('_').toIntOrNull()
            if (suffix != null && suffix >= nodeIdCounter) {
                nodeIdCounter = suffix + 1
            }
            if (node is ParallelBranchNode) {
                node.branches.flatten().forEach(::visitNode)
            }
        }
        rungs.forEach { rung ->
            rung.inputs.forEach(::visitNode)
            rung.outputs.forEach(::visitNode)
        }
    }

    fun addTag(rawName: String, kind: SandboxTagKind) {
        hasUserEditedSinceInit = true
        val cleanName = rawName.trim()
            .replace(Regex("[^A-Za-z0-9_]+"), "_")
            .trim('_')
        if (cleanName.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Enter a valid tag name (letters, numbers, _)") }
            return
        }
        if (_uiState.value.tags.any { it.name.equals(cleanName, ignoreCase = true) }) {
            _uiState.update { it.copy(statusMessage = "Tag '$cleanName' already exists") }
            return
        }
        val newTag = SandboxTagDef(cleanName, kind)
        _uiState.update { state ->
            state.copy(
                tags = state.tags + newTag,
                analogValues = if (kind == SandboxTagKind.ANALOG_POT) {
                    state.analogValues + (cleanName to 0)
                } else {
                    state.analogValues
                },
                intValues = if (kind == SandboxTagKind.INT_REG) {
                    state.intValues + (cleanName to 0)
                } else {
                    state.intValues
                },
                hasUnsavedChanges = true,
                statusMessage = "Added tag $cleanName (${kind.shortCode})"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun removeTag(tagName: String) {
        hasUserEditedSinceInit = true
        val currentTags = _uiState.value.tags
        if (currentTags.size <= 1) {
            _uiState.update { it.copy(statusMessage = "Keep at least one tag in the table") }
            return
        }
        _uiState.update {
            it.copy(
                tags = it.tags.filterNot { t -> t.name == tagName },
                inputStates = it.inputStates - tagName,
                analogValues = it.analogValues - tagName,
                intValues = it.intValues - tagName,
                forcedTags = it.forcedTags - tagName,
                hasUnsavedChanges = true,
                statusMessage = "Removed tag $tagName"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun selectRoutine(routineId: String) {
        val state = _uiState.value
        val valid = routineId == LadderProgram.MAIN_ROUTINE_ID || state.subroutines.any { it.id == routineId }
        if (!valid) return
        _uiState.update {
            it.copy(
                activeRoutineId = routineId,
                selectedRungIndex = 0,
                highlightedRungIndex = null
            )
        }
    }

    fun addSubroutine(rawName: String) {
        hasUserEditedSinceInit = true
        val cleanName = rawName.trim()
            .replace(Regex("[^A-Za-z0-9_]+"), "_")
            .trim('_')
            .ifEmpty { "Sub_${_uiState.value.subroutines.size + 1}" }
        val newId = "sub_${cleanName.lowercase()}_${nodeIdCounter + 1}"
        nodeIdCounter += 1
        val starterRung = LadderRung(
            index = 0,
            comment = "$cleanName subroutine entry",
            inputs = emptyList(),
            outputs = listOf(
                SbrNode(nextId("sbr"), cleanName),
                OteNode(nextId("ote"), _uiState.value.writableCoilTags.firstOrNull() ?: "LED_G3")
            )
        )
        val routine = PlcRoutine(
            id = newId,
            name = cleanName,
            kind = RoutineKind.SUBROUTINE,
            rungs = listOf(starterRung)
        )
        _uiState.update {
            it.copy(
                subroutines = it.subroutines + routine,
                activeRoutineId = newId,
                selectedRungIndex = 0,
                highlightedRungIndex = null,
                hasUnsavedChanges = true,
                statusMessage = "Created subroutine $cleanName"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun renameSubroutine(routineId: String, rawName: String) {
        val cleanName = rawName.trim().replace(Regex("[^A-Za-z0-9_]+"), "_").trim('_')
        if (cleanName.isEmpty()) return
        hasUserEditedSinceInit = true
        _uiState.update { state ->
            state.copy(
                subroutines = state.subroutines.map { sub ->
                    if (sub.id == routineId) sub.copy(name = cleanName) else sub
                },
                hasUnsavedChanges = true,
                statusMessage = "Renamed subroutine to $cleanName"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun deleteSubroutine(routineId: String) {
        if (routineId == LadderProgram.MAIN_ROUTINE_ID) return
        hasUserEditedSinceInit = true
        _uiState.update { state ->
            state.copy(
                subroutines = state.subroutines.filterNot { it.id == routineId },
                activeRoutineId = if (state.activeRoutineId == routineId) LadderProgram.MAIN_ROUTINE_ID else state.activeRoutineId,
                selectedRungIndex = 0,
                highlightedRungIndex = null,
                hasUnsavedChanges = true,
                statusMessage = "Deleted subroutine"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun jumpToCrossReference(routineId: String, rungIndex: Int) {
        _uiState.update { state ->
            val targetRungs = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
                state.mainRungs
            } else {
                state.subroutines.firstOrNull { it.id == routineId }?.rungs ?: state.mainRungs
            }
            val safeIdx = rungIndex.coerceIn(0, (targetRungs.size - 1).coerceAtLeast(0))
            state.copy(
                activeRoutineId = routineId,
                selectedRungIndex = safeIdx,
                highlightedRungIndex = safeIdx,
                statusMessage = "Jumped to R${safeIdx.toString().padStart(4, '0')}"
            )
        }
    }

    fun toggleUltraCompactMode() {
        _uiState.update { it.copy(ultraCompactMode = !it.ultraCompactMode) }
    }

    fun setProcessModel(model: ProcessPlantModel) {
        hasUserEditedSinceInit = true
        _uiState.update {
            it.copy(
                processModel = model,
                hasUnsavedChanges = true,
                statusMessage = "Plant model: ${model.name}"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun clearWatchdogFault() {
        engine?.clearWatchdogFault()
        val snap = engine?.stepScan(0L) ?: _uiState.value.plcSnapshot
        _uiState.update {
            it.copy(
                plcSnapshot = snap,
                statusMessage = "Watchdog fault cleared"
            )
        }
        publishLive(snap)
    }

    fun updatePidTuning(loopTag: String, kp: Float, ki: Float, kd: Float) {
        hasUserEditedSinceInit = true
        engine?.updatePidTuning(loopTag, kp, ki, kd)
        fun updatePidList(rungs: List<LadderRung>): List<LadderRung> = rungs.map { rung ->
            rung.copy(outputs = rung.outputs.map { out ->
                if (out is PidNode && out.loopTag == loopTag) {
                    out.copy(kp = kp, ki = ki, kd = kd)
                } else {
                    out
                }
            })
        }
        _uiState.update { state ->
            state.copy(
                mainRungs = updatePidList(state.mainRungs),
                subroutines = state.subroutines.map { it.copy(rungs = updatePidList(it.rungs)) },
                hasUnsavedChanges = true
            )
        }
        scheduleDraftSave()
    }

    fun selectRung(index: Int) {
        _uiState.update {
            it.copy(
                selectedRungIndex = index.coerceIn(0, (it.rungs.size - 1).coerceAtLeast(0)),
                highlightedRungIndex = null
            )
        }
        evaluateGuidedMissionAndAwardXp(_liveScan.value.snapshot)
    }

    fun addRung(comment: String = "New rung logic") {
        hasUserEditedSinceInit = true
        val current = _uiState.value
        val nextIndex = current.rungs.size
        val isGuided = current.activeMissionId != null && current.activeRoutineId == LadderProgram.MAIN_ROUTINE_ID
        val newRung = if (isGuided) {
            LadderRung(
                index = nextIndex,
                comment = "Rung $nextIndex (Guided)",
                inputs = emptyList(),
                outputs = emptyList()
            )
        } else {
            val defaultInputTag = current.addressableBoolTags.firstOrNull() ?: "Start_PB"
            val defaultOutputTag = current.writableCoilTags.firstOrNull()
                ?: current.tags.firstOrNull()?.name ?: "LED_G1"
            LadderRung(
                index = nextIndex,
                comment = comment.ifBlank { "Rung $nextIndex" },
                inputs = listOf(XicNode(nextId("xic"), defaultInputTag)),
                outputs = listOf(OteNode(nextId("ote"), defaultOutputTag))
            )
        }
        _uiState.update { state ->
            state.withActiveRoutineRungs(state.rungs + newRung).copy(
                selectedRungIndex = nextIndex,
                hasUnsavedChanges = true,
                statusMessage = "Added Rung ${nextIndex.toString().padStart(4, '0')}"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun deleteRung(index: Int) {
        hasUserEditedSinceInit = true
        val current = _uiState.value
        if (current.rungs.size <= 1) {
            _uiState.update { it.copy(statusMessage = "At least one rung is required") }
            return
        }
        val updated = current.rungs.filterIndexed { i, _ -> i != index }
            .mapIndexed { newIdx, rung -> rung.copy(index = newIdx) }
        _uiState.update { state ->
            state.withActiveRoutineRungs(updated).copy(
                selectedRungIndex = index.coerceIn(0, updated.lastIndex),
                hasUnsavedChanges = true,
                statusMessage = "Deleted rung"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun moveRung(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value
        if (fromIndex == toIndex) return
        if (fromIndex !in current.rungs.indices || toIndex !in current.rungs.indices) return
        hasUserEditedSinceInit = true
        val reordered = current.rungs.toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)
        val reindexed = reordered.mapIndexed { idx, rung -> rung.copy(index = idx) }
        _uiState.update { state ->
            state.withActiveRoutineRungs(reindexed).copy(
                selectedRungIndex = toIndex,
                hasUnsavedChanges = true,
                statusMessage = "Moved rung to R${toIndex.toString().padStart(4, '0')}"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun duplicateRung(index: Int) {
        val current = _uiState.value
        val source = current.rungs.getOrNull(index) ?: return
        hasUserEditedSinceInit = true
        val cloned = LadderRung(
            index = index + 1,
            comment = if (source.comment.isBlank()) "Copy of R$index" else "${source.comment} (Copy)",
            inputs = source.inputs.map(::cloneInputNode),
            outputs = source.outputs.map(::cloneOutputNode)
        )
        val inserted = current.rungs.toMutableList().apply { add(index + 1, cloned) }
            .mapIndexed { idx, rung -> rung.copy(index = idx) }
        _uiState.update { state ->
            state.withActiveRoutineRungs(inserted).copy(
                selectedRungIndex = index + 1,
                hasUnsavedChanges = true,
                statusMessage = "Duplicated R${index.toString().padStart(4, '0')}"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun updateRungComment(index: Int, comment: String) {
        val current = _uiState.value
        if (index !in current.rungs.indices) return
        hasUserEditedSinceInit = true
        val clean = comment.trim()
        updateRung(index) { it.copy(comment = clean) }
        _uiState.update {
            it.copy(
                hasUnsavedChanges = true,
                statusMessage = "Updated R${index.toString().padStart(4, '0')} comment"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    private fun cloneInputNode(node: LadderNode): LadderNode = when (node) {
        is XicNode -> node.copy(id = nextId("xic"))
        is XioNode -> node.copy(id = nextId("xio"))
        is OsrNode -> node.copy(id = nextId("osr"))
        is OsfNode -> node.copy(id = nextId("osf"))
        is OnsNode -> node.copy(id = nextId("ons"))
        is GrtNode -> node.copy(id = nextId("grt"))
        is LesNode -> node.copy(id = nextId("les"))
        is EquNode -> node.copy(id = nextId("equ"))
        is LimNode -> node.copy(id = nextId("lim"))
        is ParallelBranchNode -> node.copy(
            id = nextId("br"),
            branches = node.branches.map { branch -> branch.map(::cloneInputNode) }
        )
        is OutputInstruction -> cloneOutputNode(node)
    }

    private fun cloneOutputNode(out: OutputInstruction): OutputInstruction = when (out) {
        is OteNode -> out.copy(id = nextId("ote"))
        is OtlNode -> out.copy(id = nextId("otl"))
        is OtuNode -> out.copy(id = nextId("otu"))
        is TonNode -> out.copy(id = nextId("ton"))
        is TofNode -> out.copy(id = nextId("tof"))
        is RtoNode -> out.copy(id = nextId("rto"))
        is CtuNode -> out.copy(id = nextId("ctu"))
        is CtdNode -> out.copy(id = nextId("ctd"))
        is ResNode -> out.copy(id = nextId("res"))
        is MovNode -> out.copy(id = nextId("mov"))
        is MathNode -> out.copy(id = nextId("math"))
        is JsrNode -> out.copy(id = nextId("jsr"))
        is SbrNode -> out.copy(id = nextId("sbr"))
        is LblNode -> out.copy(id = nextId("lbl"))
        is JmpNode -> out.copy(id = nextId("jmp"))
        is BslNode -> out.copy(id = nextId("bsl"))
        is SqoNode -> out.copy(id = nextId("sqo"))
        is FflNode -> out.copy(id = nextId("ffl"))
        is FfuNode -> out.copy(id = nextId("ffu"))
        is PidNode -> out.copy(id = nextId("pid"))
    }

    fun insertPattern(pattern: LadderPattern, replaceWorkspace: Boolean = false) {
        hasUserEditedSinceInit = true
        val current = _uiState.value
        val mergedTags = current.tags.toMutableList()
        val nextAnalogs = current.analogValues.toMutableMap()
        val nextInts = current.intValues.toMutableMap()

        pattern.requiredTags.forEach { req ->
            if (mergedTags.none { it.name.equals(req.name, ignoreCase = true) }) {
                mergedTags += req
                if (req.kind == SandboxTagKind.ANALOG_POT) {
                    nextAnalogs.putIfAbsent(req.name, 0)
                } else if (req.kind == SandboxTagKind.INT_REG) {
                    nextInts.putIfAbsent(req.name, 0)
                }
            }
        }

        val startIndex = if (replaceWorkspace) 0 else current.rungs.size
        val builtRungs = pattern.buildRungs(startIndex, ::nextId)
        val nextRungs = if (replaceWorkspace) builtRungs else current.rungs + builtRungs

        _uiState.update { state ->
            val updatedState = if (replaceWorkspace) {
                state.copy(
                    programTitle = pattern.title,
                    mainRungs = nextRungs,
                    subroutines = emptyList(),
                    activeRoutineId = LadderProgram.MAIN_ROUTINE_ID,
                    processModel = ProcessPlantModel.NONE,
                    trendSamples = emptyList()
                )
            } else {
                state.withActiveRoutineRungs(nextRungs)
            }
            updatedState.copy(
                tags = mergedTags,
                analogValues = nextAnalogs,
                intValues = nextInts,
                selectedRungIndex = startIndex.coerceIn(0, nextRungs.lastIndex),
                highlightedRungIndex = null,
                activeSavedProgramId = if (replaceWorkspace) null else state.activeSavedProgramId,
                activeSavedDescription = if (replaceWorkspace) "" else state.activeSavedDescription,
                hasUnsavedChanges = true,
                statusMessage = if (replaceWorkspace) {
                    "Loaded pattern: ${pattern.title}"
                } else {
                    "Dropped ${pattern.title} (+${builtRungs.size} rung${if (builtRungs.size > 1) "s" else ""})"
                }
            )
        }
        rebuildEngine(preserveInputs = !replaceWorkspace)
        scheduleDraftSave()
    }

    fun addInputElement(
        rungIndex: Int,
        inputType: SandboxInputType,
        tag: String,
        targetBranchSlot: Int? = null,
        compareThreshold: Int = 50,
        osrStorageTag: String? = null,
        compareHighLimit: Int = 75
    ) {
        hasUserEditedSinceInit = true
        val newNode: LadderNode = when (inputType) {
            SandboxInputType.XIC -> XicNode(nextId("xic"), tag)
            SandboxInputType.XIO -> XioNode(nextId("xio"), tag)
            SandboxInputType.OSR -> {
                val outTag = tag.ifBlank { "OneShot_${nodeIdCounter + 1}" }
                val cleanStorage = osrStorageTag
                    ?.trim()
                    ?.replace(Regex("[^A-Za-z0-9_]+"), "_")
                    ?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: "OSR_SB_${nodeIdCounter + 1}"
                if (_uiState.value.tags.none { it.name.equals(outTag, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(tags = it.tags + SandboxTagDef(outTag, SandboxTagKind.COIL_BOOL))
                    }
                }
                OsrNode(nextId("osr"), storageTag = cleanStorage, outputBitTag = outTag)
            }
            SandboxInputType.OSF -> {
                val outTag = tag.ifBlank { "FallShot_${nodeIdCounter + 1}" }
                val cleanStorage = osrStorageTag
                    ?.trim()
                    ?.replace(Regex("[^A-Za-z0-9_]+"), "_")
                    ?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: "OSF_SB_${nodeIdCounter + 1}"
                if (_uiState.value.tags.none { it.name.equals(outTag, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(tags = it.tags + SandboxTagDef(outTag, SandboxTagKind.COIL_BOOL))
                    }
                }
                OsfNode(nextId("osf"), storageTag = cleanStorage, outputBitTag = outTag)
            }
            SandboxInputType.ONS -> {
                val edgeTag = osrStorageTag?.trim()?.replace(Regex("[^A-Za-z0-9_]+"), "_")?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: tag.ifBlank { "ONS_${nodeIdCounter + 1}" }
                OnsNode(nextId("ons"), tag = edgeTag)
            }
            SandboxInputType.GRT -> GrtNode(nextId("grt"), tag, compareThreshold)
            SandboxInputType.LES -> LesNode(nextId("les"), tag, compareThreshold)
            SandboxInputType.EQU -> EquNode(nextId("equ"), tag, compareThreshold)
            SandboxInputType.LIM -> LimNode(nextId("lim"), tag, compareThreshold, compareHighLimit)
        }
        updateRung(rungIndex) { rung ->
            if (targetBranchSlot == null) {
                rung.copy(inputs = rung.inputs + newNode)
            } else {
                val brIdx = rung.inputs.indexOfFirst { it is ParallelBranchNode }
                if (brIdx == -1) {
                    rung.copy(inputs = rung.inputs + newNode)
                } else {
                    val branchNode = rung.inputs[brIdx] as ParallelBranchNode
                    val updatedBranches = branchNode.branches.mapIndexed { bIdx, list ->
                        if (bIdx == targetBranchSlot) list + newNode else list
                    }
                    val updatedInputs = rung.inputs.toMutableList().apply {
                        set(brIdx, branchNode.copy(branches = updatedBranches))
                    }
                    rung.copy(inputs = updatedInputs)
                }
            }
        }
        val statusTag = when (newNode) {
            is OsrNode -> "${newNode.storageTag} -> ${newNode.outputBitTag}"
            is OsfNode -> "${newNode.storageTag} -> ${newNode.outputBitTag}"
            is OnsNode -> newNode.tag
            else -> tag
        }
        _uiState.update { it.copy(hasUnsavedChanges = true, statusMessage = "Added ${inputType.mnemonic}($statusTag)") }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun addParallelBranchToRung(rungIndex: Int, branchTagA: String, branchTagB: String) {
        hasUserEditedSinceInit = true
        updateRung(rungIndex) { rung ->
            val branch = ParallelBranchNode(
                id = nextId("br"),
                branches = listOf(
                    listOf(XicNode(nextId("b1"), branchTagA)),
                    listOf(XicNode(nextId("b2"), branchTagB))
                )
            )
            rung.copy(inputs = rung.inputs + branch)
        }
        _uiState.update { it.copy(hasUnsavedChanges = true, statusMessage = "Added parallel OR branch") }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun removeInputElement(rungIndex: Int, nodeId: String) {
        hasUserEditedSinceInit = true
        updateRung(rungIndex) { rung ->
            val cleaned = rung.inputs.mapNotNull { node ->
                when (node) {
                    is ParallelBranchNode -> {
                        if (node.id == nodeId) {
                            null
                        } else {
                            val nextBranches = node.branches.map { branch ->
                                branch.filterNot { it.id == nodeId }
                            }.filter { it.isNotEmpty() }
                            if (nextBranches.isEmpty()) null else node.copy(branches = nextBranches)
                        }
                    }
                    else -> if (node.id == nodeId) null else node
                }
            }
            rung.copy(inputs = cleaned)
        }
        _uiState.update { it.copy(hasUnsavedChanges = true) }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun addOutputElement(
        rungIndex: Int,
        outputType: SandboxOutputType,
        tagName: String,
        presetValue: Long = 1500L,
        movSourceTag: String? = null,
        mathSourceBTag: String? = null,
        mathSourceBLiteral: Int = 1,
        sqoSteps: List<Int> = listOf(1, 2, 4, 8),
        sqoMask: Int = 0xFF,
        pidSpTag: String? = null,
        pidCvTag: String? = null
    ) {
        hasUserEditedSinceInit = true
        val isMath = outputType in setOf(
            SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
        )
        val cleanTag = tagName.trim().replace(Regex("[^A-Za-z0-9_]+"), "_").trim('_')
            .ifEmpty {
                when {
                    outputType == SandboxOutputType.MOV -> "Step_No"
                    isMath -> "Scaled_Val"
                    outputType == SandboxOutputType.JSR -> _uiState.value.subroutines.firstOrNull()?.name ?: "Sub_1"
                    outputType == SandboxOutputType.SBR -> "Sub_1"
                    outputType == SandboxOutputType.LBL || outputType == SandboxOutputType.JMP -> "STEP_1"
                    outputType == SandboxOutputType.BSL -> "Conveyor_SR"
                    outputType == SandboxOutputType.SQO -> "Step_SQO"
                    outputType == SandboxOutputType.FFL || outputType == SandboxOutputType.FFU -> "Part_Queue"
                    outputType == SandboxOutputType.PID -> "Tank_PID"
                    else -> "Out_1"
                }
            }

        val state = _uiState.value
        val newOut: OutputInstruction = when (outputType) {
            SandboxOutputType.OTE -> OteNode(nextId("ote"), cleanTag)
            SandboxOutputType.OTL -> OtlNode(nextId("otl"), cleanTag)
            SandboxOutputType.OTU -> OtuNode(nextId("otu"), cleanTag)
            SandboxOutputType.TON -> TonNode(nextId("ton"), cleanTag, presetValue.coerceIn(200L, 10000L))
            SandboxOutputType.TOF -> TofNode(nextId("tof"), cleanTag, presetValue.coerceIn(200L, 10000L))
            SandboxOutputType.RTO -> RtoNode(nextId("rto"), cleanTag, presetValue.coerceIn(200L, 60000L))
            SandboxOutputType.CTU -> CtuNode(nextId("ctu"), cleanTag, presetValue.toInt().coerceIn(1, 99))
            SandboxOutputType.CTD -> CtdNode(nextId("ctd"), cleanTag, presetValue.toInt().coerceIn(0, 99))
            SandboxOutputType.RES -> ResNode(nextId("res"), cleanTag)
            SandboxOutputType.MOV -> MovNode(
                id = nextId("mov"),
                sourceTag = movSourceTag?.takeIf { it.isNotBlank() },
                sourceLiteral = presetValue.toInt(),
                destTag = cleanTag
            )
            SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV -> {
                val op = when (outputType) {
                    SandboxOutputType.ADD -> MathOp.ADD
                    SandboxOutputType.SUB -> MathOp.SUB
                    SandboxOutputType.MUL -> MathOp.MUL
                    else -> MathOp.DIV
                }
                MathNode(
                    id = nextId("math"),
                    op = op,
                    sourceATag = movSourceTag?.takeIf { it.isNotBlank() },
                    sourceALiteral = presetValue.toInt(),
                    sourceBTag = mathSourceBTag?.takeIf { it.isNotBlank() },
                    sourceBLiteral = mathSourceBLiteral,
                    destTag = cleanTag
                )
            }
            SandboxOutputType.JSR -> {
                val sub = state.subroutines.firstOrNull {
                    it.id == cleanTag || it.name.equals(cleanTag, ignoreCase = true)
                }
                JsrNode(
                    id = nextId("jsr"),
                    targetRoutineId = sub?.id ?: cleanTag,
                    targetRoutineName = sub?.name ?: cleanTag
                )
            }
            SandboxOutputType.SBR -> SbrNode(nextId("sbr"), cleanTag)
            SandboxOutputType.LBL -> LblNode(nextId("lbl"), cleanTag)
            SandboxOutputType.JMP -> JmpNode(nextId("jmp"), cleanTag)
            SandboxOutputType.BSL -> BslNode(
                id = nextId("bsl"),
                arrayTag = cleanTag,
                bitTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "Start_PB",
                length = presetValue.toInt().coerceIn(4, 16)
            )
            SandboxOutputType.SQO -> SqoNode(
                id = nextId("sqo"),
                sequencerTag = cleanTag,
                destTag = mathSourceBTag?.takeIf { it.isNotBlank() } ?: "Step_No",
                mask = sqoMask,
                steps = sqoSteps.ifEmpty { listOf(1, 2, 4, 8) }
            )
            SandboxOutputType.FFL -> FflNode(
                id = nextId("ffl"),
                fifoTag = cleanTag,
                sourceTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "AO_Pot_1",
                capacity = presetValue.toInt().coerceIn(2, 16)
            )
            SandboxOutputType.FFU -> FfuNode(
                id = nextId("ffu"),
                fifoTag = cleanTag,
                destTag = mathSourceBTag?.takeIf { it.isNotBlank() } ?: "Step_No",
                capacity = presetValue.toInt().coerceIn(2, 16)
            )
            SandboxOutputType.PID -> PidNode(
                id = nextId("pid"),
                loopTag = cleanTag,
                pvTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "Tank_Level_PV",
                spTag = pidSpTag?.takeIf { it.isNotBlank() } ?: "AO_Pot_1",
                cvTag = pidCvTag?.takeIf { it.isNotBlank() } ?: "Valve_CV"
            )
        }

        val shouldRegisterBool = outputType in setOf(
            SandboxOutputType.OTE, SandboxOutputType.OTL, SandboxOutputType.OTU
        )
        if (shouldRegisterBool && _uiState.value.tags.none { it.name == cleanTag }) {
            _uiState.update {
                it.copy(tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.COIL_BOOL))
            }
        } else if ((outputType == SandboxOutputType.MOV || isMath) && _uiState.value.tags.none { it.name == cleanTag }) {
            _uiState.update {
                it.copy(
                    tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.INT_REG),
                    intValues = it.intValues + (cleanTag to 0)
                )
            }
        } else if (outputType == SandboxOutputType.PID) {
            val pid = newOut as PidNode
            listOf(pid.pvTag, pid.cvTag).forEach { regTag ->
                if (_uiState.value.tags.none { it.name == regTag }) {
                    _uiState.update {
                        it.copy(
                            tags = it.tags + SandboxTagDef(regTag, SandboxTagKind.INT_REG),
                            intValues = it.intValues + (regTag to 0)
                        )
                    }
                }
            }
        } else if (outputType in setOf(SandboxOutputType.SQO, SandboxOutputType.FFU)) {
            val destTag = (newOut as? SqoNode)?.destTag ?: (newOut as FfuNode).destTag
            if (_uiState.value.tags.none { it.name == destTag }) {
                _uiState.update {
                    it.copy(
                        tags = it.tags + SandboxTagDef(destTag, SandboxTagKind.INT_REG),
                        intValues = it.intValues + (destTag to 0)
                    )
                }
            }
        }

        updateRung(rungIndex) { rung ->
            rung.copy(outputs = rung.outputs + newOut)
        }
        _uiState.update { it.copy(hasUnsavedChanges = true, statusMessage = "Added ${outputType.mnemonic}($cleanTag)") }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun removeOutputElement(rungIndex: Int, outputId: String) {
        hasUserEditedSinceInit = true
        val targetRung = _uiState.value.rungs.getOrNull(rungIndex) ?: return
        if (targetRung.outputs.size <= 1) {
            _uiState.update { it.copy(statusMessage = "Rung needs at least one output instruction") }
            return
        }
        updateRung(rungIndex) { rung ->
            rung.copy(outputs = rung.outputs.filterNot { it.id == outputId })
        }
        _uiState.update { it.copy(hasUnsavedChanges = true) }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun editInputNode(
        rungIndex: Int,
        nodeId: String,
        inputType: SandboxInputType,
        tag: String,
        compareThreshold: Int = 50,
        osrStorageTag: String? = null,
        compareHighLimit: Int = 75
    ) {
        hasUserEditedSinceInit = true
        val cleanTag = tag.trim().ifEmpty { "Start_PB" }
        val replacement: LadderNode = when (inputType) {
            SandboxInputType.XIC -> XicNode(nodeId, cleanTag)
            SandboxInputType.XIO -> XioNode(nodeId, cleanTag)
            SandboxInputType.OSR -> {
                val cleanStorage = osrStorageTag
                    ?.trim()
                    ?.replace(Regex("[^A-Za-z0-9_]+"), "_")
                    ?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: "OSR_SB_${nodeIdCounter + 1}"
                if (_uiState.value.tags.none { it.name.equals(cleanTag, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.COIL_BOOL))
                    }
                }
                OsrNode(nodeId, storageTag = cleanStorage, outputBitTag = cleanTag)
            }
            SandboxInputType.OSF -> {
                val cleanStorage = osrStorageTag
                    ?.trim()
                    ?.replace(Regex("[^A-Za-z0-9_]+"), "_")
                    ?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: "OSF_SB_${nodeIdCounter + 1}"
                if (_uiState.value.tags.none { it.name.equals(cleanTag, ignoreCase = true) }) {
                    _uiState.update {
                        it.copy(tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.COIL_BOOL))
                    }
                }
                OsfNode(nodeId, storageTag = cleanStorage, outputBitTag = cleanTag)
            }
            SandboxInputType.ONS -> {
                val edgeTag = osrStorageTag?.trim()?.replace(Regex("[^A-Za-z0-9_]+"), "_")?.trim('_')
                    ?.takeIf { it.isNotEmpty() }
                    ?: cleanTag
                OnsNode(nodeId, tag = edgeTag)
            }
            SandboxInputType.GRT -> GrtNode(nodeId, cleanTag, compareThreshold)
            SandboxInputType.LES -> LesNode(nodeId, cleanTag, compareThreshold)
            SandboxInputType.EQU -> EquNode(nodeId, cleanTag, compareThreshold)
            SandboxInputType.LIM -> LimNode(nodeId, cleanTag, compareThreshold, compareHighLimit)
        }
        updateRung(rungIndex) { rung ->
            rung.copy(inputs = mapInputNodes(rung.inputs) { existing ->
                if (existing.id == nodeId) replacement else existing
            })
        }
        val statusTag = when (replacement) {
            is OsrNode -> "${replacement.storageTag} -> ${replacement.outputBitTag}"
            is OsfNode -> "${replacement.storageTag} -> ${replacement.outputBitTag}"
            is OnsNode -> replacement.tag
            else -> cleanTag
        }
        _uiState.update {
            it.copy(
                hasUnsavedChanges = true,
                statusMessage = "Updated ${inputType.mnemonic}($statusTag)"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    fun editOutputNode(
        rungIndex: Int,
        outputId: String,
        outputType: SandboxOutputType,
        tagName: String,
        presetValue: Long = 1500L,
        movSourceTag: String? = null,
        mathSourceBTag: String? = null,
        mathSourceBLiteral: Int = 1,
        sqoSteps: List<Int> = listOf(1, 2, 4, 8),
        sqoMask: Int = 0xFF,
        pidSpTag: String? = null,
        pidCvTag: String? = null
    ) {
        hasUserEditedSinceInit = true
        val isMath = outputType in setOf(
            SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
        )
        val cleanTag = tagName.trim().replace(Regex("[^A-Za-z0-9_]+"), "_").trim('_')
            .ifEmpty {
                when {
                    outputType == SandboxOutputType.MOV -> "Step_No"
                    isMath -> "Scaled_Val"
                    else -> "Out_1"
                }
            }

        val state = _uiState.value
        val updatedOut: OutputInstruction = when (outputType) {
            SandboxOutputType.OTE -> OteNode(outputId, cleanTag)
            SandboxOutputType.OTL -> OtlNode(outputId, cleanTag)
            SandboxOutputType.OTU -> OtuNode(outputId, cleanTag)
            SandboxOutputType.TON -> TonNode(outputId, cleanTag, presetValue.coerceIn(200L, 10000L))
            SandboxOutputType.TOF -> TofNode(outputId, cleanTag, presetValue.coerceIn(200L, 10000L))
            SandboxOutputType.RTO -> RtoNode(outputId, cleanTag, presetValue.coerceIn(200L, 60000L))
            SandboxOutputType.CTU -> CtuNode(outputId, cleanTag, presetValue.toInt().coerceIn(1, 99))
            SandboxOutputType.CTD -> CtdNode(outputId, cleanTag, presetValue.toInt().coerceIn(0, 99))
            SandboxOutputType.RES -> ResNode(outputId, cleanTag)
            SandboxOutputType.MOV -> MovNode(
                id = outputId,
                sourceTag = movSourceTag?.takeIf { it.isNotBlank() },
                sourceLiteral = presetValue.toInt(),
                destTag = cleanTag
            )
            SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV -> {
                val op = when (outputType) {
                    SandboxOutputType.ADD -> MathOp.ADD
                    SandboxOutputType.SUB -> MathOp.SUB
                    SandboxOutputType.MUL -> MathOp.MUL
                    else -> MathOp.DIV
                }
                MathNode(
                    id = outputId,
                    op = op,
                    sourceATag = movSourceTag?.takeIf { it.isNotBlank() },
                    sourceALiteral = presetValue.toInt(),
                    sourceBTag = mathSourceBTag?.takeIf { it.isNotBlank() },
                    sourceBLiteral = mathSourceBLiteral,
                    destTag = cleanTag
                )
            }
            SandboxOutputType.JSR -> {
                val sub = state.subroutines.firstOrNull {
                    it.id == cleanTag || it.name.equals(cleanTag, ignoreCase = true)
                }
                JsrNode(
                    id = outputId,
                    targetRoutineId = sub?.id ?: cleanTag,
                    targetRoutineName = sub?.name ?: cleanTag
                )
            }
            SandboxOutputType.SBR -> SbrNode(outputId, cleanTag)
            SandboxOutputType.LBL -> LblNode(outputId, cleanTag)
            SandboxOutputType.JMP -> JmpNode(outputId, cleanTag)
            SandboxOutputType.BSL -> BslNode(
                id = outputId,
                arrayTag = cleanTag,
                bitTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "Start_PB",
                length = presetValue.toInt().coerceIn(4, 16)
            )
            SandboxOutputType.SQO -> SqoNode(
                id = outputId,
                sequencerTag = cleanTag,
                destTag = mathSourceBTag?.takeIf { it.isNotBlank() } ?: "Step_No",
                mask = sqoMask,
                steps = sqoSteps.ifEmpty { listOf(1, 2, 4, 8) }
            )
            SandboxOutputType.FFL -> FflNode(
                id = outputId,
                fifoTag = cleanTag,
                sourceTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "AO_Pot_1",
                capacity = presetValue.toInt().coerceIn(2, 16)
            )
            SandboxOutputType.FFU -> FfuNode(
                id = outputId,
                fifoTag = cleanTag,
                destTag = mathSourceBTag?.takeIf { it.isNotBlank() } ?: "Step_No",
                capacity = presetValue.toInt().coerceIn(2, 16)
            )
            SandboxOutputType.PID -> PidNode(
                id = outputId,
                loopTag = cleanTag,
                pvTag = movSourceTag?.takeIf { it.isNotBlank() } ?: "Tank_Level_PV",
                spTag = pidSpTag?.takeIf { it.isNotBlank() } ?: "AO_Pot_1",
                cvTag = pidCvTag?.takeIf { it.isNotBlank() } ?: "Valve_CV"
            )
        }

        val shouldRegisterBool = outputType in setOf(
            SandboxOutputType.OTE, SandboxOutputType.OTL, SandboxOutputType.OTU
        )
        if (shouldRegisterBool && _uiState.value.tags.none { it.name.equals(cleanTag, ignoreCase = true) }) {
            _uiState.update {
                it.copy(tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.COIL_BOOL))
            }
        } else if ((outputType == SandboxOutputType.MOV || isMath) && _uiState.value.tags.none { it.name.equals(cleanTag, ignoreCase = true) }) {
            _uiState.update {
                it.copy(
                    tags = it.tags + SandboxTagDef(cleanTag, SandboxTagKind.INT_REG),
                    intValues = it.intValues + (cleanTag to 0)
                )
            }
        }

        updateRung(rungIndex) { rung ->
            rung.copy(outputs = rung.outputs.map { out ->
                if (out.id == outputId) updatedOut else out
            })
        }
        _uiState.update {
            it.copy(
                hasUnsavedChanges = true,
                statusMessage = "Updated ${outputType.mnemonic}($cleanTag)"
            )
        }
        rebuildEngine(preserveInputs = true)
        scheduleDraftSave()
    }

    private fun mapInputNodes(
        nodes: List<LadderNode>,
        transform: (LadderNode) -> LadderNode
    ): List<LadderNode> = nodes.map { node ->
        when (node) {
            is ParallelBranchNode -> node.copy(
                branches = node.branches.map { branch -> mapInputNodes(branch, transform) }
            )
            else -> transform(node)
        }
    }

    fun setIoState(tag: String, value: Boolean) {
        pulses.cancel(tag)
        hasUserEditedSinceInit = true
        engine?.setInputTag(tag, value)
        val isMaintainedSelector = _uiState.value.tags.any {
            it.name == tag && it.kind == SandboxTagKind.SELECTOR
        }
        _uiState.update {
            it.copy(
                inputStates = it.inputStates + (tag to value),
                hasUnsavedChanges = if (isMaintainedSelector) true else it.hasUnsavedChanges
            )
        }
        if (!_uiState.value.isScanning) {
            stepSingleScan()
        }
        if (isMaintainedSelector) {
            scheduleDraftSave()
        }
    }

    fun setAnalogValue(tag: String, percent: Int) {
        hasUserEditedSinceInit = true
        val clamped = percent.coerceIn(0, 100)
        engine?.setAnalogTag(tag, clamped)
        _uiState.update {
            it.copy(
                analogValues = it.analogValues + (tag to clamped),
                hasUnsavedChanges = true
            )
        }
        if (!_uiState.value.isScanning) {
            stepSingleScan()
        }
        scheduleDraftSave()
    }

    fun pulseIo(tag: String, activeValue: Boolean) {
        pulses.pulse(
            tag = tag,
            holdMillis = 650L,
            press = { setIoState(tag, activeValue) },
            release = { setIoState(tag, !activeValue) }
        )
    }

    fun toggleScanning() {
        val next = !_uiState.value.isScanning
        _uiState.update { it.copy(isScanning = next) }
        if (next) {
            startScanLoop()
        } else {
            stopScanLoop()
        }
    }

    fun stepSingleScan() {
        val currentEngine = engine ?: return
        val snap = currentEngine.stepScan(50L)
        _uiState.update { state ->
            val channels = state.trendChannels.ifEmpty {
                WaveformChannelExtractor.extractChannels(state.rungs, snap, state.program, maxChannels = 10)
            }
            val nextSamples = WaveformChannelExtractor.appendSample(
                history = state.trendSamples,
                channels = channels,
                snapshot = snap,
                maxHistory = WaveformChannelExtractor.MAX_TREND_SAMPLES
            )
            state.copy(
                plcSnapshot = snap,
                trendChannels = channels,
                trendSamples = nextSamples
            )
        }
        val published = _uiState.value
        publishLive(published.plcSnapshot, published.trendChannels, published.trendSamples)
        evaluateGuidedMissionAndAwardXp(published.plcSnapshot)
    }

    fun setTagForce(tag: String, value: Boolean?) {
        hasUserEditedSinceInit = true
        engine?.setForce(tag, value)
        val snap = engine?.stepScan(0L) ?: _uiState.value.plcSnapshot
        _uiState.update { current ->
            val nextForces = if (value == null) {
                current.forcedTags - tag
            } else {
                current.forcedTags + (tag to value)
            }
            val msg = when (value) {
                true -> "Forced $tag ON (1)"
                false -> "Forced $tag OFF (0)"
                null -> "Cleared force on $tag"
            }
            current.copy(
                forcedTags = nextForces,
                plcSnapshot = snap,
                hasUnsavedChanges = true,
                statusMessage = msg
            )
        }
        publishLive(snap)
        scheduleDraftSave()
    }

    fun clearAllForces() {
        hasUserEditedSinceInit = true
        engine?.clearAllForces()
        val snap = engine?.stepScan(0L) ?: _uiState.value.plcSnapshot
        _uiState.update {
            it.copy(
                forcedTags = emptyMap(),
                plcSnapshot = snap,
                hasUnsavedChanges = true,
                statusMessage = "Cleared all I/O forces"
            )
        }
        publishLive(snap)
        scheduleDraftSave()
    }

    fun resetPlc() {
        val state = _uiState.value
        val controls = state.ioControls
        engine?.reset(controls)
        val initialInputs = controls.associate { it.tag to it.initialState }
        val resetAnalogs = state.analogPotTags.associateWith { 0 }
        resetAnalogs.forEach { (tag, pct) -> engine?.setAnalogTag(tag, pct) }
        val resetInts = state.intRegisterTags.associateWith { 0 }
        resetInts.forEach { (tag, v) -> engine?.setIntTag(tag, v) }
        val snap = engine?.stepScan(0L) ?: PlcSnapshot()
        _uiState.update {
            it.copy(
                plcSnapshot = snap,
                inputStates = initialInputs,
                analogValues = resetAnalogs,
                intValues = resetInts,
                forcedTags = emptyMap(),
                trendSamples = emptyList(),
                statusMessage = "PLC registers & forces reset"
            )
        }
        publishLive(snap, samples = emptyList())
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun SandboxUiState.toWorkspaceSnapshot(): SandboxWorkspaceSnapshot =
        SandboxWorkspaceSnapshot(
            programTitle = programTitle,
            tags = tags,
            rungs = mainRungs,
            analogValues = analogValues,
            inputStates = inputStates,
            forcedTags = forcedTags,
            intValues = plcSnapshot.intTags.ifEmpty { intValues },
            subroutines = subroutines,
            activeRoutineId = activeRoutineId,
            processModel = processModel
        )

    private fun scheduleDraftSave() {
        val repo = sandboxRepository ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(150L)
            val state = _uiState.value
            repo.saveDraft(
                workspace = state.toWorkspaceSnapshot(),
                activeSavedProgramId = state.activeSavedProgramId,
                hasUnsavedChanges = state.hasUnsavedChanges
            )
        }
    }

    private fun SandboxUiState.withActiveRoutineRungs(updatedRungs: List<LadderRung>): SandboxUiState {
        val reindexed = updatedRungs.mapIndexed { idx, r -> r.copy(index = idx) }
        return if (activeRoutineId == LadderProgram.MAIN_ROUTINE_ID) {
            copy(mainRungs = reindexed, highlightedRungIndex = null)
        } else {
            copy(
                subroutines = subroutines.map { sub ->
                    if (sub.id == activeRoutineId) sub.copy(rungs = reindexed) else sub
                },
                highlightedRungIndex = null
            )
        }
    }

    private fun updateRung(index: Int, transform: (LadderRung) -> LadderRung) {
        _uiState.update { state ->
            val updated = state.rungs.mapIndexed { i, rung ->
                if (i == index) transform(rung) else rung
            }
            state.withActiveRoutineRungs(updated)
        }
    }

    private fun rebuildEngine(preserveInputs: Boolean) {
        val state = _uiState.value
        val controls = state.ioControls
        val newEngine = PlcScanEngine(state.program, controls)

        val nextInputs = if (preserveInputs) {
            controls.associate { spec ->
                val kept = state.inputStates[spec.tag] ?: spec.initialState
                newEngine.setInputTag(spec.tag, kept)
                spec.tag to kept
            }
        } else {
            controls.associate { it.tag to it.initialState }
        }

        val nextAnalogs = state.analogPotTags.associateWith { pot ->
            val kept = state.analogValues[pot] ?: 0
            newEngine.setAnalogTag(pot, kept)
            kept
        }

        val nextInts = state.intRegisterTags.associateWith { reg ->
            val kept = if (preserveInputs) {
                state.plcSnapshot.intTags[reg] ?: state.intValues[reg] ?: 0
            } else {
                state.intValues[reg] ?: 0
            }
            newEngine.setIntTag(reg, kept)
            kept
        }

        val nextForces = if (preserveInputs) {
            state.forcedTags.also { forces ->
                forces.forEach { (tag, forcedVal) -> newEngine.setForce(tag, forcedVal) }
            }
        } else {
            emptyMap()
        }

        engine = newEngine
        val snap = newEngine.stepScan(0L)
        val issues = LadderLogicValidator.validateProgram(state.program)
        val channels = WaveformChannelExtractor.extractChannels(
            rungs = state.rungs,
            snapshot = snap,
            program = state.program,
            maxChannels = 10
        )
        val initialSamples = WaveformChannelExtractor.appendSample(
            history = emptyList(),
            channels = channels,
            snapshot = snap,
            maxHistory = WaveformChannelExtractor.MAX_TREND_SAMPLES
        )
        _uiState.update {
            it.copy(
                plcSnapshot = snap,
                inputStates = nextInputs,
                analogValues = nextAnalogs,
                intValues = nextInts,
                forcedTags = nextForces,
                trendChannels = channels,
                trendSamples = initialSamples,
                validationIssues = issues
            )
        }
        publishLive(snap, channels, initialSamples)
        evaluateGuidedMissionAndAwardXp(snap)
        if (state.isScanning) {
            startScanLoop()
        }
    }

    private fun publishLive(
        snapshot: PlcSnapshot,
        channels: List<WaveformChannelSpec> = _liveScan.value.trendChannels,
        samples: List<ScanWaveformSample> = _liveScan.value.trendSamples
    ) {
        _liveScan.value = SandboxLiveScan(
            snapshot = snapshot,
            trendChannels = channels,
            trendSamples = samples
        )
    }

    private fun evaluateGuidedMissionAndAwardXp(snapshot: PlcSnapshot) {
        val state = _uiState.value
        val missionId = state.activeMissionId ?: return
        val mission = GuidedSandboxMissionCatalog.findMission(missionId)
        val evaluation = mission.evaluate(
            state.mainRungs,
            snapshot,
            state.validationIssues,
            state.selectedRungIndex
        )

        val newlyPassed = evaluation.rungResults.filter { rung ->
            val key = "sandbox_rung_${mission.id}_${rung.rungIndex}"
            rung.passed && key !in state.awardedMilestoneKeys
        }

        if (newlyPassed.isEmpty()) {
            if (state.missionEvaluation != evaluation) {
                _uiState.update { it.copy(missionEvaluation = evaluation) }
            }
            return
        }

        val addedKeys = newlyPassed.map { "sandbox_rung_${mission.id}_${it.rungIndex}" }.toSet()
        val addedXp = newlyPassed.sumOf { it.xpReward }
        val banner = if (evaluation.isMissionComplete) {
            "Mission Complete! +$addedXp Bonus XP"
        } else {
            "+$addedXp XP • ${newlyPassed.first().title} Passed!"
        }

        _uiState.update { cur ->
            cur.copy(
                missionEvaluation = evaluation,
                awardedMilestoneKeys = cur.awardedMilestoneKeys + addedKeys,
                sessionBonusXp = cur.sessionBonusXp + addedXp,
                recentXpBanner = banner,
                technicianTotalXp = if (progressRepository == null) cur.technicianTotalXp + addedXp else cur.technicianTotalXp
            )
        }

        val repo = progressRepository ?: return
        newlyPassed.forEach { rung ->
            val key = "sandbox_rung_${mission.id}_${rung.rungIndex}"
            viewModelScope.launch {
                repo.awardSandboxRungXp(key, rung.xpReward)
            }
        }
    }

    fun startScanLoop() {
        scanJob?.cancel()
        var lastTickNanos = System.nanoTime()
        scanJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val currentEngine = engine ?: break
                val now = System.nanoTime()
                val deltaMs = ((now - lastTickNanos) / 1_000_000L).coerceIn(1L, 200L)
                lastTickNanos = now
                val snap = currentEngine.stepScan(deltaMs)
                val state = _uiState.value
                val channels = _liveScan.value.trendChannels.ifEmpty {
                    WaveformChannelExtractor.extractChannels(state.rungs, snap, state.program, maxChannels = 10)
                }
                val nextSamples = WaveformChannelExtractor.appendSample(
                    history = _liveScan.value.trendSamples,
                    channels = channels,
                    snapshot = snap,
                    maxHistory = WaveformChannelExtractor.MAX_TREND_SAMPLES
                )
                publishLive(snap, channels, nextSamples)
                if (state.activeMissionId != null) {
                    evaluateGuidedMissionAndAwardXp(snap)
                }
            }
        }
    }

    fun stopScanLoop() {
        scanJob?.cancel()
        scanJob = null
    }

    override fun onCleared() {
        val repo = sandboxRepository
        val pendingDraft = draftSaveJob
        val state = _uiState.value
        stopScanLoop()
        draftSaveJob?.cancel()
        draftSaveJob = null
        if (repo != null && pendingDraft != null) {
            runBlocking(Dispatchers.IO) {
                repo.saveDraft(
                    workspace = state.toWorkspaceSnapshot(),
                    activeSavedProgramId = state.activeSavedProgramId,
                    hasUnsavedChanges = state.hasUnsavedChanges
                )
            }
        }
        super.onCleared()
    }
}
