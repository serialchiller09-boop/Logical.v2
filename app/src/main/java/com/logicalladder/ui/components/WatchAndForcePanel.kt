package com.logicalladder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.CounterData
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.TimerData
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
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind

enum class WatchFilter(val label: String) {
    ALL("All"),
    DISCRETE("Discrete"),
    TIMERS_COUNTERS("Timers/Ctrs"),
    FORCED("Forced")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchAndForcePanel(
    tags: List<SandboxTagDef>,
    snapshot: PlcSnapshot,
    forcedTags: Map<String, Boolean>,
    onSetForce: (tag: String, value: Boolean?) -> Unit,
    onClearAllForces: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf(WatchFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val query = searchQuery.trim()
    val discreteTagNames = remember(tags, snapshot.boolTags, forcedTags) {
        buildList {
            tags.filter {
                it.kind != SandboxTagKind.ANALOG_POT && it.kind != SandboxTagKind.INT_REG
            }.forEach { add(it.name) }
            snapshot.boolTags.keys.forEach { key ->
                if (key !in this) add(key)
            }
            forcedTags.keys.forEach { key ->
                if (key !in this) add(key)
            }
        }
    }

    val filteredDiscrete = remember(discreteTagNames, forcedTags, selectedFilter, query) {
        discreteTagNames.filter { tag ->
            val matchesQuery = query.isEmpty() || tag.contains(query, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                WatchFilter.ALL, WatchFilter.DISCRETE -> true
                WatchFilter.TIMERS_COUNTERS -> false
                WatchFilter.FORCED -> tag in forcedTags
            }
            matchesQuery && matchesFilter
        }
    }

    val filteredTimers = remember(snapshot.timers, selectedFilter, query) {
        if (selectedFilter == WatchFilter.DISCRETE || selectedFilter == WatchFilter.FORCED) {
            emptyMap()
        } else {
            snapshot.timers.filterKeys { key ->
                query.isEmpty() || key.contains(query, ignoreCase = true)
            }
        }
    }

    val filteredCounters = remember(snapshot.counters, selectedFilter, query) {
        if (selectedFilter == WatchFilter.DISCRETE || selectedFilter == WatchFilter.FORCED) {
            emptyMap()
        } else {
            snapshot.counters.filterKeys { key ->
                query.isEmpty() || key.contains(query, ignoreCase = true)
            }
        }
    }

    val filteredAnalogs = remember(snapshot.analogTags, selectedFilter, query) {
        if (selectedFilter == WatchFilter.TIMERS_COUNTERS || selectedFilter == WatchFilter.FORCED) {
            emptyMap()
        } else {
            snapshot.analogTags.filterKeys { key ->
                query.isEmpty() || key.contains(query, ignoreCase = true)
            }
        }
    }

    val filteredIntegers = remember(snapshot.intTags, selectedFilter, query) {
        if (selectedFilter == WatchFilter.TIMERS_COUNTERS || selectedFilter == WatchFilter.FORCED || selectedFilter == WatchFilter.DISCRETE) {
            emptyMap()
        } else {
            snapshot.intTags.filterKeys { key ->
                query.isEmpty() || key.contains(query, ignoreCase = true)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (forcedTags.isNotEmpty()) PanelAmber.copy(alpha = 0.7f) else BorderSlate
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = if (forcedTags.isNotEmpty()) PanelAmber else IndustrialCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "WATCH TABLE & I/O FORCING",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (forcedTags.isNotEmpty()) PanelAmber else IndustrialCyan
                        )
                        Text(
                            text = buildString {
                                append("${discreteTagNames.size} disc • ${snapshot.timers.size + snapshot.counters.size} tmr/ctr")
                                if (snapshot.intTags.isNotEmpty()) {
                                    append(" • ${snapshot.intTags.size} int")
                                }
                                append(" • ${forcedTags.size} frc")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted
                        )
                    }
                }

                if (forcedTags.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearAllForces,
                        border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("watch_clear_all_forces")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ClearAll,
                            contentDescription = "Clear all I/O forces",
                            tint = PanelAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Clr (${forcedTags.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = PanelAmber
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("watch_panel_toggle")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse watch table" else "Expand watch table",
                        tint = SteelMuted
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatchFilter.entries.forEach { filter ->
                            val label = if (filter == WatchFilter.FORCED && forcedTags.isNotEmpty()) {
                                "${filter.label} (${forcedTags.size})"
                            } else {
                                filter.label
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (filter == WatchFilter.FORCED) PanelAmberDim else IndustrialCyanDim,
                                    selectedLabelColor = if (filter == WatchFilter.FORCED) PanelAmber else IndustrialCyan,
                                    containerColor = RecessedRail,
                                    labelColor = SteelMuted
                                ),
                                modifier = Modifier.testTag("watch_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter tags (e.g. Start_PB, Timer_1)...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = SteelMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndustrialCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_search_input")
                    )

                    if (filteredDiscrete.isEmpty() && filteredTimers.isEmpty() && filteredCounters.isEmpty() && filteredIntegers.isEmpty() && filteredAnalogs.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RecessedRail,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (selectedFilter == WatchFilter.FORCED) {
                                    "No active forces. Tap FRC ON or FRC OFF on any discrete tag to override field I/O."
                                } else {
                                    "No matching tags found."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredDiscrete.forEach { tag ->
                                val tagKind = tags.firstOrNull { it.name == tag }?.kind
                                val pin = snapshot.ioPins[tag]
                                val value = snapshot.boolTags[tag] ?: false
                                val forcedValue = forcedTags[tag]
                                DiscreteWatchRow(
                                    tag = tag,
                                    roleLabel = pin?.address ?: tagKind?.shortCode ?: "BIT",
                                    liveValue = value,
                                    forcedValue = forcedValue,
                                    onForceOn = { onSetForce(tag, true) },
                                    onForceOff = { onSetForce(tag, false) },
                                    onClearForce = { onSetForce(tag, null) }
                                )
                            }

                            filteredTimers.forEach { (tag, timer) ->
                                TimerWatchRow(tag = tag, timer = timer)
                            }

                            filteredCounters.forEach { (tag, counter) ->
                                CounterWatchRow(tag = tag, counter = counter)
                            }

                            filteredIntegers.forEach { (tag, intVal) ->
                                IntWatchRow(tag = tag, value = intVal)
                            }

                            filteredAnalogs.forEach { (tag, percent) ->
                                AnalogWatchRow(tag = tag, percent = percent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscreteWatchRow(
    tag: String,
    roleLabel: String,
    liveValue: Boolean,
    forcedValue: Boolean?,
    onForceOn: () -> Unit,
    onForceOff: () -> Unit,
    onClearForce: () -> Unit
) {
    val isForced = forcedValue != null
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (isForced) PanelAmber else BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("watch_row_$tag")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelLarge,
                        color = OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isForced) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = PanelAmberDim,
                            border = BorderStroke(1.dp, PanelAmber)
                        ) {
                            Text(
                                text = if (forcedValue == true) "FRC 1" else "FRC 0",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PanelAmber,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$roleLabel • Value: ${if (liveValue) "1 (TRUE)" else "0 (FALSE)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (liveValue) LogixGreen else SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onForceOn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (forcedValue == true) PanelAmber else LogixGreenDim,
                        contentColor = if (forcedValue == true) ObsidianBg else LogixGreen
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("watch_force_on_$tag")
                ) {
                    Text("ON", style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = onForceOff,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (forcedValue == false) PanelAmber else FaultRedDim,
                        contentColor = if (forcedValue == false) ObsidianBg else FaultRed
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("watch_force_off_$tag")
                ) {
                    Text("OFF", style = MaterialTheme.typography.labelSmall)
                }

                if (isForced) {
                    OutlinedButton(
                        onClick = onClearForce,
                        border = BorderStroke(1.dp, PanelAmber),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("watch_force_clr_$tag")
                    ) {
                        Text("CLR", style = MaterialTheme.typography.labelSmall, color = PanelAmber)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerWatchRow(tag: String, timer: TimerData) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (timer.dn) LogixGreen.copy(alpha = 0.7f) else BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (timer.isRetentive) "$tag (RTO)" else "$tag (TMR)",
                    style = MaterialTheme.typography.labelLarge,
                    color = OffWhiteText
                )
                Text(
                    text = "ACC ${timer.accMs}ms / PRE ${timer.presetMs}ms",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (timer.tt) PanelAmber else if (timer.dn) LogixGreen else SteelMuted
                )
            }
            Text(
                text = "EN:${b(timer.en)} TT:${b(timer.tt)} DN:${b(timer.dn)}",
                style = MaterialTheme.typography.labelSmall,
                color = IndustrialCyan
            )
        }
    }
}

@Composable
private fun CounterWatchRow(tag: String, counter: CounterData) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (counter.dn) LogixGreen.copy(alpha = 0.7f) else BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "$tag (CTR)", style = MaterialTheme.typography.labelLarge, color = OffWhiteText)
                Text(
                    text = "ACC ${counter.acc} / PRE ${counter.preset}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (counter.dn) LogixGreen else SteelMuted
                )
            }
            Text(
                text = "CU:${b(counter.cu)} CD:${b(counter.cd)} DN:${b(counter.dn)}",
                style = MaterialTheme.typography.labelSmall,
                color = IndustrialCyan
            )
        }
    }
}

@Composable
private fun IntWatchRow(tag: String, value: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (value != 0) LogixGreen.copy(alpha = 0.65f) else BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("watch_int_row_$tag")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "$tag (INT)", style = MaterialTheme.typography.labelLarge, color = OffWhiteText)
                Text(
                    text = "Integer Register • Retentive across scans",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (value != 0) LogixGreenDim else RecessedRail
            ) {
                Text(
                    text = "= $value",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (value != 0) LogixGreen else IndustrialCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun AnalogWatchRow(tag: String, percent: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "$tag (ANALOG)", style = MaterialTheme.typography.labelLarge, color = OffWhiteText)
            Text(text = "$percent%", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
        }
    }
}

private fun b(v: Boolean): String = if (v) "1" else "0"
