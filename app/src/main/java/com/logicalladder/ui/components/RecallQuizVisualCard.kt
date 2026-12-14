package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.RecallQuizStep
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.theme.WorkbenchDensity

/**
 * Resolves the primary visual cue for a recall quiz: ladder snippet first,
 * then concept symbol, then mnemonic badge schematic.
 */
fun visualCueForRecallQuiz(step: RecallQuizStep): String {
    step.ladderSnippet?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    val concept = CurriculumCatalog.findConcept(step.conceptId)
    concept?.symbolDiagram?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    visualSchematicForBadge(concept?.mnemonic ?: step.conceptId)?.let { return it }
    return "──[ ${concept?.mnemonic ?: "?"} ]──"
}

@Composable
fun RecallQuizVisualPrompt(
    step: RecallQuizStep,
    modifier: Modifier = Modifier,
    mnemonicTag: String = "memory_question_skill",
    visualTag: String = "memory_question_visual",
    detailsTag: String = "memory_question_details"
) {
    val concept = CurriculumCatalog.findConcept(step.conceptId)
    val cue = visualCueForRecallQuiz(step)

    Column(
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        modifier = modifier.fillMaxWidth()
    ) {
        if (concept != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = IndustrialCyanDim,
                border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.45f)),
                modifier = Modifier.testTag(mnemonicTag)
            ) {
                Text(
                    text = concept.mnemonic,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IndustrialCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
            color = ObsidianBg,
            border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(visualTag)
        ) {
            Text(
                text = cue,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                color = LogixGreen,
                modifier = Modifier.padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelPaddingCompact
                )
            )
        }

        ExpandableDetailsBlock(
            fullText = step.question,
            collapsedLabel = "Details",
            expandedLabel = "Hide Details",
            modifier = Modifier.testTag(detailsTag)
        )
    }
}

@Composable
fun RecallQuizOptionList(
    options: List<String>,
    selectedOption: Int?,
    correctIndex: Int,
    isSubmitted: Boolean,
    onSelectOption: (Int) -> Unit,
    modifier: Modifier = Modifier,
    optionTestTagPrefix: String = "memory_option_"
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        modifier = modifier.fillMaxWidth()
    ) {
        options.forEachIndexed { idx, opt ->
            val isSelected = selectedOption == idx
            val isCorrect = idx == correctIndex
            val bg = when {
                isSubmitted && isCorrect -> LogixGreenDim
                isSubmitted && isSelected && !isCorrect -> FaultRedDim
                isSelected -> IndustrialCyanDim
                else -> ElevatedCard
            }
            val border = when {
                isSubmitted && isCorrect -> LogixGreen
                isSubmitted && isSelected && !isCorrect -> FaultRed
                isSelected -> IndustrialCyan
                else -> BorderSlate
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.5.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isSubmitted) { onSelectOption(idx) }
                    .testTag("$optionTestTagPrefix$idx")
            ) {
                Text(
                    text = opt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun RecallQuizFeedbackCard(
    wasCorrect: Boolean,
    correctAnswerText: String,
    explanation: String,
    schedulingLine: String? = null,
    modifier: Modifier = Modifier,
    feedbackTag: String = "memory_answer_feedback",
    headingTag: String = "memory_feedback_heading",
    correctAnswerTag: String = "memory_feedback_correct_answer",
    explanationTag: String = "memory_feedback_explanation",
    schedulingTag: String = "memory_feedback_scheduling"
) {
    val headingColor = if (wasCorrect) LogixGreen else FaultRed
    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = if (wasCorrect) LogixGreenDim else FaultRedDim,
        border = BorderStroke(1.dp, headingColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag(feedbackTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier.padding(WorkbenchDensity.PanelPadding)
        ) {
            Text(
                text = if (wasCorrect) "Correct" else "Not quite",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = headingColor,
                modifier = Modifier.testTag(headingTag)
            )
            Text(
                text = "Answer: $correctAnswerText",
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText,
                modifier = Modifier.testTag(correctAnswerTag)
            )
            ExpandableDetailsBlock(
                fullText = explanation,
                accent = if (wasCorrect) IndustrialCyan else FaultRed,
                modifier = Modifier.testTag(explanationTag)
            )
            if (!schedulingLine.isNullOrBlank()) {
                Text(
                    text = schedulingLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted,
                    modifier = Modifier.testTag(schedulingTag)
                )
            }
        }
    }
}
