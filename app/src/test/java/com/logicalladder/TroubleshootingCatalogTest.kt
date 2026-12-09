package com.logicalladder

import com.logicalladder.data.curriculum.TroubleshootingCatalog
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.viewmodel.RepairOutputType
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TroubleshootingCatalogTest {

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
    fun `every faulty starter program fails verification before repair`() {
        assertEquals(12, TroubleshootingCatalog.challenges.size)

        TroubleshootingCatalog.challenges.forEach { challenge ->
            val result = challenge.verifyProgram?.invoke(challenge.faultyProgram, challenge.ioControls)
                ?: challenge.verifyFix(challenge.faultyProgram.rungs, challenge.ioControls)
            assertFalse(
                "Faulty starter for ${challenge.id} unexpectedly passed verification",
                result.passed
            )
        }
    }

    @Test
    fun `program-backed challenges expose verifyProgram and verifyFix without forced unwrap`() {
        val programBackedIds = listOf("tr_tank_pid_interlock", "tr_cnc_subroutine_call")

        programBackedIds.forEach { id ->
            val challenge = requireNotNull(TroubleshootingCatalog.findChallenge(id)) {
                "Expected catalog challenge $id"
            }
            val verifyProgram = requireNotNull(challenge.verifyProgram) {
                "$id should provide verifyProgram instead of relying on forced unwrap"
            }

            val viaProgram = verifyProgram(challenge.faultyProgram, challenge.ioControls)
            val viaFix = challenge.verifyFix(challenge.faultyProgram.rungs, challenge.ioControls)

            assertFalse("$id verifyProgram should fail on faulty starter", viaProgram.passed)
            assertFalse("$id verifyFix should fail on faulty starter", viaFix.passed)
            assertEquals(
                "$id verifyFix should match verifyProgram checks",
                viaProgram.checks.map { it.label to it.passed },
                viaFix.checks.map { it.label to it.passed }
            )
            assertTrue(viaFix.summary.isNotBlank())
        }
    }

    @Test
    fun `repairing all 12 fault challenges via TroubleshootingViewModel passes verification`() {
        val vm = TroubleshootingViewModel()
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        // 1. tr_double_coil: combine Auto_Run || Override_Sw on Rung 0 and delete Rung 1
        vm.loadChallenge("tr_double_coil")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.addParallelBranchToRung(0, "Auto_Run", "Override_Sw", replaceExistingInputs = true)
        vm.deleteRung(1)
        assertTrue(vm.verifyCurrentFix().passed)

        // 2. tr_inverted_nc_stop: flip XIO(Stop_NC) to XIC(Stop_NC)
        vm.loadChallenge("tr_inverted_nc_stop")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val invertedStopId = vm.uiState.value.rungs[0].inputs.filterIsInstance<XioNode>().first().id
        vm.toggleContactPolarity(0, invertedStopId)
        assertTrue(vm.verifyCurrentFix().passed)

        // 3. tr_broken_seal_in: retarget Aux_Sensor branch contact to Conveyor_Run
        vm.loadChallenge("tr_broken_seal_in")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.updateInputTag(0, "tr_bs_2", "Conveyor_Run")
        assertTrue(vm.verifyCurrentFix().passed)

        // 4. tr_contradictory_interlock: remove erroneous XIO(Guard_Closed)
        vm.loadChallenge("tr_contradictory_interlock")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val conflictXioId = vm.uiState.value.rungs[0].inputs.filterIsInstance<XioNode>().first().id
        vm.removeInputNode(0, conflictXioId)
        assertTrue(vm.verifyCurrentFix().passed)

        // 5. tr_missing_rto_reset: convert Rung 2 OTE(Lamp_Test) to RES(Runtime_Tmr)
        vm.loadChallenge("tr_missing_rto_reset")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val placeholderOutId = vm.uiState.value.rungs[2].outputs.first().id
        vm.changeOutputType(2, placeholderOutId, RepairOutputType.RES)
        vm.updateOutputTag(2, placeholderOutId, "Runtime_Tmr")
        assertTrue(vm.verifyCurrentFix().passed)

        // 6. tr_non_retentive_timer: swap Rung 0 TON to RTO
        vm.loadChallenge("tr_non_retentive_timer")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val tonOutId = vm.uiState.value.rungs[0].outputs.first().id
        vm.changeOutputType(0, tonOutId, RepairOutputType.RTO)
        assertTrue(vm.verifyCurrentFix().passed)

        // 7. tr_stuck_step_sequencer: update Rung 1 MOV source literal from 0 to 20
        vm.loadChallenge("tr_stuck_step_sequencer")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val movId = vm.uiState.value.rungs[1].outputs.filterIsInstance<MovNode>().first().id
        vm.updateMovParams(1, movId, null, 20)
        assertTrue(vm.verifyCurrentFix().passed)

        // 8. tr_inverted_lim_alarm: change Rung 0 LIM(30..70) to wrap-around LIM(71..29) and test AO_Pot_1 slider
        vm.loadChallenge("tr_inverted_lim_alarm")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.setAnalogValue("AO_Pot_1", 50)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["Pressure_Alarm"] == true)
        val limId = vm.uiState.value.rungs[0].inputs.filterIsInstance<LimNode>().first().id
        vm.updateCompareParams(0, limId, 71, 29)
        vm.stepSingleScan()
        assertFalse(vm.uiState.value.plcSnapshot.boolTags["Pressure_Alarm"] == true)
        vm.setAnalogValue("AO_Pot_1", 80)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["Pressure_Alarm"] == true)
        assertTrue(vm.verifyCurrentFix().passed)

        // 9. tr_math_scaling_bug: switch Rung 0 MathNode from SUB to MUL(AO_Pot_1 * 2 -> Scaled_PSI)
        vm.loadChallenge("tr_math_scaling_bug")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        val mathNode = vm.uiState.value.rungs[0].outputs.filterIsInstance<MathNode>().first()
        vm.updateMathParams(
            rungIndex = 0,
            outputId = mathNode.id,
            op = MathOp.MUL,
            sourceATag = "AO_Pot_1",
            sourceALiteral = 0,
            sourceBTag = null,
            sourceBLiteral = 2
        )
        vm.stepSingleScan()
        assertEquals(150, vm.uiState.value.plcSnapshot.intTags["Scaled_PSI"])
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["High_PSI_Lamp"] == true)
        assertTrue(vm.uiState.value.plcSnapshot.boolTags["Relief_Valve"] == true)
        assertTrue(vm.verifyCurrentFix().passed)

        // 10. tr_tank_pid_interlock: flip Rung 0 Stop_NC to XIC and raise Rung 2 Hi_Level GRT to 80
        vm.loadChallenge("tr_tank_pid_interlock")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.toggleContactPolarity(0, "tr_pid_2")
        vm.updateCompareParams(2, "tr_pid_grt", 80)
        assertTrue(vm.verifyCurrentFix().passed)

        // 11. tr_cnc_subroutine_call: retarget Rung 0 JSR to ToolChange and flip Rung 1 Tool_Ready to XIC
        vm.loadChallenge("tr_cnc_subroutine_call")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.updateOutputTag(0, "tr_cnc_jsr", "ToolChange")
        vm.toggleContactPolarity(1, "tr_cnc_4")
        assertTrue(vm.verifyCurrentFix().passed)

        // 12. tr_bsl_reject_pulse: drive Rung 1 BSL with Shift_Pulse and flip Rung 2 Reject_SR.3 to XIC
        vm.loadChallenge("tr_bsl_reject_pulse")
        if (vm.uiState.value.isScanning) vm.toggleScanning()
        vm.updateInputTag(1, "tr_bsl_2", "Shift_Pulse")
        vm.toggleContactPolarity(2, "tr_bsl_3")
        assertTrue(vm.verifyCurrentFix().passed)

        assertEquals(12, vm.uiState.value.solvedChallengeIds.size)
    }
}
