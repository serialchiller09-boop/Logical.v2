package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.IoPinDirection
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IoControlDeck(
    controls: List<IoControlSpec>,
    inputStates: Map<String, Boolean>,
    snapshot: PlcSnapshot,
    onSetInput: (tag: String, value: Boolean) -> Unit,
    onPulseInput: (tag: String, activeValue: Boolean) -> Unit,
    onResetPlc: () -> Unit,
    highlightedInputTag: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Controls",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = IndustrialCyan,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onResetPlc,
                    modifier = Modifier
                        .size(32.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("reset_plc_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset PLC Scan",
                        tint = SteelMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (controls.isEmpty()) {
                Text(
                    text = "No input controls yet — tap Add Tag to add pushbuttons or switches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    controls.chunked(2).forEach { rowSpecs ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            rowSpecs.forEach { spec ->
                                val pin = snapshot.ioPins[spec.tag]
                                val isForced = spec.tag in snapshot.forcedBoolTags || (pin?.isForced == true)
                                val forcedVal = snapshot.forcedBoolTags[spec.tag]
                                val current = forcedVal ?: inputStates[spec.tag] ?: pin?.isHigh ?: spec.initialState
                                val isGuidedTarget = highlightedInputTag == spec.tag
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    when (spec.controlType) {
                                        IoControlType.MOMENTARY_NO -> MomentaryButtonTile(
                                            spec = spec,
                                            currentValue = current,
                                            activeValue = true,
                                            isForced = isForced,
                                            isHighlighted = isGuidedTarget,
                                            onSetInput = onSetInput,
                                            onPulseInput = onPulseInput
                                        )
                                        IoControlType.MOMENTARY_NC -> MomentaryButtonTile(
                                            spec = spec,
                                            currentValue = current,
                                            activeValue = false,
                                            isForced = isForced,
                                            isHighlighted = isGuidedTarget,
                                            onSetInput = onSetInput,
                                            onPulseInput = onPulseInput
                                        )
                                        IoControlType.SELECTOR_SWITCH -> SelectorSwitchTile(
                                            spec = spec,
                                            currentValue = current,
                                            isForced = isForced,
                                            isHighlighted = isGuidedTarget,
                                            onToggle = { onSetInput(spec.tag, !current) }
                                        )
                                    }
                                }
                            }
                            if (rowSpecs.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Compact Output Tag Monitor Strip
            val outputTags = snapshot.boolTags
                .filterKeys { key -> controls.none { it.tag == key } }
                .toSortedMap()
            if (outputTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    outputTags.forEach { (tag, value) ->
                        val pin = snapshot.ioPins[tag]
                        val isForced = tag in snapshot.forcedBoolTags || (pin?.isForced == true)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                isForced -> PanelAmberDim
                                value -> LogixGreenDim
                                else -> RecessedRail
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isForced -> PanelAmber
                                    value -> LogixGreen
                                    else -> BorderSlate
                                }
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            when {
                                                isForced -> PanelAmber
                                                value -> LogixGreen
                                                else -> SteelMuted
                                            },
                                            CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${humanizeIoLabel(tag)} · ${if (value) "On" else "Off"}${if (isForced) " *" else ""}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = when {
                                        isForced -> PanelAmber
                                        value -> LogixGreen
                                        else -> OffWhiteText
                                    }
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
private fun MomentaryButtonTile(
    spec: IoControlSpec,
    currentValue: Boolean,
    activeValue: Boolean,
    isForced: Boolean,
    isHighlighted: Boolean,
    onSetInput: (String, Boolean) -> Unit,
    onPulseInput: (String, Boolean) -> Unit
) {
    val isPressed = currentValue == activeValue
    val isNc = spec.controlType == IoControlType.MOMENTARY_NC
    val cardColor = when {
        isForced -> PanelAmberDim
        isNc && !currentValue -> FaultRedDim
        currentValue -> LogixGreenDim
        else -> ElevatedCard
    }
    val borderColor = when {
        isHighlighted -> IndustrialCyan
        isForced -> PanelAmber
        isNc && !currentValue -> FaultRed
        currentValue -> LogixGreen
        else -> BorderSlate
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cardColor,
            border = BorderStroke(if (isHighlighted) 1.8.dp else 1.dp, borderColor),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .minimumInteractiveComponentSize()
                .testTag("io_hold_${spec.tag}")
                .pointerInput(spec.tag, activeValue) {
                    detectTapGestures(
                        onPress = {
                            onSetInput(spec.tag, activeValue)
                            try {
                                awaitRelease()
                            } finally {
                                onSetInput(spec.tag, !activeValue)
                            }
                        }
                    )
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = if (isNc) Icons.Filled.PowerSettingsNew else Icons.Filled.RadioButtonChecked,
                    contentDescription = spec.label,
                    tint = if (isForced) PanelAmber else if (isNc && !currentValue) FaultRed else if (currentValue) LogixGreen else SteelMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffWhiteText,
                            maxLines = 1
                        )
                        if (isForced) {
                            ForceBadge()
                        }
                    }
                    Text(
                        text = when {
                            isHighlighted -> "Try this"
                            isNc -> if (currentValue) "Closed — hold to open" else "Open"
                            else -> if (isPressed) "Holding" else "Press & hold"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (isHighlighted) IndustrialCyan else if (isForced) PanelAmber else SteelMuted,
                        maxLines = 1
                    )
                }
                Text(
                    text = if (currentValue) "1" else "0",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isForced) PanelAmber else if (currentValue) LogixGreen else SteelMuted
                )
            }
        }

        OutlinedButton(
            onClick = { onPulseInput(spec.tag, activeValue) },
            border = BorderStroke(
                if (isHighlighted) 1.5.dp else 1.dp,
                if (isHighlighted) LogixGreen else IndustrialCyan.copy(alpha = 0.6f)
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxHeight()
                .minimumInteractiveComponentSize()
                .testTag("io_pulse_${spec.tag}")
        ) {
            Icon(
                imageVector = Icons.Filled.ElectricBolt,
                contentDescription = "Pulse ${spec.label}",
                tint = if (isHighlighted) LogixGreen else IndustrialCyan,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Pulse",
                style = MaterialTheme.typography.labelSmall,
                color = if (isHighlighted) LogixGreen else IndustrialCyan,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectorSwitchTile(
    spec: IoControlSpec,
    currentValue: Boolean,
    isForced: Boolean,
    isHighlighted: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(10.dp),
        color = if (isForced) PanelAmberDim else if (currentValue) IndustrialCyanDim else ElevatedCard,
        border = BorderStroke(
            if (isHighlighted) 1.8.dp else 1.dp,
            if (isHighlighted) LogixGreen else if (isForced) PanelAmber else if (currentValue) IndustrialCyan else BorderSlate
        ),
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .minimumInteractiveComponentSize()
            .testTag("io_toggle_${spec.tag}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = if (currentValue) Icons.Filled.ToggleOn else Icons.Filled.ToggleOff,
                contentDescription = spec.label,
                tint = if (isForced) PanelAmber else if (currentValue) IndustrialCyan else SteelMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText,
                        maxLines = 1
                    )
                    if (isForced) {
                        ForceBadge()
                    }
                }
                Text(
                    text = if (isHighlighted) "FLIP SWITCH" else if (currentValue) "SW ON (1)" else "SW OFF (0)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (isHighlighted) LogixGreen else if (isForced) PanelAmber else SteelMuted,
                    maxLines = 1
                )
            }
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = if (isForced) PanelAmberDim else if (currentValue) LogixGreenDim else RecessedRail
            ) {
                Text(
                    text = if (currentValue) "1" else "0",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isForced) PanelAmber else if (currentValue) LogixGreen else SteelMuted,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ForceBadge() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = PanelAmberDim,
        border = BorderStroke(1.dp, PanelAmber)
    ) {
        Text(
            text = "Forced",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = PanelAmber,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

/** Turns Pilot_Lamp into "Pilot lamp" for compact status chips. */
internal fun humanizeIoLabel(tag: String): String {
    val spaced = tag.replace('_', ' ').trim()
    if (spaced.isEmpty()) return tag
    return spaced.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
