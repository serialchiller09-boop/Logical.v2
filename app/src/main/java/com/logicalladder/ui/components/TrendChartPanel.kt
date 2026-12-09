package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.PidData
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
import kotlin.math.roundToInt

private val AnalogPalette = listOf(
    IndustrialCyan,
    LogixGreen,
    PanelAmber,
    Color(0xFFC084FC),
    Color(0xFFFB7185),
    Color(0xFF38BDF8)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendChartPanel(
    channels: List<WaveformChannelSpec>,
    samples: List<ScanWaveformSample>,
    snapshot: PlcSnapshot,
    isScanning: Boolean,
    onToggleScan: () -> Unit,
    onStepScan: () -> Unit,
    onUpdatePidTuning: (String, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFrozen by remember { mutableStateOf(false) }
    var windowSize by remember { mutableIntStateOf(80) }
    var disabledKeys by remember { mutableStateOf(setOf<String>()) }
    var frozenSamples by remember { mutableStateOf<List<ScanWaveformSample>>(emptyList()) }
    var scrubFraction by remember { mutableFloatStateOf(1f) }

    val activeStream = if (isFrozen && frozenSamples.isNotEmpty()) frozenSamples else samples
    val visibleSamples = remember(activeStream, windowSize) {
        activeStream.takeLast(windowSize)
    }

    LaunchedEffect(isFrozen) {
        if (isFrozen) {
            frozenSamples = samples
        }
    }

    val enabledChannels = remember(channels, disabledKeys) {
        channels.filter { it.key !in disabledKeys }
    }
    val numericChannels = remember(enabledChannels) {
        enabledChannels.filter { it.kind == WaveformChannelKind.NUMERIC_REG }
    }
    val digitalChannels = remember(enabledChannels) {
        enabledChannels.filter { it.kind != WaveformChannelKind.NUMERIC_REG }
    }

    val selectedSampleIndex = if (visibleSamples.isEmpty()) {
        0
    } else {
        (scrubFraction.coerceIn(0f, 1f) * visibleSamples.lastIndex).roundToInt()
            .coerceIn(0, visibleSamples.lastIndex)
    }
    val inspectedSample = visibleSamples.getOrNull(selectedSampleIndex)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("trend_chart_panel")
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                // Header + Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = null,
                            tint = IndustrialCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "LIVE PROCESS TREND",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = IndustrialCyan
                            )
                            Text(
                                text = "${visibleSamples.size}/$windowSize scans • ${numericChannels.size} analog, ${digitalChannels.size} discrete",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isFrozen) PanelAmberDim else LogixGreenDim,
                            border = BorderStroke(1.dp, if (isFrozen) PanelAmber else LogixGreen),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    isFrozen = !isFrozen
                                    if (!isFrozen) scrubFraction = 1f
                                }
                                .testTag("trend_freeze_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFrozen) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (isFrozen) "Resume Trend" else "Freeze Trend",
                                    tint = if (isFrozen) PanelAmber else LogixGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isFrozen) "HOLD" else "LIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isFrozen) PanelAmber else LogixGreen
                                )
                            }
                        }
                    }
                }

                // Scan Run/Step + Time-Window Zoom Strip
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(36, 80, 150).forEach { span ->
                            FilterChip(
                                selected = windowSize == span,
                                onClick = { windowSize = span },
                                label = { Text("${span}s", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialCyanDim,
                                    selectedLabelColor = IndustrialCyan,
                                    containerColor = RecessedRail,
                                    labelColor = SteelMuted
                                ),
                                modifier = Modifier.testTag("trend_zoom_$span")
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onToggleScan,
                            border = BorderStroke(1.dp, if (isScanning) LogixGreen else PanelAmber),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = if (isScanning) "Pause PLC" else "Run PLC",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isScanning) LogixGreen else PanelAmber
                            )
                        }
                        if (!isScanning) {
                            OutlinedButton(
                                onClick = onStepScan,
                                border = BorderStroke(1.dp, IndustrialCyan),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Step 1 Scan", tint = IndustrialCyan, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                // Channel Toggles
                if (channels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        var analogColorIdx = 0
                        channels.forEach { ch ->
                            val enabled = ch.key !in disabledKeys
                            val chColor = if (ch.kind == WaveformChannelKind.NUMERIC_REG) {
                                AnalogPalette[analogColorIdx++ % AnalogPalette.size]
                            } else if (ch.kind == WaveformChannelKind.OUTPUT_BIT) {
                                LogixGreen
                            } else {
                                PanelAmber
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (enabled) chColor.copy(alpha = 0.16f) else RecessedRail,
                                border = BorderStroke(1.dp, if (enabled) chColor.copy(alpha = 0.7f) else BorderSlate),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        disabledKeys = if (enabled) disabledKeys + ch.key else disabledKeys - ch.key
                                    }
                                    .testTag("trend_channel_chip_${ch.key}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(if (enabled) chColor else SteelMuted.copy(alpha = 0.4f), CircleShape)
                                    )
                                    Text(
                                        text = ch.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (enabled) OffWhiteText else SteelMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-Channel Canvas Plot (Top: Analog Curves, Bottom: Digital Tracks)
                val allNumericValues = remember(visibleSamples, numericChannels) {
                    numericChannels.flatMap { ch ->
                        visibleSamples.mapNotNull { it.numericValues[ch.key] }
                    }
                }
                val numMin = (allNumericValues.minOrNull() ?: 0).coerceAtMost(0)
                val numMax = (allNumericValues.maxOrNull() ?: 100).coerceAtLeast(100)
                val numSpan = (numMax - numMin).coerceAtLeast(1).toFloat()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .pointerInput(visibleSamples.size) {
                                detectTapGestures { offset ->
                                    if (size.width > 0) {
                                        scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    }
                                }
                            }
                            .pointerInput(visibleSamples.size) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    if (size.width > 0) {
                                        scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    }
                                }
                            }
                    ) {
                        val hasAnalog = numericChannels.isNotEmpty()
                        val hasDigital = digitalChannels.isNotEmpty()
                        val analogBottom = when {
                            hasAnalog && hasDigital -> size.height * 0.62f
                            hasAnalog -> size.height - 6.dp.toPx()
                            else -> 0f
                        }
                        val digitalTop = if (hasAnalog && hasDigital) size.height * 0.68f else 6.dp.toPx()

                        // Analog plot grid & curves
                        if (hasAnalog) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                                val y = 6.dp.toPx() + frac * (analogBottom - 6.dp.toPx())
                                drawLine(
                                    color = BorderSlate.copy(alpha = 0.45f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (frac == 0f || frac == 1f) null else dash
                                )
                            }

                            if (visibleSamples.size >= 2) {
                                numericChannels.forEachIndexed { idx, ch ->
                                    val color = AnalogPalette[idx % AnalogPalette.size]
                                    val path = Path()
                                    val stepX = size.width / (visibleSamples.size - 1).coerceAtLeast(1)
                                    visibleSamples.forEachIndexed { sIdx, sample ->
                                        val v = (sample.numericValues[ch.key] ?: 0).toFloat()
                                        val norm = ((v - numMin) / numSpan).coerceIn(0f, 1f)
                                        val x = sIdx * stepX
                                        val y = analogBottom - norm * (analogBottom - 8.dp.toPx())
                                        if (sIdx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(
                                            width = 2.4.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                        // Digital stepped tracks
                        if (hasDigital && visibleSamples.isNotEmpty()) {
                            val availH = (size.height - digitalTop - 4.dp.toPx()).coerceAtLeast(24f)
                            val trackH = (availH / digitalChannels.size.coerceAtLeast(1)).coerceAtLeast(14f)
                            val stepX = if (visibleSamples.size > 1) {
                                size.width / (visibleSamples.size - 1).toFloat()
                            } else {
                                size.width
                            }

                            digitalChannels.forEachIndexed { trackIdx, ch ->
                                val baseY = digitalTop + trackIdx * trackH + trackH * 0.82f
                                val highY = digitalTop + trackIdx * trackH + trackH * 0.22f
                                val color = if (ch.kind == WaveformChannelKind.OUTPUT_BIT) LogixGreen else PanelAmber

                                drawLine(
                                    color = BorderSlate.copy(alpha = 0.3f),
                                    start = Offset(0f, baseY),
                                    end = Offset(size.width, baseY),
                                    strokeWidth = 0.8.dp.toPx()
                                )

                                val path = Path()
                                var prevHigh = false
                                visibleSamples.forEachIndexed { sIdx, sample ->
                                    val high = sample.boolValues[ch.key] == true
                                    val x = sIdx * stepX
                                    val y = if (high) highY else baseY
                                    if (sIdx == 0) {
                                        path.moveTo(x, y)
                                    } else {
                                        if (high != prevHigh) {
                                            path.lineTo(x, if (prevHigh) highY else baseY)
                                        }
                                        path.lineTo(x, y)
                                    }
                                    prevHigh = high
                                }
                                drawPath(
                                    path = path,
                                    color = color,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square)
                                )
                            }
                        }

                        // Vertical scrub cursor line
                        if (visibleSamples.size >= 2) {
                            val cursorX = (selectedSampleIndex.toFloat() / visibleSamples.lastIndex.toFloat()) * size.width
                            drawLine(
                                color = OffWhiteText.copy(alpha = 0.85f),
                                start = Offset(cursorX, 0f),
                                end = Offset(cursorX, size.height),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                        }
                    }

                    // Scale min/max labels
                    if (numericChannels.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "MAX $numMax",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace),
                                color = SteelMuted
                            )
                        }
                    }
                }

                // Scrub Slider
                if (visibleSamples.size >= 2) {
                    Slider(
                        value = scrubFraction,
                        onValueChange = { scrubFraction = it },
                        colors = SliderDefaults.colors(
                            thumbColor = IndustrialCyan,
                            activeTrackColor = IndustrialCyan,
                            inactiveTrackColor = RecessedRail
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trend_scrub_slider")
                    )
                }

                // Sample Readout Strip at Scrub Cursor
                inspectedSample?.let { sample ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RecessedRail,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "CURSOR • SCAN #${sample.scanCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = OffWhiteText
                                )
                                Text(
                                    text = "Range: $numMin..$numMax",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = SteelMuted
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                numericChannels.forEachIndexed { idx, ch ->
                                    val valAtCursor = sample.numericValues[ch.key] ?: 0
                                    val color = AnalogPalette[idx % AnalogPalette.size]
                                    Text(
                                        text = "${ch.label}=$valAtCursor",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = color
                                    )
                                }
                                digitalChannels.forEach { ch ->
                                    val bit = sample.boolValues[ch.key] == true
                                    Text(
                                        text = "${ch.label}=${if (bit) "1" else "0"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = if (bit) LogixGreen else SteelMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live PID Loop Tuner when active program contains PID block(s)
        if (snapshot.pidLoops.isNotEmpty()) {
            PidTuningCard(
                pidLoops = snapshot.pidLoops,
                onUpdateTuning = onUpdatePidTuning
            )
        }
    }
}

@Composable
fun PidTuningCard(
    pidLoops: Map<String, PidData>,
    onUpdateTuning: (String, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pid_tuning_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "CLOSED-LOOP PID TUNING",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = IndustrialCyan
            )
            pidLoops.entries.forEach { (loopTag, data) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, BorderSlate),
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
                            Text(
                                text = loopTag,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OffWhiteText
                            )
                            Text(
                                text = "PV ${data.pv.toInt()}  |  SP ${data.sp.toInt()}  |  CV ${data.cv.toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = LogixGreen
                            )
                        }

                        var kp by remember(loopTag, data.kp) { mutableFloatStateOf(data.kp) }
                        var ki by remember(loopTag, data.ki) { mutableFloatStateOf(data.ki) }
                        var kd by remember(loopTag, data.kd) { mutableFloatStateOf(data.kd) }

                        GainSliderRow(
                            label = "Kp",
                            value = kp,
                            range = 0f..5f,
                            valueText = String.format(Locale.US, "%.2f", kp),
                            accent = IndustrialCyan,
                            onValueChange = {
                                kp = it
                                onUpdateTuning(loopTag, kp, ki, kd)
                            }
                        )
                        GainSliderRow(
                            label = "Ki",
                            value = ki,
                            range = 0f..2f,
                            valueText = String.format(Locale.US, "%.2f", ki),
                            accent = LogixGreen,
                            onValueChange = {
                                ki = it
                                onUpdateTuning(loopTag, kp, ki, kd)
                            }
                        )
                        GainSliderRow(
                            label = "Kd",
                            value = kd,
                            range = 0f..1.5f,
                            valueText = String.format(Locale.US, "%.2f", kd),
                            accent = PanelAmber,
                            onValueChange = {
                                kd = it
                                onUpdateTuning(loopTag, kp, ki, kd)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GainSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.width(24.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = RecessedRail
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = OffWhiteText,
            modifier = Modifier.width(40.dp)
        )
    }
}
