package com.logicalladder.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicalladder.data.curriculum.CertMcqItem
import com.logicalladder.data.curriculum.CertPracticalItem
import com.logicalladder.data.curriculum.CertificationExamSpec
import com.logicalladder.data.local.ExamAttemptEntity
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OutputInstruction
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.components.summarizeForScan
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.theme.WorkbenchDensity
import com.logicalladder.ui.viewmodel.CertGradedQuestionResult

@Composable
internal fun CertificationResultsContent(
    exam: CertificationExamSpec,
    scorePercent: Int,
    correctCount: Int,
    passed: Boolean,
    timedOut: Boolean,
    gradedResults: List<CertGradedQuestionResult>,
    onRetry: () -> Unit,
    onBackToHub: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenMemory: () -> Unit = {}
) {
    val missAccent = PanelAmber
    val missContainer = PanelAmberDim

    Column(
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = WorkbenchDensity.PanelPadding,
                vertical = WorkbenchDensity.PanelPaddingCompact
            )
    ) {
        Surface(
            shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
            color = if (passed) LogixGreenDim else missContainer,
            border = BorderStroke(1.5.dp, if (passed) LogixGreen else missAccent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cert_result_banner")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                modifier = Modifier.padding(WorkbenchDensity.PanelPadding)
            ) {
                Icon(
                    imageVector = if (passed) Icons.Filled.WorkspacePremium else Icons.Filled.Close,
                    contentDescription = null,
                    tint = if (passed) LogixGreen else missAccent,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = when {
                        passed -> "Passed"
                        timedOut -> "Time’s up"
                        else -> "Below ${exam.passingPercent}%"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (passed) LogixGreen else missAccent
                )
                Text(
                    text = "$scorePercent% · $correctCount/${gradedResults.size}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                    color = OffWhiteText
                )
                if (passed) {
                    Text(
                        text = "+${exam.xpReward} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = LogixGreen
                    )
                }
            }
        }

        gradedResults.forEachIndexed { idx, item ->
            val border = if (item.passed) LogixGreen.copy(alpha = 0.5f) else missAccent.copy(alpha = 0.55f)
            Surface(
                shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                color = GunmetalSurface,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
                    modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap)
                    ) {
                        Icon(
                            imageVector = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (item.passed) LogixGreen else missAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Q${idx + 1} · ${item.question.topic}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = OffWhiteText
                        )
                    }
                    Text(
                        text = summarizeForScan(item.question.prompt, 96),
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted
                    )
                    Text(
                        text = item.candidateSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.passed) LogixGreen else missAccent
                    )
                    ExpandableDetailsBlock(
                        fullText = item.question.explanation,
                        accent = if (item.passed) IndustrialCyan else missAccent
                    )
                    if (!item.passed && item.reviewTargets.isNotEmpty()) {
                        item.reviewTargets.forEach { target ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = target.mnemonic,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IndustrialCyan,
                                    modifier = Modifier.testTag("cert_review_concept_${target.conceptId}")
                                )
                                if (target.lessonId != null) {
                                    Text(
                                        text = "Lesson",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndustrialCyan,
                                        modifier = Modifier
                                            .clickable {
                                                onBackToHub()
                                                onOpenLesson(target.lessonId)
                                            }
                                            .testTag("cert_open_lesson_${target.conceptId}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val hasMissReviews = gradedResults.any { !it.passed && it.reviewTargets.isNotEmpty() }
        if (hasMissReviews) {
            OutlinedButton(
                onClick = {
                    onBackToHub()
                    onOpenMemory()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("cert_open_memory_from_results")
            ) {
                Text("Open Drills")
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
            ) {
                Text("Retake")
            }
            Button(
                onClick = onBackToHub,
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialCyan, contentColor = ObsidianBg),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
            ) {
                Text("Hub", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(WorkbenchDensity.PanelPadding))
    }
}
