package com.logicalladder.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicalladder.data.curriculum.TroubleshootingVerificationResult
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MachineScenario
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.OutputInstruction
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.components.IoControlDeck
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.MachineVisualizerCard
import com.logicalladder.ui.components.ScanDiagnosticsPanel
import com.logicalladder.ui.components.summarizeForScan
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
import com.logicalladder.ui.theme.WorkbenchDensity
import com.logicalladder.ui.viewmodel.RepairOutputType
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel

private enum class TroubleshootingSubTab(val label: String, val tag: String) {
    FIX_CIRCUIT("Fix Circuit", "troubleshooting_tab_fix"),
    SCAN_TIMER("Scan Timer", "troubleshooting_tab_scan")
}

private fun defaultScenarioForChallenge(challengeId: String): MachineScenario = when (challengeId) {
    "tr_double_coil" -> MachineScenario.SORTING_DIVERTER
    "tr_inverted_nc_stop" -> MachineScenario.CONVEYOR
    "tr_broken_seal_in" -> MachineScenario.CONVEYOR
    "tr_contradictory_interlock" -> MachineScenario.TIMED_PRESS
    "tr_missing_rto_reset" -> MachineScenario.BOTTLING_LINE
    "tr_non_retentive_timer" -> MachineScenario.TIMED_PRESS
    "tr_stuck_step_sequencer" -> MachineScenario.BOTTLING_LINE
    "tr_inverted_lim_alarm" -> MachineScenario.CONVEYOR
    "tr_math_scaling_bug" -> MachineScenario.BOTTLING_LINE
    "tr_tank_pid_interlock" -> MachineScenario.TANK_FILL
    "tr_cnc_subroutine_call" -> MachineScenario.CNC_STATION
    "tr_bsl_reject_pulse" -> MachineScenario.SORTING_DIVERTER
    else -> MachineScenario.AUTO
}

