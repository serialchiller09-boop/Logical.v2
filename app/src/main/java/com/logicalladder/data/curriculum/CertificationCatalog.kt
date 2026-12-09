package com.logicalladder.data.curriculum

import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode

sealed interface CertificationQuestionItem {
    val id: String
    val topic: String
    val prompt: String
    val explanation: String
}

data class CertMcqItem(
    override val id: String,
    override val topic: String,
    override val prompt: String,
    val ladderSnippet: String? = null,
    val options: List<String>,
    val correctIndex: Int,
    override val explanation: String
) : CertificationQuestionItem

data class CertPracticalItem(
    override val id: String,
    override val topic: String,
    override val prompt: String,
    val availableTags: List<String>,
    val faultyProgram: LadderProgram,
    val ioControls: List<IoControlSpec>,
    val analogValues: Map<String, Int> = emptyMap(),
    val evaluateProgram: (LadderProgram, List<IoControlSpec>) -> Boolean,
    override val explanation: String
) : CertificationQuestionItem

data class CertificationExamSpec(
    val id: String,
    val title: String,
    val tierLabel: String,
    val description: String,
    val timeLimitSeconds: Int,
    val passingPercent: Int,
    val xpReward: Int,
    val questions: List<CertificationQuestionItem>
)

object CertificationCatalog {

