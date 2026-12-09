package com.logicalladder.data.curriculum

import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.plc.ValidationSeverity

internal fun verifyTankPidInterlock(
    program: LadderProgram,
    controls: List<IoControlSpec>
): TroubleshootingVerificationResult {
    val noErrors = LadderLogicValidator.validateProgram(program)
        .none { it.severity == ValidationSeverity.ERROR }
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
            detail = if (noFalseAlarmAt60) {
                "Alarm quiet at PV=${midSnap.intTags["Tank_Level_PV"]}%"
            } else {
                "False Hi_Level_Alarm triggered too low"
            }
        ),
        VerificationCheckItem(
            label = "Opening Stop_NC drops Pump_Permit immediately",
            passed = dropsOnEstop,
            detail = if (dropsOnEstop) "Safe E-Stop drop verified" else "Pump_Permit remained ON when Stop_NC opened"
        )
    )
    return buildResult(checks)
}

internal fun verifyCncSubroutineCall(
    program: LadderProgram,
    controls: List<IoControlSpec>
): TroubleshootingVerificationResult {
    val noErrors = LadderLogicValidator.validateProgram(program)
        .none { it.severity == ValidationSeverity.ERROR }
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
            detail = if (calledSub && readyOn) {
                "ToolChange active, Tool_Ready=1"
            } else {
                "Executed routines: ${runSnap.executedRoutineIds}"
            }
        ),
        VerificationCheckItem(
            label = "Spindle_Run energizes when Tool_Ready=1",
            passed = spindleOn,
            detail = if (spindleOn) "Spindle_Run=1 with Tool_Ready=1" else "Spindle_Run stayed OFF"
        ),
        VerificationCheckItem(
            label = "Opening Guard_Closed stops Spindle_Run safely",
            passed = spindleStopsOnGuard,
            detail = if (spindleStopsOnGuard) {
                "Guard interlock stopped spindle"
            } else {
                "Spindle remained ON without guard"
            }
        )
    )
    return buildResult(checks)
}

internal fun buildResult(checks: List<VerificationCheckItem>): TroubleshootingVerificationResult {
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
