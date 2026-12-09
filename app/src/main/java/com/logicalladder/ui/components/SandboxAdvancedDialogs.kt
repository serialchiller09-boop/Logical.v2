package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicalladder.plc.PlcWatchdogFault
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted

@Composable
fun WatchdogFaultBanner(
    fault: PlcWatchdogFault,
    onClearFault: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FaultRedDim,
        border = BorderStroke(1.5.dp, FaultRed),
        modifier = modifier
            .fillMaxWidth()
            .testTag("watchdog_fault_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "PLC Fault",
                tint = FaultRed,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PLC WATCHDOG FAULT • ${fault.code}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = FaultRed
                )
                Text(
                    text = "${fault.message} (${fault.routineId} R${fault.rungIndex.toString().padStart(4, '0')})",
                    style = MaterialTheme.typography.bodySmall,
                    color = OffWhiteText
                )
            }
            Button(
                onClick = onClearFault,
                colors = ButtonDefaults.buttonColors(containerColor = FaultRed, contentColor = ObsidianBg),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("sandbox_clear_watchdog_button")
            ) {
                Text("Clear", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun RoutineNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    canDelete: Boolean = false,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalSurface,
        title = {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OffWhiteText)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subroutine Name (e.g. ToolChange)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndustrialCyan,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_routine_name_input")
                )
                if (canDelete && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("dialog_delete_routine_button")
                    ) {
                        Text("Delete Subroutine", color = FaultRed)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                modifier = Modifier.testTag("dialog_confirm_routine_name")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SteelMuted)
            }
        }
    )
}

@Composable
fun ProcessModelSelectorRow(
    selected: ProcessPlantModel,
    onSelect: (ProcessPlantModel) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Text(
            text = "PLANT:",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = SteelMuted
        )
        Spacer(modifier = Modifier.width(2.dp))
        ProcessPlantModel.entries.forEach { model ->
            val label = when (model) {
                ProcessPlantModel.NONE -> "Manual I/O"
                ProcessPlantModel.TANK_FILL -> "Tank PID Physics"
                ProcessPlantModel.CNC_AXIS -> "CNC Tool/Axis"
            }
            FilterChip(
                selected = selected == model,
                onClick = { onSelect(model) },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = IndustrialCyanDim,
                    selectedLabelColor = IndustrialCyan,
                    containerColor = RecessedRail,
                    labelColor = SteelMuted
                ),
                modifier = Modifier.testTag("process_model_${model.name.lowercase()}")
            )
        }
    }
}
