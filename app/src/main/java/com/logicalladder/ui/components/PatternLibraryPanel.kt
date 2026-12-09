package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.LadderPattern
import com.logicalladder.plc.LadderPatternCatalog
import com.logicalladder.plc.PatternCategory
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
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted

@Composable
fun PatternLibraryPanel(
    selectedCategory: PatternCategory,
    onSelectCategory: (PatternCategory) -> Unit,
    onInsertPattern: (LadderPattern, Boolean) -> Unit,
    onDragStart: (LadderPattern, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visiblePatterns = remember(selectedCategory) {
        if (selectedCategory == PatternCategory.ALL) {
            LadderPatternCatalog.patterns
        } else {
            LadderPatternCatalog.patterns.filter { it.category == selectedCategory }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PATTERN LIBRARY",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialCyan
                    )
                    Text(
                        text = "Long-press & drag any pattern onto the ladder workspace below",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Category filter strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PatternCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndustrialCyanDim,
                            selectedLabelColor = IndustrialCyan,
                            containerColor = RecessedRail,
                            labelColor = SteelMuted
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Horizontal draggable pattern cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .horizontalScroll(rememberScrollState())
            ) {
                visiblePatterns.forEach { pattern ->
                    PatternCardItem(
                        pattern = pattern,
                        onAppend = { onInsertPattern(pattern, false) },
                        onLoadClean = { onInsertPattern(pattern, true) },
                        onDragStart = onDragStart,
                        onDragMove = onDragMove,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternCardItem(
    pattern: LadderPattern,
    onAppend: () -> Unit,
    onLoadClean: () -> Unit,
    onDragStart: (LadderPattern, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier
            .width(232.dp)
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
            }
            .pointerInput(pattern.id) {
                var currentPointerRoot = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        currentPointerRoot = rootOrigin + localOffset
                        onDragStart(pattern, currentPointerRoot)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentPointerRoot += dragAmount
                        onDragMove(currentPointerRoot)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .testTag("pattern_card_${pattern.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = IndustrialCyanDim
                ) {
                    Text(
                        text = pattern.category.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.DragIndicator,
                    contentDescription = "Drag ${pattern.title} to workspace",
                    tint = SteelMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = pattern.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ObsidianBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = pattern.mnemonicPreview,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = LogixGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = pattern.summary,
                style = MaterialTheme.typography.bodySmall,
                color = SteelMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onAppend,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("pattern_insert_${pattern.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = LogixGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Append",
                        style = MaterialTheme.typography.labelSmall,
                        color = LogixGreen,
                        maxLines = 1
                    )
                }

                TextButton(
                    onClick = onLoadClean,
                    colors = ButtonDefaults.textButtonColors(contentColor = PanelAmber),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pattern_load_${pattern.id}")
                ) {
                    Text(
                        text = "Load",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PatternDragGhost(
    pattern: LadderPattern,
    isOverDropTarget: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isOverDropTarget) LogixGreenDim else ElevatedCard,
        border = BorderStroke(2.dp, if (isOverDropTarget) LogixGreen else IndustrialCyan),
        shadowElevation = 10.dp,
        modifier = modifier.width(220.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (isOverDropTarget) "Release to Drop" else "Dragging Pattern",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverDropTarget) LogixGreen else IndustrialCyan
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = pattern.title,
                style = MaterialTheme.typography.titleSmall,
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pattern.mnemonicPreview,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = LogixGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
