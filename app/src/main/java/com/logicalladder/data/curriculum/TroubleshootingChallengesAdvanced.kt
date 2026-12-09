package com.logicalladder.data.curriculum

import com.logicalladder.plc.BslNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LimNode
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
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationCode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode

internal object TroubleshootingChallengesAdvanced {
    val challenges: List<TroubleshootingChallenge> = listOf(
        TroubleshootingChallenge(
            id = "tr_math_scaling_bug",
            title = "Broken Analog PSI Scaling",
            difficulty = "Technician III",
            xpReward = 190,
            category = "Math & Scaling",
            symptom = "Even with AO_Pot_1 cranked to 75%, Scaled_PSI only reads 73 instead of 150 PSI—so neither High_PSI_Lamp nor Relief_Valve ever activates!",
            expectedBehavior = "When Scale_Enable = 1, Scaled_PSI must equal AO_Pot_1 × 2 (so 75% → 150 PSI trips both parallel outputs High_PSI_Lamp and Relief_Valve, while 40% → 80 PSI keeps both OFF).",
            hint = "Inspect Rung 0000: the math block uses SUB(AO_Pot_1 - 2 -> Scaled_PSI) instead of MUL(AO_Pot_1 × 2). Tap the math block on Rung 0000 and switch the operation to MUL.",
            availableTags = listOf("Scale_Enable", "AO_Pot_1", "Scaled_PSI", "High_PSI_Lamp", "Relief_Valve"),
            faultyProgram = LadderProgram(
                title = "Faulty PSI Scaling Math",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "BUG: Subtracts 2 instead of multiplying AO_Pot_1 × 2",
                        inputs = listOf(XicNode("tr_ms_1", "Scale_Enable")),
                        outputs = listOf(
                            MathNode(
                                id = "tr_ms_m1",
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
                        comment = "High pressure drives both lamp and relief valve in parallel",
                        inputs = listOf(
                            XicNode("tr_ms_2", "Scale_Enable"),
                            GrtNode("tr_ms_grt", "Scaled_PSI", 120)
                        ),
                        outputs = listOf(
                            OteNode("tr_ms_o1", "High_PSI_Lamp"),
                            OteNode("tr_ms_o2", "Relief_Valve")
                        )
                    )
                ),
                initialAnalogTags = mapOf("AO_Pot_1" to 75),
                initialIntTags = mapOf("Scaled_PSI" to 0)
            ),
            ioControls = listOf(
                IoControlSpec("Scale_Enable", "Scale_Enable", IoControlType.SELECTOR_SWITCH, true)
            ),
            analogValues = mapOf("AO_Pot_1" to 75),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(
                    LadderProgram(
                        title = "Verify Math Scaling",
                        rungs = rungs,
                        initialAnalogTags = mapOf("AO_Pot_1" to 75),
                        initialIntTags = mapOf("Scaled_PSI" to 0)
                    ),
                    controls
                )

                engine.setInputTag("Scale_Enable", true)
                engine.setAnalogTag("AO_Pot_1", 75)
                val highSnap = engine.stepScan(50L)
                val scaled150 = highSnap.intTags["Scaled_PSI"] == 150
                val bothOutputsOn = highSnap.boolTags["High_PSI_Lamp"] == true &&
                    highSnap.boolTags["Relief_Valve"] == true

                engine.setAnalogTag("AO_Pot_1", 40)
                val lowSnap = engine.stepScan(50L)
                val scaled80 = lowSnap.intTags["Scaled_PSI"] == 80 &&
                    lowSnap.boolTags["High_PSI_Lamp"] != true &&
                    lowSnap.boolTags["Relief_Valve"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve structural error"
                    ),
                    VerificationCheckItem(
                        label = "AO_Pot_1 = 75% scales Scaled_PSI to 150",
                        passed = scaled150,
                        detail = if (scaled150) "Scaled_PSI = 150 PSI (75 × 2)" else "Expected Scaled_PSI = 150, got ${highSnap.intTags["Scaled_PSI"]}"
                    ),
                    VerificationCheckItem(
                        label = "Parallel outputs High_PSI_Lamp & Relief_Valve trip at 150 PSI",
                        passed = bothOutputsOn,
                        detail = if (bothOutputsOn) "Both parallel output branches energized" else "High_PSI_Lamp=${highSnap.boolTags["High_PSI_Lamp"]}, Relief_Valve=${highSnap.boolTags["Relief_Valve"]}"
                    ),
                    VerificationCheckItem(
                        label = "AO_Pot_1 = 40% scales to 80 PSI & keeps both outputs OFF",
                        passed = scaled80,
                        detail = if (scaled80) "Scaled_PSI = 80 PSI and parallel outputs dropped safely" else "Unexpected Scaled_PSI=${lowSnap.intTags["Scaled_PSI"]} or output stayed ON"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_tank_pid_interlock",
            title = "Tank PID & Level Alarm Multi-Rung Fault",
            difficulty = "Technician II",
            xpReward = 220,
            category = "Closed-Loop PID",
            symptom = "Even with Auto_Run ON and healthy Stop_NC, the PID pump valve stays at 0% while Hi_Level_Alarm trips at only 30% tank level!",
            expectedBehavior = "With Auto_Run=1 and Stop_NC=1, Pump_Permit must seal in, the PID loop must drive Valve_CV > 0 to raise Tank_Level_PV toward AO_Pot_1 (60%), and Hi_Level_Alarm must stay OFF until level >= 80%.",
            hint = "Inspect TWO rungs: Rung 0000 uses XIO(Stop_NC) on a normally-closed healthy contact (flip to XIC), and Rung 0002 trips Hi_Level_Alarm at GRT > 25 instead of >= 80.",
            availableTags = listOf("Auto_Run", "Stop_NC", "Pump_Permit", "Tank_Level_PV", "AO_Pot_1", "Valve_CV", "Hi_Level_Alarm"),
            faultyProgram = LadderProgram(
                title = "Faulty Tank PID Control",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "BUG 1: Stop_NC is inverted to XIO, blocking Pump_Permit",
                        inputs = listOf(
                            XicNode("tr_pid_1", "Auto_Run"),
                            XioNode("tr_pid_2", "Stop_NC")
                        ),
                        outputs = listOf(OteNode("tr_pid_o1", "Pump_Permit"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "PID controls fill Valve_CV when Pump_Permit is TRUE",
                        inputs = listOf(XicNode("tr_pid_3", "Pump_Permit")),
                        outputs = listOf(
                            PidNode(
                                id = "tr_pid_blk",
                                loopTag = "Tank_PID",
                                pvTag = "Tank_Level_PV",
                                spTag = "AO_Pot_1",
                                cvTag = "Valve_CV",
                                kp = 1.6f,
                                ki = 0.2f,
                                kd = 0.05f
                            )
                        )
                    ),
                    LadderRung(
                        index = 2,
                        comment = "BUG 2: High-level alarm threshold set way too low (25%)",
                        inputs = listOf(GrtNode("tr_pid_grt", "Tank_Level_PV", 25)),
                        outputs = listOf(OteNode("tr_pid_o2", "Hi_Level_Alarm"))
                    )
                ),
                initialAnalogTags = mapOf("AO_Pot_1" to 60),
                initialIntTags = mapOf("Tank_Level_PV" to 20, "Valve_CV" to 0),
                processModel = ProcessPlantModel.TANK_FILL
            ),
            ioControls = listOf(
                IoControlSpec("Auto_Run", "Auto_Run", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            ),
            analogValues = mapOf("AO_Pot_1" to 60),
            verifyFix = { rungs, controls ->
                verifyTankPidInterlock(
                    LadderProgram(
                        title = "Verify Tank PID",
                        rungs = rungs,
                        initialAnalogTags = mapOf("AO_Pot_1" to 60),
                        initialIntTags = mapOf("Tank_Level_PV" to 20, "Valve_CV" to 0),
                        processModel = ProcessPlantModel.TANK_FILL
                    ),
                    controls
                )
            },
            verifyProgram = ::verifyTankPidInterlock
        ),
        TroubleshootingChallenge(
            id = "tr_cnc_subroutine_call",
            title = "CNC Subroutine JSR & Ready Interlock",
            difficulty = "Master Controls",
            xpReward = 240,
            category = "Subroutines & JSR",
            symptom = "Cycle_Start and Guard_Closed are ON, yet the ToolChange subroutine never executes and Spindle_Run locks out!",
            expectedBehavior = "Rung 0000 must JSR into ToolChange when Cycle_Start is ON so Tool_Ready tracks Guard_Closed, and Rung 0001 must require Tool_Ready = 1 (not 0) to run Spindle_Run.",
            hint = "Two-rung fix: on Rung 0000 retarget JSR from Wrong_Sub to ToolChange, then on Rung 0001 flip XIO(Tool_Ready) to XIC(Tool_Ready).",
            availableTags = listOf("Cycle_Start", "Guard_Closed", "ToolChange", "Tool_Ready", "Spindle_Run"),
            faultyProgram = LadderProgram(
                title = "Faulty CNC Subroutine",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "BUG 1: JSR calls Wrong_Sub instead of ToolChange",
                        inputs = listOf(XicNode("tr_cnc_1", "Cycle_Start")),
                        outputs = listOf(JsrNode("tr_cnc_jsr", targetRoutineId = "Wrong_Sub", targetRoutineName = "Wrong_Sub"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "BUG 2: XIO(Tool_Ready) blocks spindle when tool is ready",
                        inputs = listOf(
                            XicNode("tr_cnc_3", "Cycle_Start"),
                            XioNode("tr_cnc_4", "Tool_Ready")
                        ),
                        outputs = listOf(OteNode("tr_cnc_o1", "Spindle_Run"))
                    )
                ),
                subroutines = listOf(
                    PlcRoutine(
                        id = "ToolChange",
                        name = "ToolChange",
                        kind = RoutineKind.SUBROUTINE,
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Sets Tool_Ready when called via JSR",
                                inputs = listOf(XicNode("tr_sub_1", "Guard_Closed")),
                                outputs = listOf(
                                    SbrNode("tr_sub_sbr", "ToolChange"),
                                    OteNode("tr_sub_ote", "Tool_Ready")
                                )
                            )
                        )
                    )
                ),
                processModel = ProcessPlantModel.CNC_AXIS
            ),
            ioControls = listOf(
                IoControlSpec("Cycle_Start", "Cycle_Start", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Guard_Closed", "Guard_Closed", IoControlType.SELECTOR_SWITCH, true)
            ),
            verifyFix = { rungs, controls ->
                val challenge = requireNotNull(TroubleshootingCatalog.findChallenge("tr_cnc_subroutine_call")) {
                    "Missing CNC subroutine troubleshooting challenge"
                }
                verifyCncSubroutineCall(challenge.faultyProgram.copy(rungs = rungs), controls)
            },
            verifyProgram = ::verifyCncSubroutineCall
        ),
        TroubleshootingChallenge(
            id = "tr_bsl_reject_pulse",
            title = "BSL Conveyor Shift & Edge Trigger",
            difficulty = "Technician II",
            xpReward = 210,
            category = "Shift Registers & Edges",
            symptom = "Holding Index_Cmd shifts the entire Reject_SR array on every scan instead of once per part, and Diverter_Sol is energized when no reject bit reaches stage 3!",
            expectedBehavior = "Rung 0001 must trigger BSL on Shift_Pulse (one-shot) instead of raw Index_Cmd, and Rung 0002 must use XIC(Reject_SR.3) so Diverter_Sol fires only when a bad part reaches bit 3.",
            hint = "On Rung 0001 change XIC(Index_Cmd) to Shift_Pulse. On Rung 0002 flip XIO(Reject_SR.3) to XIC(Reject_SR.3).",
            availableTags = listOf("Index_Cmd", "Bad_Part", "Shift_Pulse", "Pulse_Lamp", "Reject_SR.3", "Diverter_Sol"),
            faultyProgram = LadderProgram(
                title = "Faulty BSL Reject Line",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "One-shot rising edge produces single-scan Shift_Pulse",
                        inputs = listOf(
                            XicNode("tr_bsl_1", "Index_Cmd"),
                            OsrNode("tr_bsl_osr", storageTag = "PE_SB", outputBitTag = "Shift_Pulse")
                        ),
                        outputs = listOf(OteNode("tr_bsl_o0", "Pulse_Lamp"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "BUG 1: Raw Index_Cmd shifts Reject_SR on every scan!",
                        inputs = listOf(XicNode("tr_bsl_2", "Index_Cmd")),
                        outputs = listOf(
                            BslNode("tr_bsl_blk", arrayTag = "Reject_SR", bitTag = "Bad_Part", length = 8)
                        )
                    ),
                    LadderRung(
                        index = 2,
                        comment = "BUG 2: Inverted XIO fires diverter when bit 3 is 0",
                        inputs = listOf(XioNode("tr_bsl_3", "Reject_SR.3")),
                        outputs = listOf(OteNode("tr_bsl_o2", "Diverter_Sol"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Index_Cmd", "Index_Cmd", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Bad_Part", "Bad_Part", IoControlType.SELECTOR_SWITCH, false)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(LadderProgram("Verify BSL Edge", rungs), controls)

                // Hold Index_Cmd ON with Bad_Part=true for 3 scans -> should only shift bit 0 once!
                engine.setInputTag("Bad_Part", true)
                engine.setInputTag("Index_Cmd", true)
                engine.stepScan(50L)
                engine.stepScan(50L)
                val heldSnap = engine.stepScan(50L)
                val bitsAfterHeld = heldSnap.shiftRegisters["Reject_SR"]?.bits ?: emptyList()
                val singleShiftOnly = bitsAfterHeld.getOrNull(0) == true &&
                    bitsAfterHeld.getOrNull(1) != true &&
                    bitsAfterHeld.getOrNull(2) != true &&
                    bitsAfterHeld.getOrNull(3) != true &&
                    heldSnap.boolTags["Diverter_Sol"] != true

                // Cycle Index_Cmd 3 more times with Bad_Part=false so bit shifts 0 -> 1 -> 2 -> 3
                engine.setInputTag("Bad_Part", false)
                repeat(3) {
                    engine.setInputTag("Index_Cmd", false)
                    engine.stepScan(50L)
                    engine.setInputTag("Index_Cmd", true)
                    engine.stepScan(50L)
                }
                val shiftedSnap = engine.stepScan(50L)
                val bit3Set = shiftedSnap.shiftRegisters["Reject_SR"]?.bits?.getOrNull(3) == true
                val diverterAtStage3 = bit3Set && shiftedSnap.boolTags["Diverter_Sol"] == true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid BSL & edge rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve validation error"
                    ),
                    VerificationCheckItem(
                        label = "Holding Index_Cmd shifts Reject_SR exactly once",
                        passed = singleShiftOnly,
                        detail = if (singleShiftOnly) {
                            "Reject_SR bit 0 = 1 only after 3 scans held"
                        } else {
                            "Reject_SR bits=${bitsAfterHeld.take(4).joinToString("") { if (it) "1" else "0" }} (double-shifted or inverted diverter)"
                        }
                    ),
                    VerificationCheckItem(
                        label = "After 3 clean index pulses, Reject_SR.3 trips Diverter_Sol",
                        passed = diverterAtStage3,
                        detail = if (diverterAtStage3) "Reject_SR.3=1 -> Diverter_Sol=1" else "Reject_SR.3=$bit3Set, Diverter_Sol=${shiftedSnap.boolTags["Diverter_Sol"]}"
                    )
                )
                buildResult(checks)
            }
        )
    )
}
