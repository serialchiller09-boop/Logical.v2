package com.logicalladder

import com.logicalladder.plc.CounterData
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GuidedBuildAction
import com.logicalladder.plc.GuidedSandboxMissionCatalog
import com.logicalladder.plc.IoPinDirection
import com.logicalladder.plc.IoPinStatus
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MachineScenario
import com.logicalladder.plc.MachineVisualMode
import com.logicalladder.plc.MachineVisualizerMapper
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.SandboxGoalCatalog
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import com.logicalladder.plc.TechnicianRankCatalog
import com.logicalladder.plc.TimerData
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.ui.components.ScanWaveformSample
import com.logicalladder.ui.components.WaveformChannelExtractor
import com.logicalladder.ui.components.WaveformChannelKind
import com.logicalladder.ui.viewmodel.SandboxInputType
import com.logicalladder.ui.viewmodel.SandboxOutputType
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind
import com.logicalladder.ui.viewmodel.SandboxViewModel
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
class UxHooksAndMapperTest {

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
    fun machineMapperSelectsConveyorWhenCoilsPresent() {
        val snap = PlcSnapshot(
            boolTags = mapOf("Motor_Run" to true),
            ioPins = mapOf(
                "Motor_Run" to IoPinStatus("DO:0", "Motor_Run", IoPinDirection.OUTPUT, true)
            )
        )
        val state = MachineVisualizerMapper.map(snap)
        assertEquals(MachineVisualMode.CONVEYOR_LINE, state.mode)
        assertTrue(state.isRunning)
        assertFalse(state.hasFault)
        assertTrue(state.activeOutputTags.contains("Motor_Run"))
    }

    @Test
    fun machineMapperSelectsTimerStationAndProgress() {
        val snap = PlcSnapshot(
            timers = mapOf(
                "Delay_Tmr" to TimerData(presetMs = 2000L, accMs = 1000L, en = true, tt = true, dn = false)
            )
        )
        val state = MachineVisualizerMapper.map(snap)
        assertEquals(MachineVisualMode.TIMER_STATION, state.mode)
        assertTrue(state.isRunning)
        assertTrue(state.timerTiming)
        assertFalse(state.isDone)
        assertEquals(0.5f, state.progressFraction, 0.01f)
    }

    @Test
    fun machineMapperSelectsPalletizerWhenCountersPresent() {
        val snap = PlcSnapshot(
            counters = mapOf(
                "Batch_Cnt" to CounterData(preset = 4, acc = 4, cu = false, dn = true)
            )
        )
        val state = MachineVisualizerMapper.map(snap)
        assertEquals(MachineVisualMode.PALLETIZER, state.mode)
        assertTrue(state.isDone)
        assertEquals(4, state.counterCurrent)
        assertEquals(4, state.counterPreset)
        assertEquals(1.0f, state.progressFraction, 0.01f)
    }

    @Test
    fun machineMapperFlagsFaultOnValidationOrFaultLamp() {
        val snap = PlcSnapshot(boolTags = mapOf("Fault_Lamp" to true))
        val faultState = MachineVisualizerMapper.map(snap, hasValidationErrors = false)
        assertTrue(faultState.hasFault)

        val valFaultState = MachineVisualizerMapper.map(PlcSnapshot(), hasValidationErrors = true)
        assertTrue(valFaultState.hasFault)
    }

    @Test
    fun technicianRankProgressesAcrossTiers() {
        val rookie = TechnicianRankCatalog.rankForXp(100)
        assertEquals(1, rookie.levelNumber)
        assertEquals("Rookie Apprentice", rookie.title)
        assertEquals(0.5f, rookie.progressToNext, 0.01f)

        val ace = TechnicianRankCatalog.rankForXp(2500)
        assertEquals(5, ace.levelNumber)
        assertEquals("Automation Ace", ace.title)
        assertNull(ace.nextRankXp)
        assertEquals(1.0f, ace.progressToNext, 0.01f)
    }

    @Test
    fun sandboxMiniGoalsEvaluateSnapshotCorrectly() {
        val goalPower = SandboxGoalCatalog.goals.first()
        val offSnap = PlcSnapshot(boolTags = mapOf("LED_G1" to false))
        assertFalse(goalPower.isComplete(emptyList(), offSnap, emptyList()))

        val onSnap = PlcSnapshot(boolTags = mapOf("LED_G1" to true))
        assertTrue(goalPower.isComplete(emptyList(), onSnap, emptyList()))

        val twoRungGoal = SandboxGoalCatalog.goals.last()
        val rungs = listOf(
            LadderRung(0, "R0", listOf(XicNode("x0", "SW_1")), listOf(OteNode("o0", "LED_G1"))),
            LadderRung(1, "R1", listOf(XicNode("x1", "SW_2")), listOf(OteNode("o1", "LED_G2")))
        )
        val twoRungSnap = PlcSnapshot(energizedRungIndices = setOf(0, 1))
        assertTrue(twoRungGoal.isComplete(rungs, twoRungSnap, emptyList()))
    }

