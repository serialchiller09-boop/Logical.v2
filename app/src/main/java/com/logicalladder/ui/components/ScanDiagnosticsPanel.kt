package com.logicalladder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.PlcScanDiagnostics
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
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
import java.util.Locale

@Composable
fun ScanDiagnosticsPanel(
    rungs: List<LadderRung>,
    selectedRungIndex: Int,
    snapshot: PlcSnapshot,
    isScanning: Boolean,
    onSelectRung: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var scopeFrozen by remember { mutableStateOf(false) }
    var waveformHistory by remember { mutableStateOf<List<ScanWaveformSample>>(emptyList()) }
    val diagnostics = snapshot.diagnostics
    val activeRung = rungs.getOrNull(selectedRungIndex)
    val activeMetric = diagnostics.rungMetrics[selectedRungIndex]

    val scopeChannels = remember(
        rungs,
        snapshot.boolTags.keys.size,
        snapshot.intTags.keys.size,
        snapshot.analogTags.keys.size
    ) {
        WaveformChannelExtractor.extractChannels(rungs, snapshot)
    }

    LaunchedEffect(
        snapshot.scanCount,
        snapshot.boolTags,
        snapshot.intTags,
        snapshot.analogTags,
        scopeChannels,
        scopeFrozen
    ) {
        if (!scopeFrozen) {
            waveformHistory = WaveformChannelExtractor.appendSample(
                history = waveformHistory,
                channels = scopeChannels,
                snapshot = snapshot
            )
        }
    }

    val logicTotal = diagnostics.logicScanNanos.coerceAtLeast(1L)
    val rungPercentOfLogic = if (activeMetric != null) {
        ((activeMetric.durationNanos.toDouble() / logicTotal.toDouble()) * 100.0)
            .toInt()
            .coerceIn(1, 100)
    } else {
        0
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
            .fillMaxWidth()
            .testTag("scan_diagnostics_panel")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row with summary pill + expand toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = IndustrialCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SCAN CYCLE DIAGNOSTICS",
                            style = MaterialTheme.typography.labelMedium,
                            color = IndustrialCyan
                        )
                        Text(
                            text = if (isScanning) {
                                "RUN • 20 Hz (${diagnostics.scanPeriodMs}ms loop) • Scan #${snapshot.scanCount}"
                            } else {
                                "PROGRAM • Single-Step • Scan #${snapshot.scanCount}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LogixGreenDim
                    ) {
                        Text(
                            text = activeMetric?.let { formatScanDuration(it.durationNanos) } ?: "0.0 µs",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = LogixGreen,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("diagnostics_current_rung_time")
                        )
                    }

                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diagnostics_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse diagnostics" else "Expand diagnostics",
                            tint = OffWhiteText
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    // Current Selected Rung Spotlight Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "SELECTED RUNG ${selectedRungIndex.toString().padStart(4, '0')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndustrialCyan
                                    )
                                    Text(
                                        text = activeRung?.comment?.ifBlank { "No rung comment" } ?: "No rung selected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val energized = activeMetric?.isEnergized == true
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (energized) LogixGreenDim else RecessedRail
                                ) {
                                    Text(
                                        text = if (energized) "RUNG TRUE" else "RUNG FALSE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (energized) LogixGreen else SteelMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = activeMetric?.let { formatScanDuration(it.durationNanos) } ?: "--",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = LogixGreen
                                    )
                                    Text(
                                        text = "Rung evaluation time",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelMuted
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    MiniStatColumn(
                                        label = "Logic Share",
                                        value = "$rungPercentOfLogic%",
                                        accent = IndustrialCyan
                                    )
                                    MiniStatColumn(
                                        label = "Instructions",
                                        value = "${activeMetric?.instructionCount ?: 0}",
                                        accent = PanelAmber
                                    )
                                }
                            }
                        }
                    }

                    // 3-Phase PLC Scan Cycle Bar & Tiles
                    PhaseBreakdownSection(diagnostics = diagnostics)

                    // Live Multi-Channel Timing Waveform Scope
                    WaveformScopeSection(
                        channels = scopeChannels,
                        samples = waveformHistory,
                        isFrozen = scopeFrozen,
                        onToggleFreeze = { scopeFrozen = !scopeFrozen }
                    )

                    // Per-Rung Execution Time Comparison
                    if (rungs.isNotEmpty()) {
                        RungTimingBreakdownList(
                            rungs = rungs,
                            selectedRungIndex = selectedRungIndex,
                            diagnostics = diagnostics,
                            onSelectRung = onSelectRung
                        )
                    }

                    // Educational Scan Cycle Explainer
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildScanCycleTip(
                                selectedRungIndex = selectedRungIndex,
                                totalRungs = rungs.size,
                                diagnostics = diagnostics,
                                isScanning = isScanning
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatColumn(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            ),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SteelMuted
        )
    }
}