private data class FlattenedEditableInput(
    val id: String,
    val mnemonic: String,
    val tag: String,
    val isBranchLeg: Boolean,
    val isPolarityFlippable: Boolean,
    val isNumericCompare: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TroubleshootingScreen(
    viewModel: TroubleshootingViewModel,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenMemory: () -> Unit = {},
    initialChallengeId: String? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialChallengeId) {
        if (!initialChallengeId.isNullOrBlank()) {
            viewModel.loadChallenge(initialChallengeId)
        }
    }

    BackHandler {
        onBack()
    }

    var tagPickerTarget by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // (isOutput, nodeId)
    var outputTypeTargetId by remember { mutableStateOf<String?>(null) }
    var tappedNodeTarget by remember { mutableStateOf<Pair<Int, LadderNode>?>(null) }
    var compareEditTarget by remember { mutableStateOf<Pair<Int, LadderNode>?>(null) }
    var movEditTarget by remember { mutableStateOf<Pair<Int, MovNode>?>(null) }
    var mathEditTarget by remember { mutableStateOf<Pair<Int, MathNode>?>(null) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showAddBranchDialog by remember { mutableStateOf(false) }
    var showAddOutputDialog by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableStateOf(TroubleshootingSubTab.FIX_CIRCUIT) }

    val activeChallenge = state.activeChallenge
    var selectedScenario by remember(activeChallenge.id) {
        mutableStateOf(defaultScenarioForChallenge(activeChallenge.id))
    }
    var hintUsedForChallenge by remember(activeChallenge.id) { mutableStateOf(false) }
    LaunchedEffect(state.hintVisible) {
        if (state.hintVisible) hintUsedForChallenge = true
    }

    val selectedRung = state.rungs.getOrNull(state.selectedRungIndex)
    val solvedCount = state.solvedChallengeIds.size
    val totalCount = state.challenges.size

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
    val shortLab = WorkbenchDensity.isShort(maxHeight)
    val ticketCap = WorkbenchDensity.ticketCap(shortLab)
    val repairCap = WorkbenchDensity.repairCap(shortLab)
    val ladderMin = WorkbenchDensity.ladderMin(shortLab)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Header bar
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
                    .testTag("troubleshooting_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = OffWhiteText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Fault-Finding Lab",
                    style = MaterialTheme.typography.titleLarge,
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeChallenge.category} • +${activeChallenge.xpReward} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (solvedCount == totalCount) LogixGreenDim else IndustrialCyanDim,
                border = BorderStroke(
                    1.dp,
                    if (solvedCount == totalCount) LogixGreen.copy(alpha = 0.5f) else IndustrialCyan.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = "$solvedCount/$totalCount Solved",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (solvedCount == totalCount) LogixGreen else IndustrialCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            IconButton(
                onClick = viewModel::resetCircuitToFaulty,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("troubleshooting_reset_faulty_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = "Reset Faulty Circuit",
                    tint = PanelAmber
                )
            }
        }

        // Focused sub-tab switcher (separates Scan Timer from Fault Repair)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = RecessedRail,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(4.dp)
            ) {
                TroubleshootingSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) IndustrialCyanDim else RecessedRail,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { activeSubTab = tab }
                            .testTag(tab.tag)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) IndustrialCyan else SteelMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }

        val pinLab = activeSubTab == TroubleshootingSubTab.FIX_CIRCUIT
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .weight(1f)
                .fillMaxWidth()
                .then(if (pinLab) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (activeSubTab == TroubleshootingSubTab.FIX_CIRCUIT) {
                val activeChallengeIdx = state.challenges.indexOfFirst { it.id == activeChallenge.id }.coerceAtLeast(0)
                var showTicketDetails by remember(activeChallenge.id) { mutableStateOf(false) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.4f)
                        .heightIn(max = ticketCap)
                        .verticalScroll(rememberScrollState())
                ) {

                // Quick Prev/Next + Compact Challenge Selector Chips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            if (activeChallengeIdx > 0) {
                                viewModel.loadChallenge(state.challenges[activeChallengeIdx - 1].id)
                            }
                        },
                        enabled = activeChallengeIdx > 0,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous fault",
                            tint = if (activeChallengeIdx > 0) OffWhiteText else SteelMuted.copy(alpha = 0.35f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        state.challenges.forEachIndexed { idx, ch ->
                            val selected = ch.id == activeChallenge.id
                            val isSolved = ch.id in state.solvedChallengeIds
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.loadChallenge(ch.id) },
                                leadingIcon = if (isSolved) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Solved",
                                            tint = LogixGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                label = { Text("${idx + 1}. ${ch.title}", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialCyanDim,
                                    selectedLabelColor = IndustrialCyan,
                                    containerColor = GunmetalSurface,
                                    labelColor = if (isSolved) LogixGreen else SteelMuted
                                ),
                                modifier = Modifier.testTag("challenge_chip_${ch.id}")
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (activeChallengeIdx < state.challenges.lastIndex) {
                                viewModel.loadChallenge(state.challenges[activeChallengeIdx + 1].id)
                            }
                        },
                        enabled = activeChallengeIdx < state.challenges.lastIndex,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next fault",
                            tint = if (activeChallengeIdx < state.challenges.lastIndex) OffWhiteText else SteelMuted.copy(alpha = 0.35f)
                        )
                    }
                }

                // Compact Visual Shift Ticket Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BugReport,
                                    contentDescription = null,
                                    tint = PanelAmber,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = activeChallenge.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OffWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PanelAmberDim
                            ) {
                                Text(
                                    text = activeChallenge.difficulty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PanelAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = IndustrialCyanDim.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "FIX GOAL: ${summarizeForScan(activeChallenge.expectedBehavior, 108)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = OffWhiteText,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = viewModel::toggleHint,
                                    border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("troubleshooting_hint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = PanelAmber,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (state.hintVisible) "Hide Hint" else "Hint",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PanelAmber
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showTicketDetails = !showTicketDetails },
                                    border = BorderStroke(1.dp, BorderSlate),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = IndustrialCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (showTicketDetails) "Hide Details" else "Details",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndustrialCyan
                                    )
                                }
                            }

                            if (activeChallenge.id in state.solvedChallengeIds) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LogixGreenDim
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = LogixGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "CLEARED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LogixGreen
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showTicketDetails) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, BorderSlate),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Text(
                                        text = "Symptom: ${activeChallenge.symptom}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelMuted
                                    )
                                    Text(
                                        text = "Full Goal: ${activeChallenge.expectedBehavior}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = state.hintVisible) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PanelAmberDim.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeChallenge.hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                // Live Plant Floor Machine reacting to repairs
                MachineVisualizerCard(
                    snapshot = state.plcSnapshot,
                    programTags = activeChallenge.availableTags,
                    hasValidationErrors = state.validationIssues.any {
                        it.severity == com.logicalladder.plc.ValidationSeverity.ERROR
                    },
                    selectedScenario = selectedScenario,
                    onSelectScenario = { selectedScenario = it }
                )

                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.2f)
                        .then(if (shortLab) Modifier else Modifier.heightIn(min = ladderMin))
                        .testTag("troubleshooting_ladder_slot")
                ) {
                LadderCanvasCard(
                    program = LadderProgram(
                        title = activeChallenge.faultyProgram.title,
                        rungs = state.rungs,
                        subroutines = state.subroutines,
                        processModel = state.processModel
                    ),
                    snapshot = state.plcSnapshot,
                    selectedRungIndex = state.selectedRungIndex,
                    onSelectRung = viewModel::selectRung,
                    onNodeClick = { rungIdx, node ->
                        viewModel.selectRung(rungIdx)
                        tappedNodeTarget = rungIdx to node
                    },
                    validationIssues = state.validationIssues
                )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.45f)
                        .heightIn(max = repairCap)
                        .verticalScroll(rememberScrollState())
                ) {

                if (state.subroutines.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "PROGRAM SUBROUTINES (${state.subroutines.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IndustrialCyan
                            )
                            state.subroutines.forEach { sub ->
                                val active = sub.id in state.plcSnapshot.executedRoutineIds
                                Text(
                                    text = "${sub.name} (${sub.rungs.size} rung${if (sub.rungs.size == 1) "" else "s"}) — ${if (active) "CALLED THIS SCAN" else "IDLE (awaiting JSR)"}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = if (active) LogixGreen else SteelMuted
                                )
                            }
                        }
                    }
                }

                // Targeted Fault Repair Editor for selected rung
                if (selectedRung != null) {
                    FaultRepairEditorCard(
                        rungs = state.rungs,
                        selectedRung = selectedRung,
                        onSelectRung = viewModel::selectRung,
                        onDeleteRung = { viewModel.deleteRung(selectedRung.index) },
                        onFlipPolarity = { nodeId -> viewModel.toggleContactPolarity(selectedRung.index, nodeId) },
                        onEditCompare = { nodeId ->
                            val found = flattenNodesFlat(selectedRung.inputs).firstOrNull { it.id == nodeId }
                            if (found != null) compareEditTarget = selectedRung.index to found
                        },
                        onRetargetInput = { nodeId -> tagPickerTarget = false to nodeId },
                        onRemoveInput = { nodeId -> viewModel.removeInputNode(selectedRung.index, nodeId) },
                        onAddContact = { showAddContactDialog = true },
                        onAddOrBranch = { showAddBranchDialog = true },
                        onChangeOutputType = { outputId -> outputTypeTargetId = outputId },
                        onEditMov = { mov -> movEditTarget = selectedRung.index to mov },
                        onEditMath = { math -> mathEditTarget = selectedRung.index to math },
                        onRetargetOutput = { outputId -> tagPickerTarget = true to outputId },
                        onRemoveOutput = { outputId -> viewModel.removeOutputNode(selectedRung.index, outputId) },
                        onAddOutput = { showAddOutputDialog = true }
                    )
                }

                // Analog Pots & Integer Registers strip (for Compare / LIM / MOV challenges)
                if (state.analogValues.isNotEmpty() || state.plcSnapshot.intTags.isNotEmpty()) {
                    FaultAnalogAndRegisterCard(
                        analogValues = state.analogValues,
                        intTags = state.plcSnapshot.intTags,
                        onAnalogChange = viewModel::setAnalogValue
                    )
                }

                // Verification Result Checklist with Star Rating celebration
                state.verificationResult?.let { result ->
                    val nextChallenge = remember(activeChallenge.id, state.challenges) {
                        val idx = state.challenges.indexOfFirst { it.id == activeChallenge.id }
                        if (idx >= 0 && idx + 1 < state.challenges.size) state.challenges[idx + 1] else null
                    }
                    val stars = when {
                        !result.passed -> 0
                        state.attemptCount <= 1 && !hintUsedForChallenge -> 3
                        state.attemptCount <= 2 || !hintUsedForChallenge -> 2
                        else -> 1
                    }
                    VerificationResultCard(
                        result = result,
                        starsEarned = stars,
                        xpReward = activeChallenge.xpReward,
                        hasNextChallenge = nextChallenge != null,
                        reviewTargets = state.reviewTargets,
                        onNextChallenge = {
                            nextChallenge?.let { viewModel.loadChallenge(it.id) }
                        },
                        onOpenLesson = onOpenLesson,
                        onOpenMemory = onOpenMemory
                    )
                }
                }

                // Field I/O testing deck
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.4f)
                        .heightIn(max = if (shortLab) 120.dp else 280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                IoControlDeck(
                    controls = activeChallenge.ioControls,
                    inputStates = state.inputStates,
                    snapshot = state.plcSnapshot,
                    onSetInput = viewModel::setIoState,
                    onPulseInput = viewModel::pulseIo,
                    onResetPlc = viewModel::resetSimulation
                )
                }

                // Verify Fix primary action
                Button(
                    onClick = { viewModel.verifyCurrentFix() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogixGreen,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("troubleshooting_verify_button")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Verify Circuit Fix",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                }
            } else {
                // Dedicated Scan Timer & Single-Step Tab
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Button(
                        onClick = viewModel::toggleScanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isScanning) LogixGreenDim else PanelAmberDim,
                            contentColor = if (state.isScanning) LogixGreen else PanelAmber
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("troubleshooting_run_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isScanning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isScanning) "Pause Scan" else "Run Scan"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isScanning) "RUN MODE" else "PROGRAM (PAUSED)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = viewModel::stepSingleScan,
                        enabled = !state.isScanning,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("troubleshooting_step_scan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Step 1 Scan",
                            tint = if (!state.isScanning) IndustrialCyan else SteelMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+1 Scan",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!state.isScanning) IndustrialCyan else SteelMuted,
                            maxLines = 1
                        )
                    }
                }

                ScanDiagnosticsPanel(
                    rungs = state.rungs,
                    selectedRungIndex = state.selectedRungIndex,
                    snapshot = state.plcSnapshot,
                    isScanning = state.isScanning,
                    onSelectRung = viewModel::selectRung
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Quick Tap-to-Edit Node Dialog
    tappedNodeTarget?.let { (rungIdx, node) ->
        val isOutput = node is OutputInstruction
        val rungLabel = "R${rungIdx.toString().padStart(4, '0')}"
        val targetRung = state.rungs.getOrNull(rungIdx)
        val canRemoveOutput = (targetRung?.outputs?.size ?: 0) > 1
        AlertDialog(
            onDismissRequest = { tappedNodeTarget = null },
            containerColor = GunmetalSurface,
            title = {
                Text(
                    text = "Edit Instruction ($rungLabel)",
                    color = OffWhiteText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (node is XicNode || node is XioNode) {
                        val isXic = node is XicNode
                        Button(
                            onClick = {
                                viewModel.toggleContactPolarity(rungIdx, node.id)
                                tappedNodeTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndustrialCyanDim,
                                contentColor = IndustrialCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(if (isXic) "Flip Polarity: XIC → XIO (]/[)" else "Flip Polarity: XIO → XIC (] [)")
                        }
                    }
                    if (node is EquNode || node is GrtNode || node is LesNode || node is LimNode) {
                        Button(
                            onClick = {
                                compareEditTarget = rungIdx to node
                                tappedNodeTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PanelAmberDim,
                                contentColor = PanelAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(if (node is LimNode) "Edit Low / High Limits" else "Edit Compare Value")
                        }
                    }
                    if (node is MovNode) {
                        Button(
                            onClick = {
                                movEditTarget = rungIdx to node
                                tappedNodeTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PanelAmberDim,
                                contentColor = PanelAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Edit MOV Source Value")
                        }
                    }
                    if (node is MathNode) {
                        Button(
                            onClick = {
                                mathEditTarget = rungIdx to node
                                tappedNodeTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PanelAmberDim,
                                contentColor = PanelAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Edit Math (Op & Sources)")
                        }
                    }
                    if (isOutput) {
                        Button(
                            onClick = {
                                outputTypeTargetId = node.id
                                tappedNodeTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndustrialCyanDim,
                                contentColor = IndustrialCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Change Output Instruction")
                        }
                    }
                    Button(
                        onClick = {
                            tagPickerTarget = isOutput to node.id
                            tappedNodeTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LogixGreenDim,
                            contentColor = LogixGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Change Address Tag")
                    }
                    if (!isOutput || canRemoveOutput) {
                        OutlinedButton(
                            onClick = {
                                if (isOutput) {
                                    viewModel.removeOutputNode(rungIdx, node.id)
                                } else {
                                    viewModel.removeInputNode(rungIdx, node.id)
                                }
                                tappedNodeTarget = null
                            },
                            border = BorderStroke(1.dp, FaultRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FaultRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Remove from Rung")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tappedNodeTarget = null }) {
                    Text("Close", color = SteelMuted)
                }
            }
        )
    }

    // Compare / Limit Parameters Dialog
    compareEditTarget?.let { (rungIdx, node) ->
        val isLim = node is LimNode
        val initialVal = when (node) {
            is GrtNode -> node.threshold
            is LesNode -> node.threshold
            is EquNode -> node.compareValue
            is LimNode -> node.lowLimit
            else -> 0
        }
        val initialHi = (node as? LimNode)?.highLimit ?: 75
        var valText by remember(node.id) { mutableStateOf(initialVal.toString()) }
        var hiText by remember(node.id) { mutableStateOf(initialHi.toString()) }
        val parsedVal = valText.trim().toIntOrNull()
        val parsedHi = hiText.trim().toIntOrNull()

        AlertDialog(
            onDismissRequest = { compareEditTarget = null },
            containerColor = GunmetalSurface,
            title = {
                Text(
                    text = if (isLim) "Edit LIM Window" else "Edit Compare Value",
                    color = OffWhiteText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = valText,
                        onValueChange = { valText = it },
                        label = { Text(if (isLim) "Low Limit" else "Compare Integer") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PanelAmber,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isLim) {
                        OutlinedTextField(
                            value = hiText,
                            onValueChange = { hiText = it },
                            label = { Text("High Limit") },
                            singleLine = true,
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
                            listOf(30 to 70, 71 to 29, 20 to 80).forEach { (lo, hi) ->
                                FilterChip(
                                    selected = parsedVal == lo && parsedHi == hi,
                                    onClick = {
                                        valText = lo.toString()
                                        hiText = hi.toString()
                                    },
                                    label = { Text(if (lo <= hi) "$lo..$hi" else "$lo..$hi (Wrap)") }
                                )
                            }
                        }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 10, 20, 30, 50, 75, 80).forEach { preset ->
                                FilterChip(
                                    selected = parsedVal == preset,
                                    onClick = { valText = preset.toString() },
                                    label = { Text("$preset") }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCompareParams(
                            rungIndex = rungIdx,
                            nodeId = node.id,
                            value = parsedVal ?: 0,
                            highLimit = if (isLim) parsedHi ?: 75 else null
                        )
                        compareEditTarget = null
                    },
                    enabled = parsedVal != null && (!isLim || parsedHi != null),
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { compareEditTarget = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // MOV Source Literal / Tag Editor Dialog
    movEditTarget?.let { (rungIdx, mov) ->
        var literalText by remember(mov.id) { mutableStateOf(mov.sourceLiteral.toString()) }
        var selectedSrcTag by remember(mov.id) { mutableStateOf(mov.sourceTag) }
        val parsedLiteral = literalText.trim().toIntOrNull()

        AlertDialog(
            onDismissRequest = { movEditTarget = null },
            containerColor = GunmetalSurface,
            title = { Text("Edit MOV -> ${mov.destTag}", color = OffWhiteText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Source Integer Constant", style = MaterialTheme.typography.labelSmall, color = PanelAmber)
                    OutlinedTextField(
                        value = literalText,
                        onValueChange = {
                            literalText = it
                            selectedSrcTag = null
                        },
                        label = { Text("MOV Source Literal") },
                        singleLine = true,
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
                        listOf(0, 10, 20, 30, 50).forEach { v ->
                            FilterChip(
                                selected = selectedSrcTag == null && parsedLiteral == v,
                                onClick = {
                                    literalText = v.toString()
                                    selectedSrcTag = null
                                },
                                label = { Text("$v") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateMovParams(
                            rungIndex = rungIdx,
                            outputId = mov.id,
                            sourceTag = selectedSrcTag,
                            sourceLiteral = parsedLiteral ?: 0
                        )
                        movEditTarget = null
                    },
                    enabled = selectedSrcTag != null || parsedLiteral != null,
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Save MOV")
                }
            },
            dismissButton = {
                TextButton(onClick = { movEditTarget = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Math Instruction (ADD/SUB/MUL/DIV) Editor Dialog
    mathEditTarget?.let { (rungIdx, math) ->
        var selectedOp by remember(math.id) { mutableStateOf(math.op) }
        var useSrcATag by remember(math.id) { mutableStateOf(math.sourceATag != null) }
        val numericTagChoices = remember(activeChallenge.availableTags, state.analogValues, state.plcSnapshot.intTags) {
            (state.analogValues.keys + state.plcSnapshot.intTags.keys + activeChallenge.availableTags)
                .distinct()
        }
        var srcATag by remember(math.id) {
            mutableStateOf(math.sourceATag ?: numericTagChoices.firstOrNull().orEmpty())
        }
        var srcALitText by remember(math.id) { mutableStateOf(math.sourceALiteral.toString()) }
        var useSrcBTag by remember(math.id) { mutableStateOf(math.sourceBTag != null) }
        var srcBTag by remember(math.id) {
            mutableStateOf(math.sourceBTag ?: numericTagChoices.firstOrNull().orEmpty())
        }
        var srcBLitText by remember(math.id) { mutableStateOf(math.sourceBLiteral.toString()) }
        val parsedA = srcALitText.trim().toIntOrNull()
        val parsedB = srcBLitText.trim().toIntOrNull()
        val canSave = (!useSrcATag && parsedA != null || useSrcATag && srcATag.isNotBlank()) &&
            (!useSrcBTag && parsedB != null || useSrcBTag && srcBTag.isNotBlank())

        AlertDialog(
            onDismissRequest = { mathEditTarget = null },
            containerColor = GunmetalSurface,
            title = { Text("Edit ${selectedOp.mnemonic} -> ${math.destTag}", color = OffWhiteText) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Operation", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MathOp.entries.forEach { op ->
                            FilterChip(
                                selected = selectedOp == op,
                                onClick = { selectedOp = op },
                                label = { Text("${op.mnemonic} (${op.symbol})") }
                            )
                        }
                    }

                    Text("Source A (IN A)", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = useSrcATag, onClick = { useSrcATag = true }, label = { Text("Tag") })
                        FilterChip(selected = !useSrcATag, onClick = { useSrcATag = false }, label = { Text("Constant") })
                    }
                    if (useSrcATag) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            numericTagChoices.forEach { tag ->
                                FilterChip(
                                    selected = srcATag == tag,
                                    onClick = { srcATag = tag },
                                    label = { Text(tag, fontFamily = FontFamily.Monospace) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = srcALitText,
                            onValueChange = { srcALitText = it },
                            label = { Text("Source A Integer") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndustrialCyan,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Source B (IN B)", style = MaterialTheme.typography.labelSmall, color = PanelAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !useSrcBTag, onClick = { useSrcBTag = false }, label = { Text("Constant") })
                        FilterChip(selected = useSrcBTag, onClick = { useSrcBTag = true }, label = { Text("Tag") })
                    }
                    if (useSrcBTag) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            numericTagChoices.forEach { tag ->
                                FilterChip(
                                    selected = srcBTag == tag,
                                    onClick = { srcBTag = tag },
                                    label = { Text(tag, fontFamily = FontFamily.Monospace) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = srcBLitText,
                            onValueChange = { srcBLitText = it },
                            label = { Text(if (selectedOp == MathOp.DIV) "Divisor (Non-Zero)" else "Source B Integer") },
                            singleLine = true,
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
                            listOf(1, 2, 5, 10, 100).forEach { v ->
                                FilterChip(
                                    selected = parsedB == v,
                                    onClick = { srcBLitText = v.toString() },
                                    label = { Text("$v") }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateMathParams(
                            rungIndex = rungIdx,
                            outputId = math.id,
                            op = selectedOp,
                            sourceATag = if (useSrcATag) srcATag else null,
                            sourceALiteral = parsedA ?: 0,
                            sourceBTag = if (useSrcBTag) srcBTag else null,
                            sourceBLiteral = parsedB ?: 1
                        )
                        mathEditTarget = null
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Save ${selectedOp.mnemonic}")
                }
            },
            dismissButton = {
                TextButton(onClick = { mathEditTarget = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Tag Picker Dialog (for editing contact or output tag)
    tagPickerTarget?.let { (isOutput, targetId) ->
        AlertDialog(
            onDismissRequest = { tagPickerTarget = null },
            containerColor = GunmetalSurface,
            title = {
                Text(
                    text = if (isOutput) "Select Output Tag" else "Select Contact Tag",
                    color = OffWhiteText
                )
            },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeChallenge.availableTags.forEach { tag ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (isOutput) {
                                    viewModel.updateOutputTag(state.selectedRungIndex, targetId, tag)
                                } else {
                                    viewModel.updateInputTag(state.selectedRungIndex, targetId, tag)
                                }
                                tagPickerTarget = null
                            },
                            label = { Text(tag, fontFamily = FontFamily.Monospace) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElevatedCard,
                                labelColor = OffWhiteText
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tagPickerTarget = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Output Type Picker Dialog
    outputTypeTargetId?.let { outputId ->
        AlertDialog(
            onDismissRequest = { outputTypeTargetId = null },
            containerColor = GunmetalSurface,
            title = { Text("Change Output Instruction", color = OffWhiteText) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepairOutputType.entries.forEach { type ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                viewModel.changeOutputType(state.selectedRungIndex, outputId, type)
                                outputTypeTargetId = null
                            },
                            label = { Text(type.mnemonic, fontFamily = FontFamily.Monospace) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElevatedCard,
                                labelColor = IndustrialCyan
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { outputTypeTargetId = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Add Contact Dialog
    if (showAddContactDialog) {
        var isXic by remember { mutableStateOf(true) }
        var chosenTag by remember { mutableStateOf(activeChallenge.availableTags.firstOrNull() ?: "Start_PB") }
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Add Contact to R${state.selectedRungIndex.toString().padStart(4, '0')}", color = OffWhiteText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isXic,
                            onClick = { isXic = true },
                            label = { Text("XIC ] [") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LogixGreenDim,
                                selectedLabelColor = LogixGreen,
                                containerColor = ElevatedCard,
                                labelColor = SteelMuted
                            )
                        )
                        FilterChip(
                            selected = !isXic,
                            onClick = { isXic = false },
                            label = { Text("XIO ]/[") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PanelAmberDim,
                                selectedLabelColor = PanelAmber,
                                containerColor = ElevatedCard,
                                labelColor = SteelMuted
                            )
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeChallenge.availableTags.forEach { tag ->
                            FilterChip(
                                selected = chosenTag == tag,
                                onClick = { chosenTag = tag },
                                label = { Text(tag, fontFamily = FontFamily.Monospace) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialCyanDim,
                                    selectedLabelColor = IndustrialCyan,
                                    containerColor = ElevatedCard,
                                    labelColor = OffWhiteText
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addContactToRung(state.selectedRungIndex, isXic, chosenTag)
                        showAddContactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Add OR Branch Dialog
    if (showAddBranchDialog) {
        var tagA by remember { mutableStateOf(activeChallenge.availableTags.getOrNull(0) ?: "Auto_Run") }
        var tagB by remember { mutableStateOf(activeChallenge.availableTags.getOrNull(1) ?: tagA) }
        var replaceExisting by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddBranchDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Add Parallel OR Branch", color = OffWhiteText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Branch Leg A", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeChallenge.availableTags.forEach { tag ->
                            FilterChip(
                                selected = tagA == tag,
                                onClick = { tagA = tag },
                                label = { Text(tag, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }
                    Text("Branch Leg B", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeChallenge.availableTags.forEach { tag ->
                            FilterChip(
                                selected = tagB == tag,
                                onClick = { tagB = tag },
                                label = { Text(tag, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = replaceExisting,
                            onClick = { replaceExisting = true },
                            label = { Text("Replace rung inputs") }
                        )
                        FilterChip(
                            selected = !replaceExisting,
                            onClick = { replaceExisting = false },
                            label = { Text("Append") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addParallelBranchToRung(
                            rungIndex = state.selectedRungIndex,
                            branchATag = tagA,
                            branchBTag = tagB,
                            replaceExistingInputs = replaceExisting
                        )
                        showAddBranchDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Apply OR")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBranchDialog = false }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }

    // Add Output Dialog
    if (showAddOutputDialog) {
        var chosenType by remember { mutableStateOf(RepairOutputType.OTE) }
        var chosenTag by remember { mutableStateOf(activeChallenge.availableTags.lastOrNull() ?: "Motor_Run") }
        AlertDialog(
            onDismissRequest = { showAddOutputDialog = false },
            containerColor = GunmetalSurface,
            title = { Text("Add Output to R${state.selectedRungIndex.toString().padStart(4, '0')}", color = OffWhiteText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Instruction", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RepairOutputType.entries.forEach { type ->
                            FilterChip(
                                selected = chosenType == type,
                                onClick = { chosenType = type },
                                label = { Text(type.mnemonic, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }
                    Text("Target Tag", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeChallenge.availableTags.forEach { tag ->
                            FilterChip(
                                selected = chosenTag == tag,
                                onClick = { chosenTag = tag },
                                label = { Text(tag, fontFamily = FontFamily.Monospace) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addOutputToRung(state.selectedRungIndex, chosenType, chosenTag)
                        showAddOutputDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddOutputDialog = false }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaultAnalogAndRegisterCard(
    analogValues: Map<String, Int>,
    intTags: Map<String, Int>,
    onAnalogChange: (String, Int) -> Unit
) {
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
            if (intTags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = PanelAmber, modifier = Modifier.size(15.dp))
                    Text(
                        text = "REGISTERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = PanelAmber
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        intTags.entries.forEach { (tag, value) ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PanelAmberDim,
                                border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "$tag = $value",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PanelAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            analogValues.entries.forEach { (tag, pct) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = IndustrialCyan
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PanelAmber
                        )
                    }
                    Slider(
                        value = pct.toFloat(),
                        onValueChange = { onAnalogChange(tag, it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = PanelAmber,
                            activeTrackColor = PanelAmber,
                            inactiveTrackColor = RecessedRail
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("troubleshooting_analog_$tag")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaultRepairEditorCard(
    rungs: List<LadderRung>,
    selectedRung: LadderRung,
    onSelectRung: (Int) -> Unit,
    onDeleteRung: () -> Unit,
    onFlipPolarity: (String) -> Unit,
    onEditCompare: (String) -> Unit,
    onRetargetInput: (String) -> Unit,
    onRemoveInput: (String) -> Unit,
    onAddContact: () -> Unit,
    onAddOrBranch: () -> Unit,
    onChangeOutputType: (String) -> Unit,
    onEditMov: (MovNode) -> Unit,
    onEditMath: (MathNode) -> Unit,
    onRetargetOutput: (String) -> Unit,
    onRemoveOutput: (String) -> Unit,
    onAddOutput: () -> Unit
) {
    val editableInputs = remember(selectedRung) { flattenEditableInputs(selectedRung.inputs) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fault_repair_editor")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REPAIR BENCH • RUNG ${selectedRung.index.toString().padStart(4, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialCyan
                    )
                    Text(
                        text = "Flip XIC↔XIO, retarget tags, convert outputs, or delete duplicate rungs",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted
                    )
                }
                if (rungs.size > 1) {
                    IconButton(
                        onClick = onDeleteRung,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("repair_delete_rung_${selectedRung.index}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Rung",
                            tint = FaultRed
                        )
                    }
                }
            }

            if (rungs.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    rungs.forEach { rung ->
                        val active = rung.index == selectedRung.index
                        FilterChip(
                            selected = active,
                            onClick = { onSelectRung(rung.index) },
                            label = { Text("R${rung.index.toString().padStart(4, '0')}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IndustrialCyanDim,
                                selectedLabelColor = IndustrialCyan,
                                containerColor = ElevatedCard,
                                labelColor = SteelMuted
                            )
                        )
                    }
                }
            }

            // Inputs section
            Text(
                text = "INPUT CONDITIONS",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            if (editableInputs.isEmpty()) {
                Text(
                    text = "No contacts on this rung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    editableInputs.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RecessedRail,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        item.mnemonic == "XIO" -> PanelAmberDim
                                        item.isNumericCompare -> PanelAmberDim
                                        else -> LogixGreenDim
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = item.isPolarityFlippable || item.isNumericCompare) {
                                            if (item.isPolarityFlippable) onFlipPolarity(item.id)
                                            else if (item.isNumericCompare) onEditCompare(item.id)
                                        }
                                        .testTag("repair_flip_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = item.mnemonic,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (item.mnemonic == "XIO") PanelAmber else LogixGreen
                                        )
                                        if (item.isPolarityFlippable) {
                                            Icon(
                                                imageVector = Icons.Filled.SwapHoriz,
                                                contentDescription = "Flip XIC/XIO",
                                                tint = SteelMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onRetargetInput(item.id) }
                                        .testTag("repair_tag_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = item.tag,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = OffWhiteText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (item.isBranchLeg) {
                                            Text(
                                                text = "OR",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = IndustrialCyan
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onRemoveInput(item.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("repair_delete_in_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove Contact",
                                        tint = SteelMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onAddContact,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("repair_add_contact_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = LogixGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Contact", color = LogixGreen, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddOrBranch,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("repair_add_or_branch_button")
                ) {
                    Icon(Icons.Filled.CallSplit, contentDescription = null, tint = IndustrialCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("OR Branch", color = IndustrialCyan, maxLines = 1)
                }
            }

            // Outputs section
            Text(
                text = "OUTPUT INSTRUCTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                selectedRung.outputs.forEach { out ->
                    val mnemonic = outputMnemonic(out)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RecessedRail,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IndustrialCyanDim,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onChangeOutputType(out.id) }
                                    .testTag("repair_out_type_${out.id}")
                            ) {
                                Text(
                                    text = mnemonic,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IndustrialCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        when (out) {
                                            is MovNode -> onEditMov(out)
                                            is MathNode -> onEditMath(out)
                                            else -> onRetargetOutput(out.id)
                                        }
                                    }
                                    .testTag("repair_out_tag_${out.id}")
                            ) {
                                Text(
                                    text = when (out) {
                                        is MovNode -> "${out.sourceTag ?: out.sourceLiteral} → ${out.destTag}"
                                        is MathNode -> "${out.sourceATag ?: out.sourceALiteral} ${out.op.symbol} ${out.sourceBTag ?: out.sourceBLiteral} → ${out.destTag}"
                                        is JsrNode -> "-> ${out.targetRoutineName}"
                                        is SbrNode -> out.routineName
                                        is LblNode -> out.labelName
                                        is JmpNode -> "-> ${out.targetLabel}"
                                        is BslNode -> "${out.arrayTag} [${out.bitTag}, ${out.length}]"
                                        is SqoNode -> "${out.destTag} [${out.steps.size} steps]"
                                        is FflNode -> "${out.sourceTag} -> ${out.fifoTag}"
                                        is FfuNode -> "${out.fifoTag} -> ${out.destTag}"
                                        is PidNode -> "${out.loopTag} (${out.pvTag}/${out.spTag})"
                                        else -> out.tag
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = OffWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            IconButton(
                                onClick = { onRemoveOutput(out.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("repair_delete_out_${out.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove Output",
                                    tint = SteelMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAddOutput,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("repair_add_output_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = PanelAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (selectedRung.outputs.isNotEmpty()) "Add Parallel Output" else "Add Output",
                    color = PanelAmber
                )
            }
        }
    }
}

@Composable
private fun VerificationResultCard(
    result: TroubleshootingVerificationResult,
    starsEarned: Int,
    xpReward: Int,
    hasNextChallenge: Boolean,
    reviewTargets: List<com.logicalladder.ui.viewmodel.TroubleshootingReviewTarget> = emptyList(),
    onNextChallenge: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenMemory: () -> Unit = {}
) {
    val accent = if (result.passed) LogixGreen else FaultRed
    val container = if (result.passed) LogixGreenDim.copy(alpha = 0.55f) else FaultRedDim.copy(alpha = 0.5f)
    val starBadge = when (starsEarned) {
        3 -> "★★★ FIRST-TRY ACE"
        2 -> "★★☆ SOLID FIX"
        1 -> "★☆☆ FAULT CLEARED"
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("troubleshooting_verification_result")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            if (result.passed && starBadge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PanelAmberDim,
                    border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = starBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PanelAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (result.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = accent
                    )
                    Text(
                        text = result.summary,
                        style = MaterialTheme.typography.titleSmall,
                        color = OffWhiteText
                    )
                }
                if (result.passed) {
                    Surface(shape = RoundedCornerShape(8.dp), color = LogixGreen) {
                        Text(
                            text = "+$xpReward XP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.checks.forEach { check ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg.copy(alpha = 0.75f),
                        border = BorderStroke(
                            1.dp,
                            if (check.passed) LogixGreen.copy(alpha = 0.45f) else FaultRed.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = if (check.passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (check.passed) LogixGreen else FaultRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = check.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = check.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelMuted
                                )
                            }
                        }
                    }
                }
            }

            if (!result.passed && reviewTargets.isNotEmpty()) {
                Text(
                    text = "Revisit related concepts",
                    style = MaterialTheme.typography.labelMedium,
                    color = PanelAmber
                )
                reviewTargets.forEach { target ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${target.mnemonic} • ${target.fullName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OffWhiteText,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("troubleshoot_review_concept_${target.conceptId}")
                        )
                        if (target.lessonId != null) {
                            Text(
                                text = "Lesson",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndustrialCyan,
                                modifier = Modifier
                                    .clickable { onOpenLesson(target.lessonId) }
                                    .testTag("troubleshoot_open_lesson_${target.conceptId}")
                            )
                        }
                    }
                }
                Text(
                    text = "Drill in Memory Shield",
                    style = MaterialTheme.typography.labelMedium,
                    color = IndustrialCyan,
                    modifier = Modifier
                        .clickable(onClick = onOpenMemory)
                        .testTag("troubleshoot_open_memory")
                )
            }

            if (result.passed && hasNextChallenge) {
                Button(
                    onClick = onNextChallenge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndustrialCyan,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("troubleshooting_next_challenge_button")
                ) {
                    Text(
                        text = "Next Fault Challenge",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun flattenNodesFlat(nodes: List<LadderNode>): List<LadderNode> {
    val result = mutableListOf<LadderNode>()
    nodes.forEach { node ->
        when (node) {
            is ParallelBranchNode -> node.branches.forEach { result += flattenNodesFlat(it) }
            else -> result += node
        }
    }
    return result
}

private fun flattenEditableInputs(nodes: List<LadderNode>): List<FlattenedEditableInput> {
    val result = mutableListOf<FlattenedEditableInput>()
    fun walk(list: List<LadderNode>, inBranch: Boolean) {
        list.forEach { node ->
            when (node) {
                is XicNode -> result += FlattenedEditableInput(node.id, "XIC", node.tag, inBranch, isPolarityFlippable = true)
                is XioNode -> result += FlattenedEditableInput(node.id, "XIO", node.tag, inBranch, isPolarityFlippable = true)
                is OsrNode -> result += FlattenedEditableInput(node.id, "OSR", node.outputBitTag, inBranch, isPolarityFlippable = false)
                is OsfNode -> result += FlattenedEditableInput(node.id, "OSF", node.outputBitTag, inBranch, isPolarityFlippable = false)
                is OnsNode -> result += FlattenedEditableInput(node.id, "ONS", node.tag, inBranch, isPolarityFlippable = false)
                is GrtNode -> result += FlattenedEditableInput(node.id, "GRT>${node.threshold}", node.tag, inBranch, isPolarityFlippable = false, isNumericCompare = true)
                is LesNode -> result += FlattenedEditableInput(node.id, "LES<${node.threshold}", node.tag, inBranch, isPolarityFlippable = false, isNumericCompare = true)
                is EquNode -> result += FlattenedEditableInput(node.id, "EQU=${node.compareValue}", node.tag, inBranch, isPolarityFlippable = false, isNumericCompare = true)
                is LimNode -> result += FlattenedEditableInput(node.id, "LIM(${node.lowLimit}..${node.highLimit})", node.tag, inBranch, isPolarityFlippable = false, isNumericCompare = true)
                is ParallelBranchNode -> node.branches.forEach { leg -> walk(leg, inBranch = true) }
                is OutputInstruction -> Unit
            }
        }
    }
    walk(nodes, inBranch = false)
    return result
}

private fun outputMnemonic(out: OutputInstruction): String = when (out) {
    is OteNode -> "OTE"
    is OtlNode -> "OTL"
    is OtuNode -> "OTU"
    is TonNode -> "TON"
    is TofNode -> "TOF"
    is RtoNode -> "RTO"
    is CtuNode -> "CTU"
    is CtdNode -> "CTD"
    is ResNode -> "RES"
    is MovNode -> "MOV"
    is MathNode -> out.op.mnemonic
    is JsrNode -> "JSR"
    is SbrNode -> "SBR"
    is LblNode -> "LBL"
    is JmpNode -> "JMP"
    is BslNode -> "BSL"
    is SqoNode -> "SQO"
    is FflNode -> "FFL"
    is FfuNode -> "FFU"
    is PidNode -> "PID"
}
