package com.logicalladder

import com.logicalladder.data.curriculum.KnowledgeTemplateCatalog
import com.logicalladder.data.repository.LoadedSandboxDraft
import com.logicalladder.data.repository.LoadedSavedProgram
import com.logicalladder.data.repository.SandboxProgramRepository
import com.logicalladder.data.repository.SavedProgramSummary
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.LadderPatternCatalog
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationCode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.viewmodel.SandboxInputType
import com.logicalladder.ui.viewmodel.SandboxOutputType
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind
import com.logicalladder.ui.viewmodel.SandboxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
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
class SandboxViewModelTest {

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
    fun `starter sandbox includes at least 6 green LEDs 2 amber LEDs and 2 analog pots`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val tags = vm.uiState.value.tags

        assertTrue(tags.count { it.kind == SandboxTagKind.LED_GREEN } >= 6)
        assertTrue(tags.count { it.kind == SandboxTagKind.LED_AMBER } >= 2)
        assertEquals(2, tags.count { it.kind == SandboxTagKind.ANALOG_POT })
    }

    @Test
    fun `analog potentiometer GRT comparator drives amber LED`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // Default Rung 1 has GRT(AO_Pot_1 > 50%) -> OTE(LED_A1), initial AO_Pot_1 = 25%
        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_A1"] == true)

        vm.setAnalogValue("AO_Pot_1", 75)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_A1"] == true)
    }

    @Test
    fun `adding custom tag and rung elements drives live scan output`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Safety_Gate", SandboxTagKind.SELECTOR)
        vm.addRung("Safety gate drives Fan_Run")
        vm.addInputElement(2, SandboxInputType.XIC, "Safety_Gate")
        vm.addOutputElement(2, SandboxOutputType.OTE, "Fan_Run")

        val stateAfterEdit = vm.uiState.value
        assertTrue(stateAfterEdit.tags.any { it.name == "Safety_Gate" })
        assertTrue(stateAfterEdit.tags.any { it.name == "Fan_Run" })
        assertEquals(3, stateAfterEdit.rungs.size)

        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["Fan_Run"] == true)

        vm.setIoState("Start_PB", true)
        vm.setIoState("Safety_Gate", true)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["Fan_Run"] == true)
    }

    @Test
    fun `adding parallel OR branch allows either branch to energize rung`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Remote_Start", SandboxTagKind.SELECTOR)
        vm.addParallelBranchToRung(0, "Start_PB", "Remote_Start")
        vm.setIoState("Remote_Start", true)
        vm.stepSingleScan()

        val firstNodeId = vm.uiState.value.rungs[0].inputs.first().id
        vm.removeInputElement(0, firstNodeId)
        vm.stepSingleScan()

        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
    }

    @Test
    fun `pattern library appends latching circuit and auto-registers required tags`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val latchPattern = LadderPatternCatalog.patterns
            .first { it.id == "pat_latch_unlatch" }
        val initialRungs = vm.uiState.value.rungs.size

        vm.insertPattern(latchPattern, replaceWorkspace = false)

        val stateAfterInsert = vm.uiState.value
        assertEquals(initialRungs + 2, stateAfterInsert.rungs.size)
        assertTrue(stateAfterInsert.tags.any { it.name == "Latch_Set" })
        assertTrue(stateAfterInsert.tags.any { it.name == "Latch_Rst" })

        // Pulse Latch_Set -> LED_G2 stays latched ON after release
        vm.setIoState("Latch_Set", true)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)

        vm.setIoState("Latch_Set", false)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)

        // Pulse Latch_Rst -> OTU clears LED_G2 OFF
        vm.setIoState("Latch_Rst", true)
        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)
    }

    @Test
    fun `all prebuilt patterns load cleanly and step scan without errors`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        LadderPatternCatalog.patterns.forEach { pattern ->
            vm.insertPattern(pattern, replaceWorkspace = true)
            assertEquals(pattern.title, vm.uiState.value.programTitle)
            vm.stepSingleScan()
            assertTrue(vm.uiState.value.rungs.isNotEmpty())
        }
    }

    @Test
    fun `serializer round-trips all ladder nodes, branches, tags, and analog values`() {
        val original = SandboxWorkspaceSnapshot(
            programTitle = "Line \"A\" Motor & Alarm\nTest",
            tags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
                SandboxTagDef("Auto_Sel", SandboxTagKind.SELECTOR),
                SandboxTagDef("Motor_Seal", SandboxTagKind.COIL_BOOL),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("LED_A1", SandboxTagKind.LED_AMBER),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT)
            ),
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Seal-in with \"quotes\" and branch",
                    inputs = listOf(
                        XicNode("n_1", "Stop_NC"),
                        ParallelBranchNode(
                            id = "br_2",
                            branches = listOf(
                                listOf(XicNode("n_3", "Start_PB")),
                                listOf(XicNode("n_4", "Motor_Seal"), XioNode("n_5", "Auto_Sel"))
                            )
                        ),
                        GrtNode("n_6", "AO_Pot_1", 35),
                        LesNode("n_7", "AO_Pot_1", 90)
                    ),
                    outputs = listOf(
                        OteNode("o_8", "Motor_Seal"),
                        OtlNode("o_9", "LED_G1"),
                        OtuNode("o_10", "LED_A1")
                    )
                ),
                LadderRung(
                    index = 1,
                    comment = "Timers & counters",
                    inputs = listOf(XicNode("n_11", "Motor_Seal")),
                    outputs = listOf(
                        TonNode("o_12", "Delay_T", 2500L),
                        TofNode("o_13", "Off_T", 1200L),
                        CtuNode("o_14", "Batch_C", 5),
                        ResNode("o_15", "Batch_C")
                    )
                )
            ),
            analogValues = mapOf("AO_Pot_1" to 64),
            inputStates = mapOf("Start_PB" to false, "Stop_NC" to true, "Auto_Sel" to true)
        )

        val json = SandboxSerializer.encode(original)
        val decoded = SandboxSerializer.decode(json)

        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `saving, loading, updating, and deleting circuits persists workspace`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Pump_Permissive", SandboxTagKind.SELECTOR)
        vm.setIoState("Pump_Permissive", true)
        vm.setAnalogValue("AO_Pot_1", 82)
        vm.insertPattern(LadderPatternCatalog.patterns.first { it.id == "pat_start_stop_seal_in" }, replaceWorkspace = false)

        assertTrue(vm.uiState.value.hasUnsavedChanges)

        vm.saveProgram(name = "Pump Station 1", description = "Seal-in + Pot alarm", saveAsNew = true)
        assertEquals(1, vm.uiState.value.savedPrograms.size)
        val savedId = vm.uiState.value.activeSavedProgramId
        assertNotNull(savedId)
        assertFalse(vm.uiState.value.hasUnsavedChanges)

        // Switch away to starter (loadBlankStarter sets isScanning = true, so toggleScanning again)
        vm.loadBlankStarter()
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        assertNull(vm.uiState.value.activeSavedProgramId)
        assertFalse(vm.uiState.value.tags.any { it.name == "Pump_Permissive" })

        // Load saved program back and verify tags, rungs, analog pot, and selector state restored
        vm.loadSavedProgram(savedId!!)
        assertEquals("Pump Station 1", vm.uiState.value.programTitle)
        assertEquals(savedId, vm.uiState.value.activeSavedProgramId)
        assertTrue(vm.uiState.value.tags.any { it.name == "Pump_Permissive" })
        assertEquals(82, vm.uiState.value.analogValues["AO_Pot_1"])
        assertEquals(true, vm.uiState.value.inputStates["Pump_Permissive"])

        // Update existing saved slot
        vm.setAnalogValue("AO_Pot_1", 45)
        assertTrue(vm.uiState.value.hasUnsavedChanges)
        vm.saveProgram(name = "Pump Station 1 Rev B", description = "Updated setpoint", saveAsNew = false)
        assertEquals(1, vm.uiState.value.savedPrograms.size)
        assertEquals("Pump Station 1 Rev B", vm.uiState.value.savedPrograms.first().name)
        assertFalse(vm.uiState.value.hasUnsavedChanges)

        // Delete saved slot
        vm.deleteSavedProgram(savedId)
        assertTrue(vm.uiState.value.savedPrograms.isEmpty())
        assertNull(vm.uiState.value.activeSavedProgramId)
    }

    @Test
    fun `autosave draft restores workspace when a new ViewModel launches`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val firstVm = SandboxViewModel(repo)
        if (firstVm.uiState.value.isScanning) firstVm.toggleScanning()

        firstVm.addTag("Conveyor_Auto", SandboxTagKind.SELECTOR)
        firstVm.setAnalogValue("AO_Pot_2", 77)
        testDispatcher.scheduler.advanceTimeBy(300L)

        val secondVm = SandboxViewModel(repo)
        if (secondVm.uiState.value.isScanning) secondVm.toggleScanning()
        assertTrue(secondVm.uiState.value.tags.any { it.name == "Conveyor_Auto" })
        assertEquals(77, secondVm.uiState.value.analogValues["AO_Pot_2"])
    }

    @Test
    fun `adding duplicate OTE on same tag raises DOUBLE_COIL validation issue`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        assertTrue(vm.uiState.value.validationIssues.isEmpty())

        // Starter Rung 0 already drives LED_G1 via OTE; adding a new rung driving LED_G1 creates a double coil
        vm.addRung("Duplicate coil rung")
        val issueCodes = vm.uiState.value.validationIssues.map { it.code }
        assertTrue(ValidationCode.DOUBLE_COIL in issueCodes)
    }

    @Test
    fun `removing one leg of parallel branch raises DANGLING_BRANCH validation issue`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addParallelBranchToRung(0, "Start_PB", "Aux_Switch")
        val branch = vm.uiState.value.rungs[0].inputs.filterIsInstance<ParallelBranchNode>().first()
        val firstLegNodeId = branch.branches[0].first().id

        vm.removeInputElement(0, firstLegNodeId)
        val issueCodes = vm.uiState.value.validationIssues.map { it.code }
        assertTrue(ValidationCode.DANGLING_BRANCH in issueCodes)
    }

    @Test
    fun `loading Knowledge Bank Start-Stop-Seal template runs cleanly in sandbox`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val startStop = KnowledgeTemplateCatalog.findTemplate("kb_start_stop_seal")!!
        vm.loadKnowledgeTemplate(startStop)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        assertEquals("Start-Stop-Seal", vm.uiState.value.programTitle)
        assertTrue(vm.uiState.value.validationIssues.isEmpty())

        // Press Start_PB then release -> Motor_Run and LED_G1 remain sealed ON
        vm.setIoState("Start_PB", true)
        vm.stepSingleScan()
        vm.setIoState("Start_PB", false)
        vm.stepSingleScan()

        assertTrue(vm.uiState.value.plcSnapshot.boolTags["Motor_Run"] == true)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)

        // Open Stop_NC -> drops seal-in
        vm.setIoState("Stop_NC", false)
        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["Motor_Run"] == true)
    }

    @Test
    fun `watch table tag forcing overrides live scan and clears cleanly`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)

        vm.setTagForce("Start_PB", true)
        vm.stepSingleScan()
        assertEquals(mapOf("Start_PB" to true), vm.uiState.value.forcedTags)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)

        vm.clearAllForces()
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.forcedTags.isEmpty())
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
    }

    @Test
    fun `sandbox supports adding OSR RTO CTD instructions and JSON export import round-trip`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addRung("RTO + CTD + OSR test")
        vm.addInputElement(2, SandboxInputType.OSR, "Pulse_Bit")
        vm.addOutputElement(2, SandboxOutputType.RTO, "Hold_Tmr", presetValue = 1500L)
        vm.addOutputElement(2, SandboxOutputType.CTD, "Down_Cnt", presetValue = 3L)
        vm.setTagForce("Aux_Switch", true)
        vm.stepSingleScan()

        assertTrue(vm.uiState.value.rungs[2].inputs.any { it is OsrNode })
        assertTrue(vm.uiState.value.rungs[2].outputs.any { it is RtoNode })
        assertTrue(vm.uiState.value.rungs[2].outputs.any { it is CtdNode })

        val exportedJson = vm.exportCurrentWorkspaceJson()

        // Reset workspace, then import exported JSON and save to library
        vm.loadBlankStarter()
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        assertEquals(2, vm.uiState.value.rungs.size)
        assertTrue(vm.uiState.value.forcedTags.isEmpty())

        val imported = vm.importProgramJson(exportedJson, saveToLibrary = true)
        assertTrue(imported)
        assertEquals(3, vm.uiState.value.rungs.size)
        assertTrue(vm.uiState.value.rungs[2].inputs.any { it is OsrNode })
        assertTrue(vm.uiState.value.rungs[2].outputs.any { it is RtoNode })
        assertTrue(vm.uiState.value.rungs[2].outputs.any { it is CtdNode })
        assertEquals(mapOf("Aux_Switch" to true), vm.uiState.value.forcedTags)
        assertEquals(1, vm.uiState.value.savedPrograms.size)
    }

    @Test
    fun `serializer decodes legacy v1 payload without forcedTags`() {
        val legacyV1Json = """
            {
              "version": 1,
              "programTitle": "Legacy Line",
              "tags": [{"name": "Start_PB", "kind": "INPUT_NO"}, {"name": "LED_G1", "kind": "LED_GREEN"}],
              "rungs": [{"index": 0, "comment": "Rung 0", "inputs": [{"type": "XIC", "id": "i1", "tag": "Start_PB"}], "outputs": [{"type": "OTE", "id": "o1", "tag": "LED_G1"}]}],
              "analogValues": {"AO_Pot_1": 50},
              "inputStates": {"Start_PB": false}
            }
        """.trimIndent()

        val decoded = SandboxSerializer.decode(legacyV1Json)
        assertNotNull(decoded)
        assertEquals("Legacy Line", decoded?.programTitle)
        assertTrue(decoded?.forcedTags?.isEmpty() == true)
    }

    @Test
    fun `in-place editInputNode updates main contact and branch leg while preserving node ID`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val starterContactId = vm.uiState.value.rungs[0].inputs.first().id
        vm.removeInputElement(0, starterContactId)
        vm.addParallelBranchToRung(0, "Start_PB", "Aux_Switch")
        val branch = vm.uiState.value.rungs[0].inputs.filterIsInstance<ParallelBranchNode>().first()
        val bottomNodeId = branch.branches[1].first().id

        // Flip bottom branch leg from XIC(Aux_Switch) to XIO(Stop_NC) in-place
        vm.editInputNode(
            rungIndex = 0,
            nodeId = bottomNodeId,
            inputType = SandboxInputType.XIO,
            tag = "Stop_NC"
        )

        val updatedBranch = vm.uiState.value.rungs[0].inputs.filterIsInstance<ParallelBranchNode>().first()
        val editedNode = updatedBranch.branches[1].first() as XioNode
        assertEquals(bottomNodeId, editedNode.id)
        assertEquals("Stop_NC", editedNode.tag)

        // When Stop_NC is opened (false), XIO(Stop_NC) conducts and energizes LED_G1
        vm.setIoState("Stop_NC", false)
        vm.stepSingleScan()
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
    }

    @Test
    fun `in-place editOutputNode converts coil tag and clears double coil validation`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // Starter already has Rung 0 (LED_G1) and Rung 1 (LED_A1); new rung is index 2
        vm.addRung("Third rung initially duplicating LED_G1")
        assertTrue(vm.uiState.value.validationIssues.any { it.code == ValidationCode.DOUBLE_COIL })

        val duplicateCoilId = vm.uiState.value.rungs[2].outputs.first().id
        vm.editOutputNode(
            rungIndex = 2,
            outputId = duplicateCoilId,
            outputType = SandboxOutputType.OTL,
            tagName = "LED_G2"
        )

        val updatedOut = vm.uiState.value.rungs[2].outputs.first() as OtlNode
        assertEquals(duplicateCoilId, updatedOut.id)
        assertEquals("LED_G2", updatedOut.tag)
        assertFalse(vm.uiState.value.validationIssues.any { it.code == ValidationCode.DOUBLE_COIL })
    }

    @Test
    fun `step sequencer pattern advances Step_No 0 to 10 to 20 and resets cleanly`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val seqPattern = LadderPatternCatalog.patterns.first { it.id == "pat_step_sequencer" }
        vm.insertPattern(seqPattern, replaceWorkspace = true)
        assertTrue(vm.uiState.value.validationIssues.isEmpty())

        // Initial Step_No == 0
        vm.stepSingleScan()
        assertEquals(0, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)

        // Press Start_PB -> MOV jumps Step_No to 10, LED_G1 energizes
        vm.setIoState("Start_PB", true)
        vm.stepSingleScan()
        vm.setIoState("Start_PB", false)
        vm.stepSingleScan()
        assertEquals(10, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)

        // Enable Aux_Switch -> MOV jumps Step_No to 20, LED_G2 energizes
        vm.setIoState("Aux_Switch", true)
        vm.stepSingleScan()
        assertEquals(20, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)

        // Open Stop_NC -> MOV resets Step_No back to 0
        vm.setIoState("Aux_Switch", false)
        vm.setIoState("Stop_NC", false)
        vm.stepSingleScan()
        assertEquals(0, vm.uiState.value.plcSnapshot.intTags["Step_No"])
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["LED_G2"] == true)
    }

    @Test
    fun `sandbox add and edit EQU, LIM, MOV instructions round-trips through JSON`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addRung("Compare and move rung")
        vm.addInputElement(
            rungIndex = 2,
            inputType = SandboxInputType.EQU,
            tag = "Step_No",
            compareThreshold = 0
        )
        vm.addInputElement(
            rungIndex = 2,
            inputType = SandboxInputType.LIM,
            tag = "AO_Pot_1",
            compareThreshold = 20,
            compareHighLimit = 80
        )
        vm.addOutputElement(
            rungIndex = 2,
            outputType = SandboxOutputType.MOV,
            tagName = "Target_Reg",
            presetValue = 42L,
            movSourceTag = null
        )

        val equNode = vm.uiState.value.rungs[2].inputs.filterIsInstance<EquNode>().first()
        val limNode = vm.uiState.value.rungs[2].inputs.filterIsInstance<LimNode>().first()
        val movNode = vm.uiState.value.rungs[2].outputs.filterIsInstance<MovNode>().first()
        assertEquals(0, equNode.compareValue)
        assertEquals(20, limNode.lowLimit)
        assertEquals(80, limNode.highLimit)
        assertEquals("Target_Reg", movNode.destTag)
        assertEquals(42, movNode.sourceLiteral)
        assertTrue(vm.uiState.value.tags.any { it.name == "Target_Reg" && it.kind == SandboxTagKind.INT_REG })

        // Edit LIM window and MOV source tag in-place
        vm.editInputNode(
            rungIndex = 2,
            nodeId = limNode.id,
            inputType = SandboxInputType.LIM,
            tag = "AO_Pot_1",
            compareThreshold = 10,
            compareHighLimit = 90
        )
        vm.editOutputNode(
            rungIndex = 2,
            outputId = movNode.id,
            outputType = SandboxOutputType.MOV,
            tagName = "Target_Reg",
            presetValue = 0L,
            movSourceTag = "AO_Pot_1"
        )

        vm.setIoState("Start_PB", true)
        vm.setAnalogValue("AO_Pot_1", 55)
        vm.stepSingleScan()
        assertEquals(55, vm.uiState.value.plcSnapshot.intTags["Target_Reg"])

        val json = vm.exportCurrentWorkspaceJson()
        vm.loadBlankStarter()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        assertTrue(vm.importProgramJson(json, saveToLibrary = false))
        val importedLim = vm.uiState.value.rungs[2].inputs.filterIsInstance<LimNode>().first()
        val importedMov = vm.uiState.value.rungs[2].outputs.filterIsInstance<MovNode>().first()
        assertEquals(10, importedLim.lowLimit)
        assertEquals(90, importedLim.highLimit)
        assertEquals("AO_Pot_1", importedMov.sourceTag)
        assertEquals("Target_Reg", importedMov.destTag)
    }

    @Test
    fun `invalid or empty JSON import is rejected without wiping workspace`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val beforeTitle = vm.uiState.value.programTitle
        val beforeRungCount = vm.uiState.value.rungs.size

        assertFalse(vm.importProgramJson("{not-json", saveToLibrary = true))
        assertFalse(vm.importProgramJson("""{"version":3,"programTitle":"Empty","tags":[],"rungs":[],"analogValues":{},"inputStates":{}}""", saveToLibrary = true))

        assertEquals(beforeTitle, vm.uiState.value.programTitle)
        assertEquals(beforeRungCount, vm.uiState.value.rungs.size)
        assertTrue(vm.uiState.value.savedPrograms.isEmpty())
        assertTrue(vm.uiState.value.statusMessage.orEmpty().contains("Import failed", ignoreCase = true))
    }

    @Test
    fun `exportSavedProgramJson returns library payload that re-imports cleanly`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Export_Sel", SandboxTagKind.SELECTOR)
        vm.setAnalogValue("AO_Pot_1", 33)
        vm.saveProgram(name = "Export Slot", description = "library export", saveAsNew = true)
        val savedId = vm.uiState.value.activeSavedProgramId
        assertNotNull(savedId)

        val exported = vm.exportSavedProgramJson(savedId!!)
        assertNotNull(exported)
        assertEquals("Export Slot", exported!!.first)

        vm.loadBlankStarter()
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        assertTrue(vm.importProgramJson(exported.second, saveToLibrary = false))
        assertTrue(vm.uiState.value.tags.any { it.name == "Export_Sel" })
        assertEquals(33, vm.uiState.value.analogValues["AO_Pot_1"])
    }

    @Test
    fun `unsaved edit reopens from the draft and leaves the library copy unchanged`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val first = SandboxViewModel(repo)
        if (first.uiState.value.isScanning) first.toggleScanning()

        first.addTag("Line_Select", SandboxTagKind.SELECTOR)
        first.setAnalogValue("AO_Pot_1", 18)
        first.saveProgram(name = "Line 2", description = "before edit", saveAsNew = true)
        val savedId = first.uiState.value.activeSavedProgramId
        assertNotNull(savedId)

        first.updateRungComment(0, "Edited after save")
        first.setAnalogValue("AO_Pot_1", 73)
        first.addTag("Edited_Gate", SandboxTagKind.INPUT_NO)
        testDispatcher.scheduler.advanceTimeBy(300L)

        val library = repo.loadProgram(savedId!!)
        assertEquals(18, library?.workspace?.analogValues?.get("AO_Pot_1"))
        assertFalse(library?.workspace?.tags?.any { it.name == "Edited_Gate" } == true)
        assertEquals("before edit", library?.summary?.description)

        val reopened = SandboxViewModel(repo)
        if (reopened.uiState.value.isScanning) reopened.toggleScanning()
        assertEquals(savedId, reopened.uiState.value.activeSavedProgramId)
        assertTrue(reopened.uiState.value.hasUnsavedChanges)
        assertEquals(73, reopened.uiState.value.analogValues["AO_Pot_1"])
        assertEquals("Edited after save", reopened.uiState.value.rungs[0].comment)
        assertTrue(reopened.uiState.value.tags.any { it.name == "Edited_Gate" })

        reopened.loadSavedProgram(savedId)
        assertEquals(18, reopened.uiState.value.analogValues["AO_Pot_1"])
        assertFalse(reopened.uiState.value.hasUnsavedChanges)
        assertFalse(reopened.uiState.value.tags.any { it.name == "Edited_Gate" })
        assertEquals("Line 2", reopened.uiState.value.programTitle)
    }

    @Test
    fun `saving an edit then reopening restores the updated program`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val first = SandboxViewModel(repo)
        if (first.uiState.value.isScanning) first.toggleScanning()

        first.setAnalogValue("AO_Pot_1", 18)
        first.saveProgram(name = "Line 2", description = "before edit", saveAsNew = true)
        val savedId = first.uiState.value.activeSavedProgramId
        assertNotNull(savedId)

        first.updateRungComment(0, "Edited after save")
        first.setAnalogValue("AO_Pot_1", 73)
        first.addTag("Edited_Gate", SandboxTagKind.INPUT_NO)
        first.saveProgram(name = "Line 2 Rev B", description = "after edit", saveAsNew = false)
        testDispatcher.scheduler.advanceTimeBy(300L)

        val reopened = SandboxViewModel(repo)
        if (reopened.uiState.value.isScanning) reopened.toggleScanning()
        assertEquals(savedId, reopened.uiState.value.activeSavedProgramId)
        assertEquals("Line 2 Rev B", reopened.uiState.value.programTitle)
        assertEquals("after edit", reopened.uiState.value.activeSavedDescription)
        assertFalse(reopened.uiState.value.hasUnsavedChanges)
        assertEquals(73, reopened.uiState.value.analogValues["AO_Pot_1"])
        assertEquals("Edited after save", reopened.uiState.value.rungs[0].comment)
        assertTrue(reopened.uiState.value.tags.any { it.name == "Edited_Gate" })
        assertEquals(1, reopened.uiState.value.savedPrograms.size)

        val library = repo.loadProgram(savedId!!)
        assertEquals("Line 2 Rev B", library?.summary?.name)
        assertEquals(73, library?.workspace?.analogValues?.get("AO_Pot_1"))
        assertEquals("Edited after save", library?.workspace?.rungs?.first()?.comment)
        assertTrue(library?.workspace?.tags?.any { it.name == "Edited_Gate" } == true)
    }

    @Test
    fun `truncated or partial import does not replace the workspace or library`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Keep_Me", SandboxTagKind.SELECTOR)
        vm.setAnalogValue("AO_Pot_1", 44)
        vm.saveProgram(name = "Keep", description = "safe", saveAsNew = true)
        val savedId = vm.uiState.value.activeSavedProgramId
        assertNotNull(savedId)
        val title = vm.uiState.value.programTitle
        val rungCount = vm.uiState.value.rungs.size

        val rejected = listOf(
            """{"programTitle":"Cut","tags":[""",
            """{"programTitle":"Tags only","tags":[{"name":"Start_PB","kind":"INPUT_NO"}]}""",
            """{"programTitle":"Unknown nodes","tags":[{"name":"Start_PB","kind":"INPUT_NO"}],"rungs":[{"index":0,"comment":"x","inputs":[{"type":"NOT_A_REAL_NODE","id":"z"}],"outputs":[]}],"analogValues":{},"inputStates":{}}"""
        )
        rejected.forEach { payload ->
            assertFalse(vm.importProgramJson(payload, saveToLibrary = true))
        }

        assertEquals(title, vm.uiState.value.programTitle)
        assertEquals(rungCount, vm.uiState.value.rungs.size)
        assertEquals(44, vm.uiState.value.analogValues["AO_Pot_1"])
        assertTrue(vm.uiState.value.tags.any { it.name == "Keep_Me" })
        assertEquals(1, vm.uiState.value.savedPrograms.size)
        assertEquals(savedId, repo.loadProgram(savedId!!)?.summary?.id)
        assertTrue(vm.uiState.value.statusMessage.orEmpty().contains("Import failed", ignoreCase = true))

        val partialButUsable = """
            {
              "version": 1,
              "programTitle": "Partial Ok",
              "tags": [
                {"name": "Start_PB", "kind": "INPUT_NO"},
                {"name": "LED_G1", "kind": "LED_GREEN"}
              ],
              "rungs": [{
                "index": 0,
                "comment": "kept",
                "inputs": [{"type": "XIC", "id": "i1", "tag": "Start_PB"}],
                "outputs": [{"type": "OTE", "id": "o1", "tag": "LED_G1"}]
              }],
              "analogValues": {"AO_Pot_1": 12},
              "inputStates": {"Start_PB": true}
            }
        """.trimIndent()
        assertTrue(vm.importProgramJson(partialButUsable, saveToLibrary = true))
        assertEquals("Partial Ok", vm.uiState.value.programTitle)
        assertEquals("kept", vm.uiState.value.rungs[0].comment)
        assertTrue(vm.uiState.value.rungs[0].inputs.any { it is XicNode })
        assertEquals(true, vm.uiState.value.inputStates["Start_PB"])
        assertEquals(2, vm.uiState.value.savedPrograms.size)
        assertEquals("Keep", repo.loadProgram(savedId)?.summary?.name)
    }

    @Test
    fun `loading a corrupt library row does not replace the open workspace`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Keep_Me", SandboxTagKind.SELECTOR)
        vm.setAnalogValue("AO_Pot_1", 44)
        vm.saveProgram(name = "Keep", description = "safe", saveAsNew = true)
        val goodId = vm.uiState.value.activeSavedProgramId
        assertNotNull(goodId)
        val corruptId = repo.insertUndecodable("Broken import")

        vm.loadSavedProgram(corruptId)
        assertEquals("Keep", vm.uiState.value.programTitle)
        assertEquals(44, vm.uiState.value.analogValues["AO_Pot_1"])
        assertTrue(vm.uiState.value.tags.any { it.name == "Keep_Me" })
        assertTrue(vm.uiState.value.statusMessage.orEmpty().contains("Could not load"))
        assertNotNull(repo.loadProgram(goodId!!))

        vm.loadSavedProgram(goodId)
        assertEquals("Keep", vm.uiState.value.programTitle)
        assertTrue(vm.uiState.value.tags.any { it.name == "Keep_Me" })
    }

    @Test
    fun `moveRung, duplicateRung with fresh IDs, and updateRungComment maintain consistent state`() {
        val vm = SandboxViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val initialFirstOut = (vm.uiState.value.rungs[0].outputs.first() as OteNode).tag
        assertEquals("LED_G1", initialFirstOut)

        // Move rung 0 down to index 1
        vm.moveRung(0, 1)
        assertEquals(1, vm.uiState.value.selectedRungIndex)
        assertEquals(0, vm.uiState.value.rungs[0].index)
        assertEquals(1, vm.uiState.value.rungs[1].index)
        assertEquals("LED_A1", (vm.uiState.value.rungs[0].outputs.first() as OteNode).tag)
        assertEquals("LED_G1", (vm.uiState.value.rungs[1].outputs.first() as OteNode).tag)

        // Update rung 0 comment
        vm.updateRungComment(0, "High pot warning")
        assertEquals("High pot warning", vm.uiState.value.rungs[0].comment)

        // Duplicate rung 0 and verify IDs are distinct
        val origInputId = vm.uiState.value.rungs[0].inputs.first().id
        val origOutputId = vm.uiState.value.rungs[0].outputs.first().id
        vm.duplicateRung(0)
        assertEquals(3, vm.uiState.value.rungs.size)
        assertEquals(1, vm.uiState.value.selectedRungIndex)
        assertEquals("High pot warning (Copy)", vm.uiState.value.rungs[1].comment)
        assertTrue(vm.uiState.value.rungs[1].inputs.first().id != origInputId)
        assertTrue(vm.uiState.value.rungs[1].outputs.first().id != origOutputId)
    }
}

