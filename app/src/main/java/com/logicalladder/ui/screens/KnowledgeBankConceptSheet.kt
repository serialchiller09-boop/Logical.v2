package com.logicalladder.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicalladder.data.curriculum.ConceptReference
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.WorkbenchDensity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KnowledgeBankConceptSheet(
    concept: ConceptReference,
    onDismiss: () -> Unit,
    onOpenTestBench: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = WorkbenchDensity.PanelPadding,
                    vertical = WorkbenchDensity.PanelPaddingCompact
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(6.dp), color = IndustrialCyanDim) {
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
                    style = MaterialTheme.typography.titleMedium,
                    color = OffWhiteText
                )
            }

            Surface(
                shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
                color = ObsidianBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = concept.symbolDiagram,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LogixGreen,
                    modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)
                )
            }

            ExpandableDetailsBlock(
                fullText = concept.summary + "\n\n" + concept.scanBehavior,
                collapsedLabel = "Details",
                expandedLabel = "Hide Details"
            )

            ExpandableDetailsBlock(
                fullText = concept.commonPitfall,
                accent = PanelAmber
            )

            Button(
                onClick = {
                    val templateId = concept.benchTemplateId
                    onDismiss()
                    onOpenTestBench(templateId)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LogixGreen,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("launch_bench_from_concept")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test Bench", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
