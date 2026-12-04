package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.curriculum.KnowledgeTemplate
import com.example.data.repository.ProgressRepository
import com.example.data.repository.SandboxProgramRepository
import com.example.data.repository.SavedProgramSummary
import com.example.plc.CtdNode
import com.example.plc.CtuNode
import com.example.plc.EquNode
import com.example.plc.GrtNode
import com.example.plc.GuidedMissionEvaluation
import com.example.plc.GuidedSandboxMissionCatalog
import com.example.plc.IoControlSpec
import com.example.plc.IoControlType
import com.example.plc.LadderLogicValidator
import com.example.plc.LadderNode
import com.example.plc.LadderPattern
import com.example.plc.LadderProgram
import com.example.plc.LadderRung
import com.example.plc.LadderValidationIssue
import com.example.plc.LesNode
import com.example.plc.LimNode
import com.example.plc.MachineScenario
import com.example.plc.MathNode
import com.example.plc.MathOp
import com.example.plc.MovNode
import com.example.plc.OsrNode
import com.example.plc.OteNode
import com.example.plc.OtlNode
import com.example.plc.OtuNode
import com.example.plc.OutputInstruction
import com.example.plc.ParallelBranchNode
import com.example.plc.PlcScanEngine
import com.example.plc.PlcSnapshot
import com.example.plc.ResNode
import com.example.plc.RtoNode
import com.example.plc.SandboxSerializer
import com.example.plc.SandboxWorkspaceSnapshot
import com.example.plc.TofNode
import com.example.plc.TonNode
import com.example.plc.XicNode
import com.example.plc.XioNode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    RES("RES", "Reset Timer / Counter"),
    MOV("MOV", "Move Integer Value"),
    ADD("ADD", "Add (A + B -> Dest)"),
    SUB("SUB", "Subtract (A - B -> Dest)"),
    MUL("MUL", "Multiply (A × B -> Dest)"),
    DIV("DIV", "Divide (A ÷ B -> Dest)")
}

