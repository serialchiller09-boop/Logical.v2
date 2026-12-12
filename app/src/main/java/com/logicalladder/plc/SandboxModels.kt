package com.logicalladder.plc

import com.logicalladder.ui.viewmodel.SandboxTagDef

data class SandboxWorkspaceSnapshot(
    val programTitle: String,
    val tags: List<SandboxTagDef>,
    val rungs: List<LadderRung>,
    val analogValues: Map<String, Int>,
    val inputStates: Map<String, Boolean>,
    val forcedTags: Map<String, Boolean> = emptyMap(),
    val intValues: Map<String, Int> = emptyMap(),
    val subroutines: List<PlcRoutine> = emptyList(),
    val activeRoutineId: String = LadderProgram.MAIN_ROUTINE_ID,
    val processModel: ProcessPlantModel = ProcessPlantModel.NONE
)

/**
 * Controlled parser outcome so bad/damaged program data never surfaces as an uncaught crash.
 */
sealed class SandboxDecodeResult {
    data class Success(val snapshot: SandboxWorkspaceSnapshot) : SandboxDecodeResult()
    data class Failure(val reason: SandboxDecodeFailure) : SandboxDecodeResult()
}

enum class SandboxDecodeFailure(val userMessage: String) {
    EMPTY("Import failed: empty file"),
    TRUNCATED("Import failed: truncated JSON"),
    DAMAGED("Import failed: damaged JSON"),
    TOO_LARGE("Import failed: file is too large"),
    INVALID_STRUCTURE("Import failed: not a PLC circuit"),
    NO_CIRCUIT("Import failed: no usable tags or rungs")
}
