package com.logicalladder.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicalladder.data.curriculum.ConceptCardStep
import com.logicalladder.data.curriculum.InteractiveLabStep
import com.logicalladder.data.curriculum.RecallQuizStep
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.components.IoControlDeck
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.MachineVisualizerCard
import com.logicalladder.ui.components.ScannableBulletList
import com.logicalladder.ui.components.VisualCueStrip
import com.logicalladder.ui.components.extractBulletPoints
import com.logicalladder.ui.components.summarizeForScan
import com.logicalladder.ui.components.visualSchematicForBadge
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.viewmodel.LessonViewModel

@Composable
fun LessonScreen(
    nodeId: String,
    viewModel: LessonViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.lessonState.collectAsStateWithLifecycle()

    LaunchedEffect(nodeId) {
        viewModel.loadLesson(nodeId)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopScanLoop() }
    }

    val node = state.node
    if (node == null) {
        Box(
            modifier = modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading module...", color = SteelMuted)
        }
        return
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (state.isLessonCompleted) {
            LessonCompletionView(
                title = node.title,
                xpReward = node.xpReward,
                unlockedNextTitle = state.unlockedNextNodeTitle,
                onDone = onClose,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(20.dp)
            )
            return@Column
        }

        // Top Bar & Segmented Progress
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lesson_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Exit Lesson",
                    tint = SteelMuted
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                node.steps.forEachIndexed { idx, _ ->
                    val segColor = when {
                        idx < state.currentStepIndex -> LogixGreen
                        idx == state.currentStepIndex -> IndustrialCyan
                        else -> RecessedRail
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(segColor)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "${state.currentStepIndex + 1}/${node.steps.size}",
                style = MaterialTheme.typography.labelMedium,
                color = SteelMuted
            )
        }

        val step = node.steps[state.currentStepIndex]

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = node.title,
                style = MaterialTheme.typography.labelMedium,
                color = IndustrialCyan
            )

            when (step) {
                is ConceptCardStep -> ConceptStepView(step = step)
                is InteractiveLabStep -> {
                    InteractiveLabView(
                        step = step,
                        snapshot = state.plcSnapshot,
                        inputStates = state.inputStates,
                        isObjectiveMet = state.isLabObjectiveMet,
                        onSetInput = { tag, value -> viewModel.setIoState(tag, value, isBench = false) },
                        onPulseInput = { tag, active -> viewModel.pulseIo(tag, active, isBench = false) },
                        onSetAnalog = viewModel::setLessonAnalogTag,
                        onReset = { viewModel.resetActivePlc(isBench = false) }
                    )
                }
                is RecallQuizStep -> {
                    RecallQuizView(
                        step = step,
                        selectedOption = state.selectedQuizOption,
                        isSubmitted = state.isQuizSubmitted,
                        onSelectOption = viewModel::selectQuizOption
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Primary Action Bar
        val canProceed = when (step) {
            is ConceptCardStep -> true
            is InteractiveLabStep -> state.isLabObjectiveMet
            is RecallQuizStep -> state.isQuizSubmitted
        }

        Surface(
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (step is RecallQuizStep && !state.isQuizSubmitted) {
                    Button(
                        onClick = viewModel::submitQuizAnswer,
                        enabled = state.selectedQuizOption != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndustrialCyan,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("verify_quiz_button")
                    ) {
                        Text(
                            text = "Verify Logic",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    val isLast = state.currentStepIndex + 1 >= node.steps.size
                    Button(
                        onClick = viewModel::advanceStep,
                        enabled = canProceed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LogixGreen,
                            contentColor = ObsidianBg,
                            disabledContainerColor = RecessedRail,
                            disabledContentColor = SteelMuted
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("lesson_continue_button")
                    ) {
                        Text(
                            text = when {
                                step is InteractiveLabStep && !canProceed -> "Complete Lab Goal Above"
                                isLast -> "Complete Module (+${node.xpReward} XP)"
                                else -> "Continue"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConceptStepView(step: ConceptCardStep) {
    val keyBullets = remember(step.id, step.body) { extractBulletPoints(step.body, maxBullets = 3) }
    val schematicCue = remember(step.mnemonicBadge) { visualSchematicForBadge(step.mnemonicBadge) }
    val previewSnapshot = remember(step.id, step.previewProgram) {
        step.previewProgram?.let { prog ->
            PlcScanEngine(prog, emptyList()).stepScan(0L)
        }
    }
    val tipShort = remember(step.tipBody) { summarizeForScan(step.tipBody, maxLength = 104) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndustrialCyanDim
                ) {
                    Text(
                        text = step.mnemonicBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText
            )

            // Visual schematic or live ladder preview first
            if (step.previewProgram != null && previewSnapshot != null) {
                LadderCanvasCard(
                    program = step.previewProgram,
                    snapshot = previewSnapshot
                )
            } else if (schematicCue != null) {
                VisualCueStrip(cueText = schematicCue)
            }

            // Concise scannable takeaways instead of paragraph wall
            ScannableBulletList(
                bullets = keyBullets,
                accent = IndustrialCyan
            )

            if (step.body.length > 130) {
                ExpandableDetailsBlock(
                    collapsedLabel = "Read full notes",
                    expandedLabel = "Hide notes",
                    fullText = step.body
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PanelAmberDim.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(PanelAmber.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = "Field Tip",
                        tint = PanelAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.tipTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PanelAmber
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tipShort,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText.copy(alpha = 0.92f)
                    )
                }
            }
            if (tipShort != step.tipBody.trim()) {
                ExpandableDetailsBlock(
                    collapsedLabel = "More tip detail",
                    expandedLabel = "Hide tip detail",
                    fullText = step.tipBody,
                    accent = PanelAmber
                )
            }
        }
    }
}

@Composable
private fun InteractiveLabView(
    step: InteractiveLabStep,
    snapshot: com.logicalladder.plc.PlcSnapshot,
    inputStates: Map<String, Boolean>,
    isObjectiveMet: Boolean,
    onSetInput: (String, Boolean) -> Unit,
    onPulseInput: (String, Boolean) -> Unit,
    onSetAnalog: (String, Int) -> Unit,
    onReset: () -> Unit
) {
    var showInstructions by remember(step.id) { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = step.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = OffWhiteText,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (showInstructions) IndustrialCyanDim else RecessedRail,
            border = BorderStroke(1.dp, if (showInstructions) IndustrialCyan else BorderSlate),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable { showInstructions = !showInstructions }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.HelpOutline,
                    contentDescription = "Toggle step instructions",
                    tint = IndustrialCyan,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (showInstructions) "Hide Steps" else "Steps",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndustrialCyan
                )
            }
        }
    }

    AnimatedVisibility(visible = showInstructions) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = step.instructionPrompt,
                style = MaterialTheme.typography.bodySmall,
                color = SteelMuted,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    // Compact Objective Status Pill
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isObjectiveMet) LogixGreenDim else PanelAmberDim.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (isObjectiveMet) LogixGreen else PanelAmber.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = if (isObjectiveMet) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                contentDescription = "Objective Status",
                tint = if (isObjectiveMet) LogixGreen else PanelAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isObjectiveMet) {
                    "Verified: ${step.objectiveSummary}"
                } else {
                    "Goal: ${step.objectiveSummary}"
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (isObjectiveMet) LogixGreen else OffWhiteText
            )
        }
    }

    MachineVisualizerCard(
        snapshot = snapshot,
        programTags = step.ioControls.map { it.tag } + step.program.initialAnalogTags.keys
    )

    LadderCanvasCard(
        program = step.program,
        snapshot = snapshot
    )

    if (step.program.initialAnalogTags.isNotEmpty() || snapshot.intTags.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                if (step.program.initialAnalogTags.isNotEmpty()) {
                    Text(
                        text = "ANALOG POTENTIOMETER INPUTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan
                    )
                    step.program.initialAnalogTags.keys.forEach { tag ->
                        val value = snapshot.analogTags[tag] ?: step.program.initialAnalogTags[tag] ?: 0
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelMedium, color = OffWhiteText)
                            Text("$value%", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                        }
                        androidx.compose.material3.Slider(
                            value = value.toFloat(),
                            onValueChange = { onSetAnalog(tag, it.toInt()) },
                            valueRange = 0f..100f,
                            modifier = Modifier.testTag("lesson_analog_$tag")
                        )
                    }
                }
                if (snapshot.intTags.isNotEmpty()) {
                    Text(
                        text = snapshot.intTags.entries.joinToString("   •   ") { "${it.key} = ${it.value}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = LogixGreen
                    )
                }
            }
        }
    }

    IoControlDeck(
        controls = step.ioControls,
        inputStates = inputStates,
        snapshot = snapshot,
        onSetInput = onSetInput,
        onPulseInput = onPulseInput,
        onResetPlc = onReset
    )
}