    @Test
    fun machineMapperDiverterRoutesLaneAAndLaneBAndStallsOnFault() {
        val laneASnap = PlcSnapshot(boolTags = mapOf("Motor_Run" to true))
        val laneAState = MachineVisualizerMapper.map(
            snapshot = laneASnap,
            scenario = MachineScenario.SORTING_DIVERTER
        )
        assertEquals(MachineVisualMode.SORTING_DIVERTER, laneAState.mode)
        assertTrue(laneAState.isRunning)
        assertFalse(laneAState.diverterToLaneB)
        assertFalse(laneAState.hasFault)

        val laneBSnap = PlcSnapshot(boolTags = mapOf("Motor_Run" to true, "Diverter_Gate" to true))
        val laneBState = MachineVisualizerMapper.map(
            snapshot = laneBSnap,
            scenario = MachineScenario.SORTING_DIVERTER
        )
        assertTrue(laneBState.isRunning)
        assertTrue(laneBState.diverterToLaneB)
        assertTrue(laneBState.isDone)

        val faultState = MachineVisualizerMapper.map(
            snapshot = laneBSnap,
            hasValidationErrors = true,
            scenario = MachineScenario.SORTING_DIVERTER
        )
        assertTrue(faultState.hasFault)
        assertFalse(faultState.isRunning)
        assertEquals("LOGIC ERROR ON RUNG", faultState.faultReason)
    }

    @Test
    fun machineMapperBottlingTracksFillBatchAndOverflowFault() {
        val fillingSnap = PlcSnapshot(
            timers = mapOf("Fill_Tmr" to TimerData(presetMs = 1500L, accMs = 750L, en = true, tt = true, dn = false)),
            counters = mapOf("Bottle_Cnt" to CounterData(preset = 4, acc = 2, cu = false, dn = false))
        )
        val fillingState = MachineVisualizerMapper.map(
            snapshot = fillingSnap,
            scenario = MachineScenario.BOTTLING_LINE
        )
        assertEquals(MachineVisualMode.BOTTLING_LINE, fillingState.mode)
        assertTrue(fillingState.isRunning)
        assertEquals(0.5f, fillingState.progressFraction, 0.01f)
        assertEquals(2, fillingState.counterCurrent)
        assertEquals(4, fillingState.counterPreset)

        val overflowSnap = fillingSnap.copy(boolTags = mapOf("LED_A1" to true))
        val overflowState = MachineVisualizerMapper.map(
            snapshot = overflowSnap,
            scenario = MachineScenario.BOTTLING_LINE
        )
        assertTrue(overflowState.hasFault)
        assertFalse(overflowState.isRunning)
    }

    @Test
    fun machineMapperTrafficSignalTransitionsRedAmberGreenAndFaultCaution() {
        val redState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(),
            scenario = MachineScenario.TRAFFIC_SIGNAL
        )
        assertEquals(MachineVisualMode.TRAFFIC_SIGNAL, redState.mode)
        assertTrue(redState.trafficRed)
        assertFalse(redState.trafficAmber)
        assertFalse(redState.trafficGreen)

