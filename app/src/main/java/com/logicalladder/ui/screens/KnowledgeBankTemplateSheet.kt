package com.logicalladder.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.data.curriculum.ConceptCategory
import com.logicalladder.data.curriculum.ConceptReference
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.KnowledgeTemplate
import com.logicalladder.data.curriculum.KnowledgeTemplateCatalog
import com.logicalladder.data.curriculum.KnowledgeTemplateCategory
import com.logicalladder.plc.PlcScanEngine
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.ScannableBulletList
import com.logicalladder.ui.components.extractBulletPoints
import com.logicalladder.ui.components.summarizeForScan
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
import com.logicalladder.ui.viewmodel.MainUiState


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KnowledgeBankTemplateStudySheet(
    template: KnowledgeTemplate,
    onDismiss: () -> Unit,
    onOpenTestBench: (String) -> Unit,
    onLoadTemplateIntoSandbox: (KnowledgeTemplate) -> Unit,
) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val previewSnapshot = remember(template.id) {
            val engine = PlcScanEngine(template.program, template.ioControls)
            template.analogValues.forEach { (tag, pct) -> engine.setAnalogTag(tag, pct) }
            engine.stepScan(0L)
        }
        var showWalkthrough by remember(template.id) { mutableStateOf(false) }
        var showTagGuide by remember(template.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            containerColor = GunmetalSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = IndustrialCyanDim) {
                            Text(
                                text = template.shortCode,
                                style = MaterialTheme.typography.labelLarge,
                                color = IndustrialCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = template.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = OffWhiteText
                            )
                            Text(
                                text = "${template.difficulty} • ${template.program.rungs.size} Rungs",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMuted
                            )
                        }
                    }
                }

                Text(
                    text = summarizeForScan(template.summary, 110),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )

                // Visual Ladder Diagram FIRST
                LadderCanvasCard(
                    program = template.program,
                    snapshot = previewSnapshot
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PanelAmberDim.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Text(
                            text = "Watch Out",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PanelAmber
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summarizeForScan(template.commonMistake, 120),
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText
                        )
                    }
                }

                // Collapsible Scan-by-Scan Walkthrough
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showWalkthrough = !showWalkthrough }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Step-by-Step Walkthrough (${template.studyWalkthrough.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = IndustrialCyan
                        )
                        Icon(
                            imageVector = if (showWalkthrough) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Walkthrough",
                            tint = IndustrialCyan
                        )
                    }
                }
                AnimatedVisibility(visible = showWalkthrough) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        template.studyWalkthrough.forEachIndexed { index, stepText ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RecessedRail,
                                border = BorderStroke(1.dp, BorderSlate),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = LogixGreenDim
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LogixGreen,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = stepText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText
                                    )
                                }
                            }
                        }
                    }
                }

                // Collapsible Tag Guide
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTagGuide = !showTagGuide }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "I/O & Tag Map (${template.tagGuide.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = IndustrialCyan
                        )
                        Icon(
                            imageVector = if (showTagGuide) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Tag Map",
                            tint = IndustrialCyan
                        )
                    }
                }
                AnimatedVisibility(visible = showTagGuide) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        template.tagGuide.forEach { tagInfo ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, BorderSlate),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tagInfo.tag,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = OffWhiteText
                                        )
                                        Text(
                                            text = tagInfo.role,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SteelMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ObsidianBg
                                    ) {
                                        Text(
                                            text = tagInfo.kind.shortCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IndustrialCyan,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    OutlinedButton(
                        onClick = {
                            val benchId = template.benchTemplateId
                            onDismiss()
                            onOpenTestBench(benchId)
                        },
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("template_sheet_bench_${template.id}")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = IndustrialCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Bench", style = MaterialTheme.typography.labelLarge, color = IndustrialCyan, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            val chosen = template
                            onDismiss()
                            onLoadTemplateIntoSandbox(chosen)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LogixGreen,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("template_sheet_load_sandbox_${template.id}")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load Sandbox", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
}