@Composable
private fun RecallQuizView(
    step: RecallQuizStep,
    selectedOption: Int?,
    isSubmitted: Boolean,
    onSelectOption: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.Quiz,
            contentDescription = "Active Recall",
            tint = IndustrialCyan,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = step.title,
            style = MaterialTheme.typography.titleMedium,
            color = IndustrialCyan
        )
    }

    Text(
        text = step.question,
        style = MaterialTheme.typography.titleLarge,
        color = OffWhiteText
    )

    step.ladderSnippet?.let { snippet ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = snippet,
                style = MaterialTheme.typography.labelLarge,
                color = LogixGreen,
                modifier = Modifier.padding(14.dp)
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        step.options.forEachIndexed { index, option ->
            val isSelected = selectedOption == index
            val isCorrectOption = index == step.correctIndex
            val bg = when {
                isSubmitted && isCorrectOption -> LogixGreenDim
                isSubmitted && isSelected && !isCorrectOption -> FaultRedDim
                isSelected -> IndustrialCyanDim
                else -> ElevatedCard
            }
            val border = when {
                isSubmitted && isCorrectOption -> LogixGreen
                isSubmitted && isSelected && !isCorrectOption -> FaultRed
                isSelected -> IndustrialCyan
                else -> BorderSlate
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.5.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isSubmitted) { onSelectOption(index) }
                    .testTag("quiz_option_$index")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OffWhiteText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    AnimatedVisibility(visible = isSubmitted) {
        val wasRight = selectedOption == step.correctIndex
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (wasRight) LogixGreenDim else FaultRedDim,
            border = BorderStroke(1.dp, if (wasRight) LogixGreen else FaultRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (wasRight) "Correct Scan Logic" else "Review Scan Behavior",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (wasRight) LogixGreen else FaultRed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = step.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText
                )
            }
        }
    }
}

@Composable
private fun LessonCompletionView(
    title: String,
    xpReward: Int,
    unlockedNextTitle: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(84.dp)
                .background(LogixGreenDim, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Module Completed",
                tint = LogixGreen,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Module Complete",
            style = MaterialTheme.typography.headlineMedium,
            color = OffWhiteText
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = IndustrialCyan
        )
        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = LogixGreen)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "+$xpReward XP Earned",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LogixGreen
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = IndustrialCyan)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Concepts armed in your Memory Shield",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText
                    )
                }
                if (unlockedNextTitle != null) {
                    Text(
                        text = "Unlocked Next: $unlockedNextTitle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PanelAmber
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = LogixGreen,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("lesson_done_button")
        ) {
            Text(
                text = "Return to Pathway",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