internal class FakeSandboxProgramRepository : SandboxProgramRepository {
    private val programs = MutableStateFlow<List<StoredEntry>>(emptyList())
    private val _savedPrograms = MutableStateFlow<List<SavedProgramSummary>>(emptyList())
    private var nextId = 1L
    private var draft: LoadedSandboxDraft? = null

    override val savedPrograms: Flow<List<SavedProgramSummary>> = _savedPrograms

    private data class StoredEntry(
        val summary: SavedProgramSummary,
        val json: String
    )

    private fun publish() {
        _savedPrograms.value = programs.value
            .sortedByDescending { it.summary.updatedAtMillis }
            .map { it.summary }
    }

    override suspend fun saveNewProgram(
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long
    ): Long {
        val id = nextId++
        val summary = SavedProgramSummary(
            id = id,
            name = name,
            description = description,
            rungCount = workspace.rungs.size,
            tagCount = workspace.tags.size,
            updatedAtMillis = nowMillis
        )
        programs.value = programs.value + StoredEntry(summary, SandboxSerializer.encode(workspace))
        publish()
        return id
    }

    override suspend fun updateProgram(
        id: Long,
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long
    ) {
        val summary = SavedProgramSummary(
            id = id,
            name = name,
            description = description,
            rungCount = workspace.rungs.size,
            tagCount = workspace.tags.size,
            updatedAtMillis = nowMillis
        )
        programs.value = programs.value.map {
            if (it.summary.id == id) StoredEntry(summary, SandboxSerializer.encode(workspace)) else it
        }
        publish()
    }

