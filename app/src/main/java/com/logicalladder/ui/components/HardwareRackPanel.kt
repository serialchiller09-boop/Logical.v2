package com.logicalladder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.WorkbenchDensity
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HardwareRackPanel(
    tags: List<SandboxTagDef>,
    snapshot: PlcSnapshot,
    analogValues: Map<String, Int>,
    onSetAnalogValue: (tag: String, percent: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val greenLeds = tags.filter { it.kind == SandboxTagKind.LED_GREEN }
    val amberLeds = tags.filter { it.kind == SandboxTagKind.LED_AMBER }
    val allLeds = greenLeds + amberLeds
    val pots = tags.filter { it.kind == SandboxTagKind.ANALOG_POT }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(modifier = Modifier.padding(WorkbenchDensity.PanelPadding)) {
            WorkbenchPanelHeader(
                title = "I/O rack",
                accent = LogixGreen,
                meta = buildString {
                    append("${greenLeds.size + amberLeds.size} LEDs")
                    if (pots.isNotEmpty()) append(" · ${pots.size} pots")
                }
            )

            // Uniform 4-column grid for LEDs (6 Green + 2 Amber = 2 perfectly balanced rows of 4)
            if (allLeds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(WorkbenchDensity.PanelContentGap))
                Text(
                    text = "Output LEDs",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted
                )
                Spacer(modifier = Modifier.height(WorkbenchDensity.PanelHeaderGap))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allLeds.chunked(4).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            rowItems.forEach { led ->
                                val isGreen = led.kind == SandboxTagKind.LED_GREEN
                                val pin = snapshot.ioPins[led.name]
                                val isForced = led.name in snapshot.forcedBoolTags || (pin?.isForced == true)
                                IndicatorLedCell(
                                    tagName = led.name,
                                    isLit = pin?.isHigh ?: (snapshot.boolTags[led.name] == true),
                                    litColor = if (isGreen) LogixGreen else PanelAmber,
                                    bezelHint = pin?.address ?: if (isGreen) "GRN" else "AMB",
                                    isForced = isForced,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Analog Out Potentiometers Bank (side-by-side on wide screens, stacked cleanly on phones)
            if (pots.isNotEmpty()) {
                Spacer(modifier = Modifier.height(WorkbenchDensity.PanelContentGap))
                Text(
                    text = "Analog pots (0–10 V / 4–20 mA)",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndustrialCyan
                )
                Spacer(modifier = Modifier.height(8.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 500.dp && pots.size >= 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pots.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    pair.forEachIndexed { colIdx, pot ->
                                        val globalIdx = rowIdx * 2 + colIdx
                                        val percent = analogValues[pot.name] ?: snapshot.analogTags[pot.name] ?: 0
                                        AnalogPotCard(
                                            tagName = pot.name,
                                            channelLabel = "AO:CH$globalIdx",
                                            percent = percent,
                                            accentColor = if (globalIdx % 2 == 0) IndustrialCyan else PanelAmber,
                                            onValueChange = { onSetAnalogValue(pot.name, it) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pots.forEachIndexed { index, pot ->
                                val percent = analogValues[pot.name] ?: snapshot.analogTags[pot.name] ?: 0
                                AnalogPotCard(
                                    tagName = pot.name,
                                    channelLabel = "AO:CH$index",
                                    percent = percent,
                                    accentColor = if (index % 2 == 0) IndustrialCyan else PanelAmber,
                                    onValueChange = { onSetAnalogValue(pot.name, it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorLedCell(
    tagName: String,
    isLit: Boolean,
    litColor: Color,
    bezelHint: String,
    isForced: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bulbColor by animateColorAsState(
        targetValue = if (isLit) litColor else litColor.copy(alpha = 0.16f),
        animationSpec = tween(140),
        label = "ledBulb"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isForced) PanelAmber else if (isLit) litColor else BorderSlate,
        animationSpec = tween(140),
        label = "ledBorder"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isLit) litColor.copy(alpha = 0.12f) else ElevatedCard,
        border = BorderStroke(if (isForced) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.testTag("led_indicator_$tagName")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp)
            ) {
                if (isLit) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        litColor.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(bulbColor)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tagName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isForced) PanelAmber else if (isLit) litColor else OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isForced) "FRC • ${if (isLit) "1" else "0"}" else "$bezelHint • ${if (isLit) "1" else "0"}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (isForced) PanelAmber else if (isLit) litColor else SteelMuted
            )
        }
    }
}

@Composable
private fun AnalogPotCard(
    tagName: String,
    channelLabel: String,
    percent: Int,
    accentColor: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val volts = (percent / 100.0) * 10.0
    val milliamps = 4.0 + (percent / 100.0) * 16.0
    val rawCounts = ((percent / 100.0) * 4095.0).roundToInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier.testTag("pot_card_$tagName")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RotaryDialGauge(
                    percent = percent,
                    accentColor = accentColor,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tagName,
                            style = MaterialTheme.typography.labelLarge,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBg
                        ) {
                            Text(
                                text = channelLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.2f V  |  %.1f mA  |  %d cts",
                            volts,
                            milliamps,
                            rawCounts
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Output: $percent%",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Slider(
                value = percent.toFloat(),
                onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 100)) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = RecessedRail
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pot_slider_$tagName")
            )
        }
    }
}

@Composable
private fun RotaryDialGauge(
    percent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 5.dp.toPx()
        val pad = stroke / 2f + 2.dp.toPx()
        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
        val topLeft = Offset(pad, pad)

        drawArc(
            color = RecessedRail,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        val activeSweep = (percent / 100f) * 270f
        if (activeSweep > 0f) {
            drawArc(
                color = accentColor,
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        val center = Offset(size.width / 2f, size.height / 2f)
        val knobRadius = size.minDimension * 0.27f
        drawCircle(color = ObsidianBg, radius = knobRadius, center = center)
        drawCircle(
            color = BorderSlate,
            radius = knobRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        val angleRad = ((135.0 + activeSweep) * PI / 180.0)
        val tip = Offset(
            x = center.x + (knobRadius * 0.85f * cos(angleRad)).toFloat(),
            y = center.y + (knobRadius * 0.85f * sin(angleRad)).toFloat()
        )
        drawLine(
            color = accentColor,
            start = center,
            end = tip,
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
