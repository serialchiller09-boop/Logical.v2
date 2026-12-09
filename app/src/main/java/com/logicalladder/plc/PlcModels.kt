package com.logicalladder.plc

sealed interface LadderNode {
    val id: String
}

sealed interface InputInstruction : LadderNode {
    val tag: String
}

data class XicNode(
    override val id: String,
    override val tag: String,
    val label: String = tag
) : InputInstruction

data class XioNode(
    override val id: String,
    override val tag: String,
    val label: String = tag
) : InputInstruction

data class GrtNode(
    override val id: String,
    override val tag: String,
    val threshold: Int
) : InputInstruction

data class LesNode(
    override val id: String,
    override val tag: String,
    val threshold: Int
) : InputInstruction

data class EquNode(
    override val id: String,
    override val tag: String,
    val compareValue: Int
) : InputInstruction

data class LimNode(
    override val id: String,
    override val tag: String,
    val lowLimit: Int,
    val highLimit: Int
) : InputInstruction

data class OsrNode(
    override val id: String,
    val storageTag: String,
    val outputBitTag: String
) : InputInstruction {
    override val tag: String get() = outputBitTag
}

/**
 * OSF (One-Shot Falling): fires outputBitTag HIGH for 1 scan when rung continuity
 * transitions from TRUE (1) -> FALSE (0).
 */
data class OsfNode(
    override val id: String,
    val storageTag: String,
    val outputBitTag: String
) : InputInstruction {
    override val tag: String get() = outputBitTag
}

/**
 * ONS (One-Shot Rising Storage Bit): inline Allen-Bradley style single-tag rising-edge contact.
 */
data class OnsNode(
    override val id: String,
    override val tag: String
) : InputInstruction

data class ParallelBranchNode(
    override val id: String,
    val branches: List<List<LadderNode>>
) : LadderNode

sealed interface OutputInstruction : LadderNode {
    val tag: String
}

data class OteNode(
    override val id: String,
    override val tag: String
) : OutputInstruction

data class OtlNode(
    override val id: String,
    override val tag: String
) : OutputInstruction

data class OtuNode(
    override val id: String,
    override val tag: String
) : OutputInstruction

data class TonNode(
    override val id: String,
    override val tag: String,
    val presetMs: Long
) : OutputInstruction

data class TofNode(
    override val id: String,
    override val tag: String,
    val presetMs: Long
) : OutputInstruction

data class RtoNode(
    override val id: String,
    override val tag: String,
    val presetMs: Long
) : OutputInstruction

data class CtuNode(
    override val id: String,
    override val tag: String,
    val presetCount: Int
) : OutputInstruction

data class CtdNode(
    override val id: String,
    override val tag: String,
    val presetCount: Int
) : OutputInstruction

data class ResNode(
    override val id: String,
    override val tag: String
) : OutputInstruction

data class MovNode(
    override val id: String,
    val sourceTag: String?,
    val sourceLiteral: Int,
    val destTag: String
) : OutputInstruction {
    override val tag: String get() = destTag
}

enum class MathOp(val mnemonic: String, val symbol: String) {
    ADD("ADD", "+"),
    SUB("SUB", "-"),
    MUL("MUL", "×"),
    DIV("DIV", "÷")
}

data class MathNode(
    override val id: String,
    val op: MathOp,
    val sourceATag: String?,
    val sourceALiteral: Int,
    val sourceBTag: String?,
    val sourceBLiteral: Int,
    val destTag: String
) : OutputInstruction {
    override val tag: String get() = destTag
}

/**
 * JSR (Jump to Subroutine): executes target routine when rung-in continuity is true.
 */
data class JsrNode(
    override val id: String,
    val targetRoutineId: String,
    val targetRoutineName: String = targetRoutineId
) : OutputInstruction {
    override val tag: String get() = targetRoutineId
}

/**
 * SBR (Subroutine header marker): identifies entry of a subroutine.
 */
data class SbrNode(
    override val id: String,
    val routineName: String = "SBR"
) : OutputInstruction {
    override val tag: String get() = routineName
}

/**
 * LBL (Jump target label): marks a target rung within the active routine.
 */
