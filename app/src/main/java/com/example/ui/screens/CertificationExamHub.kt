package com.example.ui.screens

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
import com.example.data.curriculum.CertMcqItem
import com.example.data.curriculum.CertPracticalItem
import com.example.data.curriculum.CertificationExamSpec
import com.example.data.local.ExamAttemptEntity
import com.example.plc.EquNode
import com.example.plc.GrtNode
import com.example.plc.LadderNode
import com.example.plc.LesNode
import com.example.plc.LimNode
import com.example.plc.MathNode
import com.example.plc.MathOp
import com.example.plc.MovNode
import com.example.plc.OutputInstruction
import com.example.plc.XicNode
import com.example.plc.XioNode
import com.example.ui.components.CompactStatPill
import com.example.ui.components.IoControlDeck
import com.example.ui.components.LadderCanvasCard
import com.example.ui.components.summarizeForScan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.FaultRed
import com.example.ui.theme.FaultRedDim
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.IndustrialCyan
import com.example.ui.theme.IndustrialCyanDim
import com.example.ui.theme.LogixGreen
import com.example.ui.theme.LogixGreenDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PanelAmber
import com.example.ui.theme.PanelAmberDim
import com.example.ui.theme.RecessedRail
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.CertGradedQuestionResult
import com.example.ui.viewmodel.CertificationUiState
import com.example.ui.viewmodel.CertificationViewModel

@Composable
internal fun CertificationHubContent(
    state: CertificationUiState,
    onBack: () -> Unit,
    onStartExam: (String) -> Unit
) {
    val passedIds = remember(state.attemptHistory) {
        state.attemptHistory.filter { it.passed }.map { it.examId }.toSet()
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cert_back_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OffWhiteText)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Technician Certifications", style = MaterialTheme.typography.titleLarge, color = OffWhiteText)
            Text("Timed proctored • No hints", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (passedIds.size == state.exams.size) LogixGreenDim else PanelAmberDim,
            border = BorderStroke(1.dp, if (passedIds.size == state.exams.size) LogixGreen else PanelAmber)
        ) {
            Text(
                text = "${passedIds.size}/${state.exams.size} Passed",
                style = MaterialTheme.typography.labelMedium,
                color = if (passedIds.size == state.exams.size) LogixGreen else PanelAmber,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        state.exams.forEach { exam ->
            val bestScore = state.attemptHistory
                .filter { it.examId == exam.id }
                .maxOfOrNull { it.scorePercent }
            val isPassed = exam.id in passedIds
            val practicalCount = exam.questions.count { it is CertPracticalItem }
            val mcqCount = exam.questions.count { it is CertMcqItem }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GunmetalSurface,
                border = BorderStroke(
                    1.dp,
                    if (isPassed) LogixGreen.copy(alpha = 0.65f) else BorderSlate
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = exam.tierLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isPassed) LogixGreen else IndustrialCyan
                        )
                        if (isPassed) {
                            Surface(shape = RoundedCornerShape(6.dp), color = LogixGreenDim) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = LogixGreen, modifier = Modifier.size(14.dp))
                                    Text("CERTIFIED", style = MaterialTheme.typography.labelSmall, color = LogixGreen)
                                }
                            }
                        } else if (bestScore != null) {
                            Text("Best: $bestScore%", style = MaterialTheme.typography.labelSmall, color = PanelAmber)
                        }
                    }

                    Text(exam.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OffWhiteText)
                    Text(
                        text = summarizeForScan(exam.description, 84),
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactStatPill(
                            label = "${exam.timeLimitSeconds / 60}m",
                            accent = PanelAmber,
                            containerColor = PanelAmberDim
                        )
                        CompactStatPill(
                            label = "$mcqCount MCQ + $practicalCount Fix",
                            accent = IndustrialCyan,
                            containerColor = IndustrialCyanDim
                        )
                        CompactStatPill(
                            label = "Pass ${exam.passingPercent}%",
                            accent = LogixGreen,
                            containerColor = LogixGreenDim
                        )
                        CompactStatPill(
                            label = "+${exam.xpReward} XP",
                            accent = LogixGreen,
                            containerColor = LogixGreenDim
                        )
                    }

                    Button(
                        onClick = { onStartExam(exam.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPassed) IndustrialCyan else LogixGreen,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("start_exam_${exam.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPassed) "Retake Timed Exam" else "Begin Timed Exam",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        if (state.attemptHistory.isNotEmpty()) {
            RecentExamHistoryCard(attempts = state.attemptHistory.take(5))
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
internal fun RecentExamHistoryCard(attempts: List<ExamAttemptEntity>) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "RECENT EXAM ATTEMPTS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = IndustrialCyan
            )
            attempts.forEach { attempt ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = attempt.examTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${attempt.scorePercent}% (${attempt.correctCount}/${attempt.totalCount}) • ${if (attempt.passed) "PASS" else "FAIL"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (attempt.passed) LogixGreen else FaultRed
                    )
                }
            }
        }
    }
}

