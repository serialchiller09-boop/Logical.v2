package com.example.data.curriculum

import com.example.plc.BslNode
import com.example.plc.EquNode
import com.example.plc.GrtNode
import com.example.plc.IoControlSpec
import com.example.plc.IoControlType
import com.example.plc.JsrNode
import com.example.plc.LadderLogicValidator
import com.example.plc.LadderProgram
import com.example.plc.LadderRung
import com.example.plc.LimNode
import com.example.plc.MathNode
import com.example.plc.MathOp
import com.example.plc.MovNode
import com.example.plc.OsrNode
import com.example.plc.OteNode
import com.example.plc.ParallelBranchNode
import com.example.plc.PidNode
import com.example.plc.PlcRoutine
import com.example.plc.PlcScanEngine
import com.example.plc.ProcessPlantModel
import com.example.plc.ResNode
import com.example.plc.RoutineKind
import com.example.plc.RtoNode
import com.example.plc.SbrNode
import com.example.plc.TonNode
import com.example.plc.ValidationCode
import com.example.plc.ValidationSeverity
import com.example.plc.XicNode
import com.example.plc.XioNode

data class VerificationCheckItem(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class TroubleshootingVerificationResult(
    val passed: Boolean,
    val summary: String,
    val checks: List<VerificationCheckItem>
)

data class TroubleshootingChallenge(
    val id: String,
    val title: String,
    val difficulty: String,
    val xpReward: Int,
    val category: String,
    val symptom: String,
    val expectedBehavior: String,
    val hint: String,
    val availableTags: List<String>,
    val faultyProgram: LadderProgram,
    val ioControls: List<IoControlSpec>,
    val analogValues: Map<String, Int> = emptyMap(),
    val verifyFix: (List<LadderRung>, List<IoControlSpec>) -> TroubleshootingVerificationResult,
    val verifyProgram: ((LadderProgram, List<IoControlSpec>) -> TroubleshootingVerificationResult)? = null
)

object TroubleshootingCatalog {

    val challenges: List<TroubleshootingChallenge> = listOf(
        TroubleshootingChallenge(
            id = "tr_double_coil",
            title = "Double-Coil Conveyor Conflict",
            difficulty = "Technician I",
            xpReward = 120,
            category = "Scan Cycle & Coils",
            symptom = "Turning Auto_Run ON energizes Rung 0000, yet Conveyor_Run stays 0 whenever Override_Sw is OFF.",
            expectedBehavior = "Eliminate the duplicate OTE coil so Conveyor_Run runs when either Auto_Run OR Override_Sw is ON, and stops when both are OFF.",
            hint = "Rung 0001 writes a second OTE(Conveyor_Run) and overwrites Rung 0000 every scan. Combine Auto_Run and Override_Sw in a parallel OR branch on Rung 0000, then delete Rung 0001.",
            availableTags = listOf("Auto_Run", "Override_Sw", "Conveyor_Run"),
            faultyProgram = LadderProgram(
                title = "Faulty Conveyor Dual-Control",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Auto mode runs conveyor",
                        inputs = listOf(XicNode("tr_dc_1", "Auto_Run")),
                        outputs = listOf(OteNode("tr_dc_o1", "Conveyor_Run"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Manual override runs conveyor (Duplicate OTE!)",
                        inputs = listOf(XicNode("tr_dc_2", "Override_Sw")),
                        outputs = listOf(OteNode("tr_dc_o2", "Conveyor_Run"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Auto_Run", "Auto_Run", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Override_Sw", "Override_Sw", IoControlType.SELECTOR_SWITCH, false)
            ),
            verifyFix = { rungs, controls ->
                val issues = LadderLogicValidator.validate(rungs)
                val noDoubleCoil = issues.none {
                    it.code == ValidationCode.DOUBLE_COIL || it.code == ValidationCode.DANGLING_BRANCH
                }

                val engine = PlcScanEngine(
                    LadderProgram("Verify Double Coil", rungs),
                    controls
                )
                engine.setInputTag("Auto_Run", false)
                engine.setInputTag("Override_Sw", false)
                val bothOff = engine.stepScan(50L).boolTags["Conveyor_Run"] != true

                engine.setInputTag("Auto_Run", true)
                engine.setInputTag("Override_Sw", false)
                val autoOnly = engine.stepScan(50L).boolTags["Conveyor_Run"] == true

                engine.setInputTag("Auto_Run", false)
                engine.setInputTag("Override_Sw", true)
                val overrideOnly = engine.stepScan(50L).boolTags["Conveyor_Run"] == true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "No double-coil or dangling branch faults",
                        passed = noDoubleCoil,
                        detail = if (noDoubleCoil) "Single OTE drives Conveyor_Run" else "Remove duplicate OTE(Conveyor_Run) or fix incomplete branch"
                    ),
                    VerificationCheckItem(
                        label = "Auto_Run = 1, Override_Sw = 0 -> Conveyor_Run = 1",
                        passed = autoOnly,
                        detail = if (autoOnly) "Auto mode drives conveyor cleanly" else "Conveyor_Run dropped to 0 when Auto_Run = 1"
                    ),
                    VerificationCheckItem(
                        label = "Auto_Run = 0, Override_Sw = 1 -> Conveyor_Run = 1",
                        passed = overrideOnly,
                        detail = if (overrideOnly) "Override branch drives conveyor" else "Override_Sw did not energize Conveyor_Run"
                    ),
                    VerificationCheckItem(
                        label = "Both inputs 0 -> Conveyor_Run = 0",
                        passed = bothOff,
                        detail = if (bothOff) "Conveyor stops when both inputs are OFF" else "Conveyor stayed ON with both inputs OFF"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_inverted_nc_stop",
            title = "Inverted NC E-Stop Fault",
            difficulty = "Technician I",
            xpReward = 130,
            category = "Fail-Safe Wiring",
            symptom = "Pressing Start_PB refuses to start Motor_Run while Stop_NC is healthy (1). The motor only runs if Stop_NC is held open (0)!",
            expectedBehavior = "With Stop_NC healthy (1), pulsing Start_PB seals Motor_Run ON after release; opening Stop_NC (0) stops Motor_Run.",
            hint = "A fail-safe Normally-Closed Stop pushbutton evaluates to 1 when healthy. Flip XIO(Stop_NC) on Rung 0000 to XIC(Stop_NC).",
            availableTags = listOf("Start_PB", "Stop_NC", "Motor_Run"),
            faultyProgram = LadderProgram(
                title = "Faulty Inverted Stop Contact",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "3-wire seal-in with inverted Stop_NC instruction",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = "tr_inc_br",
                                branches = listOf(
                                    listOf(XicNode("tr_inc_1", "Start_PB")),
                                    listOf(XicNode("tr_inc_2", "Motor_Run"))
                                )
                            ),
                            XioNode("tr_inc_3", "Stop_NC")
                        ),
                        outputs = listOf(OteNode("tr_inc_o1", "Motor_Run"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(LadderProgram("Verify NC Stop", rungs), controls)

                engine.setInputTag("Start_PB", false)
                engine.setInputTag("Stop_NC", true)
                val idleOff = engine.stepScan(50L).boolTags["Motor_Run"] != true

                engine.setInputTag("Start_PB", true)
                val started = engine.stepScan(50L).boolTags["Motor_Run"] == true

                engine.setInputTag("Start_PB", false)
                engine.stepScan(50L)
                val sealedOn = engine.stepScan(50L).boolTags["Motor_Run"] == true

                engine.setInputTag("Stop_NC", false)
                val stoppedOnOpen = engine.stepScan(50L).boolTags["Motor_Run"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural ladder errors" else "Resolve structural ladder error first"
                    ),
                    VerificationCheckItem(
                        label = "Healthy Stop_NC = 1, Start_PB = 0 -> Motor_Run = 0",
                        passed = idleOff,
                        detail = if (idleOff) "Motor stays idle before Start" else "Motor started without Start_PB"
                    ),
                    VerificationCheckItem(
                        label = "Pulse Start_PB then release -> Motor_Run seals ON",
                        passed = started && sealedOn,
                        detail = if (started && sealedOn) "3-wire seal-in held after Start release" else "Motor failed to start or dropped after releasing Start_PB"
                    ),
                    VerificationCheckItem(
                        label = "Open Stop_NC (0) -> Motor_Run = 0",
                        passed = stoppedOnOpen,
                        detail = if (stoppedOnOpen) "Stop pushbutton drops Motor_Run safely" else "Motor stayed ON when Stop_NC opened"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_broken_seal_in",
            title = "Broken Seal-In Holding Branch",
            difficulty = "Technician I",
            xpReward = 135,
            category = "Motor Seal-In",
            symptom = "Conveyor_Run energizes while holding Start_PB down, but immediately drops out when Start_PB is released.",
            expectedBehavior = "Releasing Start_PB (with Aux_Sensor OFF and Stop_NC healthy) keeps Conveyor_Run sealed ON until Stop_NC opens.",
            hint = "Look at the lower leg of the parallel branch on Rung 0000: it checks Aux_Sensor instead of Conveyor_Run. Retarget that XIC contact to Conveyor_Run.",
            availableTags = listOf("Start_PB", "Stop_NC", "Conveyor_Run", "Aux_Sensor"),
            faultyProgram = LadderProgram(
                title = "Faulty Seal-In Branch Tag",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Lower branch references Aux_Sensor instead of Conveyor_Run",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = "tr_bs_br",
                                branches = listOf(
                                    listOf(XicNode("tr_bs_1", "Start_PB")),
                                    listOf(XicNode("tr_bs_2", "Aux_Sensor"))
                                )
                            ),
                            XicNode("tr_bs_3", "Stop_NC")
                        ),
                        outputs = listOf(OteNode("tr_bs_o1", "Conveyor_Run"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true),
                IoControlSpec("Aux_Sensor", "Aux_Sensor", IoControlType.SELECTOR_SWITCH, false)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(LadderProgram("Verify Seal-In", rungs), controls)

                engine.setInputTag("Aux_Sensor", false)
                engine.setInputTag("Stop_NC", true)
                engine.setInputTag("Start_PB", true)
                val runsOnStart = engine.stepScan(50L).boolTags["Conveyor_Run"] == true

                engine.setInputTag("Start_PB", false)
                engine.stepScan(50L)
                val holdsAfterRelease = engine.stepScan(50L).boolTags["Conveyor_Run"] == true

                engine.setInputTag("Stop_NC", false)
                val dropsOnStop = engine.stepScan(50L).boolTags["Conveyor_Run"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "Parallel branch intact" else "Fix dangling branch or structural error"
                    ),
                    VerificationCheckItem(
                        label = "Start_PB = 1 energizes Conveyor_Run",
                        passed = runsOnStart,
                        detail = if (runsOnStart) "Starts on Start_PB press" else "Conveyor_Run did not start"
                    ),
                    VerificationCheckItem(
                        label = "Release Start_PB -> Conveyor_Run stays latched",
                        passed = holdsAfterRelease,
                        detail = if (holdsAfterRelease) "Seal-in contact Conveyor_Run holds power" else "Conveyor_Run dropped when Start_PB released"
                    ),
                    VerificationCheckItem(
                        label = "Stop_NC = 0 drops Conveyor_Run",
                        passed = dropsOnStop,
                        detail = if (dropsOnStop) "Stop_NC cleanly breaks seal-in" else "Stop_NC did not drop Conveyor_Run"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_contradictory_interlock",
            title = "Dead Guard Interlock Rung",
            difficulty = "Technician II",
            xpReward = 140,
            category = "Safety Interlocks",
            symptom = "Even when Guard_Closed = 1 and Start_Cmd = 1, Press_Enable never turns ON!",
            expectedBehavior = "Press_Enable must turn ON when Start_Cmd = 1 and Guard_Closed = 1, and turn OFF whenever Guard_Closed = 0 or Start_Cmd = 0.",
            hint = "Rung 0000 checks both XIC(Guard_Closed) and XIO(Guard_Closed) in series—a bit cannot be 1 and 0 in the same scan. Delete the erroneous XIO(Guard_Closed).",
            availableTags = listOf("Start_Cmd", "Guard_Closed", "Press_Enable"),
            faultyProgram = LadderProgram(
                title = "Faulty Guard Interlock",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Contradictory XIC + XIO on Guard_Closed",
                        inputs = listOf(
                            XicNode("tr_ci_1", "Start_Cmd"),
                            XicNode("tr_ci_2", "Guard_Closed"),
                            XioNode("tr_ci_3", "Guard_Closed")
                        ),
                        outputs = listOf(OteNode("tr_ci_o1", "Press_Enable"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_Cmd", "Start_Cmd", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Guard_Closed", "Guard_Closed", IoControlType.SELECTOR_SWITCH, true)
            ),
            verifyFix = { rungs, controls ->
                val issues = LadderLogicValidator.validate(rungs)
                val noConflict = issues.none {
                    it.code == ValidationCode.CONTRADICTORY_SERIES_CONTACTS ||
                        it.severity == ValidationSeverity.ERROR
                }
                val engine = PlcScanEngine(LadderProgram("Verify Guard", rungs), controls)

                engine.setInputTag("Start_Cmd", true)
                engine.setInputTag("Guard_Closed", true)
                val runsWhenClosed = engine.stepScan(50L).boolTags["Press_Enable"] == true

                engine.setInputTag("Guard_Closed", false)
                val stopsWhenGuardOpen = engine.stepScan(50L).boolTags["Press_Enable"] != true

                engine.setInputTag("Start_Cmd", false)
                engine.setInputTag("Guard_Closed", true)
                val stopsWhenCmdOff = engine.stepScan(50L).boolTags["Press_Enable"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "No contradictory XIC/XIO series conflict",
                        passed = noConflict,
                        detail = if (noConflict) "Interlock contacts consistent" else "Contradictory Guard_Closed contacts still present"
                    ),
                    VerificationCheckItem(
                        label = "Start_Cmd = 1 & Guard_Closed = 1 -> Press_Enable = 1",
                        passed = runsWhenClosed,
                        detail = if (runsWhenClosed) "Press enables with guard closed" else "Press_Enable stayed 0 with both inputs ON"
                    ),
                    VerificationCheckItem(
                        label = "Guard_Closed = 0 -> Press_Enable = 0",
                        passed = stopsWhenGuardOpen,
                        detail = if (stopsWhenGuardOpen) "Open guard safely disables press" else "Press remained ON with Guard_Closed = 0"
                    ),
                    VerificationCheckItem(
                        label = "Start_Cmd = 0 -> Press_Enable = 0",
                        passed = stopsWhenCmdOff,
                        detail = if (stopsWhenCmdOff) "Press stops when Start_Cmd = 0" else "Press remained ON with Start_Cmd = 0"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_missing_rto_reset",
            title = "Stuck Maintenance Timer (Missing RES)",
            difficulty = "Technician II",
            xpReward = 150,
            category = "Retentive Timers",
            symptom = "Once Runtime_Tmr reaches 1000ms and lights Service_Due, pressing Maint_Reset_PB turns on Lamp_Test instead of resetting the RTO!",
            expectedBehavior = "Runtime_Tmr retains .ACC/.DN when Pump_Run turns OFF, and pressing Maint_Reset_PB executes RES(Runtime_Tmr) to zero .ACC and clear Service_Due.",
            hint = "Select Rung 0002, change the output instruction type from OTE to RES, and target Runtime_Tmr.",
            availableTags = listOf("Pump_Run", "Maint_Reset_PB", "Runtime_Tmr", "Runtime_Tmr.DN", "Service_Due", "Lamp_Test"),
            faultyProgram = LadderProgram(
                title = "Faulty RTO Maintenance Reset",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Accumulate pump runtime up to 1000ms",
                        inputs = listOf(XicNode("tr_mr_1", "Pump_Run")),
                        outputs = listOf(RtoNode("tr_mr_t1", "Runtime_Tmr", 1000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Alert maintenance when Runtime_Tmr.DN = 1",
                        inputs = listOf(XicNode("tr_mr_2", "Runtime_Tmr.DN")),
                        outputs = listOf(OteNode("tr_mr_o1", "Service_Due"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Wrong output: OTE(Lamp_Test) instead of RES(Runtime_Tmr)",
                        inputs = listOf(XicNode("tr_mr_3", "Maint_Reset_PB")),
                        outputs = listOf(OteNode("tr_mr_o2", "Lamp_Test"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Pump_Run", "Pump_Run", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Maint_Reset_PB", "Maint_Reset_PB", IoControlType.MOMENTARY_NO, false)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(LadderProgram("Verify RTO Reset", rungs), controls)

                engine.setInputTag("Pump_Run", true)
                engine.setInputTag("Maint_Reset_PB", false)
                repeat(20) { engine.stepScan(50L) }
                val reachedDone = engine.stepScan(50L).let {
                    it.timers["Runtime_Tmr"]?.dn == true && it.boolTags["Service_Due"] == true
                }

                engine.setInputTag("Pump_Run", false)
                val retainedAfterStop = engine.stepScan(50L).let {
                    (it.timers["Runtime_Tmr"]?.accMs ?: 0L) >= 1000L && it.boolTags["Service_Due"] == true
                }

                engine.setInputTag("Maint_Reset_PB", true)
                engine.stepScan(50L)
                engine.setInputTag("Maint_Reset_PB", false)
                val resetSnap = engine.stepScan(50L)
                val clearedByReset = (resetSnap.timers["Runtime_Tmr"]?.accMs ?: -1L) == 0L &&
                    resetSnap.timers["Runtime_Tmr"]?.dn == false &&
                    resetSnap.boolTags["Service_Due"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve structural error"
                    ),
                    VerificationCheckItem(
                        label = "Pump_Run = 1 for 1000ms sets Runtime_Tmr.DN & Service_Due",
                        passed = reachedDone,
                        detail = if (reachedDone) "Timer completed at 1000ms" else "Runtime_Tmr.DN or Service_Due did not activate"
                    ),
                    VerificationCheckItem(
                        label = "Pump_Run = 0 retains Runtime_Tmr.ACC >= 1000ms",
                        passed = retainedAfterStop,
                        detail = if (retainedAfterStop) "RTO preserved .ACC when pump stopped" else "Timer lost accumulated runtime on stop"
                    ),
                    VerificationCheckItem(
                        label = "Maint_Reset_PB = 1 zeroes ACC and clears Service_Due",
                        passed = clearedByReset,
                        detail = if (clearedByReset) "RES(Runtime_Tmr) reset ACC = 0 and Service_Due = 0" else "Maint_Reset_PB did not reset Runtime_Tmr"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_non_retentive_timer",
            title = "Resetting Shift Timer (TON vs RTO)",
            difficulty = "Technician III",
            xpReward = 160,
            category = "Timer Selection",
            symptom = "Every time Press_Active pauses mid-cycle, Press_Tmr.ACC resets back to 0ms instead of keeping cumulative cycle time.",
            expectedBehavior = "Press_Tmr must hold its .ACC across pauses, reach Cycle_Complete at 1000ms total runtime, and reset only on Shift_Reset.",
            hint = "Rung 0000 uses a non-retentive TON instruction. Swap TON on Rung 0000 to RTO(Press_Tmr).",
            availableTags = listOf("Press_Active", "Shift_Reset", "Press_Tmr", "Press_Tmr.DN", "Cycle_Complete"),
            faultyProgram = LadderProgram(
                title = "Faulty Non-Retentive Cycle Timer",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "BUG: TON wipes ACC when Press_Active drops",
                        inputs = listOf(XicNode("tr_nrt_1", "Press_Active")),
                        outputs = listOf(TonNode("tr_nrt_t1", "Press_Tmr", 1000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Light Cycle_Complete when Press_Tmr.DN = 1",
                        inputs = listOf(XicNode("tr_nrt_2", "Press_Tmr.DN")),
                        outputs = listOf(OteNode("tr_nrt_o1", "Cycle_Complete"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Shift_Reset clears Press_Tmr",
                        inputs = listOf(XicNode("tr_nrt_3", "Shift_Reset")),
                        outputs = listOf(ResNode("tr_nrt_r1", "Press_Tmr"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Press_Active", "Press_Active", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Shift_Reset", "Shift_Reset", IoControlType.MOMENTARY_NO, false)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(LadderProgram("Verify RTO Swap", rungs), controls)

                engine.setInputTag("Press_Active", true)
                engine.setInputTag("Shift_Reset", false)
                repeat(10) { engine.stepScan(50L) } // 500ms
                val halfWaySnap = engine.stepScan(0L)
                val accumulated500 = (halfWaySnap.timers["Press_Tmr"]?.accMs ?: 0L) >= 500L &&
                    halfWaySnap.boolTags["Cycle_Complete"] != true

                engine.setInputTag("Press_Active", false)
                repeat(3) { engine.stepScan(50L) }
                val pausedAcc = engine.stepScan(50L).timers["Press_Tmr"]?.accMs ?: 0L
                val retainedDuringPause = pausedAcc >= 500L

                engine.setInputTag("Press_Active", true)
                repeat(12) { engine.stepScan(50L) } // +600ms
                val doneSnap = engine.stepScan(50L)
                val finishedCycle = doneSnap.timers["Press_Tmr"]?.dn == true &&
                    doneSnap.boolTags["Cycle_Complete"] == true

                engine.setInputTag("Press_Active", false)
                engine.setInputTag("Shift_Reset", true)
                engine.stepScan(50L)
                engine.setInputTag("Shift_Reset", false)
                val resetSnap = engine.stepScan(50L)
                val clearedByReset = (resetSnap.timers["Press_Tmr"]?.accMs ?: -1L) == 0L &&
                    resetSnap.boolTags["Cycle_Complete"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve structural error"
                    ),
                    VerificationCheckItem(
                        label = "Accumulates 500ms before completion",
                        passed = accumulated500,
                        detail = if (accumulated500) "ACC climbed to >= 500ms" else "Timer failed to accumulate 500ms"
                    ),
                    VerificationCheckItem(
                        label = "Retains .ACC >= 500ms when Press_Active pauses (0)",
                        passed = retainedDuringPause,
                        detail = if (retainedDuringPause) "Retained ACC = ${pausedAcc}ms across stop" else "ACC reset to ${pausedAcc}ms when paused—still using TON?"
                    ),
                    VerificationCheckItem(
                        label = "Completes at 1000ms total & clears on Shift_Reset",
                        passed = finishedCycle && clearedByReset,
                        detail = if (finishedCycle && clearedByReset) "Cycle_Complete latched and cleared by RES" else "Did not reach .DN or failed to reset on Shift_Reset"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_stuck_step_sequencer",
            title = "Stuck Step 10 State Machine",
            difficulty = "Technician III",
            xpReward = 180,
            category = "Sequencers & MOV",
            symptom = "Pressing Cycle_Start moves Step_No from 0 to 10 (Stage_1_Run = 1), and closing Part_Ready should advance Step_No to 20 (Stage_2_Run = 1) — instead Step_No resets back to 0!",
            expectedBehavior = "Cycle_Start moves Step_No 0→10 (Stage_1_Run = 1), Part_Ready moves Step_No 10→20 (Stage_2_Run = 1), and Seq_Reset returns Step_No to 0.",
            hint = "Inspect Rung 0001: MOV writes literal 0 into Step_No instead of 20. Tap the MOV block on Rung 0001 and change its source literal to 20.",
            availableTags = listOf("Cycle_Start", "Part_Ready", "Seq_Reset", "Step_No", "Stage_1_Run", "Stage_2_Run"),
            faultyProgram = LadderProgram(
                title = "Faulty 2-Stage Sequencer",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Step 0 -> 10 when Cycle_Start pressed",
                        inputs = listOf(
                            XicNode("tr_seq_1", "Cycle_Start"),
                            EquNode("tr_seq_eq0", "Step_No", 0)
                        ),
                        outputs = listOf(MovNode("tr_seq_m1", sourceTag = null, sourceLiteral = 10, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "BUG: Step 10 -> 0 instead of 20 when Part_Ready = 1",
                        inputs = listOf(
                            XicNode("tr_seq_2", "Part_Ready"),
                            EquNode("tr_seq_eq10", "Step_No", 10)
                        ),
                        outputs = listOf(MovNode("tr_seq_m2", sourceTag = null, sourceLiteral = 0, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Reset Step_No to 0 on Seq_Reset",
                        inputs = listOf(XicNode("tr_seq_3", "Seq_Reset")),
                        outputs = listOf(MovNode("tr_seq_m3", sourceTag = null, sourceLiteral = 0, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 3,
                        comment = "Stage 1 output active at Step_No == 10",
                        inputs = listOf(EquNode("tr_seq_eq_s1", "Step_No", 10)),
                        outputs = listOf(OteNode("tr_seq_o1", "Stage_1_Run"))
                    ),
                    LadderRung(
                        index = 4,
                        comment = "Stage 2 output active at Step_No == 20",
                        inputs = listOf(EquNode("tr_seq_eq_s2", "Step_No", 20)),
                        outputs = listOf(OteNode("tr_seq_o2", "Stage_2_Run"))
                    )
                ),
                initialIntTags = mapOf("Step_No" to 0)
            ),
            ioControls = listOf(
                IoControlSpec("Cycle_Start", "Cycle_Start", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Part_Ready", "Part_Ready", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Seq_Reset", "Seq_Reset", IoControlType.MOMENTARY_NO, false)
            ),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(
                    LadderProgram("Verify Sequencer", rungs, initialIntTags = mapOf("Step_No" to 0)),
                    controls
                )

                engine.setInputTag("Cycle_Start", true)
                val step10Snap = engine.stepScan(50L)
                engine.setInputTag("Cycle_Start", false)
                val held10Snap = engine.stepScan(50L)
                val step10Ok = step10Snap.intTags["Step_No"] == 10 &&
                    held10Snap.intTags["Step_No"] == 10 &&
                    held10Snap.boolTags["Stage_1_Run"] == true

                engine.setInputTag("Part_Ready", true)
                val step20Snap = engine.stepScan(50L)
                val step20Ok = step20Snap.intTags["Step_No"] == 20 &&
                    step20Snap.boolTags["Stage_2_Run"] == true &&
                    step20Snap.boolTags["Stage_1_Run"] != true

                engine.setInputTag("Part_Ready", false)
                engine.setInputTag("Seq_Reset", true)
                val resetSnap = engine.stepScan(50L)
                val resetOk = resetSnap.intTags["Step_No"] == 0 &&
                    resetSnap.boolTags["Stage_2_Run"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve structural error"
                    ),
                    VerificationCheckItem(
                        label = "Cycle_Start jumps Step_No to 10 (Stage_1_Run = 1)",
                        passed = step10Ok,
                        detail = if (step10Ok) "Step_No latched at 10" else "Step_No=${held10Snap.intTags["Step_No"]}, Stage_1_Run=${held10Snap.boolTags["Stage_1_Run"]}"
                    ),
                    VerificationCheckItem(
                        label = "Part_Ready advances Step_No to 20 (Stage_2_Run = 1)",
                        passed = step20Ok,
                        detail = if (step20Ok) "Step_No reached 20 and Stage_2_Run turned ON" else "Expected Step_No=20, got Step_No=${step20Snap.intTags["Step_No"]}"
                    ),
                    VerificationCheckItem(
                        label = "Seq_Reset returns Step_No to 0",
                        passed = resetOk,
                        detail = if (resetOk) "Seq_Reset cleanly cleared Step_No to 0" else "Step_No did not return to 0 on Seq_Reset"
                    )
                )
                buildResult(checks)
            }
        ),
        TroubleshootingChallenge(
            id = "tr_inverted_lim_alarm",
            title = "Inverted Deadband Window Alarm",
            difficulty = "Technician III",
            xpReward = 170,
            category = "Compare & Limits",
            symptom = "Pressure_Alarm turns ON while AO_Pot_1 sits safely at 50% (inside 30–70%), and goes silent when pressure goes above 75% or below 25%!",
            expectedBehavior = "Pressure_Alarm must stay OFF across the 30–70% safe band, and turn ON whenever AO_Pot_1 drops <= 29% or rises >= 71%.",
            hint = "Rung 0000 uses normal inclusive LIM(30..70), which conducts INSIDE the range. Tap the LIM block and set Low = 71, High = 29 (Low > High enables outside-band wrap-around).",
            availableTags = listOf("AO_Pot_1", "Pressure_Alarm"),
            faultyProgram = LadderProgram(
                title = "Faulty Deadband Alarm",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "BUG: Inclusive LIM(30..70) alarms inside safe band",
                        inputs = listOf(LimNode("tr_lim_1", "AO_Pot_1", lowLimit = 30, highLimit = 70)),
                        outputs = listOf(OteNode("tr_lim_o1", "Pressure_Alarm"))
                    )
                ),
                initialAnalogTags = mapOf("AO_Pot_1" to 50)
            ),
            ioControls = emptyList(),
            analogValues = mapOf("AO_Pot_1" to 50),
            verifyFix = { rungs, controls ->
                val noErrors = LadderLogicValidator.validate(rungs).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(
                    LadderProgram("Verify LIM Window", rungs, initialAnalogTags = mapOf("AO_Pot_1" to 50)),
                    controls
                )

                engine.setAnalogTag("AO_Pot_1", 50)
                val safeMidOff = engine.stepScan(50L).boolTags["Pressure_Alarm"] != true
                engine.setAnalogTag("AO_Pot_1", 30)
                val safeLowEdgeOff = engine.stepScan(50L).boolTags["Pressure_Alarm"] != true
                engine.setAnalogTag("AO_Pot_1", 70)
                val safeHighEdgeOff = engine.stepScan(50L).boolTags["Pressure_Alarm"] != true
                val safeInside = safeMidOff && safeLowEdgeOff && safeHighEdgeOff

                engine.setAnalogTag("AO_Pot_1", 25)
                val tripsLow = engine.stepScan(50L).boolTags["Pressure_Alarm"] == true
                engine.setAnalogTag("AO_Pot_1", 75)
                val tripsHigh = engine.stepScan(50L).boolTags["Pressure_Alarm"] == true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid rung structure",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve structural error"
                    ),
                    VerificationCheckItem(
                        label = "Safe window (30–70%) keeps Pressure_Alarm OFF",
                        passed = safeInside,
                        detail = if (safeInside) "Alarm silent inside 30–70%" else "Alarm turned ON inside safe 30–70% band"
                    ),
                    VerificationCheckItem(
                        label = "Low fault (25%) trips Pressure_Alarm ON",
                        passed = tripsLow,
                        detail = if (tripsLow) "Low-pressure fault detected" else "Alarm stayed OFF at 25%"
                    ),
                    VerificationCheckItem(
                        label = "High fault (75%) trips Pressure_Alarm ON",
                        passed = tripsHigh,
                        detail = if (tripsHigh) "High-pressure fault detected" else "Alarm stayed OFF at 75%"
                    )
                )
                buildResult(checks)
            }
        ),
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
                TroubleshootingCatalog.challenges.last { it.id == "tr_tank_pid_interlock" }
                    .verifyProgram!!.invoke(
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
            verifyProgram = { program, controls ->
                val noErrors = LadderLogicValidator.validateProgram(program).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(program, controls)
                engine.setInputTag("Auto_Run", true)
                engine.setInputTag("Stop_NC", true)
                engine.setAnalogTag("AO_Pot_1", 60)

                var midSnap = engine.stepScan(50L)
                repeat(39) { midSnap = engine.stepScan(50L) }
                val permitOn = midSnap.boolTags["Pump_Permit"] == true
                val levelRose = (midSnap.intTags["Tank_Level_PV"] ?: 0) >= 35
                val noFalseAlarmAt60 = midSnap.boolTags["Hi_Level_Alarm"] != true

                engine.setInputTag("Stop_NC", false)
                val estopSnap = engine.stepScan(50L)
                val dropsOnEstop = estopSnap.boolTags["Pump_Permit"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid multi-rung PID program",
                        passed = noErrors,
                        detail = if (noErrors) "No structural errors" else "Resolve validation error"
                    ),
                    VerificationCheckItem(
                        label = "Pump_Permit energizes when Auto_Run=1 & Stop_NC=1",
                        passed = permitOn,
                        detail = if (permitOn) "Pump_Permit=TRUE" else "Pump_Permit stayed OFF (check Stop_NC polarity)"
                    ),
                    VerificationCheckItem(
                        label = "PID drives Valve_CV and fills Tank_Level_PV >= 35%",
                        passed = levelRose,
                        detail = "Tank_Level_PV=${midSnap.intTags["Tank_Level_PV"]}%, Valve_CV=${midSnap.intTags["Valve_CV"]}%"
                    ),
                    VerificationCheckItem(
                        label = "Hi_Level_Alarm stays OFF during normal 60% fill",
                        passed = noFalseAlarmAt60,
                        detail = if (noFalseAlarmAt60) "Alarm quiet at PV=${midSnap.intTags["Tank_Level_PV"]}%" else "False Hi_Level_Alarm triggered too low"
                    ),
                    VerificationCheckItem(
                        label = "Opening Stop_NC drops Pump_Permit immediately",
                        passed = dropsOnEstop,
                        detail = if (dropsOnEstop) "Safe E-Stop drop verified" else "Pump_Permit remained ON when Stop_NC opened"
                    )
                )
                buildResult(checks)
            }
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
                val ch = TroubleshootingCatalog.challenges.last { it.id == "tr_cnc_subroutine_call" }
                ch.verifyProgram!!.invoke(
                    ch.faultyProgram.copy(rungs = rungs),
                    controls
                )
            },
            verifyProgram = { program, controls ->
                val noErrors = LadderLogicValidator.validateProgram(program).none { it.severity == ValidationSeverity.ERROR }
                val engine = PlcScanEngine(program, controls)
                engine.setInputTag("Cycle_Start", true)
                engine.setInputTag("Guard_Closed", true)
                val runSnap = engine.stepScan(50L)
                val calledSub = "ToolChange" in runSnap.executedRoutineIds
                val readyOn = runSnap.boolTags["Tool_Ready"] == true
                val spindleOn = runSnap.boolTags["Spindle_Run"] == true

                engine.setInputTag("Guard_Closed", false)
                val openGuardSnap = engine.stepScan(50L)
                val spindleStopsOnGuard = openGuardSnap.boolTags["Spindle_Run"] != true

                val checks = listOf(
                    VerificationCheckItem(
                        label = "Valid Main + ToolChange subroutine links",
                        passed = noErrors,
                        detail = if (noErrors) "No unresolved JSR target errors" else "Check JSR target routine name"
                    ),
                    VerificationCheckItem(
                        label = "JSR executes ToolChange subroutine & sets Tool_Ready",
                        passed = calledSub && readyOn,
                        detail = if (calledSub && readyOn) "ToolChange active, Tool_Ready=1" else "Executed routines: ${runSnap.executedRoutineIds}"
                    ),
                    VerificationCheckItem(
                        label = "Spindle_Run energizes when Tool_Ready=1",
                        passed = spindleOn,
                        detail = if (spindleOn) "Spindle_Run=1 with Tool_Ready=1" else "Spindle_Run stayed OFF"
                    ),
                    VerificationCheckItem(
                        label = "Opening Guard_Closed stops Spindle_Run safely",
                        passed = spindleStopsOnGuard,
                        detail = if (spindleStopsOnGuard) "Guard interlock stopped spindle" else "Spindle remained ON without guard"
                    )
                )
                buildResult(checks)
            }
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

    fun findChallenge(id: String): TroubleshootingChallenge? = challenges.firstOrNull { it.id == id }

    private fun buildResult(checks: List<VerificationCheckItem>): TroubleshootingVerificationResult {
        val passedCount = checks.count { it.passed }
        val allPassed = checks.isNotEmpty() && passedCount == checks.size
        val summary = if (allPassed) {
            "Fault resolved! All ${checks.size} live scan checks passed."
        } else {
            "$passedCount of ${checks.size} checks passed — inspect the failed check below."
        }
        return TroubleshootingVerificationResult(
            passed = allPassed,
            summary = summary,
            checks = checks
        )
    }
}