@Composable
private fun PhaseBreakdownSection(diagnostics: PlcScanDiagnostics) {
    val total = diagnostics.totalScanNanos.coerceAtLeast(1L)
    val inputFrac = (diagnostics.inputScanNanos.toFloat() / total.toFloat()).coerceAtLeast(0.08f)
    val logicFrac = (diagnostics.logicScanNanos.toFloat() / total.toFloat()).coerceAtLeast(0.08f)
    val outputFrac = (diagnostics.outputScanNanos.toFloat() / total.toFloat()).coerceAtLeast(0.08f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "3-PHASE PLC SCAN CYCLE",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Text(
                text = "Total ${formatScanDuration(diagnostics.totalScanNanos)} • Peak ${formatScanDuration(diagnostics.peakTotalScanNanos)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = OffWhiteText
            )
        }

        // Proportional 3-phase bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianBg)
        ) {
            Box(
                modifier = Modifier
                    .weight(inputFrac)
                    .fillMaxHeight()
                    .background(IndustrialCyan, RoundedCornerShape(4.dp))
            )
            Box(
                modifier = Modifier
                    .weight(logicFrac)
                    .fillMaxHeight()
                    .background(LogixGreen, RoundedCornerShape(4.dp))
            )
            Box(
                modifier = Modifier
                    .weight(outputFrac)
                    .fillMaxHeight()
                    .background(PanelAmber, RoundedCornerShape(4.dp))
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            PhaseTile(
                step = "1. INPUT",
                duration = formatScanDuration(diagnostics.inputScanNanos),
                subtitle = "Latch pins",
                accent = IndustrialCyan,
                containerColor = IndustrialCyanDim.copy(alpha = 0.35f),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            PhaseTile(
                step = "2. LOGIC",
                duration = formatScanDuration(diagnostics.logicScanNanos),
                subtitle = "Solve rungs",
                accent = LogixGreen,
                containerColor = LogixGreenDim.copy(alpha = 0.35f),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            PhaseTile(
                step = "3. OUTPUT",
                duration = formatScanDuration(diagnostics.outputScanNanos),
                subtitle = "Drive coils",
                accent = PanelAmber,
                containerColor = PanelAmberDim.copy(alpha = 0.35f),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun PhaseTile(
    step: String,
    duration: String,
    subtitle: String,
    accent: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
            Text(
                text = duration,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = OffWhiteText,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SteelMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RungTimingBreakdownList(
    rungs: List<LadderRung>,
    selectedRungIndex: Int,
    diagnostics: PlcScanDiagnostics,
    onSelectRung: (Int) -> Unit
) {
    val maxRungNanos = rungs.maxOfOrNull { rung ->
        diagnostics.rungMetrics[rung.index]?.durationNanos ?: 1L
    }?.coerceAtLeast(1L) ?: 1L

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "RUNG EXECUTION ORDER (TAP TO INSPECT)",
            style = MaterialTheme.typography.labelSmall,
            color = SteelMuted
        )

        rungs.forEach { rung ->
            val metric = diagnostics.rungMetrics[rung.index]
            val durationNanos = metric?.durationNanos ?: 0L
            val isSelected = rung.index == selectedRungIndex
            val barFraction = (durationNanos.toFloat() / maxRungNanos.toFloat()).coerceIn(0.06f, 1f)
            val barColor = when {
                isSelected -> IndustrialCyan
                metric?.isEnergized == true -> LogixGreen
                else -> SteelMuted
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) IndustrialCyanDim.copy(alpha = 0.28f) else RecessedRail,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) IndustrialCyan else BorderSlate
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectRung(rung.index) }
                    .testTag("diagnostics_rung_row_${rung.index}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (metric?.isEnergized == true) LogixGreen else SteelMuted.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = "R${rung.index.toString().padStart(4, '0')}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) IndustrialCyan else OffWhiteText
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ObsidianBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFraction)
                                .fillMaxHeight()
                                .background(barColor, RoundedCornerShape(3.dp))
                        )
                    }
                    Text(
                        text = formatScanDuration(durationNanos),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (isSelected) IndustrialCyan else OffWhiteText
                    )
                }
            }
        }
    }
}

fun formatScanDuration(nanos: Long): String {
    val safe = nanos.coerceAtLeast(0L)
    return when {
        safe < 1_000L -> "$safe ns"
        safe < 1_000_000L -> String.format(Locale.US, "%.1f µs", safe / 1_000.0)
        else -> String.format(Locale.US, "%.2f ms", safe / 1_000_000.0)
    }
}

private fun buildScanCycleTip(
    selectedRungIndex: Int,
    totalRungs: Int,
    diagnostics: PlcScanDiagnostics,
    isScanning: Boolean
): String {
    val rungLabel = "Rung ${selectedRungIndex.toString().padStart(4, '0')}"
    val rungTime = diagnostics.rungMetrics[selectedRungIndex]?.let { formatScanDuration(it.durationNanos) } ?: "--"
    val totalTime = formatScanDuration(diagnostics.totalScanNanos)
    return if (isScanning) {
        "$rungLabel runs in $rungTime during Phase 2 of the ${totalRungs}-rung scan (total CPU solve: $totalTime inside the ${diagnostics.scanPeriodMs}ms scan cycle). Outputs written in earlier rungs can affect later rungs on the same scan."
    } else {
        "Paused in PROGRAM mode. Tap +1 Scan above to step one full Input → Logic ($rungLabel: $rungTime) → Output cycle and watch how tags update sequentially."
    }
}