data class LblNode(
    override val id: String,
    val labelName: String
) : OutputInstruction {
    override val tag: String get() = labelName
}

/**
 * JMP (Jump to Label): skips to the matching LBL rung within the active routine when true.
 */
data class JmpNode(
    override val id: String,
    val targetLabel: String
) : OutputInstruction {
    override val tag: String get() = targetLabel
}

/**
 * BSL (Bit Shift Left): shifts bits in arrayTag left by 1 on each rising edge,
 * loading bitTag into bit 0 and capturing the shifted-out MSB in arrayTag.UL.
 */
data class BslNode(
    override val id: String,
    val arrayTag: String,
    val bitTag: String,
    val length: Int = 8
) : OutputInstruction {
    override val tag: String get() = arrayTag
}

/**
 * SQO (Sequencer Output): steps through a table of bit-masked integer words on each rising edge
 * and writes (steps[pos] AND mask) to destTag.
 */
data class SqoNode(
    override val id: String,
    val sequencerTag: String,
    val destTag: String,
    val mask: Int = 0xFF,
    val steps: List<Int> = listOf(1, 2, 4, 8)
) : OutputInstruction {
    override val tag: String get() = sequencerTag
}

/**
 * FFL (FIFO Load): enqueues sourceTag integer value into fifoTag on rising edge.
 */
data class FflNode(
    override val id: String,
    val fifoTag: String,
    val sourceTag: String,
    val capacity: Int = 8
) : OutputInstruction {
    override val tag: String get() = fifoTag
}

/**
 * FFU (FIFO Unload): dequeues oldest integer from fifoTag into destTag on rising edge.
 */
data class FfuNode(
    override val id: String,
    val fifoTag: String,
    val destTag: String,
    val capacity: Int = 8
) : OutputInstruction {
    override val tag: String get() = fifoTag
}

/**
 * PID (Proportional-Integral-Derivative closed-loop controller):
 * computes 0..100% CV output from PV and SP with anti-windup integral clamping.
 */
data class PidNode(
    override val id: String,
    val loopTag: String,
    val pvTag: String,
    val spTag: String,
    val cvTag: String,
    val kp: Float = 1.6f,
    val ki: Float = 0.35f,
    val kd: Float = 0.15f
) : OutputInstruction {
    override val tag: String get() = loopTag
}

enum class RoutineKind {
    MAIN,
    SUBROUTINE
}

data class PlcRoutine(
    val id: String,
    val name: String,
    val kind: RoutineKind = RoutineKind.SUBROUTINE,
    val rungs: List<LadderRung> = emptyList()
)

enum class ProcessPlantModel {
    NONE,
    TANK_FILL,
    CNC_AXIS
}

data class LadderRung(
    val index: Int,
    val comment: String,
    val inputs: List<LadderNode>,
    val outputs: List<OutputInstruction>
)

data class LadderProgram(
    val title: String,
    val rungs: List<LadderRung>,
    val initialBoolTags: Map<String, Boolean> = emptyMap(),
    val initialTimers: Map<String, Long> = emptyMap(),
    val initialCounters: Map<String, Int> = emptyMap(),
    val initialAnalogTags: Map<String, Int> = emptyMap(),
    val initialIntTags: Map<String, Int> = emptyMap(),
    val subroutines: List<PlcRoutine> = emptyList(),
    val processModel: ProcessPlantModel = ProcessPlantModel.NONE
) {
    fun allRoutines(): List<PlcRoutine> =
        listOf(PlcRoutine(id = MAIN_ROUTINE_ID, name = "MainRoutine", kind = RoutineKind.MAIN, rungs = rungs)) + subroutines

    companion object {
        const val MAIN_ROUTINE_ID = "main"
    }
}

enum class IoControlType {
    MOMENTARY_NO,
    SELECTOR_SWITCH,
    MOMENTARY_NC
}

data class IoControlSpec(
    val tag: String,
    val label: String,
    val controlType: IoControlType,
    val initialState: Boolean = controlType == IoControlType.MOMENTARY_NC,
    val description: String = ""
)

data class TimerData(
    val presetMs: Long,
    val accMs: Long = 0L,
    val en: Boolean = false,
    val tt: Boolean = false,
    val dn: Boolean = false,
    val isRetentive: Boolean = false
)

