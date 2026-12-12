package com.logicalladder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CounterData
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.FifoData
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LadderValidationIssue
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.OutputInstruction
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidData
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SequencerData
import com.logicalladder.plc.ShiftRegisterData
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TimerData
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.InactiveWire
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LadderCanvasCard(
    program: LadderProgram,
    snapshot: PlcSnapshot,
    modifier: Modifier = Modifier,
    routineId: String = LadderProgram.MAIN_ROUTINE_ID,
    highlightedRungIndex: Int? = null,
    selectedRungIndex: Int? = null,
    onSelectRung: ((Int) -> Unit)? = null,
    onNodeClick: ((Int, LadderNode) -> Unit)? = null,
    isDropTargetActive: Boolean = false,
    validationIssues: List<LadderValidationIssue> = emptyList()
) {
    val activeRoutine = program.allRoutines().firstOrNull { it.id == routineId }
    val displayRungs = activeRoutine?.rungs ?: program.rungs
    val routineEnergizedNodes = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
        snapshot.energizedNodeIds
    } else {
        snapshot.energizedSubroutineNodes[routineId].orEmpty()
    }
    val routineEnergizedRungs = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
        snapshot.energizedRungIndices
    } else {
        snapshot.energizedSubroutineRungs[routineId].orEmpty()
    }

    val hasErrorIssue = validationIssues.any { it.severity == ValidationSeverity.ERROR }
    val issueSignature = remember(validationIssues) {
        validationIssues.joinToString("|") { it.id }
    }
    var isWarningOverlayExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(issueSignature) {
        isWarningOverlayExpanded = validationIssues.isNotEmpty()
    }

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isDropTargetActive -> LogixGreen
            hasErrorIssue -> FaultRed.copy(alpha = 0.75f)
            validationIssues.isNotEmpty() -> PanelAmber.copy(alpha = 0.75f)
            else -> BorderSlate
        },
        animationSpec = tween(140),
        label = "dropCardBorder"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isDropTargetActive) LogixGreenDim.copy(alpha = 0.25f) else GunmetalSurface,
        border = BorderStroke(if (isDropTargetActive) 2.dp else 1.dp, cardBorderColor)
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
                        program.title
                    } else {
                        "${program.title} • ${activeRoutine?.name ?: routineId}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (validationIssues.isNotEmpty()) {
                        LadderWarningBadge(
                            issues = validationIssues,
                            isExpanded = isWarningOverlayExpanded,
                            onToggleExpanded = {
                                isWarningOverlayExpanded = !isWarningOverlayExpanded
                            }
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isDropTargetActive) LogixGreen else LogixGreenDim
                    ) {
                        Text(
                            text = if (isDropTargetActive) "DROP PATTERN HERE" else "LIVE FLOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDropTargetActive) ObsidianBg else LogixGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .border(
                            width = if (isDropTargetActive) 1.5.dp else 1.dp,
                            color = if (isDropTargetActive) LogixGreen.copy(alpha = 0.7f) else BorderSlate,
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    val minCanvasWidth = (maxWidth - 20.dp).coerceAtLeast(260.dp)
                    val maxCommentWidth = (minCanvasWidth - 118.dp).coerceAtLeast(120.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp, horizontal = 10.dp)
                    ) {
                        // IntrinsicSize.Max aligns all rungs' right power rails (L2) into one straight vertical line
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .width(IntrinsicSize.Max)
                                .widthIn(min = minCanvasWidth)
                        ) {
                            // L1 / L2 Rail Header Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "L1 (+24V)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = LogixGreen
                                )
                                Text(
                                    text = "POWER FLOW BUS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = SteelMuted
                                )
                                Text(
                                    text = "L2 (COM)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = SteelMuted
                                )
                            }

                            displayRungs.forEach { rung ->
                                val rungIssues = validationIssues.filter {
                                    rung.index in it.rungIndices
                                }
                                RungRow(
                                    rung = rung,
                                    snapshot = snapshot,
                                    energizedNodeIds = routineEnergizedNodes,
                                    energizedRungIndices = routineEnergizedRungs,
                                    maxCommentWidth = maxCommentWidth,
                                    isSelected = selectedRungIndex == rung.index,
                                    isHighlighted = highlightedRungIndex == rung.index,
                                    rungIssues = rungIssues,
                                    onSelect = onSelectRung?.let { cb -> { cb(rung.index) } },
                                    onNodeClick = onNodeClick?.let { cb -> { node -> cb(rung.index, node) } }
                                )
                            }
                        }
                    }
                }

                // Floating Warning Overlay anchored over the ladder canvas
                LadderWarningOverlay(
                    issues = validationIssues,
                    visible = isWarningOverlayExpanded && !isDropTargetActive,
                    onDismiss = { isWarningOverlayExpanded = false },
                    onSelectRung = { idx ->
                        onSelectRung?.invoke(idx)
                        isWarningOverlayExpanded = false
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PowerLegendDot(color = LogixGreen, label = "Power Flow")
                PowerLegendDot(color = IndustrialCyan, label = "Instruction True")
                PowerLegendDot(color = InactiveWire, label = "Blocked")
                if (validationIssues.isNotEmpty()) {
                    PowerLegendDot(
                        color = if (hasErrorIssue) FaultRed else PanelAmber,
                        label = "${validationIssues.size} Logic Alert${if (validationIssues.size > 1) "s" else ""}"
                    )
                }
                if (onNodeClick != null) {
                    Text(
                        text = "• Tap symbol to edit",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = IndustrialCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerLegendDot(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SteelMuted
        )
    }
}

@Composable
private fun RungRow(
    rung: LadderRung,
    snapshot: PlcSnapshot,
    energizedNodeIds: Set<String>,
    energizedRungIndices: Set<Int>,
    maxCommentWidth: Dp,
    isSelected: Boolean,
    isHighlighted: Boolean = false,
    rungIssues: List<LadderValidationIssue> = emptyList(),
    onSelect: (() -> Unit)?,
    onNodeClick: ((LadderNode) -> Unit)? = null
) {
    val rungTrue = rung.index in energizedRungIndices
    val hasRungError = rungIssues.any { it.severity == ValidationSeverity.ERROR }
    val hasRungWarning = rungIssues.isNotEmpty()
    val railColor by animateColorAsState(
        targetValue = if (rungTrue) LogixGreen else InactiveWire,
        animationSpec = tween(140),
        label = "rungRail"
    )

    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .then(
            when {
                isHighlighted -> Modifier
                    .background(PanelAmberDim.copy(alpha = 0.28f))
                    .border(2.dp, PanelAmber, RoundedCornerShape(10.dp))
                hasRungError -> Modifier
                    .background(FaultRedDim.copy(alpha = 0.22f))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = FaultRed.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp)
                    )
                hasRungWarning -> Modifier
                    .background(PanelAmberDim.copy(alpha = 0.18f))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = PanelAmber.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp)
                    )
                isSelected -> Modifier
                    .background(IndustrialCyanDim.copy(alpha = 0.25f))
                    .border(1.dp, IndustrialCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                else -> Modifier
            }
        )
        .then(
            if (onSelect != null) {
                Modifier
                    .clickable(onClick = onSelect)
                    .testTag("ladder_rung_${rung.index}")
            } else {
                Modifier
            }
        )
        .padding(horizontal = if (isSelected || isHighlighted || hasRungWarning || onSelect != null) 6.dp else 0.dp, vertical = 4.dp)

    Column(modifier = rowModifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isSelected) IndustrialCyanDim else RecessedRail
                ) {
                    Text(
                        text = rung.index.toString().padStart(4, '0'),
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (hasRungWarning) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (hasRungError) FaultRedDim else PanelAmberDim,
                        border = BorderStroke(1.dp, if (hasRungError) FaultRed else PanelAmber)
                    ) {
                        Text(
                            text = if (hasRungError) "ERR" else "WARN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (hasRungError) FaultRed else PanelAmber,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = rung.comment,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = maxCommentWidth)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (rungTrue) LogixGreenDim else RecessedRail,
                border = BorderStroke(1.dp, if (rungTrue) LogixGreen.copy(alpha = 0.6f) else BorderSlate)
            ) {
                Text(
                    text = if (rungTrue) "RUNG TRUE" else "BLOCKED",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (rungTrue) LogixGreen else SteelMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Top-aligned main horizontal bus at y = 34.dp so parallel branches drop DOWN only (never upward)
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left Power Rail L1 (always live)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(LogixGreen, RoundedCornerShape(2.dp))
            )

            WireSegment(
                isEnergized = true,
                onMainRail = true,
                modifier = Modifier.width(12.dp)
            )

            // Input Nodes with sequential incoming power propagation along the straight top rail
            var incomingPower = true
            rung.inputs.forEachIndexed { idx, node ->
                LadderNodeView(
                    rungIndex = rung.index,
                    node = node,
                    incomingPower = incomingPower,
                    snapshot = snapshot,
                    energizedNodeIds = energizedNodeIds,
                    onNodeClick = onNodeClick
                )
                val nodeEnergized = node.id in energizedNodeIds
                incomingPower = nodeEnergized
                if (idx < rung.inputs.lastIndex) {
                    WireSegment(
                        isEnergized = nodeEnergized,
                        onMainRail = true,
                        modifier = Modifier.width(10.dp)
                    )
                }
            }

            // Expanding bus wire connecting instructions cleanly to OTE/outputs along y = 34.dp
            WireSegment(
                isEnergized = rungTrue,
                onMainRail = true,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 20.dp)
            )

            // Output Nodes: single output inline; 2+ outputs rendered as downward parallel output branches
            if (rung.outputs.size <= 1) {
                rung.outputs.forEach { output ->
                    OutputInstructionView(
                        rungIndex = rung.index,
                        output = output,
                        isRungTrue = rungTrue,
                        snapshot = snapshot,
                        onNodeClick = onNodeClick
                    )
                }
            } else {
                ParallelOutputsView(
                    rungIndex = rung.index,
                    outputs = rung.outputs,
                    isRungTrue = rungTrue,
                    snapshot = snapshot,
                    onNodeClick = onNodeClick
                )
            }

            WireSegment(
                isEnergized = rungTrue,
                onMainRail = true,
                modifier = Modifier.width(12.dp)
            )

            // Right Power Rail L2
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(railColor, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun LadderNodeView(
    rungIndex: Int,
    node: LadderNode,
    incomingPower: Boolean,
    snapshot: PlcSnapshot,
    energizedNodeIds: Set<String>,
    onNodeClick: ((LadderNode) -> Unit)? = null
) {
    val tapModifier = if (onNodeClick != null) {
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onNodeClick(node) }
            .testTag("canvas_node_${rungIndex}_${node.id}")
    } else {
        Modifier
    }

    when (node) {
        is XicNode -> ContactSymbolView(
            tag = node.tag,
            mnemonic = "XIC",
            isClosedSymbol = true,
            incomingPower = incomingPower,
            isEnergized = node.id in energizedNodeIds,
            instructionTrue = node.id in snapshot.trueInstructionIds,
            tagValue = readSnapshotTag(snapshot, node.tag),
            isForced = node.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is XioNode -> ContactSymbolView(
            tag = node.tag,
            mnemonic = "XIO",
            isClosedSymbol = false,
            incomingPower = incomingPower,
            isEnergized = node.id in energizedNodeIds,
            instructionTrue = node.id in snapshot.trueInstructionIds,
            tagValue = readSnapshotTag(snapshot, node.tag),
            isForced = node.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is OsrNode -> OneShotSymbolView(
            mnemonicBadge = "[OSR ↑]",
            topLabel = node.outputBitTag,
            footerLabel = "SB:${node.storageTag}",
            incomingPower = incomingPower,
            isEnergized = node.id in energizedNodeIds,
            instructionTrue = node.id in snapshot.trueInstructionIds,
            outputBitValue = snapshot.boolTags[node.outputBitTag] ?: false,
            isForced = node.outputBitTag in snapshot.forcedBoolTags || node.storageTag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is OsfNode -> OneShotSymbolView(
            mnemonicBadge = "[OSF ↓]",
            topLabel = node.outputBitTag,
            footerLabel = "SB:${node.storageTag}",
            incomingPower = incomingPower,
            isEnergized = node.id in energizedNodeIds,
            instructionTrue = node.id in snapshot.trueInstructionIds,
            outputBitValue = snapshot.boolTags[node.outputBitTag] ?: false,
            isForced = node.outputBitTag in snapshot.forcedBoolTags || node.storageTag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is OnsNode -> OneShotSymbolView(
            mnemonicBadge = "[ONS ↑]",
            topLabel = node.tag,
            footerLabel = "ONE-SHOT",
            incomingPower = incomingPower,
            isEnergized = node.id in energizedNodeIds,
            instructionTrue = node.id in snapshot.trueInstructionIds,
            outputBitValue = snapshot.boolTags[node.tag] ?: false,
            isForced = node.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is GrtNode -> {
            val isPct = isPercentAnalogTag(snapshot, node.tag)
            CompareBlockView(
                mnemonic = "GRT",
                tag = node.tag,
                operatorSymbol = ">",
                threshold = node.threshold,
                actualValue = readNumericSnapshotTag(snapshot, node.tag),
                unitSuffix = if (isPct) "%" else "",
                isEnergized = node.id in energizedNodeIds,
                instructionTrue = node.id in snapshot.trueInstructionIds,
                modifier = tapModifier
            )
        }
        is LesNode -> {
            val isPct = isPercentAnalogTag(snapshot, node.tag)
            CompareBlockView(
                mnemonic = "LES",
                tag = node.tag,
                operatorSymbol = "<",
                threshold = node.threshold,
                actualValue = readNumericSnapshotTag(snapshot, node.tag),
                unitSuffix = if (isPct) "%" else "",
                isEnergized = node.id in energizedNodeIds,
                instructionTrue = node.id in snapshot.trueInstructionIds,
                modifier = tapModifier
            )
        }
        is EquNode -> {
            val isPct = isPercentAnalogTag(snapshot, node.tag)
            CompareBlockView(
                mnemonic = "EQU",
                tag = node.tag,
                operatorSymbol = "==",
                threshold = node.compareValue,
                actualValue = readNumericSnapshotTag(snapshot, node.tag),
                unitSuffix = if (isPct) "%" else "",
                isEnergized = node.id in energizedNodeIds,
                instructionTrue = node.id in snapshot.trueInstructionIds,
                modifier = tapModifier
            )
        }
        is LimNode -> {
            val isPct = isPercentAnalogTag(snapshot, node.tag)
            LimitBlockView(
                tag = node.tag,
                lowLimit = node.lowLimit,
                highLimit = node.highLimit,
                actualValue = readNumericSnapshotTag(snapshot, node.tag),
                unitSuffix = if (isPct) "%" else "",
                isEnergized = node.id in energizedNodeIds,
                instructionTrue = node.id in snapshot.trueInstructionIds,
                modifier = tapModifier
            )
        }
        is ParallelBranchNode -> ParallelBranchView(
            rungIndex = rungIndex,
            branchNode = node,
            incomingPower = incomingPower,
            snapshot = snapshot,
            energizedNodeIds = energizedNodeIds,
            onNodeClick = onNodeClick
        )
        is OutputInstruction -> OutputInstructionView(
            rungIndex = rungIndex,
            output = node,
            isRungTrue = node.id in energizedNodeIds,
            snapshot = snapshot,
            onNodeClick = onNodeClick
        )
    }
}

/**
 * Fixed vertical rhythm:
 * 18.dp top tag label + 32.dp symbol canvas (wire at exact 16.dp center) + 18.dp bottom badge = 68.dp total.
 * Left lead wire reflects incomingPower; brackets & right lead wire reflect outgoing isEnergized continuity.
 */
@Composable
private fun ContactSymbolView(
    tag: String,
    mnemonic: String,
    isClosedSymbol: Boolean,
    incomingPower: Boolean,
    isEnergized: Boolean,
    instructionTrue: Boolean,
    tagValue: Boolean,
    isForced: Boolean = false,
    modifier: Modifier = Modifier
) {
    val leftWireColor by animateColorAsState(
        targetValue = if (incomingPower) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "leftContactWire"
    )
    val rightWireColor by animateColorAsState(
        targetValue = if (isEnergized) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "rightContactWire"
    )
    val bracketColor by animateColorAsState(
        targetValue = when {
            isEnergized -> LogixGreen
            instructionTrue -> IndustrialCyan
            else -> InactiveWire
        },
        animationSpec = tween(120),
        label = "contactBrackets"
    )
    val badgeBg = when {
        isEnergized -> LogixGreenDim
        instructionTrue -> IndustrialCyanDim
        else -> RecessedRail
    }
    val badgeFg = when {
        isEnergized -> LogixGreen
        instructionTrue -> IndustrialCyan
        else -> SteelMuted
    }
    val tagColor = when {
        isEnergized -> LogixGreen
        instructionTrue -> IndustrialCyan
        else -> OffWhiteText
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 92.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(18.dp)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = tagColor,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            val midY = size.height / 2f
            val center = size.width / 2f
            val gap = 11.dp.toPx()
            val leftBarX = center - gap
            val rightBarX = center + gap
            val stroke = 3.dp.toPx()

            // Left lead carries incoming power up to the contact
            if (incomingPower) {
                drawLine(LogixGreen.copy(alpha = 0.24f), Offset(0f, midY), Offset(leftBarX, midY), 7.dp.toPx(), StrokeCap.Butt)
            }
            drawLine(leftWireColor, Offset(0f, midY), Offset(leftBarX, midY), stroke, StrokeCap.Butt)

            // Subtle conductive bridge across the contact gap when energized
            if (isEnergized) {
                drawLine(
                    color = LogixGreen.copy(alpha = 0.4f),
                    start = Offset(leftBarX, midY),
                    end = Offset(rightBarX, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            // Right lead carries power out only if contact passes continuity
            if (isEnergized) {
                drawLine(LogixGreen.copy(alpha = 0.24f), Offset(rightBarX, midY), Offset(size.width, midY), 7.dp.toPx(), StrokeCap.Butt)
            }
            drawLine(rightWireColor, Offset(rightBarX, midY), Offset(size.width, midY), stroke, StrokeCap.Butt)

            val barHalf = 11.dp.toPx()
            val lip = 5.dp.toPx()

            // Left bracket ]
            drawLine(bracketColor, Offset(leftBarX, midY - barHalf), Offset(leftBarX, midY + barHalf), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(leftBarX - lip, midY - barHalf), Offset(leftBarX, midY - barHalf), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(leftBarX - lip, midY + barHalf), Offset(leftBarX, midY + barHalf), stroke, StrokeCap.Round)

            // Right bracket [
            drawLine(bracketColor, Offset(rightBarX, midY - barHalf), Offset(rightBarX, midY + barHalf), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(rightBarX, midY - barHalf), Offset(rightBarX + lip, midY - barHalf), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(rightBarX, midY + barHalf), Offset(rightBarX + lip, midY + barHalf), stroke, StrokeCap.Round)

            // Diagonal slash for XIO ]/[
            if (!isClosedSymbol) {
                drawLine(
                    color = bracketColor,
                    start = Offset(leftBarX + 3.dp.toPx(), midY + barHalf * 0.9f),
                    end = Offset(rightBarX - 3.dp.toPx(), midY - barHalf * 0.9f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = mnemonic,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = if (tagValue) "1" else "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (tagValue) IndustrialCyan else SteelMuted
                )
                if (isForced) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = PanelAmberDim,
                        border = BorderStroke(0.75.dp, PanelAmber)
                    ) {
                        Text(
                            text = "FRC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PanelAmber,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneShotSymbolView(
    mnemonicBadge: String,
    topLabel: String,
    footerLabel: String,
    incomingPower: Boolean,
    isEnergized: Boolean,
    instructionTrue: Boolean,
    outputBitValue: Boolean,
    isForced: Boolean,
    modifier: Modifier = Modifier
) {
    val active = isEnergized || outputBitValue
    val boxBorderColor by animateColorAsState(
        targetValue = when {
            isForced -> PanelAmber
            isEnergized -> LogixGreen
            instructionTrue -> IndustrialCyan
            incomingPower -> IndustrialCyan.copy(alpha = 0.7f)
            else -> BorderSlate
        },
        animationSpec = tween(120),
        label = "osrBorder"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 104.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(18.dp)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (active) LogixGreen else OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            WireSegment(
                isEnergized = incomingPower,
                modifier = Modifier.width(10.dp)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (active) LogixGreenDim else ElevatedCard,
                border = BorderStroke(1.5.dp, boxBorderColor),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = mnemonicBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (active) LogixGreen else IndustrialCyan,
                        maxLines = 1
                    )
                }
            }
            WireSegment(
                isEnergized = isEnergized,
                modifier = Modifier.width(10.dp)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = footerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = SteelMuted,
                    maxLines = 1
                )
                if (isForced) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = PanelAmberDim,
                        border = BorderStroke(0.75.dp, PanelAmber)
                    ) {
                        Text(
                            text = "FRC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PanelAmber,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Traditional RSLogix / Studio 5000 downward parallel branch layout:
 * Branch 0 sits inline on the straight main rung bus (y = 34.dp), while branches 1..N drop
 * DOWN beneath the main line and return vertically back up to the main rail.
 */
@Composable
private fun ParallelBranchView(
    rungIndex: Int,
    branchNode: ParallelBranchNode,
    incomingPower: Boolean,
    snapshot: PlcSnapshot,
    energizedNodeIds: Set<String>,
    onNodeClick: ((LadderNode) -> Unit)? = null
) {
    val branchSpacing = 8.dp
    val branchHeightsPx = remember(branchNode.branches.size) {
        mutableStateListOf<Int>().apply {
            repeat(branchNode.branches.size) { add(0) }
        }
    }

    val branchOutputs = branchNode.branches.map { branch ->
        incomingPower && branch.isNotEmpty() && (branch.last().id in energizedNodeIds)
    }
    val lowestEnergizedLowerIdx = branchOutputs.indices
        .filter { idx -> idx >= 1 && branchOutputs[idx] }
        .maxOrNull()

    val leftRailColor by animateColorAsState(
        targetValue = if (incomingPower) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "leftBranchRail"
    )
    val lowerReturnColor by animateColorAsState(
        targetValue = if (lowestEnergizedLowerIdx != null) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "lowerBranchReturnRail"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(branchSpacing),
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .drawBehind {
                val stroke = 3.dp.toPx()
                val wireOffsetPx = 34.dp.toPx()
                val spacingPx = branchSpacing.toPx()
                val defaultRowHeightPx = 68.dp.toPx()

                fun branchWireY(index: Int): Float {
                    var top = 0f
                    for (i in 0 until index) {
                        val h = branchHeightsPx.getOrNull(i)?.takeIf { it > 0 }?.toFloat()
                            ?: defaultRowHeightPx
                        top += h + spacingPx
                    }
                    return top + wireOffsetPx
                }

                if (branchNode.branches.size >= 2 && size.height > wireOffsetPx * 2f) {
                    val topY = wireOffsetPx
                    val bottomY = branchWireY(branchNode.branches.lastIndex)
                        .coerceAtMost(size.height - wireOffsetPx)
                    val leftX = stroke / 2f
                    val rightX = size.width - stroke / 2f

                    // Left vertical splitter drops DOWN from the straight main rung rail (topY)
                    drawLine(
                        color = leftRailColor,
                        start = Offset(leftX, topY),
                        end = Offset(leftX, bottomY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Square
                    )

                    // Right vertical return rail: base inactive line from topY down to bottomY
                    drawLine(
                        color = InactiveWire,
                        start = Offset(rightX, topY),
                        end = Offset(rightX, bottomY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Square
                    )

                    // Energized return path upward from the lowest energized lower branch back to topY
                    if (lowestEnergizedLowerIdx != null) {
                        val returnStartY = branchWireY(lowestEnergizedLowerIdx)
                            .coerceIn(topY, bottomY)
                        drawLine(
                            color = lowerReturnColor.copy(alpha = 0.24f),
                            start = Offset(rightX, returnStartY),
                            end = Offset(rightX, topY),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Square
                        )
                        drawLine(
                            color = lowerReturnColor,
                            start = Offset(rightX, returnStartY),
                            end = Offset(rightX, topY),
                            strokeWidth = stroke,
                            cap = StrokeCap.Square
                        )
                    }
                }
            }
    ) {
        branchNode.branches.forEachIndexed { bIdx, branch ->
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (bIdx < branchHeightsPx.size && branchHeightsPx[bIdx] != sz.height) {
                            branchHeightsPx[bIdx] = sz.height
                        }
                    }
            ) {
                WireSegment(
                    isEnergized = incomingPower,
                    onMainRail = true,
                    modifier = Modifier.width(10.dp)
                )
                var branchPower = incomingPower
                branch.forEachIndexed { idx, node ->
                    LadderNodeView(
                        rungIndex = rungIndex,
                        node = node,
                        incomingPower = branchPower,
                        snapshot = snapshot,
                        energizedNodeIds = energizedNodeIds,
                        onNodeClick = onNodeClick
                    )
                    val nodeOut = node.id in energizedNodeIds
                    branchPower = nodeOut
                    if (idx < branch.lastIndex) {
                        WireSegment(
                            isEnergized = nodeOut,
                            onMainRail = true,
                            modifier = Modifier.width(8.dp)
                        )
                    }
                }
                // Stretch trailing wire so shorter branches meet the right return rail cleanly
                WireSegment(
                    isEnergized = branchPower,
                    onMainRail = true,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun OutputInstructionView(
    rungIndex: Int,
    output: OutputInstruction,
    isRungTrue: Boolean,
    snapshot: PlcSnapshot,
    onNodeClick: ((LadderNode) -> Unit)? = null
) {
    val tapModifier = if (onNodeClick != null) {
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onNodeClick(output) }
            .testTag("canvas_node_${rungIndex}_${output.id}")
    } else {
        Modifier
    }

    when (output) {
        is OteNode -> CoilSymbolView(
            tag = output.tag,
            centerText = "",
            mnemonic = "OTE",
            isRungEnergized = isRungTrue,
            tagState = snapshot.boolTags[output.tag] ?: false,
            isForced = output.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is OtlNode -> CoilSymbolView(
            tag = output.tag,
            centerText = "L",
            mnemonic = "OTL",
            isRungEnergized = isRungTrue,
            tagState = snapshot.boolTags[output.tag] ?: false,
            isForced = output.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is OtuNode -> CoilSymbolView(
            tag = output.tag,
            centerText = "U",
            mnemonic = "OTU",
            isRungEnergized = isRungTrue,
            tagState = snapshot.boolTags[output.tag] ?: false,
            isForced = output.tag in snapshot.forcedBoolTags,
            modifier = tapModifier
        )
        is ResNode -> CoilSymbolView(
            tag = output.tag,
            centerText = "RES",
            mnemonic = "RES",
            isRungEnergized = isRungTrue,
            tagState = isRungTrue,
            isForced = false,
            modifier = tapModifier
        )
        is TonNode -> TimerBlockView(
            title = "TON",
            tag = output.tag,
            timer = snapshot.timers[output.tag] ?: TimerData(output.presetMs),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is TofNode -> TimerBlockView(
            title = "TOF",
            tag = output.tag,
            timer = snapshot.timers[output.tag] ?: TimerData(output.presetMs),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is RtoNode -> TimerBlockView(
            title = "RTO",
            tag = output.tag,
            timer = snapshot.timers[output.tag] ?: TimerData(output.presetMs, isRetentive = true),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is CtuNode -> CounterBlockView(
            title = "CTU",
            tag = output.tag,
            counter = snapshot.counters[output.tag] ?: CounterData(output.presetCount),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is CtdNode -> CounterBlockView(
            title = "CTD",
            tag = output.tag,
            counter = snapshot.counters[output.tag] ?: CounterData(output.presetCount),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is MovNode -> {
            val srcVal = output.sourceTag?.let { readNumericSnapshotTag(snapshot, it) } ?: output.sourceLiteral
            val dstVal = readNumericSnapshotTag(snapshot, output.destTag)
            MoveBlockView(
                sourceLabel = output.sourceTag?.let { "$it ($srcVal)" } ?: output.sourceLiteral.toString(),
                destTag = output.destTag,
                destValue = dstVal,
                isRungTrue = isRungTrue,
                modifier = tapModifier
            )
        }
        is MathNode -> {
            val valA = output.sourceATag?.let { readNumericSnapshotTag(snapshot, it) } ?: output.sourceALiteral
            val valB = output.sourceBTag?.let { readNumericSnapshotTag(snapshot, it) } ?: output.sourceBLiteral
            val dstVal = readNumericSnapshotTag(snapshot, output.destTag)
            MathBlockView(
                mnemonic = output.op.mnemonic,
                symbol = output.op.symbol,
                sourceALabel = output.sourceATag?.let { "$it ($valA)" } ?: output.sourceALiteral.toString(),
                sourceBLabel = output.sourceBTag?.let { "$it ($valB)" } ?: output.sourceBLiteral.toString(),
                destTag = output.destTag,
                destValue = dstVal,
                isRungTrue = isRungTrue,
                modifier = tapModifier
            )
        }
        is JsrNode -> FlowControlBlockView(
            mnemonic = "JSR",
            primaryLabel = output.targetRoutineName,
            secondaryLabel = "Call Subroutine",
            isRungTrue = isRungTrue,
            accentColor = IndustrialCyan,
            modifier = tapModifier
        )
        is SbrNode -> FlowControlBlockView(
            mnemonic = "SBR",
            primaryLabel = output.routineName,
            secondaryLabel = "Routine Entry",
            isRungTrue = isRungTrue,
            accentColor = LogixGreen,
            modifier = tapModifier
        )
        is LblNode -> FlowControlBlockView(
            mnemonic = "LBL",
            primaryLabel = output.labelName,
            secondaryLabel = "Jump Target",
            isRungTrue = isRungTrue,
            accentColor = IndustrialCyan,
            modifier = tapModifier
        )
        is JmpNode -> FlowControlBlockView(
            mnemonic = "JMP",
            primaryLabel = output.targetLabel,
            secondaryLabel = "Jump to Label",
            isRungTrue = isRungTrue,
            accentColor = PanelAmber,
            modifier = tapModifier
        )
        is BslNode -> BslBlockView(
            node = output,
            data = snapshot.shiftRegisters[output.arrayTag] ?: ShiftRegisterData(length = output.length),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is SqoNode -> SqoBlockView(
            node = output,
            data = snapshot.sequencers[output.sequencerTag] ?: SequencerData(length = output.steps.size, mask = output.mask, steps = output.steps),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is FflNode -> FifoBlockView(
            mnemonic = "FFL",
            fifoTag = output.fifoTag,
            endpointTag = "SRC: ${output.sourceTag}",
            data = snapshot.fifos[output.fifoTag] ?: FifoData(capacity = output.capacity),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is FfuNode -> FifoBlockView(
            mnemonic = "FFU",
            fifoTag = output.fifoTag,
            endpointTag = "DST: ${output.destTag}",
            data = snapshot.fifos[output.fifoTag] ?: FifoData(capacity = output.capacity),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
        is PidNode -> PidBlockView(
            node = output,
            data = snapshot.pidLoops[output.loopTag] ?: PidData(kp = output.kp, ki = output.ki, kd = output.kd),
            isRungTrue = isRungTrue,
            modifier = tapModifier
        )
    }
}

/**
 * Traditional RSLogix / Studio 5000 downward parallel output branches:
 * Output 0 stays aligned with the main rung rail (y = 34.dp), while outputs 1..N
 * drop DOWN vertically and return to the L2 collector rail.
 */
@Composable
private fun ParallelOutputsView(
    rungIndex: Int,
    outputs: List<OutputInstruction>,
    isRungTrue: Boolean,
    snapshot: PlcSnapshot,
    onNodeClick: ((LadderNode) -> Unit)? = null
) {
    val branchSpacing = 8.dp
    val rowHeightsPx = remember(outputs.size) {
        mutableStateListOf<Int>().apply {
            repeat(outputs.size) { add(0) }
        }
    }
    val railColor by animateColorAsState(
        targetValue = if (isRungTrue) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "parallelOutputsRail"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(branchSpacing),
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .testTag("parallel_outputs_rung_$rungIndex")
            .drawBehind {
                val stroke = 3.dp.toPx()
                val wireOffsetPx = 34.dp.toPx()
                val spacingPx = branchSpacing.toPx()
                val defaultRowHeightPx = 68.dp.toPx()

                fun outputWireY(index: Int): Float {
                    var top = 0f
                    for (i in 0 until index) {
                        val h = rowHeightsPx.getOrNull(i)?.takeIf { it > 0 }?.toFloat()
                            ?: defaultRowHeightPx
                        top += h + spacingPx
                    }
                    return top + wireOffsetPx
                }

                if (outputs.size >= 2 && size.height > wireOffsetPx * 2f) {
                    val topY = wireOffsetPx
                    val bottomY = outputWireY(outputs.lastIndex)
                        .coerceAtMost(size.height - wireOffsetPx)
                    val leftX = stroke / 2f
                    val rightX = size.width - stroke / 2f

                    if (isRungTrue) {
                        drawLine(
                            color = LogixGreen.copy(alpha = 0.24f),
                            start = Offset(leftX, topY),
                            end = Offset(leftX, bottomY),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Square
                        )
                        drawLine(
                            color = LogixGreen.copy(alpha = 0.24f),
                            start = Offset(rightX, topY),
                            end = Offset(rightX, bottomY),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Square
                        )
                    }

                    drawLine(
                        color = railColor,
                        start = Offset(leftX, topY),
                        end = Offset(leftX, bottomY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Square
                    )
                    drawLine(
                        color = railColor,
                        start = Offset(rightX, topY),
                        end = Offset(rightX, bottomY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Square
                    )
                }
            }
    ) {
        outputs.forEachIndexed { idx, output ->
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (idx < rowHeightsPx.size && rowHeightsPx[idx] != sz.height) {
                            rowHeightsPx[idx] = sz.height
                        }
                    }
            ) {
                WireSegment(
                    isEnergized = isRungTrue,
                    onMainRail = true,
                    modifier = Modifier.width(10.dp)
                )
                OutputInstructionView(
                    rungIndex = rungIndex,
                    output = output,
                    isRungTrue = isRungTrue,
                    snapshot = snapshot,
                    onNodeClick = onNodeClick
                )
                WireSegment(
                    isEnergized = isRungTrue,
                    onMainRail = true,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun CoilSymbolView(
    tag: String,
    centerText: String,
    mnemonic: String,
    isRungEnergized: Boolean,
    tagState: Boolean,
    isForced: Boolean = false,
    modifier: Modifier = Modifier
) {
    val active = isRungEnergized || tagState
    val wireColor by animateColorAsState(
        targetValue = if (isRungEnergized) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "coilWire"
    )
    val ringColor = when {
        isForced -> PanelAmber
        isRungEnergized -> LogixGreen
        tagState -> IndustrialCyan
        else -> InactiveWire
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 92.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(18.dp)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (active) LogixGreen else OffWhiteText,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
            ) {
                val midY = size.height / 2f
                val cx = size.width / 2f
                val radius = 12.dp.toPx()
                val stroke = 3.dp.toPx()

                if (isRungEnergized) {
                    drawLine(LogixGreen.copy(alpha = 0.24f), Offset(0f, midY), Offset(cx - radius, midY), 7.dp.toPx(), StrokeCap.Butt)
                    drawLine(LogixGreen.copy(alpha = 0.24f), Offset(cx + radius, midY), Offset(size.width, midY), 7.dp.toPx(), StrokeCap.Butt)
                }
                drawLine(wireColor, Offset(0f, midY), Offset(cx - radius, midY), stroke, StrokeCap.Butt)
                drawLine(wireColor, Offset(cx + radius, midY), Offset(size.width, midY), stroke, StrokeCap.Butt)

                if (tagState) {
                    drawCircle(color = LogixGreenDim, radius = radius, center = Offset(cx, midY))
                }
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = Offset(cx, midY),
                    style = Stroke(width = stroke)
                )
            }
            if (centerText.isNotEmpty()) {
                Text(
                    text = centerText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (centerText.length > 1) 8.sp else 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (active) LogixGreen else OffWhiteText
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (tagState) LogixGreenDim else RecessedRail
                ) {
                    Text(
                        text = mnemonic,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (tagState) LogixGreen else SteelMuted,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = if (tagState) "1" else "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (tagState) LogixGreen else SteelMuted
                )
                if (isForced) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = PanelAmberDim,
                        border = BorderStroke(0.75.dp, PanelAmber)
                    ) {
                        Text(
                            text = "FRC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PanelAmber,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerBlockView(
    title: String,
    tag: String,
    timer: TimerData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        timer.dn -> LogixGreen
        timer.tt -> PanelAmber
        isRungTrue -> IndustrialCyan
        else -> BorderSlate
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(160.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialCyan
                    )
                    if (timer.isRetentive || title == "RTO") {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = PanelAmberDim
                        ) {
                            Text(
                                text = "RET",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = PanelAmber,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "PRE: ${timer.presetMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Text(
                text = "ACC: ${timer.accMs}ms",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (timer.tt) PanelAmber else if (timer.dn) LogixGreen else OffWhiteText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBitChip("EN", timer.en, IndustrialCyan)
                StatusBitChip("TT", timer.tt, PanelAmber)
                StatusBitChip("DN", timer.dn, LogixGreen)
            }
        }
    }
}

@Composable
private fun CounterBlockView(
    title: String,
    tag: String,
    counter: CounterData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        counter.dn -> LogixGreen
        isRungTrue -> IndustrialCyan
        else -> BorderSlate
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(156.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = IndustrialCyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "PRE: ${counter.preset}",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Text(
                text = "ACC: ${counter.acc}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (counter.dn) LogixGreen else OffWhiteText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBitChip("CU", counter.cu, IndustrialCyan)
                StatusBitChip("CD", counter.cd, PanelAmber)
                StatusBitChip("DN", counter.dn, LogixGreen)
            }
        }
    }
}

@Composable
private fun StatusBitChip(
    label: String,
    active: Boolean,
    activeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (active) activeColor.copy(alpha = 0.2f) else RecessedRail,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor else BorderSlate
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (active) activeColor else SteelMuted,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun CompareBlockView(
    mnemonic: String,
    tag: String,
    operatorSymbol: String,
    threshold: Int,
    actualValue: Int,
    unitSuffix: String = "%",
    isEnergized: Boolean,
    instructionTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isEnergized -> LogixGreen
        instructionTrue -> IndustrialCyan
        else -> BorderSlate
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isEnergized) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .widthIn(min = 114.dp, max = 168.dp)
            .height(68.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = mnemonic,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                    isEnergized -> LogixGreen
                    instructionTrue -> IndustrialCyan
                    else -> IndustrialCyan
                },
                maxLines = 1
            )
            Text(
                text = "$tag ($actualValue$unitSuffix)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$operatorSymbol $threshold$unitSuffix",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isEnergized) LogixGreen else PanelAmber,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LimitBlockView(
    tag: String,
    lowLimit: Int,
    highLimit: Int,
    actualValue: Int,
    unitSuffix: String,
    isEnergized: Boolean,
    instructionTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isEnergized -> LogixGreen
        instructionTrue -> IndustrialCyan
        else -> BorderSlate
    }
    val rangeLabel = if (lowLimit <= highLimit) {
        "$lowLimit$unitSuffix .. $highLimit$unitSuffix"
    } else {
        "≥$lowLimit$unitSuffix | ≤$highLimit$unitSuffix"
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isEnergized) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .widthIn(min = 120.dp, max = 178.dp)
            .height(68.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "LIM",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isEnergized) LogixGreen else IndustrialCyan,
                maxLines = 1
            )
            Text(
                text = "$tag ($actualValue$unitSuffix)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isEnergized) LogixGreen else PanelAmber,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MoveBlockView(
    sourceLabel: String,
    destTag: String,
    destValue: Int,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isRungTrue) LogixGreen else BorderSlate
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(152.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MOV",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isRungTrue) LogixGreen else IndustrialCyan
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isRungTrue) LogixGreen.copy(alpha = 0.2f) else RecessedRail
                ) {
                    Text(
                        text = if (isRungTrue) "EXEC" else "HOLD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (isRungTrue) LogixGreen else SteelMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "SRC: $sourceLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "DST: $destTag = $destValue",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isRungTrue) LogixGreen else OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MathBlockView(
    mnemonic: String,
    symbol: String,
    sourceALabel: String,
    sourceBLabel: String,
    destTag: String,
    destValue: Int,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isRungTrue) LogixGreen else BorderSlate
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(164.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$mnemonic ($symbol)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isRungTrue) LogixGreen else PanelAmber
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isRungTrue) LogixGreen.copy(alpha = 0.2f) else RecessedRail
                ) {
                    Text(
                        text = if (isRungTrue) "EXEC" else "HOLD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (isRungTrue) LogixGreen else SteelMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "A: $sourceALabel",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "B: $sourceBLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "DST: $destTag = $destValue",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isRungTrue) LogixGreen else OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FlowControlBlockView(
    mnemonic: String,
    primaryLabel: String,
    secondaryLabel: String,
    isRungTrue: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isRungTrue) LogixGreen else accentColor.copy(alpha = 0.65f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(142.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mnemonic,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isRungTrue) LogixGreen else accentColor
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isRungTrue) LogixGreen.copy(alpha = 0.2f) else RecessedRail
                ) {
                    Text(
                        text = if (isRungTrue) "EXEC" else "IDLE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (isRungTrue) LogixGreen else SteelMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BslBlockView(
    node: BslNode,
    data: ShiftRegisterData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isRungTrue) LogixGreen else IndustrialCyan.copy(alpha = 0.6f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(170.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BSL (${data.length})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isRungTrue) LogixGreen else IndustrialCyan
                )
                Text(
                    text = "UL:${if (data.unloadedBit) 1 else 0}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (data.unloadedBit) PanelAmber else SteelMuted
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${node.arrayTag} ← ${node.bitTag}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                data.bits.take(8).forEach { set ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .background(
                                color = if (set) LogixGreen else RecessedRail,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (set) LogixGreen else BorderSlate,
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SqoBlockView(
    node: SqoNode,
    data: SequencerData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        data.dn -> LogixGreen
        isRungTrue -> IndustrialCyan
        else -> BorderSlate
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(168.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SQO",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IndustrialCyan
                )
                Text(
                    text = "POS ${data.pos}/${data.length}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (data.dn) LogixGreen else PanelAmber
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${node.sequencerTag} → ${node.destTag}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "OUT: ${data.currentWord} (M:0x${node.mask.toString(16).uppercase()})",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FifoBlockView(
    mnemonic: String,
    fifoTag: String,
    endpointTag: String,
    data: FifoData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        data.dn -> PanelAmber
        isRungTrue -> LogixGreen
        else -> BorderSlate
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(164.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mnemonic,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (mnemonic == "FFL") IndustrialCyan else PanelAmber
                )
                Text(
                    text = "Q ${data.items.size}/${data.capacity}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = OffWhiteText
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$fifoTag • $endpointTag",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (data.items.isEmpty()) "EM=1 • Empty" else "[${data.items.take(4).joinToString(",")}]",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (data.items.isEmpty()) SteelMuted else LogixGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PidBlockView(
    node: PidNode,
    data: PidData,
    isRungTrue: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isRungTrue) LogixGreen else IndustrialCyan.copy(alpha = 0.65f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isRungTrue) LogixGreenDim else ElevatedCard,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.width(174.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PID • ${node.loopTag}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isRungTrue) LogixGreen else IndustrialCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "CV ${data.cv.toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = PanelAmber
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "PV:${data.pv.toInt()}  SP:${data.sp.toInt()}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = OffWhiteText,
                maxLines = 1
            )
            Text(
                text = "Kp:${"%.1f".format(data.kp)} Ki:${"%.2f".format(data.ki)} Kd:${"%.2f".format(data.kd)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WireSegment(
    isEnergized: Boolean,
    modifier: Modifier = Modifier,
    onMainRail: Boolean = false
) {
    val color by animateColorAsState(
        targetValue = if (isEnergized) LogixGreen else InactiveWire,
        animationSpec = tween(120),
        label = "wireSegment"
    )
    Canvas(
        modifier = modifier
            .then(if (onMainRail) Modifier.padding(top = 29.dp) else Modifier)
            .height(10.dp)
    ) {
        val midY = size.height / 2f
        val stroke = 3.dp.toPx()
        if (isEnergized) {
            drawLine(
                color = LogixGreen.copy(alpha = 0.24f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Butt
            )
        }
        drawLine(
            color = color,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}

private fun readSnapshotTag(snapshot: PlcSnapshot, tag: String): Boolean {
    if (tag.contains('.')) {
        val parts = tag.split('.', limit = 2)
        val base = parts[0]
        val member = parts[1]
        snapshot.timers[base]?.let { t ->
            return when (member) {
                "EN" -> t.en
                "TT" -> t.tt
                "DN" -> t.dn
                else -> false
            }
        }
        snapshot.counters[base]?.let { c ->
            return when (member) {
                "CU" -> c.cu
                "CD" -> c.cd
                "DN" -> c.dn
                else -> false
            }
        }
        snapshot.shiftRegisters[base]?.let { sr ->
            if (member == "UL") return sr.unloadedBit
            val bitIdx = member.toIntOrNull()
            if (bitIdx != null) return sr.bits.getOrElse(bitIdx) { false }
        }
        snapshot.sequencers[base]?.let { sq ->
            if (member == "DN") return sq.dn
        }
        snapshot.fifos[base]?.let { q ->
            return when (member) {
                "EM" -> q.em
                "DN" -> q.dn
                else -> false
            }
        }
    }
    return snapshot.boolTags[tag] ?: false
}

private fun isPercentAnalogTag(snapshot: PlcSnapshot, tag: String): Boolean =
    tag in snapshot.analogTags && tag !in snapshot.intTags && !tag.contains('.')

private fun readNumericSnapshotTag(snapshot: PlcSnapshot, tag: String): Int {
    if (tag.contains('.')) {
        val parts = tag.split('.', limit = 2)
        val base = parts[0]
        val member = parts[1]
        if (member == "ACC") {
            snapshot.timers[base]?.let { return it.accMs.toInt() }
            snapshot.counters[base]?.let { return it.acc }
        } else if (member == "PRE") {
            snapshot.timers[base]?.let { return it.presetMs.toInt() }
            snapshot.counters[base]?.let { return it.preset }
        }
        snapshot.sequencers[base]?.let { sq ->
            return when (member) {
                "POS" -> sq.pos
                "LEN" -> sq.length
                "OUT" -> sq.currentWord
                else -> 0
            }
        }
        snapshot.fifos[base]?.let { q ->
            return when (member) {
                "POS", "LEN", "COUNT" -> q.items.size
                "VAL", "OUT" -> q.lastUnloaded
                else -> 0
            }
        }
        snapshot.pidLoops[base]?.let { p ->
            return when (member) {
                "PV" -> p.pv.toInt()
                "SP" -> p.sp.toInt()
                "CV" -> p.cv.toInt()
                "ERR" -> p.error.toInt()
                else -> 0
            }
        }
    }
    return snapshot.intTags[tag] ?: snapshot.analogTags[tag] ?: 0
}
