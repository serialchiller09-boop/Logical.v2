package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.PlcCrossReferenceIndex
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.TagAccessKind
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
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

@Composable
fun RoutineTabStrip(
    program: LadderProgram,
    activeRoutineId: String,
    executedRoutineIds: Set<String>,
    onSelectRoutine: (String) -> Unit,
    onAddSubroutine: () -> Unit,
    onEditSubroutine: (PlcRoutine) -> Unit,
    modifier: Modifier = Modifier
) {
    val routines = remember(program.rungs, program.subroutines) {
        program.allRoutines()
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("routine_tab_strip")
    ) {
        routines.forEach { routine ->
            val selected = routine.id == activeRoutineId
            val isExecuting = routine.id in executedRoutineIds
            val isSubroutine = routine.kind == RoutineKind.SUBROUTINE
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = when {
                    selected -> IndustrialCyanDim
                    isExecuting -> LogixGreenDim.copy(alpha = 0.45f)
                    else -> GunmetalSurface
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = when {
                        selected -> IndustrialCyan
                        isExecuting -> LogixGreen.copy(alpha = 0.65f)
                        else -> BorderSlate
                    }
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onSelectRoutine(routine.id) }
                    .testTag("routine_tab_${routine.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                color = if (isExecuting) LogixGreen else SteelMuted.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) IndustrialCyan else OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "(${routine.rungs.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SteelMuted
                    )
                    if (isSubroutine && selected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .clickable { onEditSubroutine(routine) }
                                .testTag("routine_edit_${routine.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit ${routine.name}",
                                tint = IndustrialCyan,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(9.dp),
            color = LogixGreenDim,
            border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.65f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(9.dp))
                .clickable(onClick = onAddSubroutine)
                .testTag("routine_add_sub_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New Subroutine",
                    tint = LogixGreen,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Sub",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LogixGreen
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CrossReferenceSheet(
    program: LadderProgram,
    onDismiss: () -> Unit,
    onJumpTo: (routineId: String, rungIndex: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var accessFilter by remember { mutableStateOf<TagAccessKind?>(null) }

    val baseTags = remember(program) {
        PlcCrossReferenceIndex.uniqueBaseTags(program)
    }
    val matches = remember(program, query, accessFilter) {
        PlcCrossReferenceIndex.findUsages(program, query).filter { entry ->
            accessFilter == null || entry.accessKind == accessFilter
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("cross_reference_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tag Cross-Reference",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText
                    )
                    Text(
                        text = "Tap any reference to jump directly to its routine & rung",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndustrialCyanDim
                ) {
                    Text(
                        text = "${matches.size} refs",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search tag, mnemonic, or routine") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = IndustrialCyan) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndustrialCyan,
                    unfocusedBorderColor = BorderSlate,
                    focusedTextColor = OffWhiteText,
                    unfocusedTextColor = OffWhiteText,
                    focusedLabelColor = IndustrialCyan,
                    unfocusedLabelColor = SteelMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xref_search_input")
            )

            // Access Kind Filter
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = accessFilter == null,
                    onClick = { accessFilter = null },
                    label = { Text("All") }
                )
                TagAccessKind.entries.forEach { kind ->
                    FilterChip(
                        selected = accessFilter == kind,
                        onClick = { accessFilter = if (accessFilter == kind) null else kind },
                        label = { Text(kind.label) }
                    )
                }
            }

            // Quick Tag Pills
            if (baseTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    baseTags.take(12).forEach { baseTag ->
                        val active = query.equals(baseTag, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (active) LogixGreenDim else RecessedRail,
                            border = BorderStroke(1.dp, if (active) LogixGreen else BorderSlate),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { query = if (active) "" else baseTag }
                        ) {
                            Text(
                                text = baseTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (active) LogixGreen else OffWhiteText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (matches.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No matching tag references across MainRoutine or Subroutines.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(matches, key = { "${it.routineId}_${it.rungIndex}_${it.nodeId}_${it.instructionMnemonic}" }) { entry ->
                        val badgeColor = when (entry.accessKind) {
                            TagAccessKind.READ -> IndustrialCyan
                            TagAccessKind.WRITE -> LogixGreen
                            TagAccessKind.EDGE_STORAGE -> PanelAmber
                        }
                        val badgeBg = when (entry.accessKind) {
                            TagAccessKind.READ -> IndustrialCyanDim
                            TagAccessKind.WRITE -> LogixGreenDim
                            TagAccessKind.EDGE_STORAGE -> PanelAmberDim
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onJumpTo(entry.routineId, entry.rungIndex) }
                                .testTag("xref_row_${entry.routineId}_${entry.rungIndex}_${entry.nodeId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (entry.isSubroutine) PanelAmberDim else IndustrialCyanDim
                                ) {
                                    Text(
                                        text = entry.routineName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (entry.isSubroutine) PanelAmber else IndustrialCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "R${entry.rungIndex.toString().padStart(4, '0')}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = OffWhiteText
                                )
                                Text(
                                    text = "${entry.instructionMnemonic}(${entry.tag})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = OffWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = entry.accessKind.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
