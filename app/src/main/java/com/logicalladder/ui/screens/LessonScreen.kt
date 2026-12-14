package com.logicalladder.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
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
import androidx.compose.runtime.remember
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
import com.logicalladder.ui.components.RecallQuizFeedbackCard
import com.logicalladder.ui.components.RecallQuizOptionList
import com.logicalladder.ui.components.RecallQuizVisualPrompt
import com.logicalladder.ui.components.VisualCueStrip
import com.logicalladder.ui.components.extractBulletPoints
import com.logicalladder.ui.components.visualSchematicForBadge
import com.logicalladder.ui.theme.BorderSlate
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
import com.logicalladder.ui.theme.WorkbenchDensity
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
            Text("Loading…", color = SteelMuted)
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
                    .padding(WorkbenchDensity.PanelPadding)
            )
            return@Column
        }

        // Slim top bar — progress segments only (no stacked titles)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelHeaderGap
                )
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
            Spacer(modifier = Modifier.width(WorkbenchDensity.PanelHeaderGap))
            Row(
                horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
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
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(segColor)
                    )
                }
            }
            Spacer(modifier = Modifier.width(WorkbenchDensity.PanelContentGap))
            Text(
                text = "${state.currentStepIndex + 1}/${node.steps.size}",
                style = MaterialTheme.typography.labelSmall,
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
                .padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelHeaderGap
                ),
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap)
        ) {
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

            Spacer(modifier = Modifier.height(WorkbenchDensity.PanelContentGap))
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
                modifier = Modifier.padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelPaddingCompact
                )
            ) {
                if (step is RecallQuizStep && !state.isQuizSubmitted) {
                    Button(
                        onClick = viewModel::submitQuizAnswer,
                        enabled = state.selectedQuizOption != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndustrialCyan,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("verify_quiz_button")
                    ) {
                        Text(
                            text = "Check answer",
                            style = MaterialTheme.typography.titleSmall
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
                        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("lesson_continue_button")
                    ) {
                        Text(
                            text = when {
                                step is InteractiveLabStep && !canProceed -> "Finish the goal above"
                                isLast -> "Done (+${node.xpReward} XP)"
                                else -> "Continue"
                            },
                            style = MaterialTheme.typography.titleSmall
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
    val detailsBody = remember(step.id, step.body, keyBullets) {
        buildString {
            if (keyBullets.isNotEmpty()) {
                keyBullets.forEach { append("• ").append(it).append('\n') }
                append('\n')
            }
            append(step.body.trim())
        }.trim()
    }

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = IndustrialCyanDim
                ) {
                    Text(
                        text = step.mnemonicBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OffWhiteText,
                    modifier = Modifier.weight(1f)
                )
            }

            // Visual schematic or live ladder preview first
            if (step.previewProgram != null && previewSnapshot != null) {
                LadderCanvasCard(
                    program = step.previewProgram,
                    snapshot = previewSnapshot
                )
            } else if (schematicCue != null) {
                VisualCueStrip(cueText = schematicCue)
            }

            // Instructional copy behind Details — one short takeaway line stays visible
            if (keyBullets.isNotEmpty()) {
                Text(
                    text = keyBullets.first(),
                    style = MaterialTheme.typography.bodySmall,
                    color = OffWhiteText.copy(alpha = 0.92f)
                )
            }

            ExpandableDetailsBlock(
                fullText = detailsBody,
                collapsedLabel = "Details",
                expandedLabel = "Hide Details"
            )
        }
    }

    // Field tip — title only; prose behind Details
    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
        color = PanelAmberDim.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
            modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
        ) {
            Text(
                text = step.tipTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = PanelAmber
            )
            ExpandableDetailsBlock(
                fullText = step.tipBody,
                accent = PanelAmber,
                collapsedLabel = "Details",
                expandedLabel = "Hide Details"
            )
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
    // Compact title + goal — visuals dominate below
    Text(
        text = step.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = OffWhiteText
    )

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
        color = if (isObjectiveMet) LogixGreenDim else PanelAmberDim.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (isObjectiveMet) LogixGreen else PanelAmber.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = WorkbenchDensity.PanelPaddingCompact,
                vertical = WorkbenchDensity.PanelHeaderGap + 2.dp
            )
        ) {
            Icon(
                imageVector = if (isObjectiveMet) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                contentDescription = "Objective Status",
                tint = if (isObjectiveMet) LogixGreen else PanelAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(WorkbenchDensity.PanelContentGap))
            Text(
                text = if (isObjectiveMet) {
                    "Done: ${step.objectiveSummary}"
                } else {
                    "Goal: ${step.objectiveSummary}"
                },
                style = MaterialTheme.typography.labelLarge,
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
            shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
            ) {
                if (step.program.initialAnalogTags.isNotEmpty()) {
                    Text(
                        text = "Analog inputs",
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

    ExpandableDetailsBlock(
        fullText = step.instructionPrompt,
        collapsedLabel = "Details",
        expandedLabel = "Hide Details"
    )
}

@Composable
private fun RecallQuizView(
    step: RecallQuizStep,
    selectedOption: Int?,
    isSubmitted: Boolean,
    onSelectOption: (Int) -> Unit
) {
    RecallQuizVisualPrompt(
        step = step,
        mnemonicTag = "quiz_skill_mnemonic",
        visualTag = "quiz_visual_cue",
        detailsTag = "quiz_question_details"
    )

    RecallQuizOptionList(
        options = step.options,
        selectedOption = selectedOption,
        correctIndex = step.correctIndex,
        isSubmitted = isSubmitted,
        onSelectOption = onSelectOption,
        optionTestTagPrefix = "quiz_option_"
    )

    AnimatedVisibility(visible = isSubmitted) {
        val wasRight = selectedOption == step.correctIndex
        val correctText = step.options.getOrNull(step.correctIndex).orEmpty()
        RecallQuizFeedbackCard(
            wasCorrect = wasRight,
            correctAnswerText = correctText,
            explanation = step.explanation,
            feedbackTag = "quiz_answer_feedback",
            headingTag = "quiz_feedback_heading",
            correctAnswerTag = "quiz_feedback_correct_answer",
            explanationTag = "quiz_feedback_explanation"
        )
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
                .size(64.dp)
                .background(LogixGreenDim, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Module Completed",
                tint = LogixGreen,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(WorkbenchDensity.PanelPadding))
        Text(
            text = "Complete",
            style = MaterialTheme.typography.headlineSmall,
            color = OffWhiteText
        )
        Spacer(modifier = Modifier.height(WorkbenchDensity.PanelHeaderGap))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = IndustrialCyan
        )
        Spacer(modifier = Modifier.height(WorkbenchDensity.PanelPadding))

        Surface(
            shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(WorkbenchDensity.PanelPadding),
                verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = LogixGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(WorkbenchDensity.PanelContentGap))
                    Text(
                        text = "+$xpReward XP",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = LogixGreen
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, tint = IndustrialCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(WorkbenchDensity.PanelContentGap))
                    Text(
                        text = "Ready in Drills",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText
                    )
                }
                if (unlockedNextTitle != null) {
                    Text(
                        text = "Next: $unlockedNextTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = PanelAmber
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(WorkbenchDensity.PanelPadding))
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = LogixGreen,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("lesson_done_button")
        ) {
            Text(
                text = "Back to Missions",
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}