data class SandboxUiState(
    val programTitle: String = "Custom I/O Sandbox",
    val tags: List<SandboxTagDef> = emptyList(),
    val rungs: List<LadderRung> = emptyList(),
    val plcSnapshot: PlcSnapshot = PlcSnapshot(),
    val inputStates: Map<String, Boolean> = emptyMap(),
    val analogValues: Map<String, Int> = emptyMap(),
    val intValues: Map<String, Int> = emptyMap(),
    val forcedTags: Map<String, Boolean> = emptyMap(),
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
            rungs.flatMap { it.outputs }.forEach { out ->
                val dest = when (out) {
                    is MovNode -> out.destTag
                    is MathNode -> out.destTag
                    else -> null
                }
                if (dest != null && dest !in this && tags.none { it.name == dest && it.kind == SandboxTagKind.ANALOG_POT }) {
                    add(dest)
                }
            }
        }

    val numericTags: List<String>
        get() = buildList {
            addAll(intRegisterTags)
            addAll(analogPotTags)
            timerAndCounterTags.forEach { tc ->
                add("$tc.ACC")
            }
        }.distinct()

    val program: LadderProgram
        get() = LadderProgram(
            title = programTitle,
            rungs = rungs,
            initialBoolTags = tags
                .filter { it.kind != SandboxTagKind.ANALOG_POT && it.kind != SandboxTagKind.INT_REG }
                .associate { def -> def.name to (def.kind == SandboxTagKind.INPUT_NC) },
            initialAnalogTags = tags
                .filter { it.kind == SandboxTagKind.ANALOG_POT }
                .associate { def -> def.name to (analogValues[def.name] ?: 0) },
            initialIntTags = intRegisterTags.associateWith { intValues[it] ?: 0 }
        )

    val addressableBoolTags: List<String>
        get() {
            val base = tags
                .filter { it.kind != SandboxTagKind.ANALOG_POT && it.kind != SandboxTagKind.INT_REG }
                .map { it.name }
                .toMutableList()
            fun collectOsrBits(nodes: List<LadderNode>) {
                nodes.forEach { node ->
                    when (node) {
                        is OsrNode -> {
                            base += node.outputBitTag
                            base += node.storageTag
                        }
                        is ParallelBranchNode -> node.branches.forEach(::collectOsrBits)
                        else -> Unit
                    }
                }
            }
            rungs.forEach { rung ->
                collectOsrBits(rung.inputs)
                rung.outputs.forEach { out ->
                    when (out) {
                        is TonNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is TofNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is RtoNode -> base += listOf("${out.tag}.DN", "${out.tag}.TT", "${out.tag}.EN")
                        is CtuNode -> base += listOf("${out.tag}.DN", "${out.tag}.CU")
                        is CtdNode -> base += listOf("${out.tag}.DN", "${out.tag}.CD", "${out.tag}.CU")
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
        get() = rungs.flatMap { it.outputs }.mapNotNull { out ->
            when (out) {
                is TonNode -> out.tag
                is TofNode -> out.tag
                is RtoNode -> out.tag
                is CtuNode -> out.tag
                is CtdNode -> out.tag
                else -> null
            }
        }.distinct()
}

class SandboxViewModel(
    private val sandboxRepository: SandboxProgramRepository? = null,
    private val progressRepository: ProgressRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SandboxUiState())
    val uiState: StateFlow<SandboxUiState> = _uiState.asStateFlow()

    private var engine: PlcScanEngine? = null
    private var scanJob: Job? = null
    private var draftSaveJob: Job? = null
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
                rungs = starterRungs,
                analogValues = mapOf("AO_Pot_1" to 25, "AO_Pot_2" to 40),
                intValues = mapOf("Step_No" to 0),
                forcedTags = emptyMap(),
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
                rungs = listOf(blankRung),
                analogValues = mapOf("AO_Pot_1" to 25, "AO_Pot_2" to 25),
                intValues = emptyMap(),
                forcedTags = emptyMap(),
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
                rungs = demoRungs,
                analogValues = mapOf("AO_Pot_1" to 55, "AO_Pot_2" to 70),
                intValues = emptyMap(),
                forcedTags = emptyMap(),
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
        val (title, rungs, pots, msg) = when (scenario) {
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

        _uiState.update { current ->
            current.copy(
                programTitle = title,
                tags = defaultHardwareRackTags(),
                rungs = rungs,
                analogValues = pots,
                intValues = emptyMap(),
                forcedTags = emptyMap(),
                isScanning = true,
                selectedRungIndex = 0,
                activeSavedProgramId = null,
                activeSavedDescription = "",
                hasUnsavedChanges = false,
                activeMissionId = null,
                missionEvaluation = null,
                recentXpBanner = null,
                statusMessage = msg
            )
        }
        rebuildEngine(preserveInputs = false)
        scheduleDraftSave()
    }

    private data class QuadrupleDemo(
        val title: String,
        val rungs: List<LadderRung>,
        val analogs: Map<String, Int>,
        val status: String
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
                rungs = template.program.rungs,
                analogValues = mapOf("AO_Pot_1" to 0, "AO_Pot_2" to 0),
                intValues = emptyMap(),
                forcedTags = emptyMap(),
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
        template.program.rungs.flatMap { it.outputs }.forEach { out ->
            if (out is OteNode || out is OtlNode || out is OtuNode) {
                if (combinedTags.none { it.name.equals(out.tag, ignoreCase = true) }) {
                    combinedTags += SandboxTagDef(out.tag, SandboxTagKind.COIL_BOOL)
                }
            }
        }
        val initialAnalogs = mutableMapOf("AO_Pot_1" to 0, "AO_Pot_2" to 0)
        initialAnalogs.putAll(template.analogValues)

        bumpNodeCounterPast(template.program.rungs)
        _uiState.update { current ->
            current.copy(
                programTitle = template.title,
                tags = combinedTags,
                rungs = template.program.rungs.mapIndexed { idx, rung -> rung.copy(index = idx) },
                analogValues = initialAnalogs,
                intValues = emptyMap(),
                forcedTags = emptyMap(),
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
        val decoded = SandboxSerializer.decode(json)
        if (decoded == null || (decoded.rungs.isEmpty() && decoded.tags.isEmpty())) {
            _uiState.update { it.copy(statusMessage = "Invalid or empty PLC JSON file") }
            return false
        }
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
        return true
    }

    private fun applyWorkspaceSnapshot(
        workspace: SandboxWorkspaceSnapshot,
        activeSavedProgramId: Long?,
        description: String,
        hasUnsavedChanges: Boolean,
        statusMessage: String?,
        saveDraft: Boolean
    ) {
        bumpNodeCounterPast(workspace.rungs)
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

        _uiState.update { current ->
            current.copy(
                programTitle = workspace.programTitle,
                tags = normalizedTags,
                rungs = normalizedRungs,
                analogValues = workspace.analogValues,
                intValues = workspace.intValues,
                inputStates = workspace.inputStates,
                forcedTags = workspace.forcedTags,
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

    fun selectRung(index: Int) {
        _uiState.update {
            it.copy(selectedRungIndex = index.coerceIn(0, (it.rungs.size - 1).coerceAtLeast(0)))
        }
        evaluateGuidedMissionAndAwardXp()
    }

    fun addRung(comment: String = "New rung logic") {
        hasUserEditedSinceInit = true
        val current = _uiState.value
        val nextIndex = current.rungs.size
        val isGuided = current.activeMissionId != null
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
        _uiState.update {
            it.copy(
                rungs = it.rungs + newRung,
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
        _uiState.update {
            it.copy(
                rungs = updated,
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
        _uiState.update {
            it.copy(
                rungs = reindexed,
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
        _uiState.update {
            it.copy(
                rungs = inserted,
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

        _uiState.update {
            it.copy(
                programTitle = if (replaceWorkspace) pattern.title else it.programTitle,
                tags = mergedTags,
                rungs = nextRungs,
                analogValues = nextAnalogs,
                intValues = nextInts,
                selectedRungIndex = startIndex.coerceIn(0, nextRungs.lastIndex),
                activeSavedProgramId = if (replaceWorkspace) null else it.activeSavedProgramId,
                activeSavedDescription = if (replaceWorkspace) "" else it.activeSavedDescription,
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
        val statusTag = (newNode as? OsrNode)?.let { "${it.storageTag} -> ${it.outputBitTag}" } ?: tag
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
        mathSourceBLiteral: Int = 1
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
        val statusTag = (replacement as? OsrNode)?.let { "${it.storageTag} -> ${it.outputBitTag}" } ?: cleanTag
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
        mathSourceBLiteral: Int = 1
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
        setIoState(tag, activeValue)
        viewModelScope.launch {
            delay(650L)
            setIoState(tag, !activeValue)
        }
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
        _uiState.update { it.copy(plcSnapshot = snap) }
        evaluateGuidedMissionAndAwardXp()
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
                statusMessage = "PLC registers & forces reset"
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun SandboxUiState.toWorkspaceSnapshot(): SandboxWorkspaceSnapshot =
        SandboxWorkspaceSnapshot(
            programTitle = programTitle,
            tags = tags,
            rungs = rungs,
            analogValues = analogValues,
            inputStates = inputStates,
            forcedTags = forcedTags,
            intValues = plcSnapshot.intTags.ifEmpty { intValues }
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

    private fun updateRung(index: Int, transform: (LadderRung) -> LadderRung) {
        _uiState.update { state ->
            val updated = state.rungs.mapIndexed { i, rung ->
                if (i == index) transform(rung) else rung
            }
            state.copy(rungs = updated)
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
        val issues = LadderLogicValidator.validate(state.rungs)
        _uiState.update {
            it.copy(
                plcSnapshot = snap,
                inputStates = nextInputs,
                analogValues = nextAnalogs,
                intValues = nextInts,
                forcedTags = nextForces,
                validationIssues = issues
            )
        }
        evaluateGuidedMissionAndAwardXp()
        if (state.isScanning) {
            startScanLoop()
        }
    }

    private fun evaluateGuidedMissionAndAwardXp() {
        val state = _uiState.value
        val missionId = state.activeMissionId ?: return
        val mission = GuidedSandboxMissionCatalog.findMission(missionId)
        val evaluation = mission.evaluate(
            state.rungs,
            state.plcSnapshot,
            state.validationIssues,
            state.selectedRungIndex
        )

        val newlyPassed = evaluation.rungResults.filter { rung ->
            val key = "sandbox_rung_${mission.id}_${rung.rungIndex}"
            rung.passed && key !in state.awardedMilestoneKeys
        }

        if (newlyPassed.isEmpty()) {
            _uiState.update { it.copy(missionEvaluation = evaluation) }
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
        scanJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val currentEngine = engine ?: break
                val snap = currentEngine.stepScan(50L)
                _uiState.update { it.copy(plcSnapshot = snap) }
                if (_uiState.value.activeMissionId != null) {
                    evaluateGuidedMissionAndAwardXp()
                }
            }
        }
    }

    fun stopScanLoop() {
        scanJob?.cancel()
        scanJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopScanLoop()
        draftSaveJob?.cancel()
    }
}
