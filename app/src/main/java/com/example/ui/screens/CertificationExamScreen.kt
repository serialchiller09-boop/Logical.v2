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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CertificationExamScreen(
    viewModel: CertificationViewModel,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenMemory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        if (state.activeExam != null) {
            viewModel.exitToHub()
        } else {
            onBack()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val activeExam = state.activeExam
        if (activeExam == null) {
            CertificationHubContent(
                state = state,
                onBack = onBack,
                onStartExam = viewModel::startExam
            )
        } else if (state.isCompleted) {
            CertificationResultsContent(
                exam = activeExam,
                scorePercent = state.scorePercent,
                correctCount = state.correctCount,
                passed = state.passed,
                timedOut = state.timedOut,
                gradedResults = state.gradedResults,
                onRetry = { viewModel.startExam(activeExam.id) },
                onBackToHub = viewModel::exitToHub,
                onOpenLesson = onOpenLesson,
                onOpenMemory = onOpenMemory
            )
        } else {
            ActiveCertificationExamContent(
                exam = activeExam,
                state = state,
                viewModel = viewModel,
                onExitExam = viewModel::exitToHub
            )
        }
    }
}

@Composable
private fun CertificationHubContent(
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
private fun RecentExamHistoryCard(attempts: List<ExamAttemptEntity>) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.ActiveCertificationExamContent(
    exam: CertificationExamSpec,
    state: CertificationUiState,
    viewModel: CertificationViewModel,
    onExitExam: () -> Unit
) {
    val question = exam.questions.getOrNull(state.currentQuestionIndex) ?: return
    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val timerText = "%02d:%02d".format(mins, secs)
    val lowTime = state.remainingSeconds <= 45

    var selectedPracticalRung by remember(question.id) { mutableStateOf(0) }
    var tappedNode by remember(question.id) { mutableStateOf<Pair<Int, LadderNode>?>(null) }
    var tagTarget by remember(question.id) { mutableStateOf<Triple<Int, Boolean, String>?>(null) }
    var compareTarget by remember(question.id) { mutableStateOf<Pair<Int, LadderNode>?>(null) }
    var movTarget by remember(question.id) { mutableStateOf<Pair<Int, MovNode>?>(null) }
    var mathTarget by remember(question.id) { mutableStateOf<Pair<Int, MathNode>?>(null) }

    // Top Exam Bar with Countdown Timer
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        IconButton(
            onClick = onExitExam,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cert_abort_button")
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Abort Exam", tint = OffWhiteText)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(exam.title, style = MaterialTheme.typography.titleMedium, color = OffWhiteText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "Question ${state.currentQuestionIndex + 1} of ${exam.questions.size} • ${question.topic}",
                style = MaterialTheme.typography.labelSmall,
                color = IndustrialCyan
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (lowTime) FaultRedDim else PanelAmberDim,
            border = BorderStroke(1.dp, if (lowTime) FaultRed else PanelAmber),
            modifier = Modifier.testTag("cert_timer_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.Timer, contentDescription = "Remaining Time", tint = if (lowTime) FaultRed else PanelAmber, modifier = Modifier.size(16.dp))
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    color = if (lowTime) FaultRed else PanelAmber
                )
            }
        }
    }

    LinearProgressIndicator(
        progress = { (state.currentQuestionIndex + 1).toFloat() / exam.questions.size.coerceAtLeast(1) },
        color = IndustrialCyan,
        trackColor = RecessedRail,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(5.dp)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 640.dp)
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Question Prompt Card (zero hints!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = if (question is CertPracticalItem) "LIVE LADDER PRACTICAL • PROCTORED" else "TECHNICAL KNOWLEDGE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (question is CertPracticalItem) PanelAmber else IndustrialCyan
                )
                Text(question.prompt, style = MaterialTheme.typography.bodyLarge, color = OffWhiteText)

                if (question is CertMcqItem && !question.ladderSnippet.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.ladderSnippet,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = LogixGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        when (question) {
            is CertMcqItem -> {
                val chosen = state.mcqAnswers[question.id]
                question.options.forEachIndexed { idx, opt ->
                    val isSelected = chosen == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) IndustrialCyanDim else ElevatedCard,
                        border = BorderStroke(1.5.dp, if (isSelected) IndustrialCyan else BorderSlate),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectMcqOption(question.id, idx) }
                            .testTag("cert_mcq_option_$idx")
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is CertPracticalItem -> {
                val program = state.practicalPrograms[question.id] ?: question.faultyProgram
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tap any instruction on the ladder to edit", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    OutlinedButton(
                        onClick = { viewModel.resetPracticalProgram(question.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Fault")
                    }
                }

                LadderCanvasCard(
                    program = program,
                    snapshot = state.plcSnapshot,
                    selectedRungIndex = selectedPracticalRung,
                    onSelectRung = { selectedPracticalRung = it },
                    onNodeClick = { rungIdx, node ->
                        selectedPracticalRung = rungIdx
                        tappedNode = rungIdx to node
                    }
                )

                if (state.analogValues.isNotEmpty() || state.plcSnapshot.intTags.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            state.analogValues.forEach { (tag, pct) ->
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(tag, style = MaterialTheme.typography.labelMedium, color = OffWhiteText)
                                    Text("$pct%", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                                }
                                Slider(
                                    value = pct.toFloat(),
                                    onValueChange = { viewModel.setPracticalAnalog(tag, it.toInt()) },
                                    valueRange = 0f..100f
                                )
                            }
                            if (state.plcSnapshot.intTags.isNotEmpty()) {
                                Text(
                                    text = state.plcSnapshot.intTags.entries.joinToString("  •  ") { "${it.key}=${it.value}" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = LogixGreen
                                )
                            }
                        }
                    }
                }

                if (question.ioControls.isNotEmpty()) {
                    IoControlDeck(
                        controls = question.ioControls,
                        inputStates = state.inputStates,
                        snapshot = state.plcSnapshot,
                        onSetInput = viewModel::setPracticalIo,
                        onPulseInput = viewModel::pulsePracticalIo,
                        onResetPlc = { viewModel.resetPracticalProgram(question.id) }
                    )
                }
            }
        }
    }

    // Bottom Navigation & Submit Bar
    Surface(
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            OutlinedButton(
                onClick = viewModel::previousQuestion,
                enabled = state.currentQuestionIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
            ) {
                Text("Previous")
            }
            if (state.currentQuestionIndex < exam.questions.lastIndex) {
                Button(
                    onClick = viewModel::nextQuestion,
                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialCyan, contentColor = ObsidianBg),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("cert_next_button")
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { viewModel.submitExam(timedOut = false) },
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("cert_submit_button")
                ) {
                    Text("Submit Exam", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Practical Ladder Edit Dialogs
    val currentPractical = question as? CertPracticalItem
    tappedNode?.let { (rungIdx, node) ->
        if (currentPractical != null) {
            val isOutput = node is OutputInstruction
            AlertDialog(
                onDismissRequest = { tappedNode = null },
                containerColor = GunmetalSurface,
                title = { Text("Edit R${rungIdx.toString().padStart(4, '0')} Instruction", color = OffWhiteText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (node is XicNode || node is XioNode) {
                            Button(
                                onClick = {
                                    viewModel.flipPracticalContactPolarity(currentPractical.id, rungIdx, node.id)
                                    tappedNode = null
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text(if (node is XicNode) "Flip Polarity: XIC -> XIO" else "Flip Polarity: XIO -> XIC")
                            }
                        }
                        if (node is EquNode || node is GrtNode || node is LesNode || node is LimNode) {
                            Button(
                                onClick = {
                                    compareTarget = rungIdx to node
                                    tappedNode = null
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text("Edit Compare Threshold")
                            }
                        }
                        if (node is MovNode) {
                            Button(
                                onClick = {
                                    movTarget = rungIdx to node
                                    tappedNode = null
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text("Edit MOV Source Value")
                            }
                        }
                        if (node is MathNode) {
                            Button(
                                onClick = {
                                    mathTarget = rungIdx to node
                                    tappedNode = null
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text("Change Math Operation")
                            }
                        }
                        Button(
                            onClick = {
                                tagTarget = Triple(rungIdx, isOutput, node.id)
                                tappedNode = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialCyanDim, contentColor = IndustrialCyan),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Text("Change Address / Target")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { tappedNode = null }) { Text("Close", color = SteelMuted) }
                }
            )
        }
    }

    tagTarget?.let { (rungIdx, isOutput, nodeId) ->
        if (currentPractical != null) {
            AlertDialog(
                onDismissRequest = { tagTarget = null },
                containerColor = GunmetalSurface,
                title = { Text("Select Address / Target", color = OffWhiteText) },
                text = {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        currentPractical.availableTags.forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (isOutput) {
                                        viewModel.retargetPracticalOutput(currentPractical.id, rungIdx, nodeId, tag)
                                    } else {
                                        viewModel.updatePracticalInputTag(currentPractical.id, rungIdx, nodeId, tag)
                                    }
                                    tagTarget = null
                                },
                                label = { Text(tag, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { tagTarget = null }) { Text("Cancel", color = SteelMuted) }
                }
            )
        }
    }

    compareTarget?.let { (rungIdx, node) ->
        if (currentPractical != null) {
            val initVal = when (node) {
                is GrtNode -> node.threshold
                is LesNode -> node.threshold
                is EquNode -> node.compareValue
                is LimNode -> node.lowLimit
                else -> 0
            }
            var text by remember(node.id) { mutableStateOf(initVal.toString()) }
            val parsed = text.trim().toIntOrNull()
            AlertDialog(
                onDismissRequest = { compareTarget = null },
                containerColor = GunmetalSurface,
                title = { Text("Edit Compare Threshold", color = OffWhiteText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(25, 50, 75, 80, 110).forEach { v ->
                                FilterChip(
                                    selected = parsed == v,
                                    onClick = { text = v.toString() },
                                    label = { Text("$v") }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = parsed != null,
                        onClick = {
                            viewModel.updatePracticalCompareValue(currentPractical.id, rungIdx, node.id, parsed ?: 0)
                            compareTarget = null
                        }
                    ) { Text("Apply") }
                },
                dismissButton = { TextButton(onClick = { compareTarget = null }) { Text("Cancel") } }
            )
        }
    }

    movTarget?.let { (rungIdx, mov) ->
        if (currentPractical != null) {
            var text by remember(mov.id) { mutableStateOf(mov.sourceLiteral.toString()) }
            val parsed = text.trim().toIntOrNull()
            AlertDialog(
                onDismissRequest = { movTarget = null },
                containerColor = GunmetalSurface,
                title = { Text("Edit MOV Source -> ${mov.destTag}", color = OffWhiteText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 10, 20, 30).forEach { v ->
                                FilterChip(selected = parsed == v, onClick = { text = v.toString() }, label = { Text("$v") })
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = parsed != null,
                        onClick = {
                            viewModel.updatePracticalMovLiteral(currentPractical.id, rungIdx, mov.id, parsed ?: 0)
                            movTarget = null
                        }
                    ) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { movTarget = null }) { Text("Cancel") } }
            )
        }
    }

    mathTarget?.let { (rungIdx, math) ->
        if (currentPractical != null) {
            var chosenOp by remember(math.id) { mutableStateOf(math.op) }
            AlertDialog(
                onDismissRequest = { mathTarget = null },
                containerColor = GunmetalSurface,
                title = { Text("Select Math Operation", color = OffWhiteText) },
                text = {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MathOp.entries.forEach { op ->
                            FilterChip(
                                selected = chosenOp == op,
                                onClick = { chosenOp = op },
                                label = { Text("${op.mnemonic} (${op.symbol})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialCyanDim,
                                    selectedLabelColor = IndustrialCyan
                                )
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updatePracticalMathOp(currentPractical.id, rungIdx, math.id, chosenOp)
                            mathTarget = null
                        }
                    ) { Text("Apply") }
                },
                dismissButton = { TextButton(onClick = { mathTarget = null }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun CertificationResultsContent(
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
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (passed) LogixGreenDim else FaultRedDim,
            border = BorderStroke(1.5.dp, if (passed) LogixGreen else FaultRed),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cert_result_banner")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                Icon(
                    imageVector = if (passed) Icons.Filled.WorkspacePremium else Icons.Filled.Close,
                    contentDescription = null,
                    tint = if (passed) LogixGreen else FaultRed,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = when {
                        passed -> "CERTIFICATION PASSED"
                        timedOut -> "TIME EXPIRED — NOT CERTIFIED"
                        else -> "SCORE BELOW PASSING (${exam.passingPercent}%)"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (passed) LogixGreen else FaultRed
                )
                Text(
                    text = "$scorePercent% ($correctCount/${gradedResults.size} Correct)",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                    color = OffWhiteText
                )
                if (passed) {
                    Text(
                        text = "${exam.title} recorded (+${exam.xpReward} XP)",
                        style = MaterialTheme.typography.labelMedium,
                        color = LogixGreen
                    )
                }
            }
        }

        gradedResults.forEachIndexed { idx, item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GunmetalSurface,
                border = BorderStroke(1.dp, if (item.passed) LogixGreen.copy(alpha = 0.5f) else FaultRed.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (item.passed) LogixGreen else FaultRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Q${idx + 1} • ${item.question.topic}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = OffWhiteText
                        )
                    }
                    Text(item.question.prompt, style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    Text("Your response: ${item.candidateSummary}", style = MaterialTheme.typography.labelSmall, color = if (item.passed) LogixGreen else PanelAmber)
                    Text(item.question.explanation, style = MaterialTheme.typography.bodySmall, color = OffWhiteText)
                    if (!item.passed && item.reviewTargets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Revisit",
                            style = MaterialTheme.typography.labelSmall,
                            color = PanelAmber
                        )
                        item.reviewTargets.forEach { target ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                Text("Practice Missed Concepts in Memory Shield")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
            ) {
                Text("Retake Exam")
            }
            Button(
                onClick = onBackToHub,
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialCyan, contentColor = ObsidianBg),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
            ) {
                Text("Back to Hub", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
