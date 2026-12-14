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
import com.logicalladder.ui.theme.WorkbenchDensity
import com.logicalladder.ui.viewmodel.MainUiState

private enum class KnowledgeBankSection {
    TEMPLATES,
    INSTRUCTIONS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KnowledgeBankScreen(
    uiState: MainUiState,
    onSelectCategory: (ConceptCategory?) -> Unit,
    onOpenTestBench: (String) -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onLoadTemplateIntoSandbox: (KnowledgeTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(KnowledgeBankSection.TEMPLATES) }
    var selectedTemplateCategory by remember { mutableStateOf(KnowledgeTemplateCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedConcept by remember { mutableStateOf<ConceptReference?>(null) }
    var studiedTemplate by remember { mutableStateOf<KnowledgeTemplate?>(null) }

    val normalizedQuery = searchQuery.trim()
    val templates = remember(selectedTemplateCategory, normalizedQuery) {
        val byCat = if (selectedTemplateCategory == KnowledgeTemplateCategory.ALL) {
            KnowledgeTemplateCatalog.templates
        } else {
            KnowledgeTemplateCatalog.templates.filter { it.category == selectedTemplateCategory }
        }
        if (normalizedQuery.isEmpty()) {
            byCat
        } else {
            byCat.filter { tmpl ->
                tmpl.title.contains(normalizedQuery, ignoreCase = true) ||
                    tmpl.shortCode.contains(normalizedQuery, ignoreCase = true) ||
                    tmpl.summary.contains(normalizedQuery, ignoreCase = true) ||
                    tmpl.tagGuide.any { it.tag.contains(normalizedQuery, ignoreCase = true) }
            }
        }
    }

    val concepts = remember(uiState.selectedCategory, normalizedQuery) {
        val cat = uiState.selectedCategory
        val byCat = if (cat == null) CurriculumCatalog.conceptReferences
        else CurriculumCatalog.conceptReferences.filter { it.category == cat }
        if (normalizedQuery.isEmpty()) {
            byCat
        } else {
            byCat.filter { c ->
                c.mnemonic.contains(normalizedQuery, ignoreCase = true) ||
                    c.fullName.contains(normalizedQuery, ignoreCase = true) ||
                    c.summary.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val masteryById = remember(uiState.armedConcepts) {
        uiState.armedConcepts.associateBy { it.reference.id }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            horizontal = WorkbenchDensity.PanelPadding,
            vertical = WorkbenchDensity.PanelPaddingCompact
        ),
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Catalog",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = onOpenTroubleshooting,
                            border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_troubleshooting_from_bank_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BugReport,
                                contentDescription = "Fault Lab",
                                tint = PanelAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Faults", style = MaterialTheme.typography.labelSmall, color = PanelAmber, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenTestBench("bench_seal_in") },
                            border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_test_bench_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = "Test Bench",
                                tint = IndustrialCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bench", style = MaterialTheme.typography.labelSmall, color = IndustrialCyan, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeSection == KnowledgeBankSection.TEMPLATES) {
                                "Search templates or tags"
                            } else {
                                "Search concepts (XIC, TON…)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = IndustrialCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("bank_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = SteelMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = OffWhiteText),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndustrialCyan,
                        unfocusedBorderColor = BorderSlate,
                        focusedContainerColor = GunmetalSurface,
                        unfocusedContainerColor = GunmetalSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp)
                            .height(IntrinsicSize.Min)
                    ) {
                        val templatesSelected = activeSection == KnowledgeBankSection.TEMPLATES
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (templatesSelected) LogixGreenDim else RecessedRail,
                            border = if (templatesSelected) BorderStroke(1.dp, LogixGreen.copy(alpha = 0.65f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeSection = KnowledgeBankSection.TEMPLATES }
                                .testTag("bank_tab_templates")
                        ) {
                            Text(
                                text = "Templates (${KnowledgeTemplateCatalog.templates.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (templatesSelected) LogixGreen else SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        val instructionsSelected = activeSection == KnowledgeBankSection.INSTRUCTIONS
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (instructionsSelected) IndustrialCyanDim else RecessedRail,
                            border = if (instructionsSelected) BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.65f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeSection = KnowledgeBankSection.INSTRUCTIONS }
                                .testTag("bank_tab_instructions")
                        ) {
                            Text(
                                text = "Concepts (${CurriculumCatalog.conceptReferences.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (instructionsSelected) IndustrialCyan else SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (activeSection == KnowledgeBankSection.TEMPLATES) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        KnowledgeTemplateCategory.entries.forEach { category ->
                            FilterChip(
                                selected = selectedTemplateCategory == category,
                                onClick = { selectedTemplateCategory = category },
                                label = { Text(category.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LogixGreenDim,
                                    selectedLabelColor = LogixGreen,
                                    containerColor = GunmetalSurface,
                                    labelColor = SteelMuted
                                )
                            )
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = uiState.selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LogixGreenDim,
                                selectedLabelColor = LogixGreen,
                                containerColor = GunmetalSurface,
                                labelColor = SteelMuted
                            )
                        )
                        ConceptCategory.entries.forEach { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LogixGreenDim,
                                    selectedLabelColor = LogixGreen,
                                    containerColor = GunmetalSurface,
                                    labelColor = SteelMuted
                                )
                            )
                        }
                    }
                }
            }
        }

        if (activeSection == KnowledgeBankSection.TEMPLATES) {
            if (templates.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    ) {
                        Text(
                            text = "No templates match \"$searchQuery\". Try another instruction or tag name.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(templates, key = { it.id }) { template ->
                    TemplateLibraryCard(
                        template = template,
                        onStudy = { studiedTemplate = template },
                        onLoadInSandbox = { onLoadTemplateIntoSandbox(template) },
                        modifier = Modifier.widthIn(max = 640.dp)
                    )
                }
            }
        } else {
            if (concepts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    ) {
                        Text(
                            text = "No instructions match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            items(concepts, key = { it.id }) { concept ->
                val armedItem = masteryById[concept.id]
                Surface(
                    shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(WorkbenchDensity.PanelCorner))
                        .clickable { inspectedConcept = concept }
                        .testTag("bank_concept_${concept.id}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                        modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = IndustrialCyanDim
                                ) {
                                    Text(
                                        text = concept.mnemonic,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IndustrialCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = concept.fullName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OffWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (armedItem != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LogixGreenDim
                                ) {
                                    Text(
                                        text = "${armedItem.effectiveStrength}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LogixGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = concept.symbolDiagram,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LogixGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    studiedTemplate?.let { template ->
        KnowledgeBankTemplateStudySheet(
            template = template,
            onDismiss = { studiedTemplate = null },
            onOpenTestBench = onOpenTestBench,
            onLoadTemplateIntoSandbox = onLoadTemplateIntoSandbox
        )
    }

    inspectedConcept?.let { concept ->
        KnowledgeBankConceptSheet(
            concept = concept,
            onDismiss = { inspectedConcept = null },
            onOpenTestBench = onOpenTestBench
        )
    }
}
