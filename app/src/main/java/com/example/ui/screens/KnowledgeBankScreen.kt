package com.example.ui.screens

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
import com.example.data.curriculum.ConceptCategory
import com.example.data.curriculum.ConceptReference
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.curriculum.KnowledgeTemplate
import com.example.data.curriculum.KnowledgeTemplateCatalog
import com.example.data.curriculum.KnowledgeTemplateCategory
import com.example.plc.PlcScanEngine
import com.example.ui.components.ExpandableDetailsBlock
import com.example.ui.components.LadderCanvasCard
import com.example.ui.components.ScannableBulletList
import com.example.ui.components.extractBulletPoints
import com.example.ui.components.summarizeForScan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.IndustrialCyan
import com.example.ui.theme.IndustrialCyanDim
import com.example.ui.theme.LogixGreen
import com.example.ui.theme.LogixGreenDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PanelAmber
import com.example.ui.theme.PanelAmberDim
import com.example.ui.theme.RecessedRail
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.MainUiState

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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Knowledge Bank",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = OffWhiteText
                        )
                        Text(
                            text = "Allen-Bradley templates & instruction reference",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onOpenTroubleshooting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PanelAmberDim,
                                contentColor = PanelAmber
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_troubleshooting_from_bank_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BugReport,
                                contentDescription = "Fault Lab",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fault Lab", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        Button(
                            onClick = { onOpenTestBench("bench_seal_in") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndustrialCyanDim,
                                contentColor = IndustrialCyan
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_test_bench_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = "Test Bench",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bench", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeSection == KnowledgeBankSection.TEMPLATES) {
                                "Search templates, tags, or mnemonics (LIM, MUL, OSR)..."
                            } else {
                                "Search instructions (XIC, TON, EQU, MOV, DIV)..."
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
                    shape = RoundedCornerShape(12.dp),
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

                Spacer(modifier = Modifier.height(8.dp))

                // Mode Switcher: Ladder Templates Library | Instruction Reference
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                            .height(IntrinsicSize.Min)
                    ) {
                        val templatesSelected = activeSection == KnowledgeBankSection.TEMPLATES
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (templatesSelected) LogixGreenDim else RecessedRail,
                            border = if (templatesSelected) BorderStroke(1.dp, LogixGreen.copy(alpha = 0.65f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { activeSection = KnowledgeBankSection.TEMPLATES }
                                .testTag("bank_tab_templates")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Ladder Templates (${KnowledgeTemplateCatalog.templates.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (templatesSelected) LogixGreen else SteelMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val instructionsSelected = activeSection == KnowledgeBankSection.INSTRUCTIONS
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (instructionsSelected) IndustrialCyanDim else RecessedRail,
                            border = if (instructionsSelected) BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.65f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { activeSection = KnowledgeBankSection.INSTRUCTIONS }
                                .testTag("bank_tab_instructions")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Instructions (${CurriculumCatalog.conceptReferences.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (instructionsSelected) IndustrialCyan else SteelMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (activeSection == KnowledgeBankSection.TEMPLATES) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        KnowledgeTemplateCategory.entries.forEach { category ->
                            FilterChip(
                                selected = selectedTemplateCategory == category,
                                onClick = { selectedTemplateCategory = category },
                                label = { Text(category.label) },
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = uiState.selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All") },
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
                                label = { Text(category.label) },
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
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { inspectedConcept = concept }
                        .testTag("bank_concept_${concept.id}")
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
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = IndustrialCyanDim
                                ) {
                                    Text(
                                        text = concept.mnemonic,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IndustrialCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = concept.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffWhiteText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (armedItem != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LogixGreenDim
                                ) {
                                    Text(
                                        text = "${armedItem.effectiveStrength}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LogixGreen,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = concept.symbolDiagram,
                                style = MaterialTheme.typography.labelMedium,
                                color = LogixGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = summarizeForScan(concept.summary, 92),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    studiedTemplate?.let { template ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val previewSnapshot = remember(template.id) {
            val engine = PlcScanEngine(template.program, template.ioControls)
            template.analogValues.forEach { (tag, pct) -> engine.setAnalogTag(tag, pct) }
            engine.stepScan(0L)
        }
        var showWalkthrough by remember(template.id) { mutableStateOf(false) }
        var showTagGuide by remember(template.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { studiedTemplate = null },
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
                            studiedTemplate = null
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
                            studiedTemplate = null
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

    inspectedConcept?.let { concept ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedConcept = null },
            sheetState = sheetState,
            containerColor = GunmetalSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = IndustrialCyanDim) {
                        Text(
                            text = concept.mnemonic,
                            style = MaterialTheme.typography.labelLarge,
                            color = IndustrialCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = concept.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = OffWhiteText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = concept.symbolDiagram,
                        style = MaterialTheme.typography.labelLarge,
                        color = LogixGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                val behaviorBullets = remember(concept.id) { extractBulletPoints(concept.scanBehavior, 3) }
                Text(
                    text = "How It Scans",
                    style = MaterialTheme.typography.titleSmall,
                    color = IndustrialCyan
                )
                ScannableBulletList(
                    bullets = behaviorBullets,
                    accent = IndustrialCyan
                )
                if (concept.scanBehavior.length > 130) {
                    ExpandableDetailsBlock(
                        collapsedLabel = "Full reference notes",
                        expandedLabel = "Hide notes",
                        fullText = concept.scanBehavior
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PanelAmberDim.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Watch Out",
                            style = MaterialTheme.typography.titleSmall,
                            color = PanelAmber
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = summarizeForScan(concept.commonPitfall, 120),
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText
                        )
                    }
                }

                Button(
                    onClick = {
                        val templateId = concept.benchTemplateId
                        inspectedConcept = null
                        onOpenTestBench(templateId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogixGreen,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("launch_bench_from_concept")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simulate in Test Bench", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateLibraryCard(
    template: KnowledgeTemplate,
    onStudy: () -> Unit,
    onLoadInSandbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onStudy)
            .testTag("bank_template_${template.id}")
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndustrialCyanDim
                    ) {
                        Text(
                            text = template.shortCode,
                            style = MaterialTheme.typography.labelLarge,
                            color = IndustrialCyan,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${template.category.label} • ${template.difficulty}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = SteelMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate)
                ) {
                    Text(
                        text = "${template.program.rungs.size} rung${if (template.program.rungs.size > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LogixGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = summarizeForScan(template.summary, 86),
                style = MaterialTheme.typography.bodySmall,
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            val visibleTags = template.tagGuide.take(3)
            val overflowTagsCount = (template.tagGuide.size - visibleTags.size).coerceAtLeast(0)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visibleTags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Text(
                            text = tag.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = OffWhiteText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (overflowTagsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RecessedRail,
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Text(
                            text = "+$overflowTagsCount tags",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SteelMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                OutlinedButton(
                    onClick = onStudy,
                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .testTag("study_template_${template.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = IndustrialCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Study",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialCyan,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onLoadInSandbox,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogixGreenDim,
                        contentColor = LogixGreen
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .testTag("load_template_${template.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Run in Sandbox",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
