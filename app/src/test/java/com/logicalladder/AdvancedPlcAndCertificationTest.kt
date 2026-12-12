package com.logicalladder

import com.logicalladder.data.curriculum.CertMcqItem
import com.logicalladder.data.curriculum.CertPracticalItem
import com.logicalladder.data.curriculum.CertificationCatalog
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.InteractiveLabStep
import com.logicalladder.data.curriculum.KnowledgeTemplateCatalog
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.MachineScenario
import com.logicalladder.plc.MachineVisualMode
import com.logicalladder.plc.MachineVisualizerMapper
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcCrossReferenceIndex
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TagAccessKind
import com.logicalladder.plc.ValidationCode
import com.logicalladder.plc.XicNode
import com.logicalladder.ui.viewmodel.CertificationViewModel
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdvancedPlcAndCertificationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `OSF fires single-scan pulse on 1-to-0 edge and ONS fires on 0-to-1 edge`() {
        val program = LadderProgram(
            title = "OSF & ONS Test",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Falling edge latch",
                    inputs = listOf(
                        XicNode("in_1", "Sensor"),
                        OsfNode("osf_1", storageTag = "Fall_SB", outputBitTag = "Fall_Pulse")
                    ),
                    outputs = listOf(OtlNode("out_1", "Cleared_Latched"))
                ),
                LadderRung(
                    index = 1,
                    comment = "Inline rising edge",
                    inputs = listOf(
                        XicNode("in_2", "Start_Btn"),
                        OnsNode("ons_1", tag = "Rise_SB")
                    ),
                    outputs = listOf(OteNode("out_2", "Rise_Lamp"))
                )
            )
        )
        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Sensor", "Sensor", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Start_Btn", "Start_Btn", IoControlType.MOMENTARY_NO, false)
            )
        )

        // Scan 1: Sensor rises 0->1 (OSF stays off), Start_Btn rises 0->1 (ONS fires 1 scan)
        engine.setInputTag("Sensor", true)
        engine.setInputTag("Start_Btn", true)
        val s1 = engine.stepScan(50L)
        assertFalse(s1.boolTags["Fall_Pulse"] == true)
        assertFalse(s1.boolTags["Cleared_Latched"] == true)
        assertTrue(s1.boolTags["Rise_Lamp"] == true)

        // Scan 2: Both held HIGH -> ONS turns OFF; OSF still OFF
        val s2 = engine.stepScan(50L)
        assertFalse(s2.boolTags["Rise_Lamp"] == true)
        assertFalse(s2.boolTags["Fall_Pulse"] == true)

        // Scan 3: Sensor drops 1->0 -> OSF pulses Fall_Pulse HIGH for 1 scan & latches Cleared_Latched
        engine.setInputTag("Sensor", false)
        val s3 = engine.stepScan(50L)
        assertTrue(s3.boolTags["Fall_Pulse"] == true)
        assertTrue(s3.boolTags["Cleared_Latched"] == true)

        // Scan 4: Sensor stays 0 -> OSF output pulse returns FALSE
        val s4 = engine.stepScan(50L)
        assertFalse(s4.boolTags["Fall_Pulse"] == true)
        assertTrue(s4.boolTags["Cleared_Latched"] == true)
    }

    @Test
    fun `JSR executes subroutine, JMP skips forward rungs, and runaway backward JMP trips recoverable watchdog`() {
        val jumpAndSubProgram = LadderProgram(
            title = "Flow Control",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Call CheckSub when Enable_Sub=1",
                    inputs = listOf(XicNode("j_in1", "Enable_Sub")),
                    outputs = listOf(JsrNode("j_jsr", targetRoutineId = "CheckSub", targetRoutineName = "CheckSub"))
                ),
                LadderRung(
                    index = 1,
                    comment = "Skip rung 2 if Bypass=1",
                    inputs = listOf(XicNode("j_in2", "Bypass")),
                    outputs = listOf(JmpNode("j_jmp", targetLabel = "END_ZONE"))
                ),
                LadderRung(
                    index = 2,
                    comment = "Skipped when Bypass=1",
                    inputs = listOf(XicNode("j_in3", "Enable_Sub")),
                    outputs = listOf(OteNode("j_o1", "Middle_Zone"))
                ),
                LadderRung(
                    index = 3,
                    comment = "Target label",
                    inputs = emptyList(),
                    outputs = listOf(LblNode("j_lbl", "END_ZONE"), OteNode("j_o2", "End_Reached"))
                )
            ),
            subroutines = listOf(
                PlcRoutine(
                    id = "CheckSub",
                    name = "CheckSub",
                    kind = RoutineKind.SUBROUTINE,
                    rungs = listOf(
                        LadderRung(
                            index = 0,
                            comment = "Subroutine output",
                            inputs = listOf(XicNode("s_in1", "Enable_Sub")),
                            outputs = listOf(SbrNode("s_sbr", "CheckSub"), OteNode("s_o1", "Sub_Active"))
                        )
                    )
                )
            )
        )

        val engine = PlcScanEngine(
            jumpAndSubProgram,
            listOf(
                IoControlSpec("Enable_Sub", "Enable_Sub", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Bypass", "Bypass", IoControlType.SELECTOR_SWITCH, true)
            )
        )
        val snap = engine.stepScan(50L)
        assertTrue("CheckSub" in snap.executedRoutineIds)
        assertTrue(snap.boolTags["Sub_Active"] == true)
        assertFalse(snap.boolTags["Middle_Zone"] == true)
        assertTrue(snap.boolTags["End_Reached"] == true)
        assertNull(snap.watchdogFault)

        // Infinite backward JMP loop triggers PlcWatchdogFault cleanly and recovers via clearWatchdogFault()
        val loopProgram = LadderProgram(
            title = "Watchdog Test",
            rungs = listOf(
                LadderRung(0, "Target", emptyList(), listOf(LblNode("lbl_top", "TOP"))),
                LadderRung(1, "Infinite back jump", listOf(XicNode("run", "Loop_En")), listOf(JmpNode("jmp_back", "TOP")))
            )
        )
        val wdEngine = PlcScanEngine(
            loopProgram,
            listOf(IoControlSpec("Loop_En", "Loop_En", IoControlType.SELECTOR_SWITCH, true))
        )
        val faultedSnap = wdEngine.stepScan(50L)
        assertNotNull(faultedSnap.watchdogFault)
        assertEquals("WATCHDOG_JUMP_LOOP", faultedSnap.watchdogFault?.code)

        wdEngine.setInputTag("Loop_En", false)
        wdEngine.clearWatchdogFault()
        val recoveredSnap = wdEngine.stepScan(50L)
        assertNull(recoveredSnap.watchdogFault)
    }

    @Test
    fun `BSL, SQO, and FFL FFU instructions update bits, sequencer steps, and FIFO queue accurately`() {
        val program = LadderProgram(
            title = "Seq & Queue",
            initialIntTags = mapOf("Next_Job" to 101),
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "BSL shift on Step_In",
                    inputs = listOf(XicNode("in_bsl", "Step_In")),
                    outputs = listOf(BslNode("out_bsl", arrayTag = "Line_SR", bitTag = "Reject_In", length = 4))
                ),
                LadderRung(
                    index = 1,
                    comment = "SQO 3-step drum",
                    inputs = listOf(XicNode("in_sqo", "Step_In")),
                    outputs = listOf(SqoNode("out_sqo", sequencerTag = "Drum_Seq", destTag = "Valve_Mask", mask = 0x0F, steps = listOf(1, 2, 4)))
                ),
                LadderRung(
                    index = 2,
                    comment = "FIFO load",
                    inputs = listOf(XicNode("in_ffl", "Load_Cmd")),
                    outputs = listOf(FflNode("out_ffl", fifoTag = "Job_Q", sourceTag = "Next_Job", capacity = 4))
                ),
                LadderRung(
                    index = 3,
                    comment = "FIFO unload",
                    inputs = listOf(XicNode("in_ffu", "Unload_Cmd")),
                    outputs = listOf(FfuNode("out_ffu", fifoTag = "Job_Q", destTag = "Active_Job", capacity = 4))
                )
            )
        )

        val engine = PlcScanEngine(
            program,
            listOf(
                IoControlSpec("Step_In", "Step_In", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Load_Cmd", "Load_Cmd", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Unload_Cmd", "Unload_Cmd", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reject_In", "Reject_In", IoControlType.SELECTOR_SWITCH, false)
            )
        )

        // Pulse Step_In 1 with Reject_In=true -> bit 0 = true, SQO pos=1 val=1
        engine.setInputTag("Reject_In", true)
        engine.setInputTag("Step_In", true)
        var snap = engine.stepScan(50L)
        assertEquals(listOf(true, false, false, false), snap.shiftRegisters["Line_SR"]?.bits)
        assertEquals(1, snap.intTags["Valve_Mask"])
        assertEquals(1, snap.sequencers["Drum_Seq"]?.pos)

        // Pulse Step_In 4 more times with Reject_In=false -> bit shifts 0->1->2->3 and out into .UL on 5th pulse
        engine.setInputTag("Reject_In", false)
        repeat(4) {
            engine.setInputTag("Step_In", false)
            engine.stepScan(50L)
            engine.setInputTag("Step_In", true)
            snap = engine.stepScan(50L)
        }
        assertTrue(snap.shiftRegisters["Line_SR"]?.unloadedBit == true)
        assertTrue(engine.readBoolTag("Line_SR.UL"))
        assertEquals(2, snap.sequencers["Drum_Seq"]?.pos)
        assertFalse(snap.sequencers["Drum_Seq"]?.dn == true)

        // FFL load 101 then 202, FFU unloads 101 first (FIFO)
        engine.setIntTag("Next_Job", 101)
        engine.setInputTag("Load_Cmd", true)
        snap = engine.stepScan(50L)
        assertEquals(listOf(101), snap.fifos["Job_Q"]?.items)
        assertFalse(snap.fifos["Job_Q"]?.em == true)

        engine.setInputTag("Load_Cmd", false)
        engine.stepScan(50L)
        engine.setIntTag("Next_Job", 202)
        engine.setInputTag("Load_Cmd", true)
        snap = engine.stepScan(50L)
        assertEquals(listOf(101, 202), snap.fifos["Job_Q"]?.items)

        engine.setInputTag("Unload_Cmd", true)
        snap = engine.stepScan(50L)
        assertEquals(101, snap.intTags["Active_Job"])
        assertEquals(listOf(202), snap.fifos["Job_Q"]?.items)
    }

    @Test
    fun `PID loop drives TANK_FILL physics toward setpoint and respects anti-windup bounds`() {
        val pidProgram = LadderProgram(
            title = "PID Tank Loop",
            initialAnalogTags = mapOf("AO_Pot_1" to 65),
            initialIntTags = mapOf("Tank_Level_PV" to 15, "Valve_CV" to 0),
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Closed-loop level control",
                    inputs = listOf(XicNode("p_en", "Auto_Mode")),
                    outputs = listOf(PidNode("p_pid", "Tank_PID", "Tank_Level_PV", "AO_Pot_1", "Valve_CV", kp = 2.0f, ki = 0.4f, kd = 0.1f))
                )
            ),
            processModel = ProcessPlantModel.TANK_FILL
        )
        val engine = PlcScanEngine(
            pidProgram,
            listOf(IoControlSpec("Auto_Mode", "Auto_Mode", IoControlType.SELECTOR_SWITCH, true))
        )

        var snap = engine.stepScan(50L)
        repeat(80) { snap = engine.stepScan(50L) }

        val pv = snap.intTags["Tank_Level_PV"] ?: 0
        val cv = snap.intTags["Valve_CV"] ?: 0
        assertTrue("Expected tank level to rise toward 65% SP, got $pv", pv >= 45)
        assertTrue("Expected CV clamped within 0..100, got $cv", cv in 0..100)

        engine.updatePidTuning("Tank_PID", kp = 2.8f, ki = 0.6f, kd = 0.2f)
        snap = engine.stepScan(50L)
        assertEquals(2.8f, snap.pidLoops["Tank_PID"]?.kp ?: 0f, 0.01f)
    }

    @Test
    fun `cross-reference index, validator, and v3 serializer support multi-routine programs`() {
        val program = LadderProgram(
            title = "Multi-Routine Studio",
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Call tool sub",
                    inputs = listOf(XicNode("m_1", "Cycle_Start"), OnsNode("m_ons", "Cycle_Edge")),
                    outputs = listOf(JsrNode("m_jsr", "SubA", "SubA"))
                ),
                LadderRung(
                    index = 1,
                    comment = "PID tank rung",
                    inputs = listOf(XicNode("m_2", "Sub_Done")),
                    outputs = listOf(PidNode("m_pid", "Tank_PID", "Tank_Level_PV", "AO_Pot_1", "Valve_CV"))
                )
            ),
            subroutines = listOf(
                PlcRoutine(
                    id = "SubA",
                    name = "SubA",
                    kind = RoutineKind.SUBROUTINE,
                    rungs = listOf(
                        LadderRung(
                            index = 0,
                            comment = "Latch Sub_Done",
                            inputs = listOf(XicNode("s_1", "Cycle_Start")),
                            outputs = listOf(SbrNode("s_sbr", "SubA"), OteNode("s_o1", "Sub_Done"))
                        )
                    )
                )
            ),
            processModel = ProcessPlantModel.CNC_AXIS
        )

        val entries = PlcCrossReferenceIndex.buildEntries(program)
        val subDoneRefs = PlcCrossReferenceIndex.findUsages(program, "Sub_Done")
        assertTrue(subDoneRefs.any { it.accessKind == TagAccessKind.READ && !it.isSubroutine && it.rungIndex == 1 })
        assertTrue(subDoneRefs.any { it.accessKind == TagAccessKind.WRITE && it.isSubroutine && it.routineId == "SubA" })
        assertTrue(entries.any { it.accessKind == TagAccessKind.EDGE_STORAGE && it.tag == "Cycle_Edge" })

        val workspace = SandboxWorkspaceSnapshot(
            programTitle = "Studio v3 Export",
            tags = listOf(
                SandboxTagDef("Cycle_Start", SandboxTagKind.SELECTOR),
                SandboxTagDef("Sub_Done", SandboxTagKind.LED_GREEN),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT)
            ),
            rungs = program.rungs,
            subroutines = program.subroutines,
            activeRoutineId = "SubA",
            processModel = ProcessPlantModel.CNC_AXIS,
            analogValues = mapOf("AO_Pot_1" to 65),
            inputStates = mapOf("Cycle_Start" to true)
        )
        val encoded = SandboxSerializer.encode(workspace)
        val decoded = SandboxSerializer.decode(encoded)
        assertNotNull(decoded)
        assertEquals("SubA", decoded?.activeRoutineId)
        assertEquals(ProcessPlantModel.CNC_AXIS, decoded?.processModel)
        assertEquals(1, decoded?.subroutines?.size)
        assertTrue(decoded?.rungs?.get(0)?.outputs?.firstOrNull() is JsrNode)
        assertTrue(decoded?.rungs?.get(1)?.outputs?.firstOrNull() is PidNode)

        // Multi-routine validator catches missing JSR target and orphan JMP
        val broken = LadderProgram(
            title = "Broken Flow",
            rungs = listOf(
                LadderRung(0, "Bad JSR", listOf(XicNode("x1", "Go")), listOf(JsrNode("j1", "NoSuchSub", "NoSuchSub"))),
                LadderRung(1, "Bad JMP", listOf(XicNode("x2", "Go")), listOf(JmpNode("j2", "MISSING_LBL")))
            )
        )
        val codes = LadderLogicValidator.validateProgram(broken).map { it.code }.toSet()
        assertTrue(ValidationCode.MISSING_JSR_TARGET in codes)
        assertTrue(ValidationCode.ORPHAN_JMP_TARGET in codes)

        // Verify all Knowledge Bank templates validate with zero issues
        assertEquals(18, KnowledgeTemplateCatalog.templates.size)
        KnowledgeTemplateCatalog.templates.forEach { tpl ->
            assertTrue(
                "Validation failed for ${tpl.title}",
                LadderLogicValidator.validateProgram(tpl.program).isEmpty()
            )
        }
    }

    @Test
    fun `machine visualizer maps TANK_FILL and CNC_STATION from telemetry and auto-detects tags`() {
        val tankSnap = PlcSnapshot(
            intTags = mapOf("Tank_Level_PV" to 58, "Valve_CV" to 72),
            analogTags = mapOf("AO_Pot_1" to 60),
            boolTags = mapOf("Fill_Valve" to true)
        )
        val tankVisual = MachineVisualizerMapper.map(tankSnap, programTags = listOf("Tank_Level_PV", "Valve_CV"))
        assertEquals(MachineVisualMode.TANK_FILL, tankVisual.mode)
        assertEquals(58f, tankVisual.processValue, 0.1f)
        assertEquals(60f, tankVisual.setpointValue, 0.1f)
        assertEquals(72f, tankVisual.controlOutput, 0.1f)
        assertTrue(tankVisual.isRunning)

        val cncSnap = PlcSnapshot(
            intTags = mapOf("Tool_Cmd" to 4),
            boolTags = mapOf("Spindle_Run" to true, "Coolant_On" to true)
        )
        val cncVisual = MachineVisualizerMapper.map(cncSnap, programTags = listOf("Spindle_Run", "Tool_Cmd"))
        assertEquals(MachineVisualMode.CNC_STATION, cncVisual.mode)
        assertEquals(4, cncVisual.currentToolSlot)
        assertTrue(cncVisual.spindleRunning)
        assertTrue(cncVisual.coolantActive)
        assertTrue(cncVisual.isRunning)
    }

    @Test
    fun `certification exams grade mixed MCQ and repaired live ladder circuits across all 3 tiers`() {
        assertEquals(3, CertificationCatalog.exams.size)
        val vm = CertificationViewModel()

        // Technician I full pass workflow
        vm.startExam("cert_tech_1")
        val exam1 = vm.uiState.value.activeExam!!
        exam1.questions.forEach { q ->
            when (q) {
                is CertMcqItem -> vm.selectMcqOption(q.id, q.correctIndex)
                is CertPracticalItem -> {
                    when (q.id) {
                        "c1_p1" -> vm.flipPracticalContactPolarity(q.id, 0, "c1_stp")
                        "c1_p2" -> vm.updatePracticalInputTag(q.id, 1, "c1p2_2", "Safety_Tmr.DN")
                    }
                }
            }
        }
        vm.submitExam()
        assertTrue(vm.uiState.value.isCompleted)
        assertTrue(vm.uiState.value.passed)
        assertEquals(100, vm.uiState.value.scorePercent)

        // Technician II full pass workflow
        vm.startExam("cert_tech_2")
        val exam2 = vm.uiState.value.activeExam!!
        exam2.questions.forEach { q ->
            when (q) {
                is CertMcqItem -> vm.selectMcqOption(q.id, q.correctIndex)
                is CertPracticalItem -> {
                    when (q.id) {
                        "c2_p1" -> vm.updatePracticalMathOp(q.id, 0, "c2p1_m", MathOp.MUL)
                        "c2_p2" -> vm.updatePracticalMovLiteral(q.id, 1, "c2p2_m1", 20)
                    }
                }
            }
        }
        vm.submitExam()
        assertTrue(vm.uiState.value.passed)
        assertEquals(100, vm.uiState.value.scorePercent)

        // Master Controls full pass workflow
        vm.startExam("cert_master_controls")
        val exam3 = vm.uiState.value.activeExam!!
        exam3.questions.forEach { q ->
            when (q) {
                is CertMcqItem -> vm.selectMcqOption(q.id, q.correctIndex)
                is CertPracticalItem -> {
                    when (q.id) {
                        "c3_p1" -> {
                            vm.retargetPracticalOutput(q.id, 0, "c3p1_jsr", "ToolCheck")
                            vm.flipPracticalContactPolarity(q.id, 1, "c3p1_3")
                        }
                        "c3_p2" -> {
                            vm.flipPracticalContactPolarity(q.id, 0, "c3p2_2")
                            vm.updatePracticalCompareValue(q.id, 2, "c3p2_grt", 80)
                        }
                    }
                }
            }
        }
        vm.submitExam()
        assertTrue(vm.uiState.value.passed)
        assertEquals(100, vm.uiState.value.scorePercent)

        // Submitting immediately without edits marks timedOut and fails
        vm.startExam("cert_tech_1")
        vm.submitExam(timedOut = true)
        assertTrue(vm.uiState.value.timedOut)
        assertFalse(vm.uiState.value.passed)
        assertEquals(0, vm.uiState.value.scorePercent)
    }

    @Test
    fun `pathways 6 through 8 interactive labs achieve their objectives via PlcScanEngine`() {
        val part3Nodes = CurriculumCatalog.pathways.filter { it.order >= 6 }.flatMap { it.nodes }
        assertEquals(8, part3Nodes.size)

        // Smoke-check all labs initialize cleanly in PlcScanEngine
        part3Nodes.flatMap { it.steps }.filterIsInstance<InteractiveLabStep>().forEach { lab ->
            val engine = PlcScanEngine(lab.program, lab.ioControls)
            val snap = engine.stepScan(50L)
            assertNotNull("Expected valid snapshot for ${lab.id}", snap)
        }

        // Verify obj_pid_settle (Node 8_2) settles tank level above 45% when run
        val pidLab = CurriculumCatalog.findNode("node_8_2")!!
            .steps.filterIsInstance<InteractiveLabStep>().first()
        val pidEngine = PlcScanEngine(pidLab.program, pidLab.ioControls)
        pidEngine.setInputTag("Loop_Auto", true)
        pidEngine.setAnalogTag("AO_Pot_1", 65)
        var pidSnap = pidEngine.stepScan(50L)
        repeat(60) { pidSnap = pidEngine.stepScan(50L) }
        val checker = CurriculumCatalog.objectiveCheckerFor(pidLab.objectiveId)
        assertTrue(checker.isSatisfied(pidSnap, com.logicalladder.plc.LabExecutionHistory()))
    }

    @Test
    fun `exam countdown pauses while the screen is in the background`() {
        var nanos = 1_000_000_000L
        val vm = CertificationViewModel(clockNanos = { nanos })
        vm.startExam("cert_tech_1")
        val limit = vm.uiState.value.remainingSeconds
        assertTrue(limit > 10)

        vm.setExamForeground(false)
        nanos += 4_000_000_000L
        testDispatcher.scheduler.advanceTimeBy(4_000)
        assertEquals(limit, vm.uiState.value.remainingSeconds)
        assertTrue(vm.uiState.value.isRunning)

        vm.setExamForeground(true)
        nanos += 2_000_000_000L
        testDispatcher.scheduler.advanceTimeBy(250)
        testDispatcher.scheduler.runCurrent()
        assertEquals(limit - 2, vm.uiState.value.remainingSeconds)
        assertFalse(vm.uiState.value.isCompleted)

        vm.exitToHub()
    }
}
