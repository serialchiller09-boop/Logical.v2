package com.logicalladder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicalladder.plc.MachineScenario
import com.logicalladder.plc.MachineVisualMode
import com.logicalladder.plc.MachineVisualState
import com.logicalladder.plc.MachineVisualizerMapper
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.SignalRed
import com.logicalladder.ui.theme.SignalRedDim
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
import com.logicalladder.ui.theme.WorkbenchDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MachineVisualizerCard(
    snapshot: PlcSnapshot,
    programTags: List<String> = emptyList(),
    hasValidationErrors: Boolean = false,
    selectedScenario: MachineScenario = MachineScenario.AUTO,
    onSelectScenario: ((MachineScenario) -> Unit)? = null,
    onLoadScenarioDemo: ((MachineScenario) -> Unit)? = null,
    compactMode: Boolean = false,
    onToggleCompact: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visualState = remember(snapshot, programTags, hasValidationErrors, selectedScenario) {
        MachineVisualizerMapper.map(
            snapshot = snapshot,
            programTags = programTags,
            hasValidationErrors = hasValidationErrors,
            scenario = selectedScenario
        )
    }

    var motionPhase by remember { mutableFloatStateOf(0f) }

    // Animate ONLY when the simulated machine is actually running or timing
    LaunchedEffect(visualState.isRunning, visualState.timerTiming, visualState.speedPercent) {
        if (!visualState.isRunning && !visualState.timerTiming) return@LaunchedEffect
        val step = 0.014f + (visualState.speedPercent / 100f) * 0.024f
        while (isActive) {
            delay(32L)
            motionPhase = (motionPhase + step) % 1f
        }
    }

    val accentColor by animateColorAsState(
        targetValue = when {
            visualState.hasFault -> PanelAmber
            visualState.isDone || visualState.isRunning -> LogixGreen
            visualState.timerTiming -> IndustrialCyan
            else -> BorderSlate
        },
        animationSpec = tween(160),
        label = "machineAccent"
    )

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("machine_visualizer_card")
    ) {
        Column(modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)) {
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
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = when {
                                    visualState.hasFault -> PanelAmber
                                    visualState.isRunning || visualState.isDone -> LogixGreen
                                    visualState.timerTiming -> IndustrialCyan
                                    else -> InactiveWire
                                },
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = visualState.machineTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            visualState.hasFault -> PanelAmber
                            visualState.isRunning || visualState.isDone -> LogixGreen
                            visualState.timerTiming -> IndustrialCyan
                            else -> SteelMuted
                        }
                    )
                }

                if (visualState.hasFault) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PanelAmberDim,
                        border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = visualState.faultReason ?: "FAULT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PanelAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (visualState.activeOutputTags.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LogixGreenDim
                    ) {
                        Text(
                            text = visualState.activeOutputTags.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = LogixGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RecessedRail
                    ) {
                        Text(
                            text = "Standby",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (onToggleCompact != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onToggleCompact,
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("machine_visualizer_compact_toggle")
                    ) {
                        Icon(
                            imageVector = if (compactMode) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = if (compactMode) "Expand Machine View" else "Collapse Machine View",
                            tint = SteelMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (!compactMode) {
                if (onSelectScenario != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        MachineScenario.entries.forEach { scenario ->
                            val active = selectedScenario == scenario
                            FilterChip(
                                selected = active,
                                onClick = { onSelectScenario(scenario) },
                                label = {
                                    Text(
                                        text = scenario.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialCyanDim,
                                    selectedLabelColor = IndustrialCyan,
                                    containerColor = RecessedRail,
                                    labelColor = SteelMuted
                                ),
                                modifier = Modifier.testTag("machine_scenario_${scenario.name.lowercase(Locale.US)}")
                            )
                        }

                        if (onLoadScenarioDemo != null && selectedScenario != MachineScenario.AUTO) {
                            FilterChip(
                                selected = false,
                                onClick = { onLoadScenarioDemo(selectedScenario) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = LogixGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Demo",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = LogixGreenDim,
                                    labelColor = LogixGreen
                                ),
                                modifier = Modifier.testTag("machine_load_demo_chip")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        when (visualState.mode) {
                            MachineVisualMode.CONVEYOR_LINE -> drawConveyorScene(visualState, motionPhase)
                            MachineVisualMode.SORTING_DIVERTER -> drawDiverterScene(visualState, motionPhase)
                            MachineVisualMode.BOTTLING_LINE -> drawBottlingScene(visualState, motionPhase)
                            MachineVisualMode.TRAFFIC_SIGNAL -> drawTrafficScene(visualState, motionPhase)
                            MachineVisualMode.TIMER_STATION -> drawTimerRotorScene(visualState, motionPhase)
                            MachineVisualMode.PALLETIZER -> drawPalletizerScene(visualState, motionPhase)
                            MachineVisualMode.TANK_FILL -> drawTankFillScene(visualState, motionPhase)
                            MachineVisualMode.CNC_STATION -> drawCncStationScene(visualState, motionPhase)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(
                text = visualState.statusHeadline,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (visualState.hasFault) PanelAmber else OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.drawConveyorScene(
    state: MachineVisualState,
    phase: Float
) {
    val beltTop = size.height * 0.64f
    val beltHeight = 14.dp.toPx()
    val beltLeft = 8.dp.toPx()
    val beltWidth = (size.width - 16.dp.toPx()).coerceAtLeast(40f)
    val railColor = when {
        state.hasFault -> PanelAmber
        state.isRunning -> LogixGreen
        else -> InactiveWire
    }

    val legStroke = 3.dp.toPx()
    drawLine(BorderSlate, Offset(beltLeft + 18f, beltTop + beltHeight), Offset(beltLeft + 18f, size.height), legStroke)
    drawLine(BorderSlate, Offset(beltLeft + beltWidth - 18f, beltTop + beltHeight), Offset(beltLeft + beltWidth - 18f, size.height), legStroke)

    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(beltLeft, beltTop),
        size = Size(beltWidth, beltHeight),
        cornerRadius = CornerRadius(beltHeight / 2f, beltHeight / 2f)
    )
    drawRoundRect(
        color = railColor.copy(alpha = 0.75f),
        topLeft = Offset(beltLeft, beltTop),
        size = Size(beltWidth, beltHeight),
        cornerRadius = CornerRadius(beltHeight / 2f, beltHeight / 2f),
        style = Stroke(width = 1.6.dp.toPx())
    )

    val rollerCount = 5
    for (i in 0 until rollerCount) {
        val t = i.toFloat() / (rollerCount - 1).coerceAtLeast(1)
        val cx = beltLeft + 12.dp.toPx() + t * (beltWidth - 24.dp.toPx())
        val cy = beltTop + beltHeight / 2f
        drawCircle(
            color = if (state.isRunning) LogixGreen else if (state.hasFault) PanelAmber else SteelMuted,
            radius = 3.2.dp.toPx(),
            center = Offset(cx, cy)
        )
        if (state.isRunning) {
            val angle = phase * 2f * PI.toFloat()
            drawLine(
                color = ObsidianBg,
                start = Offset(cx, cy),
                end = Offset(cx + cos(angle) * 3.dp.toPx(), cy + sin(angle) * 3.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }

    val crateW = 28.dp.toPx()
    val crateH = 22.dp.toPx()
    val travelSpan = beltWidth - crateW

    if (state.hasFault) {
        // Fault reaction: jam stopper drops at 68% and crates pile behind it
        val gateX = beltLeft + beltWidth * 0.68f
        drawLine(
            color = FaultRed,
            start = Offset(gateX, 8.dp.toPx()),
            end = Offset(gateX, beltTop),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        val jammedXs = listOf(gateX - crateW - 4.dp.toPx(), gateX - crateW * 2f - 10.dp.toPx())
        jammedXs.forEach { x ->
            val y = beltTop - crateH - 2.dp.toPx()
            drawRoundRect(
                color = PanelAmberDim,
                topLeft = Offset(x.coerceAtLeast(beltLeft), y),
                size = Size(crateW, crateH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = PanelAmber,
                topLeft = Offset(x.coerceAtLeast(beltLeft), y),
                size = Size(crateW, crateH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    } else {
        val cratePositions = listOf(phase, (phase + 0.5f) % 1f)
        cratePositions.forEach { normPos ->
            val x = beltLeft + normPos * travelSpan
            val y = beltTop - crateH - 2.dp.toPx()
            drawRoundRect(
                color = if (state.isRunning) LogixGreenDim else ElevatedCard,
                topLeft = Offset(x, y),
                size = Size(crateW, crateH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = if (state.isRunning) LogixGreen else BorderSlate,
                topLeft = Offset(x, y),
                size = Size(crateW, crateH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawLine(
                color = if (state.isRunning) LogixGreen.copy(alpha = 0.65f) else SteelMuted.copy(alpha = 0.4f),
                start = Offset(x + 4.dp.toPx(), y + crateH / 2f),
                end = Offset(x + crateW - 4.dp.toPx(), y + crateH / 2f),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }

    val poleX = beltLeft + beltWidth - 8.dp.toPx()
    drawLine(BorderSlate, Offset(poleX, 6.dp.toPx()), Offset(poleX, beltTop), 2.5.dp.toPx())
    drawCircle(
        color = when {
            state.hasFault -> PanelAmber
            state.isRunning -> LogixGreen
            else -> InactiveWire
        },
        radius = 6.dp.toPx(),
        center = Offset(poleX, 8.dp.toPx())
    )
}

private fun DrawScope.drawDiverterScene(
    state: MachineVisualState,
    phase: Float
) {
    val midY = size.height * 0.5f
    val splitX = size.width * 0.44f
    val laneAY = size.height * 0.24f
    val laneBY = size.height * 0.76f
    val trackStroke = 10.dp.toPx()

    // Main infeed track
    drawLine(
        color = RecessedRail,
        start = Offset(8.dp.toPx(), midY),
        end = Offset(splitX, midY),
        strokeWidth = trackStroke,
        cap = StrokeCap.Round
    )
    // Upper Lane A track
    drawLine(
        color = if (!state.diverterToLaneB && state.isRunning) LogixGreenDim else RecessedRail,
        start = Offset(splitX, midY),
        end = Offset(size.width - 14.dp.toPx(), laneAY),
        strokeWidth = trackStroke,
        cap = StrokeCap.Round
    )
    // Lower Lane B track
    drawLine(
        color = if (state.diverterToLaneB && state.isRunning) IndustrialCyanDim else RecessedRail,
        start = Offset(splitX, midY),
        end = Offset(size.width - 14.dp.toPx(), laneBY),
        strokeWidth = trackStroke,
        cap = StrokeCap.Round
    )

    // Diverter paddle pivot at splitX
    val armLen = 30.dp.toPx()
    val armTargetY = when {
        state.hasFault -> midY
        state.diverterToLaneB -> midY - 16.dp.toPx() // deflects crates down to Lane B
        else -> midY + 16.dp.toPx() // blocks Lane B, feeds Lane A
    }
    drawLine(
        color = when {
            state.hasFault -> PanelAmber
            state.diverterToLaneB -> IndustrialCyan
            else -> LogixGreen
        },
        start = Offset(splitX, midY),
        end = Offset(splitX + armLen, armTargetY),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(color = OffWhiteText, radius = 4.dp.toPx(), center = Offset(splitX, midY))

    // Lane indicator lamps on right
    drawCircle(
        color = if (!state.diverterToLaneB && state.isRunning) LogixGreen else InactiveWire,
        radius = 5.dp.toPx(),
        center = Offset(size.width - 6.dp.toPx(), laneAY)
    )
    drawCircle(
        color = if (state.diverterToLaneB && state.isRunning) IndustrialCyan else InactiveWire,
        radius = 5.dp.toPx(),
        center = Offset(size.width - 6.dp.toPx(), laneBY)
    )

    // Moving or stalled crate
    val crateSize = 18.dp.toPx()
    val t = if (state.hasFault) 0.42f else phase
    val cx: Float
    val cy: Float
    if (t < 0.44f) {
        val local = t / 0.44f
        cx = 10.dp.toPx() + local * (splitX - 10.dp.toPx())
        cy = midY
    } else {
        val local = (t - 0.44f) / 0.56f
        cx = splitX + local * (size.width - 24.dp.toPx() - splitX)
        val endY = if (state.diverterToLaneB) laneBY else laneAY
        cy = midY + local * (endY - midY)
    }

    val crateColor = when {
        state.hasFault -> PanelAmber
        state.diverterToLaneB -> IndustrialCyan
        state.isRunning -> LogixGreen
        else -> BorderSlate
    }
    drawRoundRect(
        color = if (state.hasFault) PanelAmberDim else ElevatedCard,
        topLeft = Offset(cx - crateSize / 2f, cy - crateSize / 2f),
        size = Size(crateSize, crateSize),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = crateColor,
        topLeft = Offset(cx - crateSize / 2f, cy - crateSize / 2f),
        size = Size(crateSize, crateSize),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )
}

private fun DrawScope.drawBottlingScene(
    state: MachineVisualState,
    phase: Float
) {
    val beltY = size.height * 0.78f
    val centerX = size.width * 0.48f

    // Conveyor base
    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(8.dp.toPx(), beltY),
        size = Size(size.width - 16.dp.toPx(), 10.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )

    // Overhead Fill Nozzle
    val nozzleBottomY = size.height * 0.28f
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(centerX - 12.dp.toPx(), 4.dp.toPx()),
        size = Size(24.dp.toPx(), 14.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawLine(
        color = if (state.hasFault) PanelAmber else if (state.isRunning) IndustrialCyan else SteelMuted,
        start = Offset(centerX, 18.dp.toPx()),
        end = Offset(centerX, nozzleBottomY),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Butt
    )

    // Liquid stream when active
    if (state.isRunning || state.hasFault) {
        drawLine(
            color = if (state.hasFault) PanelAmber else IndustrialCyan,
            start = Offset(centerX, nozzleBottomY),
            end = Offset(centerX, beltY - 6.dp.toPx()),
            strokeWidth = if (state.hasFault) 4.dp.toPx() else 2.5.dp.toPx()
        )
    }

    // Center Bottle being filled
    val bottleW = 28.dp.toPx()
    val bottleH = 42.dp.toPx()
    val bottleTop = beltY - bottleH - 2.dp.toPx()
    val bottleLeft = centerX - bottleW / 2f
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(bottleLeft, bottleTop),
        size = Size(bottleW, bottleH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )

    val fillRatio = if (state.hasFault) 1.0f else state.progressFraction.coerceIn(0f, 1f)
    if (fillRatio > 0.02f) {
        val fillH = (bottleH - 4.dp.toPx()) * fillRatio
        drawRoundRect(
            color = when {
                state.hasFault -> PanelAmber
                state.isDone -> LogixGreen
                else -> IndustrialCyan
            },
            topLeft = Offset(bottleLeft + 2.dp.toPx(), beltY - 4.dp.toPx() - fillH),
            size = Size(bottleW - 4.dp.toPx(), fillH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }
    drawRoundRect(
        color = if (state.hasFault) PanelAmber else if (state.isDone) LogixGreen else BorderSlate,
        topLeft = Offset(bottleLeft, bottleTop),
        size = Size(bottleW, bottleH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // Batch bottle silhouettes on right side
    val batchTotal = state.counterPreset.coerceIn(0, 5)
    for (i in 0 until batchTotal) {
        val bx = size.width * 0.68f + i * 16.dp.toPx()
        val filled = i < state.counterCurrent
        drawRoundRect(
            color = if (filled) LogixGreen else ElevatedCard,
            topLeft = Offset(bx, beltY - 24.dp.toPx()),
            size = Size(10.dp.toPx(), 20.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }

    // Subtle droplet pulse on nozzle if timing
    if (state.timerTiming && !state.hasFault) {
        val dropY = nozzleBottomY + phase * (beltY - nozzleBottomY - 12.dp.toPx())
        drawCircle(color = IndustrialCyan, radius = 3.dp.toPx(), center = Offset(centerX, dropY))
    }
}

private fun DrawScope.drawTrafficScene(
    state: MachineVisualState,
    phase: Float
) {
    // Left Signal Mast
    val mastLeft = 10.dp.toPx()
    val mastWidth = 28.dp.toPx()
    val mastHeight = size.height - 8.dp.toPx()
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(mastLeft, 4.dp.toPx()),
        size = Size(mastWidth, mastHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = BorderSlate,
        topLeft = Offset(mastLeft, 4.dp.toPx()),
        size = Size(mastWidth, mastHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )

    val cx = mastLeft + mastWidth / 2f
    val lensRadius = 7.5.dp.toPx()
    drawCircle(
        color = if (state.trafficRed) SignalRed else SignalRedDim.copy(alpha = 0.45f),
        radius = lensRadius,
        center = Offset(cx, 18.dp.toPx())
    )
    drawCircle(
        color = if (state.trafficAmber) PanelAmber else PanelAmberDim.copy(alpha = 0.45f),
        radius = lensRadius,
        center = Offset(cx, 4.dp.toPx() + mastHeight / 2f)
    )
    drawCircle(
        color = if (state.trafficGreen) LogixGreen else LogixGreenDim.copy(alpha = 0.45f),
        radius = lensRadius,
        center = Offset(cx, mastHeight - 10.dp.toPx())
    )

    // Roadway on right
    val roadLeft = mastLeft + mastWidth + 16.dp.toPx()
    val roadWidth = (size.width - roadLeft - 6.dp.toPx()).coerceAtLeast(60f)
    val roadTop = size.height * 0.42f
    val roadHeight = 34.dp.toPx()
    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(roadLeft, roadTop),
        size = Size(roadWidth, roadHeight),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    // Stop line
    val stopLineX = roadLeft + roadWidth * 0.28f
    drawLine(
        color = OffWhiteText.copy(alpha = 0.55f),
        start = Offset(stopLineX, roadTop + 3.dp.toPx()),
        end = Offset(stopLineX, roadTop + roadHeight - 3.dp.toPx()),
        strokeWidth = 2.dp.toPx()
    )

    // Cars: cruise on Green, wait behind stop line on Red/Amber
    val carW = 24.dp.toPx()
    val carH = 14.dp.toPx()
    val carY = roadTop + (roadHeight - carH) / 2f
    val carX = if (state.trafficGreen) {
        roadLeft + phase * (roadWidth - carW)
    } else {
        (stopLineX - carW - 6.dp.toPx()).coerceAtLeast(roadLeft + 4.dp.toPx())
    }
    drawRoundRect(
        color = if (state.trafficGreen) LogixGreen else if (state.trafficAmber) PanelAmber else IndustrialCyan,
        topLeft = Offset(carX, carY),
        size = Size(carW, carH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
}

private fun DrawScope.drawTimerRotorScene(
    state: MachineVisualState,
    phase: Float
) {
    val cx = size.width * 0.24f
    val cy = size.height / 2f
    val radius = (size.height * 0.42f).coerceAtLeast(22.dp.toPx())
    val ringColor = when {
        state.hasFault -> PanelAmber
        state.isDone -> LogixGreen
        state.timerTiming -> IndustrialCyan
        else -> InactiveWire
    }

    drawCircle(
        color = RecessedRail,
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 6.dp.toPx())
    )
    if (state.progressFraction > 0f) {
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * state.progressFraction,
            useCenter = false,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    val bladeRadius = radius * 0.56f
    val baseAngle = if (state.isRunning || state.timerTiming) phase * 2f * PI.toFloat() else 0f
    for (i in 0 until 3) {
        val theta = baseAngle + i * (2f * PI.toFloat() / 3f)
        drawLine(
            color = if (state.hasFault) PanelAmber else if (state.isDone || state.isRunning) LogixGreen else if (state.timerTiming) IndustrialCyan else SteelMuted,
            start = Offset(cx, cy),
            end = Offset(cx + cos(theta) * bladeRadius, cy + sin(theta) * bladeRadius),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = ElevatedCard, radius = 5.dp.toPx(), center = Offset(cx, cy))

    val barLeft = size.width * 0.46f
    val barWidth = (size.width * 0.50f).coerceAtLeast(60f)
    val barHeight = 20.dp.toPx()
    val barTop = cy - barHeight / 2f

    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(barLeft, barTop),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    val fillW = barWidth * state.progressFraction.coerceIn(0f, 1f)
    if (fillW > 2f) {
        drawRoundRect(
            color = if (state.hasFault) PanelAmber else if (state.isDone) LogixGreen else IndustrialCyan,
            topLeft = Offset(barLeft, barTop),
            size = Size(fillW, barHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
    }
    drawRoundRect(
        color = ringColor.copy(alpha = 0.7f),
        topLeft = Offset(barLeft, barTop),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )

    if (state.hasFault) {
        drawCircle(
            color = PanelAmber,
            radius = 5.dp.toPx(),
            center = Offset(barLeft + barWidth - 6.dp.toPx(), 10.dp.toPx())
        )
    }
}

private fun DrawScope.drawPalletizerScene(
    state: MachineVisualState,
    phase: Float
) {
    val slots = state.counterPreset.coerceIn(1, 8)
    val filled = state.counterCurrent.coerceIn(0, slots)

    val beltLeft = 6.dp.toPx()
    val beltWidth = size.width * 0.28f
    val beltY = size.height * 0.66f
    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(beltLeft, beltY),
        size = Size(beltWidth, 10.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    val movingCrateX = beltLeft + phase * (beltWidth - 18.dp.toPx())
    drawRoundRect(
        color = if (state.hasFault) PanelAmber else if (state.isRunning) LogixGreen else SteelMuted,
        topLeft = Offset(movingCrateX, beltY - 16.dp.toPx()),
        size = Size(16.dp.toPx(), 14.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    val deckLeft = size.width * 0.36f
    val deckWidth = (size.width - deckLeft - 8.dp.toPx()).coerceAtLeast(80f)
    val deckY = size.height * 0.72f
    drawRoundRect(
        color = if (state.isDone) LogixGreenDim else RecessedRail,
        topLeft = Offset(deckLeft, deckY),
        size = Size(deckWidth, 10.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    val gap = 6.dp.toPx()
    val slotWidth = ((deckWidth - gap * (slots + 1)) / slots.toFloat()).coerceAtLeast(12.dp.toPx())
    val slotHeight = 32.dp.toPx()
    val slotTop = deckY - slotHeight - 4.dp.toPx()

    for (i in 0 until slots) {
        val sx = deckLeft + gap + i * (slotWidth + gap)
        val isFilled = i < filled
        drawRoundRect(
            color = when {
                isFilled && state.isDone -> LogixGreen
                isFilled -> IndustrialCyanDim
                else -> ElevatedCard
            },
            topLeft = Offset(sx, slotTop),
            size = Size(slotWidth, slotHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = when {
                isFilled && state.isDone -> LogixGreen
                isFilled -> IndustrialCyan
                else -> BorderSlate
            },
            topLeft = Offset(sx, slotTop),
            size = Size(slotWidth, slotHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    if (state.hasFault) {
        drawCircle(
            color = PanelAmber,
            radius = 5.dp.toPx(),
            center = Offset(size.width - 10.dp.toPx(), 10.dp.toPx())
        )
    }
}

private fun DrawScope.drawTankFillScene(
    state: MachineVisualState,
    phase: Float
) {
    val tankW = size.width * 0.44f
    val tankH = size.height - 10.dp.toPx()
    val tankLeft = size.width * 0.24f
    val tankTop = 6.dp.toPx()

    // Infeed pipe + proportional valve on left
    val pipeY = tankTop + 14.dp.toPx()
    drawLine(
        color = RecessedRail,
        start = Offset(8.dp.toPx(), pipeY),
        end = Offset(tankLeft, pipeY),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round
    )
    if (state.controlOutput > 2f) {
        drawLine(
            color = IndustrialCyan,
            start = Offset(8.dp.toPx(), pipeY),
            end = Offset(tankLeft, pipeY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Proportional valve actuator circle
    val valveX = (tankLeft + 8.dp.toPx()) * 0.48f
    drawCircle(
        color = if (state.controlOutput > 2f) LogixGreen else ElevatedCard,
        radius = 8.dp.toPx(),
        center = Offset(valveX, pipeY)
    )
    drawCircle(
        color = if (state.controlOutput > 2f) LogixGreen else BorderSlate,
        radius = 8.dp.toPx(),
        center = Offset(valveX, pipeY),
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Tank body + liquid level (PV) + dashed Setpoint (SP) line
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(tankLeft, tankTop),
        size = Size(tankW, tankH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    val pvFrac = (state.processValue / 100f).coerceIn(0f, 1f)
    if (pvFrac > 0.01f) {
        val fillH = (tankH - 4.dp.toPx()) * pvFrac
        drawRoundRect(
            color = when {
                state.hasFault -> PanelAmber
                state.isDone -> LogixGreen.copy(alpha = 0.85f)
                else -> IndustrialCyan.copy(alpha = 0.85f)
            },
            topLeft = Offset(tankLeft + 2.dp.toPx(), tankTop + tankH - 2.dp.toPx() - fillH),
            size = Size(tankW - 4.dp.toPx(), fillH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
    }
    // Setpoint marker line
    val spFrac = (state.setpointValue / 100f).coerceIn(0f, 1f)
    val spY = tankTop + tankH - 2.dp.toPx() - (tankH - 4.dp.toPx()) * spFrac
    drawLine(
        color = PanelAmber,
        start = Offset(tankLeft - 4.dp.toPx(), spY),
        end = Offset(tankLeft + tankW + 4.dp.toPx(), spY),
        strokeWidth = 2.dp.toPx(),
        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
    drawRoundRect(
        color = if (state.hasFault) PanelAmber else if (state.isDone) LogixGreen else BorderSlate,
        topLeft = Offset(tankLeft, tankTop),
        size = Size(tankW, tankH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // Right CV output bar meter
    val meterLeft = tankLeft + tankW + 16.dp.toPx()
    val meterW = (size.width - meterLeft - 8.dp.toPx()).coerceAtLeast(18f)
    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(meterLeft, tankTop + 6.dp.toPx()),
        size = Size(meterW, tankH - 12.dp.toPx()),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    val cvFrac = (state.controlOutput / 100f).coerceIn(0f, 1f)
    val cvH = (tankH - 12.dp.toPx()) * cvFrac
    if (cvH > 2f) {
        drawRoundRect(
            color = LogixGreen,
            topLeft = Offset(meterLeft, tankTop + tankH - 6.dp.toPx() - cvH),
            size = Size(meterW, cvH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
    }
    if (state.controlOutput > 2f && !state.hasFault) {
        val dropY = pipeY + phase * (tankH - 18.dp.toPx())
        drawCircle(
            color = IndustrialCyan,
            radius = 3.dp.toPx(),
            center = Offset(tankLeft + 14.dp.toPx(), dropY)
        )
    }
}

private fun DrawScope.drawCncStationScene(
    state: MachineVisualState,
    phase: Float
) {
    // Worktable & Workpiece
    val tableY = size.height * 0.78f
    drawRoundRect(
        color = RecessedRail,
        topLeft = Offset(10.dp.toPx(), tableY),
        size = Size(size.width * 0.6f, 10.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    val partX = 24.dp.toPx() + (if (state.spindleRunning) kotlin.math.sin(phase * 2f * PI.toFloat()) * 14.dp.toPx() else 0f)
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(partX, tableY - 18.dp.toPx()),
        size = Size(58.dp.toPx(), 16.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        color = if (state.spindleRunning) LogixGreen else BorderSlate,
        topLeft = Offset(partX, tableY - 18.dp.toPx()),
        size = Size(58.dp.toPx(), 16.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )

    // Vertical Spindle Column & Rotating Cutter
    val spindleX = size.width * 0.34f
    val headBottom = size.height * 0.36f
    drawRoundRect(
        color = ElevatedCard,
        topLeft = Offset(spindleX - 16.dp.toPx(), 4.dp.toPx()),
        size = Size(32.dp.toPx(), headBottom - 4.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    drawLine(
        color = if (state.spindleRunning) LogixGreen else if (state.hasFault) PanelAmber else SteelMuted,
        start = Offset(spindleX, headBottom),
        end = Offset(spindleX, tableY - 22.dp.toPx()),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Coolant spray jet
    if (state.coolantActive) {
        drawLine(
            color = IndustrialCyan,
            start = Offset(spindleX - 18.dp.toPx(), headBottom + 4.dp.toPx()),
            end = Offset(spindleX - 3.dp.toPx(), tableY - 19.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
    }

    // 4-pocket Tool Turret Carousel on right
    val turretCenter = Offset(size.width * 0.80f, size.height * 0.50f)
    val turretR = (size.height * 0.38f).coerceAtLeast(18.dp.toPx())
    drawCircle(
        color = ElevatedCard,
        radius = turretR,
        center = turretCenter
    )
    drawCircle(
        color = BorderSlate,
        radius = turretR,
        center = turretCenter,
        style = Stroke(width = 1.8.dp.toPx())
    )
    for (slot in 1..4) {
        val theta = ((slot - 1) * (PI / 2.0)).toFloat()
        val px = turretCenter.x + cos(theta) * (turretR * 0.62f)
        val py = turretCenter.y + sin(theta) * (turretR * 0.62f)
        val isActiveTool = ((state.currentToolSlot - 1) % 4) + 1 == slot
        drawCircle(
            color = if (isActiveTool) IndustrialCyan else RecessedRail,
            radius = 5.dp.toPx(),
            center = Offset(px, py)
        )
    }
}
