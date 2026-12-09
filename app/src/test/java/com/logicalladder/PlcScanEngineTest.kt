package com.logicalladder

import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.repository.Sm2Scheduler
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.IoPinDirection
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlcScanEngineTest {

    @Test
    fun `3-wire seal-in keeps motor energized after Start_PB releases`() {
        val program = LadderProgram(
            title = "Seal-In",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Seal-in",
                    inputs = listOf(
                        ParallelBranchNode(
                            id = "br",
                            branches = listOf(
                                listOf(XicNode("s1", "Start_PB")),
                                listOf(XicNode("s2", "Motor_Run"))
                            )
                        ),
                        XicNode("stop", "Stop_NC")
                    ),
                    outputs = listOf(OteNode("m", "Motor_Run"))
                )
            )
        )
        val controls = listOf(
            IoControlSpec("Start_PB", "Start", IoControlType.MOMENTARY_NO, false),
            IoControlSpec("Stop_NC", "Stop", IoControlType.MOMENTARY_NC, true)
        )
        val engine = PlcScanEngine(program, controls)

        // Scan 1: Start=0 -> Motor=0
        var snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Motor_Run"] == true)

        // Press Start -> Motor=1
        engine.setInputTag("Start_PB", true)
        snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Motor_Run"] == true)

        // Release Start -> Motor remains sealed ON
        engine.setInputTag("Start_PB", false)
        snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Motor_Run"] == true)

        // Open Stop_NC -> Motor turns OFF
        engine.setInputTag("Stop_NC", false)
        snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Motor_Run"] == true)
    }

    @Test
    fun `OTL and OTU follow last-rung-wins priority`() {
        val program = LadderProgram(
            title = "Priority",
            rungs = listOf(
                LadderRung(0, "Latch", listOf(XicNode("a", "Set")), listOf(OtlNode("o1", "Out"))),
                LadderRung(1, "Unlatch", listOf(XicNode("b", "Abort")), listOf(OtuNode("o2", "Out")))
            )
        )
        val controls = listOf(
            IoControlSpec("Set", "Set", IoControlType.SELECTOR_SWITCH, true),
            IoControlSpec("Abort", "Abort", IoControlType.SELECTOR_SWITCH, true)
        )
        val engine = PlcScanEngine(program, controls)
        val snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Out"] == true)
    }

    @Test
    fun `TON sets TT while timing and DN when ACC reaches PRE`() {
        val program = LadderProgram(
            title = "TON",
            rungs = listOf(
                LadderRung(0, "Timer", listOf(XicNode("in", "Go")), listOf(TonNode("t", "Tmr1", 1000L)))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Go", "Go", IoControlType.SELECTOR_SWITCH, true))
        )

        var snap = engine.stepScan(500L)
        assertTrue(snap.timers["Tmr1"]?.en == true)
        assertTrue(snap.timers["Tmr1"]?.tt == true)
        assertFalse(snap.timers["Tmr1"]?.dn == true)

        snap = engine.stepScan(500L)
        assertTrue(snap.timers["Tmr1"]?.dn == true)
        assertFalse(snap.timers["Tmr1"]?.tt == true)

        engine.setInputTag("Go", false)
        snap = engine.stepScan(50L)
        assertEquals(0L, snap.timers["Tmr1"]?.accMs)
        assertFalse(snap.timers["Tmr1"]?.dn == true)
    }

    @Test
    fun `TOF holds DN true until post-drop preset elapses`() {
        val program = LadderProgram(
            title = "TOF",
            rungs = listOf(
                LadderRung(0, "OffDelay", listOf(XicNode("in", "Heat")), listOf(TofNode("t", "Cool", 1000L)))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Heat", "Heat", IoControlType.SELECTOR_SWITCH, true))
        )
        var snap = engine.stepScan(50L)
        assertTrue(snap.timers["Cool"]?.dn == true)

        engine.setInputTag("Heat", false)
        snap = engine.stepScan(500L)
        assertTrue(snap.timers["Cool"]?.tt == true)
        assertTrue(snap.timers["Cool"]?.dn == true)

        snap = engine.stepScan(500L)
        assertFalse(snap.timers["Cool"]?.tt == true)
        assertFalse(snap.timers["Cool"]?.dn == true)
    }

    @Test
    fun `CTU counts rising edges only and RES zeroes ACC`() {
        val program = LadderProgram(
            title = "CTU",
            rungs = listOf(
                LadderRung(0, "Count", listOf(XicNode("p", "Sensor")), listOf(CtuNode("c", "Parts", 2))),
                LadderRung(1, "Reset", listOf(XicNode("r", "Reset")), listOf(ResNode("res", "Parts")))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Sensor", "Sensor", IoControlType.MOMENTARY_NO, true),
                IoControlSpec("Reset", "Reset", IoControlType.MOMENTARY_NO, false)
            )
        )

        // Held true over 2 scans -> counts only +1
        engine.stepScan(50L)
        var snap = engine.stepScan(50L)
        assertEquals(1, snap.counters["Parts"]?.acc)

        // Drop false then rise again -> counts +2 and sets DN
        engine.setInputTag("Sensor", false)
        engine.stepScan(50L)
        engine.setInputTag("Sensor", true)
        snap = engine.stepScan(50L)
        assertEquals(2, snap.counters["Parts"]?.acc)
        assertTrue(snap.counters["Parts"]?.dn == true)

        // Reset
        engine.setInputTag("Reset", true)
        snap = engine.stepScan(50L)
        assertEquals(0, snap.counters["Parts"]?.acc)
        assertFalse(snap.counters["Parts"]?.dn == true)
    }

    @Test
    fun `SM2 scheduler increases interval on correct recall and resets on miss`() {
        val now = 1_700_000_000_000L
        val initial = Sm2Scheduler.createInitial("xic", now)
        val firstHit = Sm2Scheduler.recordReview(initial, "xic", wasCorrect = true, nowMillis = now)
        assertEquals(1, firstHit.intervalDays)
        val reinforced = Sm2Scheduler.recordReview(firstHit, "xic", wasCorrect = true, nowMillis = now)
        assertTrue(reinforced.intervalDays >= 3)
        assertTrue(reinforced.strengthPercent > initial.strengthPercent)

        val missed = Sm2Scheduler.recordReview(reinforced, "xic", wasCorrect = false, nowMillis = now)
        assertEquals(1, missed.intervalDays)
        assertTrue(missed.strengthPercent < reinforced.strengthPercent)
    }

    @Test
    fun `XIC XIO and OTE evaluate scan logic to drive I O pin statuses`() {
        val program = LadderProgram(
            title = "Core XIC XIO OTE",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Start closed AND Fault open drives Motor_Out",
                    inputs = listOf(
                        XicNode("in_start", "Start_PB"),
                        XioNode("in_fault", "Fault_Bit")
                    ),
                    outputs = listOf(OteNode("out_motor", "Motor_Out"))
                )
            )
        )
        val controls = listOf(
            IoControlSpec("Start_PB", "Start", IoControlType.MOMENTARY_NO, false),
            IoControlSpec("Fault_Bit", "Fault", IoControlType.SELECTOR_SWITCH, false)
        )
        val engine = PlcScanEngine(program, controls)

        // Start=0, Fault=0 -> XIC false, XIO locally true, OTE drives O:0/0 LOW
        var snap = engine.stepScan(50L)
        assertFalse("in_start" in snap.trueInstructionIds)
        assertTrue("in_fault" in snap.trueInstructionIds)
        assertFalse("in_fault" in snap.energizedNodeIds)
        assertEquals(IoPinDirection.INPUT, snap.ioPins["Start_PB"]?.direction)
        assertEquals("I:0/0", snap.ioPins["Start_PB"]?.address)
        assertFalse(snap.ioPins["Start_PB"]?.isHigh == true)
        assertEquals(IoPinDirection.OUTPUT, snap.ioPins["Motor_Out"]?.direction)
        assertEquals("O:0/0", snap.ioPins["Motor_Out"]?.address)
        assertEquals("OTE", snap.ioPins["Motor_Out"]?.drivenBy)
        assertFalse(snap.ioPins["Motor_Out"]?.isHigh == true)

        // Start=1, Fault=0 -> both true -> OTE drives O:0/0 HIGH
        engine.setInputTag("Start_PB", true)
        snap = engine.stepScan(50L)
        assertTrue("in_start" in snap.energizedNodeIds)
        assertTrue("in_fault" in snap.energizedNodeIds)
        assertTrue(snap.ioPins["Start_PB"]?.isHigh == true)
        assertTrue(snap.ioPins["Motor_Out"]?.isHigh == true)

        // Fault=1 -> XIO becomes false -> OTE non-retentively drives O:0/0 back LOW
        engine.setInputTag("Fault_Bit", true)
        snap = engine.stepScan(50L)
        assertFalse("in_fault" in snap.trueInstructionIds)
        assertFalse(snap.ioPins["Motor_Out"]?.isHigh == true)
    }

    @Test
    fun `scan diagnostics captures 3-phase timings and per-rung scan metrics`() {
        val program = LadderProgram(
            title = "Diagnostics",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Seal-in branch",
                    inputs = listOf(
                        ParallelBranchNode(
                            id = "br",
                            branches = listOf(
                                listOf(XicNode("s1", "Start_PB")),
                                listOf(XicNode("s2", "Motor_Run"))
                            )
                        )
                    ),
                    outputs = listOf(OteNode("o1", "Motor_Run"))
                ),
                LadderRung(
                    index = 1,
                    comment = "Status indicator",
                    inputs = listOf(XicNode("m1", "Motor_Run")),
                    outputs = listOf(OteNode("o2", "Run_LED"))
                )
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Start_PB", "Start", IoControlType.MOMENTARY_NO, true))
        )

        val snap = engine.stepScan(50L)
        val diag = snap.diagnostics
        assertTrue(diag.inputScanNanos > 0L)
        assertTrue(diag.logicScanNanos > 0L)
        assertTrue(diag.outputScanNanos > 0L)
        assertEquals(
            diag.inputScanNanos + diag.logicScanNanos + diag.outputScanNanos,
            diag.totalScanNanos
        )
        assertTrue(diag.peakTotalScanNanos >= diag.totalScanNanos)
        assertEquals(2, diag.rungMetrics.size)
        assertEquals(3, diag.rungMetrics[0]?.instructionCount)
        assertEquals(2, diag.rungMetrics[1]?.instructionCount)
        assertTrue(diag.rungMetrics[0]?.durationNanos ?: 0L > 0L)
        assertTrue(diag.rungMetrics[1]?.durationNanos ?: 0L > 0L)
        assertTrue(diag.rungMetrics[0]?.isEnergized == true)
        assertTrue(diag.rungMetrics[1]?.isEnergized == true)
    }

    @Test
    fun `RTO retains ACC across false scans and clears only on RES`() {
        val program = LadderProgram(
            title = "RTO",
            rungs = listOf(
                LadderRung(0, "Run", listOf(XicNode("r1", "Pump")), listOf(RtoNode("t1", "Pump_Rto", 1000L))),
                LadderRung(1, "Reset", listOf(XicNode("r2", "Clr")), listOf(ResNode("res1", "Pump_Rto")))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Pump", "Pump", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Clr", "Clr", IoControlType.MOMENTARY_NO, false)
            )
        )

        var snap = engine.stepScan(600L)
        assertEquals(600L, snap.timers["Pump_Rto"]?.accMs)
        assertTrue(snap.timers["Pump_Rto"]?.isRetentive == true)
        assertFalse(snap.timers["Pump_Rto"]?.dn == true)

        // Pause pump -> ACC stays 600ms
        engine.setInputTag("Pump", false)
        snap = engine.stepScan(200L)
        assertEquals(600L, snap.timers["Pump_Rto"]?.accMs)
        assertFalse(snap.timers["Pump_Rto"]?.tt == true)

        // Resume pump -> reaches 1000ms and sets DN
        engine.setInputTag("Pump", true)
        snap = engine.stepScan(400L)
        assertEquals(1000L, snap.timers["Pump_Rto"]?.accMs)
        assertTrue(snap.timers["Pump_Rto"]?.dn == true)

        // Drop pump -> DN stays retained
        engine.setInputTag("Pump", false)
        snap = engine.stepScan(50L)
        assertTrue(snap.timers["Pump_Rto"]?.dn == true)

        // RES clears ACC and DN
        engine.setInputTag("Clr", true)
        snap = engine.stepScan(50L)
        assertEquals(0L, snap.timers["Pump_Rto"]?.accMs)
        assertFalse(snap.timers["Pump_Rto"]?.dn == true)
    }

    @Test
    fun `CTU and CTD share counter ACC and CD bit while RES clears all`() {
        val program = LadderProgram(
            title = "CTU+CTD",
            rungs = listOf(
                LadderRung(0, "Up", listOf(XicNode("u", "In_Sensor")), listOf(CtuNode("c1", "Zone", 2))),
                LadderRung(1, "Down", listOf(XicNode("d", "Out_Sensor")), listOf(CtdNode("c2", "Zone", 2))),
                LadderRung(2, "Reset", listOf(XicNode("r", "Reset_PB")), listOf(ResNode("r1", "Zone")))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("In_Sensor", "In", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Out_Sensor", "Out", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_PB", "Reset", IoControlType.MOMENTARY_NO, false)
            )
        )

        // Count up twice -> ACC = 2, DN = true
        engine.setInputTag("In_Sensor", true); engine.stepScan(50L)
        engine.setInputTag("In_Sensor", false); engine.stepScan(50L)
        engine.setInputTag("In_Sensor", true)
        var snap = engine.stepScan(50L)
        assertEquals(2, snap.counters["Zone"]?.acc)
        assertTrue(snap.counters["Zone"]?.dn == true)

        // Count down once and hold Out_Sensor -> ACC decrements only once (to 1), DN clears, CD = true
        engine.setInputTag("In_Sensor", false)
        engine.setInputTag("Out_Sensor", true)
        engine.stepScan(50L)
        snap = engine.stepScan(50L)
        assertEquals(1, snap.counters["Zone"]?.acc)
        assertTrue(snap.counters["Zone"]?.cd == true)
        assertTrue(engine.readBoolTag("Zone.CD"))
        assertFalse(snap.counters["Zone"]?.dn == true)

        // RES zeroes ACC and CD
        engine.setInputTag("Out_Sensor", false)
        engine.setInputTag("Reset_PB", true)
        snap = engine.stepScan(50L)
        assertEquals(0, snap.counters["Zone"]?.acc)
        assertFalse(snap.counters["Zone"]?.cd == true)
    }

    @Test
    fun `OSR emits single-scan pulse on rising edge and re-arms on drop`() {
        val program = LadderProgram(
            title = "OSR",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Edge trigger",
                    inputs = listOf(
                        XicNode("i1", "Trigger"),
                        OsrNode("osr1", storageTag = "Edge_SB", outputBitTag = "Pulse_Out")
                    ),
                    outputs = listOf(OteNode("o1", "OneScan_Lamp"))
                )
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Trigger", "Trigger", IoControlType.SELECTOR_SWITCH, false))
        )

        // Idle -> 0
        var snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Pulse_Out"] == true)
        assertFalse(snap.boolTags["OneScan_Lamp"] == true)

        // Rising edge scan -> true for 1 scan
        engine.setInputTag("Trigger", true)
        snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Pulse_Out"] == true)
        assertTrue(snap.boolTags["OneScan_Lamp"] == true)

        // Next scan while Trigger stays true -> back to 0
        snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Pulse_Out"] == true)
        assertFalse(snap.boolTags["OneScan_Lamp"] == true)

        // Drop false then rise again -> re-arms and pulses again
        engine.setInputTag("Trigger", false)
        engine.stepScan(50L)
        engine.setInputTag("Trigger", true)
        snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Pulse_Out"] == true)
    }

    @Test
    fun `setForce overrides input and output scans without losing physical input state`() {
        val program = LadderProgram(
            title = "Force Test",
            rungs = listOf(
                LadderRung(0, "Direct", listOf(XicNode("i1", "Start_PB")), listOf(OteNode("o1", "Motor_Out")))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Start_PB", "Start", IoControlType.MOMENTARY_NO, false))
        )

        // Physical Start_PB = false, force ON -> Motor_Out turns ON
        engine.setForce("Start_PB", true)
        var snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Start_PB"] == true)
        assertTrue(snap.boolTags["Motor_Out"] == true)
        assertTrue(snap.ioPins["Start_PB"]?.isForced == true)
        assertEquals("FRC", snap.ioPins["Start_PB"]?.drivenBy)

        // Force Motor_Out OFF even though Start_PB is forced ON -> Phase 3 output force wins
        engine.setForce("Motor_Out", false)
        snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Motor_Out"] == true)
        assertTrue(snap.ioPins["Motor_Out"]?.isForced == true)
        assertEquals("FRC", snap.ioPins["Motor_Out"]?.drivenBy)

        // Clear forces -> physical Start_PB (false) resumes, Motor_Out driven by OTE (false)
        engine.clearAllForces()
        snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Start_PB"] == true)
        assertFalse(snap.boolTags["Motor_Out"] == true)
        assertTrue(snap.forcedBoolTags.isEmpty())
    }

    @Test
    fun `EQU, LIM, and MOV execute state transitions, inclusive and wrap-around limits, and tag copies`() {
        val program = LadderProgram(
            title = "Compare + Move",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Step 0 -> 10 literal move",
                    inputs = listOf(XicNode("i1", "Go_10"), EquNode("eq0", "Step_No", 0)),
                    outputs = listOf(MovNode("m1", sourceTag = null, sourceLiteral = 10, destTag = "Step_No"))
                ),
                LadderRung(
                    index = 1,
                    comment = "Copy analog pot to Saved_Pct when Copy_Cmd is ON",
                    inputs = listOf(XicNode("i2", "Copy_Cmd")),
                    outputs = listOf(MovNode("m2", sourceTag = "AO_Pot_1", sourceLiteral = 0, destTag = "Saved_Pct"))
                ),
                LadderRung(
                    index = 2,
                    comment = "Normal inclusive LIM 20..40",
                    inputs = listOf(LimNode("lim_norm", "AO_Pot_1", lowLimit = 20, highLimit = 40)),
                    outputs = listOf(OteNode("o_norm", "In_Band"))
                ),
                LadderRung(
                    index = 3,
                    comment = "Wrap-around LIM 75..15 (true when >=75 or <=15)",
                    inputs = listOf(LimNode("lim_wrap", "AO_Pot_1", lowLimit = 75, highLimit = 15)),
                    outputs = listOf(OteNode("o_wrap", "Out_Of_Band"))
                ),
                LadderRung(
                    index = 4,
                    comment = "Step == 10 lights Stage_1",
                    inputs = listOf(EquNode("eq10", "Step_No", 10)),
                    outputs = listOf(OteNode("o_s1", "Stage_1"))
                )
            ),
            initialAnalogTags = mapOf("AO_Pot_1" to 20),
            initialIntTags = mapOf("Step_No" to 0)
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Go_10", "Go 10", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Copy_Cmd", "Copy", IoControlType.SELECTOR_SWITCH, false)
            )
        )

        // Initial: Step_No=0, AO_Pot_1=20 -> In_Band=true (inclusive boundary), Out_Of_Band=false
        var snap = engine.stepScan(50L)
        assertEquals(0, snap.intTags["Step_No"])
        assertEquals(0, snap.intTags["Saved_Pct"])
        assertTrue(snap.boolTags["In_Band"] == true)
        assertFalse(snap.boolTags["Out_Of_Band"] == true)
        assertFalse(snap.boolTags["Stage_1"] == true)

        // Pulse Go_10 -> MOV sets Step_No=10, Stage_1 turns ON; drop Go_10 -> Step_No retains 10
        engine.setInputTag("Go_10", true)
        snap = engine.stepScan(50L)
        assertEquals(10, snap.intTags["Step_No"])
        assertTrue(snap.boolTags["Stage_1"] == true)

        engine.setInputTag("Go_10", false)
        snap = engine.stepScan(50L)
        assertEquals(10, snap.intTags["Step_No"])
        assertTrue(snap.boolTags["Stage_1"] == true)

        // Copy AO_Pot_1 (20) -> Saved_Pct, then drop Copy_Cmd and change AO_Pot_1 -> Saved_Pct retains 20
        engine.setInputTag("Copy_Cmd", true)
        snap = engine.stepScan(50L)
        assertEquals(20, snap.intTags["Saved_Pct"])

        engine.setInputTag("Copy_Cmd", false)
        engine.setAnalogTag("AO_Pot_1", 80)
        snap = engine.stepScan(50L)
        assertEquals(20, snap.intTags["Saved_Pct"])
        assertFalse(snap.boolTags["In_Band"] == true)
        assertTrue(snap.boolTags["Out_Of_Band"] == true)

        // Test low boundary of wrap-around LIM (15 -> true, 16 -> false)
        engine.setAnalogTag("AO_Pot_1", 15)
        snap = engine.stepScan(50L)
        assertTrue(snap.boolTags["Out_Of_Band"] == true)

        engine.setAnalogTag("AO_Pot_1", 16)
        snap = engine.stepScan(50L)
        assertFalse(snap.boolTags["Out_Of_Band"] == true)
    }

    @Test
    fun `EQU and GRT evaluate Counter ACC and Timer ACC dot-addressed tags`() {
        val program = LadderProgram(
            title = "Dot Numeric Compare",
            rungs = listOf(
                LadderRung(0, "Count", listOf(XicNode("c_in", "Part")), listOf(CtuNode("ctu1", "Box_Cnt", 5))),
                LadderRung(1, "Timer", listOf(XicNode("t_in", "Run")), listOf(TonNode("ton1", "Dwell_Tmr", 1000L))),
                LadderRung(2, "Check Cnt == 2", listOf(EquNode("eq_c", "Box_Cnt.ACC", 2)), listOf(OteNode("o_c", "Two_Boxes"))),
                LadderRung(3, "Check Tmr > 400ms", listOf(GrtNode("grt_t", "Dwell_Tmr.ACC", 400)), listOf(OteNode("o_t", "Half_Dwell")))
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Part", "Part", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Run", "Run", IoControlType.SELECTOR_SWITCH, true)
            )
        )

        engine.setInputTag("Part", true); engine.stepScan(250L)
        engine.setInputTag("Part", false); engine.stepScan(100L)
        engine.setInputTag("Part", true)
        val snap = engine.stepScan(100L)

        assertEquals(2, snap.counters["Box_Cnt"]?.acc)
        assertEquals(450L, snap.timers["Dwell_Tmr"]?.accMs)
        assertTrue(snap.boolTags["Two_Boxes"] == true)
        assertTrue(snap.boolTags["Half_Dwell"] == true)
    }

    @Test
    fun `MathNode executes ADD SUB MUL DIV protects against divide by zero and drives parallel outputs`() {
        val program = LadderProgram(
            title = "Math & Parallel Outputs",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Scale AO_Pot_1 * 2 and add Offset",
                    inputs = listOf(XicNode("go", "Enable")),
                    outputs = listOf(
                        MathNode("m_mul", MathOp.MUL, "AO_Pot_1", 0, null, 2, "Scaled"),
                        OteNode("o_run", "Scaling_Active"),
                        TonNode("t_run", "Hold_Tmr", 100L)
                    )
                ),
                LadderRung(
                    index = 1,
                    comment = "Subtract Offset then Divide by Divisor",
                    inputs = listOf(XicNode("go2", "Enable")),
                    outputs = listOf(
                        MathNode("m_add", MathOp.ADD, "Scaled", 0, "Offset", 0, "WithOffset"),
                        MathNode("m_sub", MathOp.SUB, "WithOffset", 0, null, 5, "Trimmed"),
                        MathNode("m_div", MathOp.DIV, "Trimmed", 0, "Divisor", 0, "Result")
                    )
                )
            ),
            initialAnalogTags = mapOf("AO_Pot_1" to 40),
            initialIntTags = mapOf("Offset" to 15, "Divisor" to 3, "Result" to 999)
        )
        val engine = PlcScanEngine(
            program,
            listOf(IoControlSpec("Enable", "Enable", IoControlType.SELECTOR_SWITCH, true))
        )

        // Scan 1 (100ms): Scaled=80, Scaling_Active=true, Hold_Tmr.DN=true, WithOffset=95, Trimmed=90, Result=30
        var snap = engine.stepScan(100L)
        assertEquals(80, snap.intTags["Scaled"])
        assertEquals(95, snap.intTags["WithOffset"])
        assertEquals(90, snap.intTags["Trimmed"])
        assertEquals(30, snap.intTags["Result"])
        assertTrue(snap.boolTags["Scaling_Active"] == true)
        assertTrue(snap.timers["Hold_Tmr"]?.dn == true)

        // Change Divisor to 0 -> DIV safely holds prior Result (30) without throwing
        val zeroDivProgram = program.copy(
            rungs = program.rungs.mapIndexed { idx, r ->
                if (idx != 1) r else r.copy(
                    outputs = r.outputs.map { out ->
                        if (out.id == "m_div") MathNode("m_div", MathOp.DIV, "Trimmed", 0, null, 0, "Result") else out
                    }
                )
            },
            initialIntTags = mapOf("Offset" to 15, "Result" to 77)
        )
        val zeroEngine = PlcScanEngine(
            zeroDivProgram,
            listOf(IoControlSpec("Enable", "Enable", IoControlType.SELECTOR_SWITCH, true))
        )
        snap = zeroEngine.stepScan(50L)
        assertEquals(77, snap.intTags["Result"])
    }

    @Test
    fun `curriculum catalog has 8 pathways and 23 nodes`() {
        assertEquals(8, CurriculumCatalog.pathways.size)
        assertEquals(23, CurriculumCatalog.allNodes.size)
        val labObjectives = CurriculumCatalog.allNodes
            .flatMap { it.steps }
            .filterIsInstance<com.logicalladder.data.curriculum.InteractiveLabStep>()
            .map { it.objectiveId }
        assertTrue(labObjectives.all { it.isNotBlank() })
    }
}
