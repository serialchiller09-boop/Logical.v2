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
import com.logicalladder.ui.components.IoControlDeck
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.summarizeForScan
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.theme.WorkbenchDensity
import com.logicalladder.ui.viewmodel.CertificationUiState
import com.logicalladder.ui.viewmodel.CertificationViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.ActiveCertificationExamContent(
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

    // Slim exam bar — progress + timer
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(
                horizontal = WorkbenchDensity.PanelPaddingCompact,
                vertical = WorkbenchDensity.PanelHeaderGap
            )
    ) {
        IconButton(
            onClick = onExitExam,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cert_abort_button")
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Abort Exam", tint = OffWhiteText)
        }
        Text(
            text = "${state.currentQuestionIndex + 1}/${exam.questions.size}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = OffWhiteText,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
            color = if (lowTime) FaultRedDim else PanelAmberDim,
            border = BorderStroke(1.dp, if (lowTime) FaultRed else PanelAmber),
            modifier = Modifier.testTag("cert_timer_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = "Remaining Time",
                    tint = if (lowTime) FaultRed else PanelAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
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
            .padding(horizontal = WorkbenchDensity.PanelPadding)
            .height(4.dp)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        modifier = Modifier
            .widthIn(max = 640.dp)
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = WorkbenchDensity.PanelPadding,
                vertical = WorkbenchDensity.PanelHeaderGap
            )
    ) {
        // Visual-first prompt: ladder/snippet first; long stems behind Details
        Surface(
            shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
            ) {
                Text(
                    text = if (question is CertPracticalItem) "Fix" else "Quiz · ${question.topic}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (question is CertPracticalItem) PanelAmber else IndustrialCyan
                )

                if (question is CertMcqItem && !question.ladderSnippet.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.ladderSnippet,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = LogixGreen,
                            modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
                        )
                    }
                }

                Text(
                    text = summarizeForScan(question.prompt, 110),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText
                )
                if (question.prompt.length > 110) {
                    ExpandableDetailsBlock(
                        fullText = question.prompt,
                        collapsedLabel = "Details",
                        expandedLabel = "Hide Details"
                    )
                }
            }
        }

        when (question) {
            is CertMcqItem -> {
                val chosen = state.mcqAnswers[question.id]
                question.options.forEachIndexed { idx, opt ->
                    val isSelected = chosen == idx
                    Surface(
                        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                        color = if (isSelected) IndustrialCyanDim else ElevatedCard,
                        border = BorderStroke(1.5.dp, if (isSelected) IndustrialCyan else BorderSlate),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(WorkbenchDensity.PanelCornerCompact))
                            .clickable { viewModel.selectMcqOption(question.id, idx) }
                            .testTag("cert_mcq_option_$idx")
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            modifier = Modifier.padding(
                                horizontal = WorkbenchDensity.PanelPadding,
                                vertical = WorkbenchDensity.PanelPaddingCompact
                            )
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
                    Text("Tap rung to edit", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    OutlinedButton(
                        onClick = { viewModel.resetPracticalProgram(question.id) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(WorkbenchDensity.PanelHeaderGap))
                        Text("Reset")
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
                    },
                    compact = true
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
            horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelPaddingCompact
                )
        ) {
            OutlinedButton(
                onClick = viewModel::previousQuestion,
                enabled = state.currentQuestionIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
            ) {
                Text("Back")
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
                    Text("Submit", fontWeight = FontWeight.Bold)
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