        val greenState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(boolTags = mapOf("LED_G1" to true, "Stop_NC" to true)),
            scenario = MachineScenario.TRAFFIC_SIGNAL
        )
        assertTrue(greenState.trafficGreen)
        assertFalse(greenState.trafficRed)
        assertTrue(greenState.isRunning)

        val faultAmberState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(boolTags = mapOf("LED_G1" to true, "LED_A1" to true)),
            scenario = MachineScenario.TRAFFIC_SIGNAL
        )
        assertTrue(faultAmberState.hasFault)
        assertTrue(faultAmberState.trafficAmber)
        assertFalse(faultAmberState.trafficGreen)
    }

    @Test
    fun machineMapperAutoDetectsScenariosFromTagNames() {
        val bottleState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(),
            programTags = listOf("Start_PB", "Bottle_Cnt")
        )
        assertEquals(MachineVisualMode.BOTTLING_LINE, bottleState.mode)

        val diverterState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(),
            programTags = listOf("Auto_Run", "Diverter_Gate")
        )
        assertEquals(MachineVisualMode.SORTING_DIVERTER, diverterState.mode)

        val trafficState = MachineVisualizerMapper.map(
            snapshot = PlcSnapshot(),
            programTags = listOf("Traffic_Green", "Stop_NC")
        )
        assertEquals(MachineVisualMode.TRAFFIC_SIGNAL, trafficState.mode)
    }

    @Test
    fun sandboxLoadScenarioDemoProducesValidProgramsForAllScenarios() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        MachineScenario.entries.forEach { scenario ->
            vm.loadScenarioDemo(scenario)
            val state = vm.uiState.value
            val rungs = state.rungs
            assertTrue("Expected rungs for $scenario", rungs.isNotEmpty())
            val errors = LadderLogicValidator.validateProgram(
                com.logicalladder.plc.LadderProgram(
                    title = state.programTitle,
                    rungs = rungs,
                    subroutines = state.subroutines,
                    processModel = state.processModel
                )
            ).filter {
                it.severity == ValidationSeverity.ERROR
            }
            assertTrue("Expected zero validation errors for $scenario, got $errors", errors.isEmpty())
        }
    }

    @Test
    fun guidedSandboxMissionCatalogProvidesValidProgressiveHints() {
        GuidedSandboxMissionCatalog.missions.forEach { mission ->
            val blankRungs = listOf(LadderRung(0, mission.starterComment, emptyList(), emptyList()))
            val eval = mission.evaluate(blankRungs, PlcSnapshot(), emptyList(), 0)
            assertTrue(eval.rungResults.isNotEmpty())
            assertFalse(eval.isMissionComplete)
            assertNotNull("Expected initial nextHint for ${mission.id}", eval.nextHint)
            assertEquals(mission.totalXp, eval.totalXpPossible)
            assertEquals(0, eval.earnedXpPossible)
        }
    }

    @Test
    fun guidedMissionStepByStepBuildAwardsRungXpOncePerMilestone() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.startGuidedMission("gm_seal_in")
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // Mission starts with 1 blank rung and ADD_BRANCH hint
        val startState = vm.uiState.value
        assertEquals("gm_seal_in", startState.activeMissionId)
        assertEquals(1, startState.rungs.size)
        assertTrue(startState.rungs[0].inputs.isEmpty())
        assertTrue(startState.rungs[0].outputs.isEmpty())
        assertEquals(GuidedBuildAction.ADD_BRANCH, startState.missionEvaluation?.nextHint?.action)

        // Step 1: Add Start_PB || LED_G1 branch -> nextHint becomes ADD_CONTACT(Stop_NC)
        vm.addParallelBranchToRung(0, "Start_PB", "LED_G1")
        assertEquals(GuidedBuildAction.ADD_CONTACT, vm.uiState.value.missionEvaluation?.nextHint?.action)
        assertEquals("Stop_NC", vm.uiState.value.missionEvaluation?.nextHint?.recommendedTag)

        // Step 2: Add Stop_NC contact -> nextHint becomes ADD_OUTPUT(LED_G1)
        vm.addInputElement(0, SandboxInputType.XIC, "Stop_NC")
        assertEquals(GuidedBuildAction.ADD_OUTPUT, vm.uiState.value.missionEvaluation?.nextHint?.action)
        assertEquals("LED_G1", vm.uiState.value.missionEvaluation?.nextHint?.recommendedTag)

        // Step 3: Add OTE(LED_G1) -> nextHint becomes TEST_IO(Start_PB)
        vm.addOutputElement(0, SandboxOutputType.OTE, "LED_G1")
        assertEquals(GuidedBuildAction.TEST_IO, vm.uiState.value.missionEvaluation?.nextHint?.action)
        assertEquals("Start_PB", vm.uiState.value.missionEvaluation?.nextHint?.recommendedTag)
        assertEquals(0, vm.uiState.value.sessionBonusXp)

        // Step 4: Test Start_PB to latch LED_G1 -> Rung 0 passes and awards +30 XP, nextHint becomes ADD_RUNG
        vm.setIoState("Start_PB", true)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
        assertEquals(30, vm.uiState.value.sessionBonusXp)
        assertEquals(30, vm.uiState.value.technicianTotalXp)
        assertEquals(GuidedBuildAction.ADD_RUNG, vm.uiState.value.missionEvaluation?.nextHint?.action)

        // Additional scans do not double-award Rung 0 XP
        vm.stepSingleScan()
        assertEquals(30, vm.uiState.value.sessionBonusXp)

        // Step 5: Add blank Rung 1 -> nextHint becomes ADD_CONTACT(GRT AO_Pot_1 > 75)
        vm.addRung()
        assertEquals(2, vm.uiState.value.rungs.size)
        assertTrue(vm.uiState.value.rungs[1].inputs.isEmpty())
        assertTrue(vm.uiState.value.rungs[1].outputs.isEmpty())
        val r1ContactHint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals(GuidedBuildAction.ADD_CONTACT, r1ContactHint?.action)
        assertEquals("GRT", r1ContactHint?.recommendedInputMnemonic)
        assertEquals("AO_Pot_1", r1ContactHint?.recommendedTag)
        assertEquals(75, r1ContactHint?.recommendedThreshold)

        // Step 6: Build Rung 1 -> mission completes and awards remaining +30 XP (total 60 XP)
        vm.addInputElement(1, SandboxInputType.GRT, "AO_Pot_1", compareThreshold = 75)
        assertEquals(GuidedBuildAction.ADD_OUTPUT, vm.uiState.value.missionEvaluation?.nextHint?.action)
        vm.addOutputElement(1, SandboxOutputType.OTE, "LED_A1")

        val finalState = vm.uiState.value
        assertTrue(finalState.missionEvaluation?.isMissionComplete == true)
        assertNull(finalState.missionEvaluation?.nextHint)
        assertEquals(60, finalState.sessionBonusXp)
        assertEquals(60, finalState.technicianTotalXp)

        // Additional scan does not double-award XP
        vm.stepSingleScan()
        assertEquals(60, vm.uiState.value.sessionBonusXp)
    }

    @Test
    fun guidedSequencerMissionAwardsXpAcrossAllFourRungs() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.startGuidedMission("gm_step_sequencer")
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // Rung 0: XIC(Start_PB) + EQU(Step_No == 0) -> MOV(10 -> Step_No)
        vm.addInputElement(0, SandboxInputType.XIC, "Start_PB")
        val equ0Hint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals("EQU", equ0Hint?.recommendedInputMnemonic)
        assertEquals(0, equ0Hint?.recommendedThreshold)
        vm.addInputElement(0, SandboxInputType.EQU, "Step_No", compareThreshold = 0)
        val mov10Hint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals("MOV", mov10Hint?.recommendedOutputMnemonic)
        assertEquals(10L, mov10Hint?.recommendedPreset)
        vm.addOutputElement(0, SandboxOutputType.MOV, "Step_No", presetValue = 10L)

        vm.setIoState("Start_PB", true)
        vm.stepSingleScan()
        vm.setIoState("Start_PB", false)
        assertEquals(10, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertEquals(25, vm.uiState.value.sessionBonusXp)

        // Rung 1: EQU(Step_No == 10) -> OTE(LED_G1)
        vm.addRung()
        vm.addInputElement(1, SandboxInputType.EQU, "Step_No", compareThreshold = 10)
        vm.addOutputElement(1, SandboxOutputType.OTE, "LED_G1")
        assertEquals(50, vm.uiState.value.sessionBonusXp)

        // Rung 2: XIC(Aux_Switch) + EQU(Step_No == 10) -> MOV(20 -> Step_No)
        vm.addRung()
        vm.addInputElement(2, SandboxInputType.XIC, "Aux_Switch")
        vm.addInputElement(2, SandboxInputType.EQU, "Step_No", compareThreshold = 10)
        vm.addOutputElement(2, SandboxOutputType.MOV, "Step_No", presetValue = 20L)
        vm.setIoState("Aux_Switch", true)
        vm.stepSingleScan()
        assertEquals(20, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertEquals(75, vm.uiState.value.sessionBonusXp)

        // Rung 3: EQU(Step_No == 20) -> OTE(LED_G2)
        vm.addRung()
        vm.addInputElement(3, SandboxInputType.EQU, "Step_No", compareThreshold = 20)
        vm.addOutputElement(3, SandboxOutputType.OTE, "LED_G2")

        assertTrue(vm.uiState.value.missionEvaluation?.isMissionComplete == true)
        assertEquals(100, vm.uiState.value.sessionBonusXp)
        assertNull(vm.uiState.value.missionEvaluation?.nextHint)
    }

    @Test
    fun guidedLimWindowMissionSupportsWrapAroundAlarmAndHints() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.startGuidedMission("gm_lim_window")
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val r0Hint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals("LIM", r0Hint?.recommendedInputMnemonic)
        assertEquals(30, r0Hint?.recommendedThreshold)
        assertEquals(70, r0Hint?.recommendedHighLimit)

        vm.addInputElement(0, SandboxInputType.LIM, "AO_Pot_1", compareThreshold = 30, compareHighLimit = 70)
        vm.addOutputElement(0, SandboxOutputType.OTE, "LED_G4")
        vm.setAnalogValue("AO_Pot_1", 50)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G4"] == true)
        assertEquals(30, vm.uiState.value.sessionBonusXp)

        vm.addRung()
        val r1Hint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals(71, r1Hint?.recommendedThreshold)
        assertEquals(29, r1Hint?.recommendedHighLimit)

        vm.addInputElement(1, SandboxInputType.LIM, "AO_Pot_1", compareThreshold = 71, compareHighLimit = 29)
        vm.addOutputElement(1, SandboxOutputType.OTE, "LED_A1")
        vm.setAnalogValue("AO_Pot_1", 85)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_A1"] == true)

        assertTrue(vm.uiState.value.missionEvaluation?.isMissionComplete == true)
        assertEquals(65, vm.uiState.value.sessionBonusXp)
    }

    @Test
    fun waveformChannelExtractorTracksOutputsNumericsInputsAndRollingWindow() {
        val rungs = listOf(
            LadderRung(
                index = 0,
                comment = "Seq",
                inputs = listOf(XicNode("i1", "Start_PB"), EquNode("i2", "Step_No", 0)),
                outputs = listOf(MovNode("o1", null, 10, "Step_No"))
            ),
            LadderRung(
                index = 1,
                comment = "Alarm",
                inputs = listOf(LimNode("i3", "AO_Pot_1", 30, 70)),
                outputs = listOf(OteNode("o2", "LED_G4"), TonNode("t1", "Delay_Tmr", 500L))
            )
        )
        val initialSnap = PlcSnapshot(
            scanCount = 1L,
            boolTags = mapOf("Start_PB" to true, "LED_G4" to false),
            intTags = mapOf("Step_No" to 10),
            analogTags = mapOf("AO_Pot_1" to 55),
            timers = mapOf("Delay_Tmr" to TimerData(500L, 250L, en = true, tt = true, dn = false))
        )

        val channels = WaveformChannelExtractor.extractChannels(rungs, initialSnap)
        assertTrue(channels.size <= WaveformChannelExtractor.MAX_CHANNELS)
        assertTrue(channels.any { it.key == "LED_G4" && it.kind == WaveformChannelKind.OUTPUT_BIT })
        assertTrue(channels.any { it.key == "Delay_Tmr.DN" && it.kind == WaveformChannelKind.OUTPUT_BIT })
        assertTrue(channels.any { it.key == "Step_No" && it.kind == WaveformChannelKind.NUMERIC_REG })
        assertTrue(channels.any { it.key == "AO_Pot_1" && it.kind == WaveformChannelKind.NUMERIC_REG })
        assertTrue(channels.any { it.key == "Start_PB" && it.kind == WaveformChannelKind.INPUT_BIT })

        var history = emptyList<ScanWaveformSample>()
        for (scan in 1L..45L) {
            val snap = initialSnap.copy(
                scanCount = scan,
                intTags = mapOf("Step_No" to if (scan % 2L == 0L) 20 else 10)
            )
            history = WaveformChannelExtractor.appendSample(history, channels, snap)
        }
        assertEquals(WaveformChannelExtractor.MAX_HISTORY_SAMPLES, history.size)
        assertEquals(45L, history.last().scanCount)

        // Resetting scanCount clears prior run trace cleanly
        val resetHistory = WaveformChannelExtractor.appendSample(history, channels, initialSnap.copy(scanCount = 1L))
        assertEquals(1, resetHistory.size)
    }

    @Test
    fun mathNodeAndParallelOutputsRoundTripThroughSerializerAndWaveformExtractor() {
        val rungs = listOf(
            LadderRung(
                index = 0,
                comment = "Scale & Drive Parallel Outputs",
                inputs = listOf(XicNode("i1", "Aux_Switch")),
                outputs = listOf(
                    MathNode("m1", MathOp.MUL, "AO_Pot_1", 0, null, 2, "Scaled_PSI"),
                    MathNode("m2", MathOp.ADD, "Scaled_PSI", 0, null, 10, "Line_PSI"),
                    OteNode("o1", "LED_G1"),
                    OteNode("o2", "LED_A1")
                )
            )
        )
        val workspace = SandboxWorkspaceSnapshot(
            programTitle = "Math & Parallel",
            tags = listOf(
                SandboxTagDef("Aux_Switch", SandboxTagKind.SELECTOR),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Scaled_PSI", SandboxTagKind.INT_REG),
                SandboxTagDef("Line_PSI", SandboxTagKind.INT_REG),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER)
            ),
            rungs = rungs,
            analogValues = mapOf("AO_Pot_1" to 50),
            inputStates = mapOf("Aux_Switch" to true),
            intValues = mapOf("Scaled_PSI" to 100, "Line_PSI" to 110)
        )
        val json = SandboxSerializer.encode(workspace)
        val decodedSnapshot = SandboxSerializer.decode(json)!!
        val decoded = decodedSnapshot.rungs
        assertEquals(1, decoded.size)
        assertEquals(4, decoded[0].outputs.size)
        val decodedMul = decoded[0].outputs[0] as MathNode
        assertEquals(MathOp.MUL, decodedMul.op)
        assertEquals("AO_Pot_1", decodedMul.sourceATag)
        assertEquals(2, decodedMul.sourceBLiteral)
        assertEquals("Scaled_PSI", decodedMul.destTag)
        val decodedAdd = decoded[0].outputs[1] as MathNode
        assertEquals(MathOp.ADD, decodedAdd.op)
        assertEquals(10, decodedAdd.sourceBLiteral)

        val snap = PlcSnapshot(
            scanCount = 1L,
            boolTags = mapOf("Aux_Switch" to true, "LED_G1" to true, "LED_A1" to true),
            intTags = mapOf("Scaled_PSI" to 100, "Line_PSI" to 110),
            analogTags = mapOf("AO_Pot_1" to 50)
        )
        val channels = WaveformChannelExtractor.extractChannels(decoded, snap)
        assertTrue(channels.any { it.key == "Scaled_PSI" && it.kind == WaveformChannelKind.NUMERIC_REG })
        assertTrue(channels.any { it.key == "Line_PSI" && it.kind == WaveformChannelKind.NUMERIC_REG })
        assertTrue(channels.any { it.key == "LED_G1" && it.kind == WaveformChannelKind.OUTPUT_BIT })
        assertTrue(channels.any { it.key == "LED_A1" && it.kind == WaveformChannelKind.OUTPUT_BIT })
    }

    @Test
    fun guidedMathScalingMissionAwardsXpForMulAndParallelOutputBranches() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.startGuidedMission("gm_math_scaling")
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // Rung 0: XIC(Aux_Switch) -> MUL(AO_Pot_1 * 2 -> Scaled_Val)
        vm.addInputElement(0, SandboxInputType.XIC, "Aux_Switch")
        val mulHint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals("MUL", mulHint?.recommendedOutputMnemonic)
        assertEquals("Scaled_Val", mulHint?.recommendedTag)
        vm.addOutputElement(
            rungIndex = 0,
            outputType = SandboxOutputType.MUL,
            tagName = "Scaled_Val",
            presetValue = 0L,
            movSourceTag = "AO_Pot_1",
            mathSourceBTag = null,
            mathSourceBLiteral = 2
        )
        vm.setIoState("Aux_Switch", true)
        vm.setAnalogValue("AO_Pot_1", 50)
        vm.stepSingleScan()
        assertEquals(100, vm.uiState.value.plcSnapshot.intTags["Scaled_Val"])
        assertEquals(30, vm.uiState.value.sessionBonusXp)

        // Rung 1: GRT(Scaled_Val > 80) -> parallel outputs OTE(LED_G1) + OTE(LED_A1)
        vm.addRung()
        vm.addInputElement(1, SandboxInputType.GRT, "Scaled_Val", compareThreshold = 80)
        vm.addOutputElement(1, SandboxOutputType.OTE, "LED_G1")
        val parHint = vm.uiState.value.missionEvaluation?.nextHint
        assertEquals("OTE", parHint?.recommendedOutputMnemonic)
        assertEquals("LED_A1", parHint?.recommendedTag)
        vm.addOutputElement(1, SandboxOutputType.OTE, "LED_A1")

        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_A1"] == true)
        assertTrue(vm.uiState.value.missionEvaluation?.isMissionComplete == true)
        assertEquals(90, vm.uiState.value.sessionBonusXp)
        assertNull(vm.uiState.value.missionEvaluation?.nextHint)
    }
}