    val exams: List<CertificationExamSpec> = listOf(
        CertificationExamSpec(
            id = "cert_tech_1",
            title = "PLC Technician I",
            tierLabel = "LEVEL 1 • FOUNDATIONS",
            description = "Timed assessment covering PLC scan order, fail-safe NC stop wiring, TON/TOF timers, and live seal-in troubleshooting.",
            timeLimitSeconds = 240,
            passingPercent = 75,
            xpReward = 300,
            questions = listOf(
                CertMcqItem(
                    id = "c1_q1",
                    topic = "Scan Order & Coils",
                    prompt = "If Rung 0000 energizes OTE(Motor_Run) = 1 and Rung 0001 on the same scan evaluates FALSE on another OTE(Motor_Run), what reaches the physical motor output?",
                    ladderSnippet = "R0: ──] [Start_PB──(OTE Motor_Run)\nR1: ──] [Spare────(OTE Motor_Run)",
                    options = listOf(
                        "Motor_Run stays OFF (0) because Rung 0001 executes last before Output Image Update",
                        "Motor_Run stays ON (1) because Rung 0000 latched first",
                        "The motor alternates every 25ms"
                    ),
                    correctIndex = 0,
                    explanation = "Duplicate destructive OTE coils follow last-rung-wins: Output Image Update writes Rung 0001's FALSE state."
                ),
                CertMcqItem(
                    id = "c1_q2",
                    topic = "Timer Status Bits",
                    prompt = "During a 3000ms TON delay at ACC = 1200ms while Enable = 1, which timer bits are TRUE?",
                    options = listOf(
                        ".EN = 1, .TT = 1, .DN = 0",
                        ".EN = 1, .TT = 0, .DN = 1",
                        ".EN = 0, .TT = 1, .DN = 0"
                    ),
                    correctIndex = 0,
                    explanation = "While ACC < PRE and the rung is true, .EN and .TT are 1 and .DN remains 0."
                ),
                CertPracticalItem(
                    id = "c1_p1",
                    topic = "Live Seal-In Circuit Repair",
                    prompt = "Fix the broken 3-wire starter so pressing Start_PB latches Motor_Run after release, and opening Stop_NC (0) stops Motor_Run immediately.",
                    availableTags = listOf("Start_PB", "Stop_NC", "Motor_Run"),
                    faultyProgram = LadderProgram(
                        title = "Cert I Starter",
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Fault: Stop_NC inverted to XIO",
                                inputs = listOf(
                                    ParallelBranchNode(
                                        id = "c1_br",
                                        branches = listOf(
                                            listOf(XicNode("c1_s1", "Start_PB")),
                                            listOf(XicNode("c1_s2", "Motor_Run"))
                                        )
                                    ),
                                    XioNode("c1_stp", "Stop_NC")
                                ),
                                outputs = listOf(OteNode("c1_o1", "Motor_Run"))
                            )
                        )
                    ),
                    ioControls = listOf(
                        IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                        IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
                    ),
                    evaluateProgram = { program, controls ->
                        val noErr = LadderLogicValidator.validateProgram(program).none { it.severity == ValidationSeverity.ERROR }
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Stop_NC", true)
                        engine.setInputTag("Start_PB", true)
                        val s1 = engine.stepScan(50L).boolTags["Motor_Run"] == true
                        engine.setInputTag("Start_PB", false)
                        val sealed = engine.stepScan(50L).boolTags["Motor_Run"] == true
                        engine.setInputTag("Stop_NC", false)
                        val stopped = engine.stepScan(50L).boolTags["Motor_Run"] != true
                        noErr && s1 && sealed && stopped
                    },
                    explanation = "A physically Normally-Closed Stop button evaluates TRUE (1) when healthy, so ladder logic must inspect it with XIC(Stop_NC)."
                ),
                CertMcqItem(
                    id = "c1_q3",
                    topic = "Retentive vs Non-Retentive",
                    prompt = "Which timer instruction retains its .ACC value if its enable rung drops false before reaching .PRE?",
                    options = listOf(
                        "RTO (Retentive Timer On)",
                        "TON (Timer On Delay)",
                        "TOF (Timer Off Delay)"
                    ),
                    correctIndex = 0,
                    explanation = "RTO freezes .ACC across power drops and requires a separate RES instruction to clear."
                ),
                CertPracticalItem(
                    id = "c1_p2",
                    topic = "Live Timer Delay Bit Selection",
                    prompt = "Press_Run must energize ONLY AFTER Safety_Tmr (1000ms) finishes timing. Inspect Rung 0001 and fix the wrong timer bit or contact.",
                    availableTags = listOf("Start_Switch", "Safety_Tmr.TT", "Safety_Tmr.DN", "Press_Run"),
                    faultyProgram = LadderProgram(
                        title = "Cert I Timer Delay",
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "1-second delay timer",
                                inputs = listOf(XicNode("c1p2_1", "Start_Switch")),
                                outputs = listOf(TonNode("c1p2_t", "Safety_Tmr", 1000L))
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Fault: wired to .TT instead of .DN",
                                inputs = listOf(XicNode("c1p2_2", "Safety_Tmr.TT")),
                                outputs = listOf(OteNode("c1p2_o", "Press_Run"))
                            )
                        )
                    ),
                    ioControls = listOf(
                        IoControlSpec("Start_Switch", "Start_Switch", IoControlType.SELECTOR_SWITCH, false)
                    ),
                    evaluateProgram = { program, controls ->
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Start_Switch", true)
                        val early = engine.stepScan(200L).boolTags["Press_Run"] != true
                        var doneSnap = engine.stepScan(500L)
                        doneSnap = engine.stepScan(500L)
                        val afterDelay = doneSnap.boolTags["Press_Run"] == true && doneSnap.timers["Safety_Tmr"]?.dn == true
                        early && afterDelay
                    },
                    explanation = "Change XIC(Safety_Tmr.TT) to XIC(Safety_Tmr.DN) so Press_Run stays off during timing and energizes when done."
                )
            )
        ),
        CertificationExamSpec(
            id = "cert_tech_2",
            title = "PLC Technician II",
            tierLabel = "LEVEL 2 • ANALOG & SEQUENCERS",
            description = "Timed diagnostics for analog comparators, engineering math scaling, falling/rising one-shots, and BSL/SQO sequences.",
            timeLimitSeconds = 300,
            passingPercent = 75,
            xpReward = 450,
            questions = listOf(
                CertMcqItem(
                    id = "c2_q1",
                    topic = "LIM Wrap Mode",
                    prompt = "What does LIM(Low = 75, High = 25) test on AO_Pot_1?",
                    options = listOf(
                        "Conducts TRUE when AO_Pot_1 <= 25 OR AO_Pot_1 >= 75 (outside band)",
                        "Conducts TRUE only between 25 and 75 inclusive",
                        "Faults because Low exceeds High"
                    ),
                    correctIndex = 0,
                    explanation = "Setting Low > High creates an outside-window fault check passing at <= High or >= Low."
                ),
                CertMcqItem(
                    id = "c2_q2",
                    topic = "Falling Edge Detection",
                    prompt = "On which transition does OSF pulse its Output Bit TRUE for a single scan?",
                    options = listOf(
                        "True-to-False (1 -> 0)",
                        "False-to-True (0 -> 1)",
                        "Every scan while input remains 0"
                    ),
                    correctIndex = 0,
                    explanation = "OSF (One-Shot Falling) captures the 1 -> 0 trailing edge for exactly one scan."
                ),
                CertPracticalItem(
                    id = "c2_p1",
                    topic = "Live Analog Scaling Repair",
                    prompt = "Fix Rung 0000 so AO_Pot_1 (60%) scales via MUL x 2 into Scaled_PSI (120 PSI), tripping High_PSI above 110 PSI while 40% (80 PSI) keeps it OFF.",
                    availableTags = listOf("Scale_On", "AO_Pot_1", "Scaled_PSI", "High_PSI"),
                    faultyProgram = LadderProgram(
                        title = "Cert II Math Scaler",
                        initialAnalogTags = mapOf("AO_Pot_1" to 60),
                        initialIntTags = mapOf("Scaled_PSI" to 0),
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Fault: SUB instead of MUL",
                                inputs = listOf(XicNode("c2p1_1", "Scale_On")),
                                outputs = listOf(
                                    MathNode(
                                        id = "c2p1_m",
                                        op = MathOp.SUB,
                                        sourceATag = "AO_Pot_1",
                                        sourceALiteral = 0,
                                        sourceBTag = null,
                                        sourceBLiteral = 2,
                                        destTag = "Scaled_PSI"
                                    )
                                )
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Trip above 110 PSI",
                                inputs = listOf(GrtNode("c2p1_g", "Scaled_PSI", 110)),
                                outputs = listOf(OteNode("c2p1_o", "High_PSI"))
                            )
                        )
                    ),
                    ioControls = listOf(
                        IoControlSpec("Scale_On", "Scale_On", IoControlType.SELECTOR_SWITCH, true)
                    ),
                    analogValues = mapOf("AO_Pot_1" to 60),
                    evaluateProgram = { program, controls ->
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Scale_On", true)
                        engine.setAnalogTag("AO_Pot_1", 60)
                        val hi = engine.stepScan(50L)
                        engine.setAnalogTag("AO_Pot_1", 40)
                        val lo = engine.stepScan(50L)
                        hi.intTags["Scaled_PSI"] == 120 &&
                            hi.boolTags["High_PSI"] == true &&
                            lo.intTags["Scaled_PSI"] == 80 &&
                            lo.boolTags["High_PSI"] != true
                    },
                    explanation = "Switching SUB to MUL multiplies AO_Pot_1 by 2 so 60% yields 120 PSI and trips High_PSI > 110."
                ),
                CertMcqItem(
                    id = "c2_q3",
                    topic = "SQO Drum Advancement",
                    prompt = "If SQO has steps [1, 2, 4, 8] and Mask 0x0F, what happens when its enable input stays continuously TRUE across 10 scans?",
                    options = listOf(
                        "POS advances only ONCE on the initial 0 -> 1 rising edge",
                        "POS cycles continuously 1, 2, 4, 8 every 50ms",
                        "POS resets immediately to 0"
                    ),
                    correctIndex = 0,
                    explanation = "SQO is rising-edge triggered (prevRungIn): a maintained TRUE signal advances POS exactly one step."
                ),
                CertMcqItem(
                    id = "c2_q4",
                    topic = "FIFO Queue Empty Bit",
                    prompt = "Which status bit indicates a FIFO queue currently contains zero buffered elements?",
                    options = listOf(
                        ".EM (Empty)",
                        ".DN (Done / Full)",
                        ".UL (Unloaded)"
                    ),
                    correctIndex = 0,
                    explanation = ".EM stays TRUE whenever the FIFO queue item count is zero, while .DN turns TRUE at full capacity."
                ),
                CertPracticalItem(
                    id = "c2_p2",
                    topic = "Live Step Sequencer Target Repair",
                    prompt = "Start_PB moves Step_No from 0 to 10. Repair Rung 0001 so closing Next_Step advances Step_No from 10 to 20 (currently writes 0).",
                    availableTags = listOf("Start_PB", "Next_Step", "Step_No", "Stage_20_Active"),
                    faultyProgram = LadderProgram(
                        title = "Cert II State Machine",
                        initialIntTags = mapOf("Step_No" to 0),
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Step 0 -> 10",
                                inputs = listOf(
                                    XicNode("c2p2_1", "Start_PB"),
                                    com.logicalladder.plc.EquNode("c2p2_eq0", "Step_No", 0),
                                    OsrNode("c2p2_osr0", "SB_0", "Step_0_Pulse")
                                ),
                                outputs = listOf(MovNode("c2p2_m0", null, 10, "Step_No"))
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Fault: writes 0 instead of 20",
                                inputs = listOf(
                                    XicNode("c2p2_2", "Next_Step"),
                                    com.logicalladder.plc.EquNode("c2p2_eq10", "Step_No", 10)
                                ),
                                outputs = listOf(MovNode("c2p2_m1", null, 0, "Step_No"))
                            ),
                            LadderRung(
                                index = 2,
                                comment = "Stage 20 active lamp",
                                inputs = listOf(com.logicalladder.plc.EquNode("c2p2_eq20", "Step_No", 20)),
                                outputs = listOf(OteNode("c2p2_o1", "Stage_20_Active"))
                            )
                        )
                    ),
                    ioControls = listOf(
                        IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                        IoControlSpec("Next_Step", "Next_Step", IoControlType.SELECTOR_SWITCH, false)
                    ),
                    evaluateProgram = { program, controls ->
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Start_PB", true)
                        val s10 = engine.stepScan(50L).intTags["Step_No"] == 10
                        engine.setInputTag("Start_PB", false)
                        engine.setInputTag("Next_Step", true)
                        val s20Snap = engine.stepScan(50L)
                        s10 && s20Snap.intTags["Step_No"] == 20 && s20Snap.boolTags["Stage_20_Active"] == true
                    },
                    explanation = "Editing Rung 0001 MOV source literal from 0 to 20 advances Step_No cleanly to 20 and energizes Stage_20_Active."
                )
            )
        ),
        CertificationExamSpec(
            id = "cert_master_controls",
            title = "Master Controls Engineer",
            tierLabel = "LEVEL 3 • SUBROUTINES & PID",
            description = "Master certification covering JSR/SBR execution, JMP/LBL watchdog faults, PID closed-loop stability, and multi-rung interlock repairs.",
            timeLimitSeconds = 360,
            passingPercent = 80,
            xpReward = 650,
            questions = listOf(
                CertMcqItem(
                    id = "c3_q1",
                    topic = "Conditional JSR Hazard",
                    prompt = "A Heater_Run OTE coil inside subroutine TempSub turns ON, then MainRoutine stops calling JSR(TempSub). What happens to Heater_Run?",
                    options = listOf(
                        "Heater_Run remains latched ON in memory because TempSub is no longer scanned",
                        "The PLC immediately sets Heater_Run to 0 when JSR goes false",
                        "Output Image Update skips Heater_Run and resets it after 1 second"
                    ),
                    correctIndex = 0,
                    explanation = "Unscanned rungs never overwrite their outputs; an OTE only resets to 0 when its own rung is scanned FALSE."
                ),
                CertMcqItem(
                    id = "c3_q2",
                    topic = "Watchdog Protection",
                    prompt = "What typically triggers a PLC Watchdog Fault on a rung using JMP and LBL?",
                    options = listOf(
                        "A backward JMP to an earlier LBL whose loop exit condition stays true beyond the scan limit",
                        "Jumping forward over two disabled rungs",
                        "Placing two LBL markers on separate subroutines"
                    ),
                    correctIndex = 0,
                    explanation = "Forward jumps are always finite, whereas an unbounded backward JMP/LBL loop spins until the watchdog trips."
                ),
                CertPracticalItem(
                    id = "c3_p1",
                    topic = "Live Subroutine Link & Interlock Repair",
                    prompt = "Repair the CNC routine: retarget Rung 0000 JSR from Idle_Sub to ToolCheck, and fix Rung 0001 so Spindle_Enable runs when Tool_OK = 1.",
                    availableTags = listOf("Cycle_Start", "ToolCheck", "Tool_OK", "Spindle_Enable"),
                    faultyProgram = LadderProgram(
                        title = "Cert III CNC JSR",
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Fault 1: JSR points to missing Idle_Sub",
                                inputs = listOf(XicNode("c3p1_1", "Cycle_Start")),
                                outputs = listOf(JsrNode("c3p1_jsr", "Idle_Sub", "Idle_Sub"))
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Fault 2: XIO(Tool_OK) inverted",
                                inputs = listOf(
                                    XicNode("c3p1_2", "Cycle_Start"),
                                    XioNode("c3p1_3", "Tool_OK")
                                ),
                                outputs = listOf(OteNode("c3p1_o1", "Spindle_Enable"))
                            )
                        ),
                        subroutines = listOf(
                            PlcRoutine(
                                id = "ToolCheck",
                                name = "ToolCheck",
                                kind = RoutineKind.SUBROUTINE,
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Verify clamp and set Tool_OK",
                                        inputs = listOf(XicNode("c3p1_s1", "Clamp_NC")),
                                        outputs = listOf(
                                            SbrNode("c3p1_sbr", "ToolCheck"),
                                            OteNode("c3p1_so1", "Tool_OK")
                                        )
                                    )
                                )
                            )
                        ),
                        processModel = ProcessPlantModel.CNC_AXIS
                    ),
                    ioControls = listOf(
                        IoControlSpec("Cycle_Start", "Cycle_Start", IoControlType.SELECTOR_SWITCH, true),
                        IoControlSpec("Clamp_NC", "Clamp_NC", IoControlType.MOMENTARY_NC, true)
                    ),
                    evaluateProgram = { program, controls ->
                        val noErr = LadderLogicValidator.validateProgram(program).none { it.severity == ValidationSeverity.ERROR }
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Cycle_Start", true)
                        engine.setInputTag("Clamp_NC", true)
                        val onSnap = engine.stepScan(50L)
                        engine.setInputTag("Clamp_NC", false)
                        val offSnap = engine.stepScan(50L)
                        noErr &&
                            "ToolCheck" in onSnap.executedRoutineIds &&
                            onSnap.boolTags["Tool_OK"] == true &&
                            onSnap.boolTags["Spindle_Enable"] == true &&
                            offSnap.boolTags["Spindle_Enable"] != true
                    },
                    explanation = "Pointing JSR to ToolCheck executes the clamp check and flipping XIO(Tool_OK) to XIC(Tool_OK) allows Spindle_Enable when clamped."
                ),
                CertMcqItem(
                    id = "c3_q3",
                    topic = "PID Control Terms",
                    prompt = "Which PID term eliminates steady-state offset error when a continuous drain keeps PV slightly below SP?",
                    options = listOf(
                        "Integral (Ki)",
                        "Derivative (Kd)",
                        "Scan Period Divider"
                    ),
                    correctIndex = 0,
                    explanation = "Proportional alone leaves steady-state droop against a constant load; the Integral term sums persistent error until PV matches SP."
                ),
                CertMcqItem(
                    id = "c3_q4",
                    topic = "PID Derivative Action",
                    prompt = "What is the primary role of Derivative gain (Kd) in a closed-loop temperature or tank controller?",
                    options = listOf(
                        "Damp rapid changes in error to reduce overshoot when approaching setpoint",
                        "Replace integral clamping at 100% CV",
                        "Disable the PID loop whenever PV == SP"
                    ),
                    correctIndex = 0,
                    explanation = "Derivative reacts to the rate of error change, applying braking action before PV overshoots setpoint."
                ),
                CertPracticalItem(
                    id = "c3_p2",
                    topic = "Live PID Safety Interlock & Overflow Alarm",
                    prompt = "Repair the Tank Fill loop: flip XIO(Stop_NC) on Rung 0000 to XIC so Loop_Run seals, and raise the Rung 0002 Hi_Level threshold from 25% to 80%.",
                    availableTags = listOf("Auto_Mode", "Stop_NC", "Loop_Run", "Tank_Level_PV", "AO_Pot_1", "Valve_CV", "Hi_Level"),
                    faultyProgram = LadderProgram(
                        title = "Cert III Tank PID",
                        initialAnalogTags = mapOf("AO_Pot_1" to 60),
                        initialIntTags = mapOf("Tank_Level_PV" to 20, "Valve_CV" to 0),
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Fault 1: Stop_NC inverted to XIO",
                                inputs = listOf(
                                    XicNode("c3p2_1", "Auto_Mode"),
                                    XioNode("c3p2_2", "Stop_NC")
                                ),
                                outputs = listOf(OteNode("c3p2_o1", "Loop_Run"))
                            ),
                            LadderRung(
                                index = 1,
                                comment = "Closed-loop PID tank fill",
                                inputs = listOf(XicNode("c3p2_3", "Loop_Run")),
                                outputs = listOf(PidNode("c3p2_pid", "Tank_PID", "Tank_Level_PV", "AO_Pot_1", "Valve_CV", 1.6f, 0.25f, 0.08f))
                            ),
                            LadderRung(
                                index = 2,
                                comment = "Fault 2: threshold set to 25% instead of 80%",
                                inputs = listOf(GrtNode("c3p2_grt", "Tank_Level_PV", 25)),
                                outputs = listOf(OteNode("c3p2_o2", "Hi_Level"))
                            )
                        ),
                        processModel = ProcessPlantModel.TANK_FILL
                    ),
                    ioControls = listOf(
                        IoControlSpec("Auto_Mode", "Auto_Mode", IoControlType.SELECTOR_SWITCH, true),
                        IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
                    ),
                    analogValues = mapOf("AO_Pot_1" to 60),
                    evaluateProgram = { program, controls ->
                        val engine = PlcScanEngine(program, controls)
                        engine.setInputTag("Auto_Mode", true)
                        engine.setInputTag("Stop_NC", true)
                        engine.setAnalogTag("AO_Pot_1", 60)
                        var snap = engine.stepScan(50L)
                        repeat(35) { snap = engine.stepScan(50L) }
                        val pidFilled = snap.boolTags["Loop_Run"] == true &&
                            (snap.intTags["Tank_Level_PV"] ?: 0) >= 35 &&
                            snap.boolTags["Hi_Level"] != true
                        engine.setInputTag("Stop_NC", false)
                        val safeStop = engine.stepScan(50L).boolTags["Loop_Run"] != true
                        pidFilled && safeStop
                    },
                    explanation = "Fixing XIC(Stop_NC) permits Loop_Run to drive Valve_CV, and setting GRT > 80 stops nuisance high-level trips during normal 60% filling."
                )
            )
        )
    )

    fun findExam(examId: String): CertificationExamSpec? = exams.firstOrNull { it.id == examId }
}
