package com.logicalladder.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.plc.MachineScenario
import com.logicalladder.ui.components.IoControlDeck
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.MachineVisualizerCard
import com.logicalladder.ui.components.ScanDiagnosticsPanel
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
import com.logicalladder.ui.viewmodel.LessonViewModel

private enum class BenchSubTab(val label: String, val tag: String) {
    CIRCUIT("Circuit", "bench_tab_circuit"),
    SCAN_TIMER("Scan Timer", "bench_tab_scan")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestBenchScreen(
    initialTemplateId: String,
    viewModel: LessonViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.benchState.collectAsStateWithLifecycle()
    var selectedRungIndex by remember(state.template.id) { mutableIntStateOf(0) }
    var selectedScenario by remember(state.template.id) { mutableStateOf(MachineScenario.AUTO) }
    var activeTab by remember { mutableStateOf(BenchSubTab.CIRCUIT) }

    LaunchedEffect(initialTemplateId) {
        viewModel.loadBench(initialTemplateId)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopScanLoop() }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bench_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = OffWhiteText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PLC Test Bench",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OffWhiteText,
                    maxLines = 1
                )
                Text(
                    text = state.template.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Focused sub-tab switcher (moves Scan Timer off main Circuit view)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = RecessedRail,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(3.dp)
            ) {
                BenchSubTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) IndustrialCyanDim else RecessedRail,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { activeTab = tab }
                            .testTag(tab.tag)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) IndustrialCyan else SteelMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (activeTab == BenchSubTab.CIRCUIT) {
                // Circuit template selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CurriculumCatalog.benchTemplates.forEach { tmpl ->
                        val selected = tmpl.id == state.template.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.loadBench(tmpl.id) },
                            label = { Text(tmpl.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IndustrialCyanDim,
                                selectedLabelColor = IndustrialCyan,
                                containerColor = GunmetalSurface,
                                labelColor = SteelMuted
                            )
                        )
                    }
                }

                MachineVisualizerCard(
                    snapshot = state.plcSnapshot,
                    selectedScenario = selectedScenario,
                    onSelectScenario = { selectedScenario = it }
                )

                LadderCanvasCard(
                    program = state.template.program,
                    snapshot = state.plcSnapshot,
                    selectedRungIndex = selectedRungIndex,
                    onSelectRung = { selectedRungIndex = it }
                )

                IoControlDeck(
                    controls = state.template.ioControls,
                    inputStates = state.inputStates,
                    snapshot = state.plcSnapshot,
                    onSetInput = { tag, value -> viewModel.setIoState(tag, value, isBench = true) },
                    onPulseInput = { tag, active -> viewModel.pulseIo(tag, active, isBench = true) },
                    onResetPlc = { viewModel.resetActivePlc(isBench = true) }
                )

                val analogEntries = state.plcSnapshot.analogTags.toSortedMap()
                val intEntries = state.plcSnapshot.intTags.toSortedMap()
                if (analogEntries.isNotEmpty() || intEntries.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                text = "ANALOG & REGISTER MONITOR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PanelAmber
                            )
                            analogEntries.forEach { (tag, pct) ->
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OffWhiteText
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IndustrialCyan
                                        )
                                    }
                                    Slider(
                                        value = pct.toFloat(),
                                        onValueChange = { viewModel.setBenchAnalogTag(tag, it.toInt()) },
                                        valueRange = 0f..100f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = IndustrialCyan,
                                            activeTrackColor = IndustrialCyan,
                                            inactiveTrackColor = RecessedRail
                                        ),
                                        modifier = Modifier.testTag("bench_analog_slider_$tag")
                                    )
                                }
                            }
                            if (intEntries.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    intEntries.forEach { (tag, value) ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = RecessedRail,
                                            border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "$tag = $value",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = IndustrialCyan,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Dedicated Scan Timer & Step Tab
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Button(
                        onClick = viewModel::toggleBenchScanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isScanning) LogixGreenDim else PanelAmberDim,
                            contentColor = if (state.isScanning) LogixGreen else PanelAmber
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("bench_run_pause_button")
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
                        onClick = viewModel::stepSingleBenchScan,
                        enabled = !state.isScanning,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("bench_step_scan_button")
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
                    rungs = state.template.program.rungs,
                    selectedRungIndex = selectedRungIndex,
                    snapshot = state.plcSnapshot,
                    isScanning = state.isScanning,
                    onSelectRung = { selectedRungIndex = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
