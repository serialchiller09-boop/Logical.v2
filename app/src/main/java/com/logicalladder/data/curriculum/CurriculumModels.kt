package com.logicalladder.data.curriculum

import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.LabExecutionHistory
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.PlcSnapshot

enum class PathwayTheme {
    EMERALD,
    CYAN,
    AMBER
}

data class Pathway(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val theme: PathwayTheme,
    val nodes: List<LessonNode>
)

data class LessonNode(
    val id: String,
    val pathwayId: String,
    val order: Int,
    val title: String,
    val summary: String,
    val durationMinutes: Int,
    val xpReward: Int,
    val conceptIds: List<String>,
    val steps: List<LessonStep>
)

sealed interface LessonStep {
    val id: String
    val title: String
}

data class ConceptCardStep(
    override val id: String,
    override val title: String,
    val mnemonicBadge: String,
    val body: String,
    val tipTitle: String,
    val tipBody: String,
    val previewProgram: LadderProgram? = null
) : LessonStep

data class InteractiveLabStep(
    override val id: String,
    override val title: String,
    val instructionPrompt: String,
    val program: LadderProgram,
    val ioControls: List<IoControlSpec>,
    val objectiveSummary: String,
    val objectiveId: String
) : LessonStep

data class RecallQuizStep(
    override val id: String,
    override val title: String,
    val question: String,
    val ladderSnippet: String? = null,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val conceptId: String
) : LessonStep

enum class ConceptCategory(val label: String) {
    BIT_LOGIC("Bit Instructions"),
    TIMERS("Timers"),
    COUNTERS("Counters"),
    DATA_MATH("Compare & Math"),
    ARCHITECTURE("Scan & Safety")
}

data class ConceptReference(
    val id: String,
    val mnemonic: String,
    val fullName: String,
    val category: ConceptCategory,
    val symbolDiagram: String,
    val summary: String,
    val scanBehavior: String,
    val commonPitfall: String,
    val benchTemplateId: String
)

data class BenchTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val program: LadderProgram,
    val ioControls: List<IoControlSpec>
)

fun interface LabObjectiveChecker {
    fun isSatisfied(snapshot: PlcSnapshot, history: LabExecutionHistory): Boolean
}