data class CounterData(
    val preset: Int,
    val acc: Int = 0,
    val cu: Boolean = false,
    val cd: Boolean = false,
    val dn: Boolean = false,
    val prevRungIn: Boolean = false,
    val prevCountDownIn: Boolean = false
)

data class ShiftRegisterData(
    val bits: List<Boolean> = List(8) { false },
    val length: Int = 8,
    val unloadedBit: Boolean = false,
    val prevRungIn: Boolean = false
)

data class SequencerData(
    val length: Int = 4,
    val pos: Int = 0,
    val mask: Int = 0xFF,
    val steps: List<Int> = listOf(1, 2, 4, 8),
    val currentWord: Int = 0,
    val dn: Boolean = false,
    val prevRungIn: Boolean = false
)

data class FifoData(
    val capacity: Int = 8,
    val items: List<Int> = emptyList(),
    val lastUnloaded: Int = 0,
    val em: Boolean = true,
    val dn: Boolean = false,
    val prevLoadIn: Boolean = false,
    val prevUnloadIn: Boolean = false
)

data class PidData(
    val pv: Float = 0f,
    val sp: Float = 50f,
    val cv: Float = 0f,
    val error: Float = 0f,
    val integral: Float = 0f,
    val derivative: Float = 0f,
    val kp: Float = 1.6f,
    val ki: Float = 0.35f,
    val kd: Float = 0.15f
)

data class PlcWatchdogFault(
    val code: String,
    val message: String,
    val routineId: String,
    val rungIndex: Int
)

enum class IoPinDirection {
    INPUT,
    OUTPUT
}

data class IoPinStatus(
    val address: String,
    val tag: String,
    val direction: IoPinDirection,
    val isHigh: Boolean,
    val drivenBy: String? = null,
    val isForced: Boolean = false
)

data class RungScanMetric(
    val rungIndex: Int,
    val durationNanos: Long,
    val instructionCount: Int,
    val isEnergized: Boolean
)

data class PlcScanDiagnostics(
    val inputScanNanos: Long = 0L,
    val logicScanNanos: Long = 0L,
    val outputScanNanos: Long = 0L,
    val totalScanNanos: Long = 0L,
    val peakTotalScanNanos: Long = 0L,
    val scanPeriodMs: Long = 50L,
    val rungMetrics: Map<Int, RungScanMetric> = emptyMap()
)

data class PlcSnapshot(
    val boolTags: Map<String, Boolean> = emptyMap(),
    val timers: Map<String, TimerData> = emptyMap(),
    val counters: Map<String, CounterData> = emptyMap(),
    val analogTags: Map<String, Int> = emptyMap(),
    val intTags: Map<String, Int> = emptyMap(),
    val ioPins: Map<String, IoPinStatus> = emptyMap(),
    val forcedBoolTags: Map<String, Boolean> = emptyMap(),
    val trueInstructionIds: Set<String> = emptySet(),
    val energizedNodeIds: Set<String> = emptySet(),
    val energizedRungIndices: Set<Int> = emptySet(),
    val scanCount: Long = 0L,
    val diagnostics: PlcScanDiagnostics = PlcScanDiagnostics(),
    val shiftRegisters: Map<String, ShiftRegisterData> = emptyMap(),
    val sequencers: Map<String, SequencerData> = emptyMap(),
    val fifos: Map<String, FifoData> = emptyMap(),
    val pidLoops: Map<String, PidData> = emptyMap(),
    val watchdogFault: PlcWatchdogFault? = null,
    val executedRoutineIds: Set<String> = setOf(LadderProgram.MAIN_ROUTINE_ID),
    val energizedSubroutineNodes: Map<String, Set<String>> = emptyMap(),
    val energizedSubroutineRungs: Map<String, Set<Int>> = emptyMap()
)

data class LabExecutionHistory(
    val tagsEverTrue: Set<String> = emptySet(),
    val tagsEverFalseAfterTrue: Set<String> = emptySet(),
    val peakTimerAccMs: Map<String, Long> = emptyMap(),
    val peakCounterAcc: Map<String, Int> = emptyMap(),
    val sealedWhileInputReleased: Boolean = false
)