    override suspend fun loadProgram(id: Long): LoadedSavedProgram? {
        val entry = programs.value.firstOrNull { it.summary.id == id } ?: return null
        val workspace = SandboxSerializer.decode(entry.json) ?: return null
        return LoadedSavedProgram(entry.summary, workspace.copy(programTitle = entry.summary.name))
    }

    fun insertUndecodable(name: String): Long {
        val id = nextId++
        val summary = SavedProgramSummary(
            id = id,
            name = name,
            description = "bad json",
            rungCount = 0,
            tagCount = 0,
            updatedAtMillis = 1L
        )
        programs.value = programs.value + StoredEntry(summary, "{not-json")
        publish()
        return id
    }

    override suspend fun deleteProgram(id: Long) {
        programs.value = programs.value.filterNot { it.summary.id == id }
        publish()
    }

    override suspend fun saveDraft(
        workspace: SandboxWorkspaceSnapshot,
        activeSavedProgramId: Long?,
        hasUnsavedChanges: Boolean,
        nowMillis: Long
    ) {
        val encoded = SandboxSerializer.encode(workspace)
        val decoded = SandboxSerializer.decode(encoded) ?: return
        draft = LoadedSandboxDraft(activeSavedProgramId, hasUnsavedChanges, decoded)
    }

    override suspend fun loadDraft(): LoadedSandboxDraft? = draft
}
