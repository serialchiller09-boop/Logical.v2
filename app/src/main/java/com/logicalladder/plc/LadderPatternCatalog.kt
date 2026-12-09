package com.logicalladder.plc

import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind

enum class PatternCategory(val label: String) {
    ALL("All"),
    LATCHING("Latching"),
    CONTROL("Start / Stop"),
    LOGIC("Logic Gates"),
    TIMERS("Timers & Counters"),
    ANALOG("Analog"),
    SEQUENCER("Compare & Seq")
}

data class LadderPattern(
    val id: String,
    val title: String,
    val category: PatternCategory,
    val mnemonicPreview: String,
    val summary: String,
    val requiredTags: List<SandboxTagDef>,
    val buildRungs: (startIndex: Int, nextId: (String) -> String) -> List<LadderRung>
)

object LadderPatternCatalog {

    val patterns: List<LadderPattern> = listOf(
        LadderPattern(
            id = "pat_start_stop_seal_in",
            title = "Start / Stop Seal-In",
            category = PatternCategory.CONTROL,
            mnemonicPreview = "(Start_PB | LED_G1) & Stop_NC -> LED_G1",
            summary = "Classic 3-wire holding circuit: momentary Start_PB latches LED_G1 until Stop_NC opens.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "3-Wire Start/Stop Seal-In (LED_G1)",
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
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_latch_unlatch",
            title = "Latching Circuit (OTL/OTU)",
            category = PatternCategory.LATCHING,
            mnemonicPreview = "Latch_Set -> OTL(LED_G2) | Latch_Rst -> OTU(LED_G2)",
            summary = "Retentive set/reset memory pair: Set locks LED_G2 ON, Reset unlatches it OFF.",
            requiredTags = listOf(
                SandboxTagDef("Latch_Set", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Latch_Rst", SandboxTagKind.INPUT_NO),
                SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Latch LED_G2 ON with Latch_Set",
                        inputs = listOf(XicNode(nextId("xic"), "Latch_Set")),
                        outputs = listOf(OtlNode(nextId("otl"), "LED_G2"))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Unlatch LED_G2 OFF with Latch_Rst (dominates)",
                        inputs = listOf(XicNode(nextId("xic"), "Latch_Rst")),
                        outputs = listOf(OtuNode(nextId("otu"), "LED_G2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_series_and",
            title = "Series AND Interlock",
            category = PatternCategory.LOGIC,
            mnemonicPreview = "XIC(Start_PB) & XIC(Aux_Switch) -> LED_G3",
            summary = "Both Start_PB and Aux_Switch must be closed (1) simultaneously to light LED_G3.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G3", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Series AND Safety Interlock -> LED_G3",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Start_PB"),
                            XicNode(nextId("xic"), "Aux_Switch")
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G3"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_not_stop_fault",
            title = "Normally-Closed Permissive",
            category = PatternCategory.CONTROL,
            mnemonicPreview = "XIC(Aux_Switch) & XIO(Fault_Bit) -> LED_G4",
            summary = "Uses XIO to permit LED_G4 only when Aux_Switch is ON and Fault_Bit is clear (0).",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Fault_Bit", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G4", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Run Permissive while Fault_Bit = 0",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Aux_Switch"),
                            XioNode(nextId("xio"), "Fault_Bit")
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G4"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_parallel_or",
            title = "Parallel OR Dual Control",
            category = PatternCategory.LOGIC,
            mnemonicPreview = "(Start_PB | Aux_Switch) -> LED_G4",
            summary = "Either local Start_PB OR remote Aux_Switch closes a path to energize LED_G4.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G4", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Parallel OR Branch -> LED_G4",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = nextId("br"),
                                branches = listOf(
                                    listOf(XicNode(nextId("xic"), "Start_PB")),
                                    listOf(XicNode(nextId("xic"), "Aux_Switch"))
                                )
                            )
                        ),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G4"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_ton_delay",
            title = "On-Delay Start Timer",
            category = PatternCategory.TIMERS,
            mnemonicPreview = "Aux_Switch -> TON(1500ms) -> LED_G5",
            summary = "Flip Aux_Switch ON to charge Delay_Tmr; once ACC reaches 1500ms, DN lights LED_G5.",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G5", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Charge 1.5s On-Delay Timer",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(TonNode(nextId("ton"), "Delay_Tmr", 1500L))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Timer Done drives LED_G5",
                        inputs = listOf(XicNode(nextId("xic"), "Delay_Tmr.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G5"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_ctu_counter",
            title = "Batch Counter + Reset",
            category = PatternCategory.TIMERS,
            mnemonicPreview = "Start_PB -> CTU(PRE=3) -> LED_G6 | Aux -> RES",
            summary = "Pulse Start_PB 3 times to trigger LED_G6; toggle Aux_Switch to reset ACC to 0.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G6", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Count rising edges on Start_PB (PRE=3)",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(CtuNode(nextId("ctu"), "Batch_Cnt", 3))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Batch complete lights LED_G6",
                        inputs = listOf(XicNode(nextId("xic"), "Batch_Cnt.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G6"))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Aux_Switch resets Batch_Cnt",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(ResNode(nextId("res"), "Batch_Cnt"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_analog_threshold",
            title = "Analog High-Limit Alarm",
            category = PatternCategory.ANALOG,
            mnemonicPreview = "GRT(AO_Pot_2 > 75%) -> OTE(LED_A2)",
            summary = "Turn Analog Pot 2 above 75% (7.5V) to energize Amber warning LED_A2.",
            requiredTags = listOf(
                SandboxTagDef("AO_Pot_2", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("LED_A2", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "High Analog Alarm (AO_Pot_2 > 75%)",
                        inputs = listOf(GrtNode(nextId("grt"), "AO_Pot_2", 75)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_rto_retentive",
            title = "Retentive Runtime Timer (RTO)",
            category = PatternCategory.TIMERS,
            mnemonicPreview = "Aux -> RTO(3000ms) -> LED_A1 | Start -> RES",
            summary = "Accumulates runtime across cycles without losing .ACC; Start_PB triggers RES.",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Retentive Timer accumulates while Aux_Switch ON",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(RtoNode(nextId("rto"), "Runtime_Tmr", 3000L))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Service alert LED_A1 when Runtime_Tmr.DN = 1",
                        inputs = listOf(XicNode(nextId("xic"), "Runtime_Tmr.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Reset retentive accumulator with Start_PB",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(ResNode(nextId("res"), "Runtime_Tmr"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_ctu_ctd_zone",
            title = "Up/Down Zone Counter",
            category = PatternCategory.TIMERS,
            mnemonicPreview = "Start_PB -> CTU | Aux_Switch -> CTD -> LED_G6",
            summary = "Share Zone_Cnt across CTU (+1) and CTD (-1) to track parts inside a buffer.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("LED_G6", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Count Up on Start_PB",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(CtuNode(nextId("ctu"), "Zone_Cnt", 3))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Count Down on Aux_Switch",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(CtdNode(nextId("ctd"), "Zone_Cnt", 3))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Zone full indicator LED_G6",
                        inputs = listOf(XicNode(nextId("xic"), "Zone_Cnt.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G6"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_osr_edge",
            title = "One-Shot Rising Edge (OSR)",
            category = PatternCategory.LOGIC,
            mnemonicPreview = "Aux -> [OSR] -> OTL(LED_G2) | Start -> OTU(LED_G2)",
            summary = "Fires OTL(LED_G2) for one scan on Aux_Switch rising edge so Start_PB can reset immediately.",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("OneShot_Bit", SandboxTagKind.COIL_BOOL),
                SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "1-scan pulse latches LED_G2 on Aux_Switch rising edge",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Aux_Switch"),
                            OsrNode(nextId("osr"), storageTag = "Pat_OSR_SB", outputBitTag = "OneShot_Bit")
                        ),
                        outputs = listOf(OtlNode(nextId("otl"), "LED_G2"))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Acknowledge with Start_PB even if Aux_Switch remains ON",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(OtuNode(nextId("otu"), "LED_G2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_step_sequencer",
            title = "3-Step State Machine (MOV/EQU)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "EQU(Step_No==0/10/20) + MOV(10/20/0 -> Step_No)",
            summary = "Press Start_PB to jump Step_No 0->10 (LED_G1), Aux_Switch 10->20 (LED_G2), open Stop_NC to reset to 0.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
                SandboxTagDef("Step_No", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Step 0 -> 10 when Start_PB pressed",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Start_PB"),
                            EquNode(nextId("equ"), "Step_No", 0)
                        ),
                        outputs = listOf(MovNode(nextId("mov"), sourceTag = null, sourceLiteral = 10, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Step 10 -> 20 when Aux_Switch enabled",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Aux_Switch"),
                            EquNode(nextId("equ"), "Step_No", 10)
                        ),
                        outputs = listOf(MovNode(nextId("mov"), sourceTag = null, sourceLiteral = 20, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Open Stop_NC to reset Step_No back to 0",
                        inputs = listOf(XioNode(nextId("xio"), "Stop_NC")),
                        outputs = listOf(MovNode(nextId("mov"), sourceTag = null, sourceLiteral = 0, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = startIndex + 3,
                        comment = "Stage 1 output active at Step_No == 10",
                        inputs = listOf(EquNode(nextId("equ"), "Step_No", 10)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = startIndex + 4,
                        comment = "Stage 2 output active at Step_No == 20",
                        inputs = listOf(EquNode(nextId("equ"), "Step_No", 20)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_lim_window_band",
            title = "Deadband Window Alarm (LIM)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "LIM(30..70) -> LED_G4 | LIM(71..29) -> LED_A1",
            summary = "Inclusive LIM lights LED_G4 inside 30–70%; wrap-around LIM (Lo > Hi) trips LED_A1 outside band.",
            requiredTags = listOf(
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("LED_G4", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Safe operating window (30% <= AO_Pot_1 <= 70%)",
                        inputs = listOf(LimNode(nextId("lim"), "AO_Pot_1", lowLimit = 30, highLimit = 70)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G4"))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Out-of-band wrap-around alarm (<=29% or >=71%)",
                        inputs = listOf(LimNode(nextId("lim"), "AO_Pot_1", lowLimit = 71, highLimit = 29)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_math_scaling",
            title = "Analog PSI Scaling (MUL/ADD)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "MUL(AO_Pot_1 × 2 -> Scaled_PSI) + ADD(+10 -> Line_PSI)",
            summary = "Flip Aux_Switch ON to scale AO_Pot_1 (×2 + 10 = Line_PSI); GRT > 120 energizes dual parallel alarm/pilot outputs.",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Scaled_PSI", SandboxTagKind.INT_REG),
                SandboxTagDef("Line_PSI", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Gain stage: Scaled_PSI = AO_Pot_1 × 2",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(
                            MathNode(
                                id = nextId("math"),
                                op = MathOp.MUL,
                                sourceATag = "AO_Pot_1",
                                sourceALiteral = 0,
                                sourceBTag = null,
                                sourceBLiteral = 2,
                                destTag = "Scaled_PSI"
                            )
                        )
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Offset stage: Line_PSI = Scaled_PSI + 10",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(
                            MathNode(
                                id = nextId("math"),
                                op = MathOp.ADD,
                                sourceATag = "Scaled_PSI",
                                sourceALiteral = 0,
                                sourceBTag = null,
                                sourceBLiteral = 10,
                                destTag = "Line_PSI"
                            )
                        )
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "High pressure drives parallel pilot & alarm coils",
                        inputs = listOf(GrtNode(nextId("grt"), "Line_PSI", 120)),
                        outputs = listOf(
                            OteNode(nextId("ote"), "LED_A1"),
                            OteNode(nextId("ote"), "LED_G1")
                        )
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_parallel_outputs",
            title = "Motor + Timer + Pilot (Parallel Out)",
            category = PatternCategory.LOGIC,
            mnemonicPreview = "(Start_PB | LED_G1) & Stop_NC -> [LED_G1 || TON || LED_G2]",
            summary = "Single sealed rung branches downward into three parallel outputs: motor coil, run timer, and pilot light.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Parallel output branches: motor, run timer, and status lamp",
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
                        outputs = listOf(
                            OteNode(nextId("ote"), "LED_G1"),
                            TonNode(nextId("ton"), "Run_Tmr", 1500L),
                            OteNode(nextId("ote"), "LED_G2")
                        )
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_osf_falling",
            title = "One-Shot Falling + Toggle",
            category = PatternCategory.LOGIC,
            mnemonicPreview = "Start_PB -> [OSF] -> OTL(LED_G3) | Aux -> OTU(LED_G3)",
            summary = "Triggers a 1-scan pulse only when Start_PB is RELEASED (1 -> 0 falling edge) using OSF.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Falling_Pulse", SandboxTagKind.COIL_BOOL),
                SandboxTagDef("LED_G3", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Pulse Falling_Pulse for 1 scan when Start_PB releases (1->0)",
                        inputs = listOf(
                            XicNode(nextId("xic"), "Start_PB"),
                            OsfNode(nextId("osf"), storageTag = "Fall_SB_1", outputBitTag = "Falling_Pulse")
                        ),
                        outputs = listOf(OtlNode(nextId("otl"), "LED_G3"))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Flip Aux_Switch ON to clear LED_G3",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(OtuNode(nextId("otu"), "LED_G3"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_bsl_conveyor",
            title = "Bit-Shift Bottle Tracking (BSL)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "Start_PB -> BSL(Reject_Reg, Bit=Aux_Switch, Len=8)",
            summary = "Shifts Aux_Switch pass/reject state 1 pocket per Start_PB pulse down an 8-bit conveyor tracking array.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Reject_Reg", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Shift Aux_Switch state into Reject_Reg[0] every Start_PB pulse",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(BslNode(nextId("bsl"), arrayTag = "Reject_Reg", bitTag = "Aux_Switch", length = 8))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Fire reject diverter LED_A1 when pocket 3 holds bad part",
                        inputs = listOf(XicNode(nextId("xic"), "Reject_Reg.3")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A1"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_sqo_sequencer",
            title = "Mask Sequencer Output (SQO)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "Start_PB -> SQO(Seq_Ctrl, Out_Word, [1,2,4,8])",
            summary = "Steps through 4 bit-masked phase words (1->2->4->8) on each Start_PB pulse and drives LED_G1 at Step 1.",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Out_Word", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_G2", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Advance SQO step table [1, 2, 4, 8] -> Out_Word",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(
                            SqoNode(
                                id = nextId("sqo"),
                                sequencerTag = "Seq_Ctrl",
                                destTag = "Out_Word",
                                mask = 0xFF,
                                steps = listOf(1, 2, 4, 8)
                            )
                        )
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Out_Word == 1 energizes LED_G1",
                        inputs = listOf(EquNode(nextId("equ"), "Out_Word", 1)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Seq_Ctrl.DN indicates final step reached -> LED_G2",
                        inputs = listOf(XicNode(nextId("xic"), "Seq_Ctrl.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_fifo_queue",
            title = "FIFO Part Queue (FFL / FFU)",
            category = PatternCategory.SEQUENCER,
            mnemonicPreview = "Start_PB -> FFL(AO_Pot_1) | Aux -> FFU(Next_Job)",
            summary = "Queues integer job codes from AO_Pot_1 on Start_PB (FFL) and dequeues oldest first when Aux_Switch toggles (FFU).",
            requiredTags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Next_Job", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_A2", SandboxTagKind.LED_AMBER)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Load AO_Pot_1 into Job_Queue on Start_PB",
                        inputs = listOf(XicNode(nextId("xic"), "Start_PB")),
                        outputs = listOf(FflNode(nextId("ffl"), fifoTag = "Job_Queue", sourceTag = "AO_Pot_1", capacity = 6))
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "Unload oldest entry into Next_Job on Aux_Switch",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(FfuNode(nextId("ffu"), fifoTag = "Job_Queue", destTag = "Next_Job", capacity = 6))
                    ),
                    LadderRung(
                        index = startIndex + 2,
                        comment = "Queue full (.DN) lights Amber LED_A2",
                        inputs = listOf(XicNode(nextId("xic"), "Job_Queue.DN")),
                        outputs = listOf(OteNode(nextId("ote"), "LED_A2"))
                    )
                )
            }
        ),
        LadderPattern(
            id = "pat_pid_tank_loop",
            title = "PID Tank Level Controller",
            category = PatternCategory.ANALOG,
            mnemonicPreview = "Aux_Switch -> PID(PV=Tank_Level, SP=Tank_SP -> Fill_Valve_CV)",
            summary = "Closed-loop PID controller modulates Fill_Valve_CV (0–100%) to hold Tank_Level at Tank_SP.",
            requiredTags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("Tank_Level", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Tank_SP", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Fill_Valve_CV", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN)
            ),
            buildRungs = { startIndex, nextId ->
                listOf(
                    LadderRung(
                        index = startIndex,
                        comment = "Run Tank_PID loop when Aux_Switch enabled",
                        inputs = listOf(XicNode(nextId("xic"), "Aux_Switch")),
                        outputs = listOf(
                            PidNode(
                                id = nextId("pid"),
                                loopTag = "Tank_PID",
                                pvTag = "Tank_Level",
                                spTag = "Tank_SP",
                                cvTag = "Fill_Valve_CV",
                                kp = 1.8f,
                                ki = 0.45f,
                                kd = 0.2f
                            )
                        )
                    ),
                    LadderRung(
                        index = startIndex + 1,
                        comment = "In-band indicator when Tank_Level within 55..75%",
                        inputs = listOf(LimNode(nextId("lim"), "Tank_Level", 55, 75)),
                        outputs = listOf(OteNode(nextId("ote"), "LED_G1"))
                    )
                )
            }
        )
    )
}
