package com.example.plc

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
    val initialIntTags: Map<String, Int> = emptyMap()
)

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
    val diagnostics: PlcScanDiagnostics = PlcScanDiagnostics()
)

data class LabExecutionHistory(
    val tagsEverTrue: Set<String> = emptySet(),
    val tagsEverFalseAfterTrue: Set<String> = emptySet(),
    val peakTimerAccMs: Map<String, Long> = emptyMap(),
    val peakCounterAcc: Map<String, Int> = emptyMap(),
    val sealedWhileInputReleased: Boolean = false
)
