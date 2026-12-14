package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.logicalladder.data.repository.SavedProgramSummary
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveProgramDialog(
    initialTitle: String,
    initialDescription: String,
    activeSavedProgramId: Long?,
    rungCount: Int,
    tagCount: Int,
    onDismiss: () -> Unit,
    onConfirmSave: (name: String, description: String, saveAsNew: Boolean) -> Unit
) {
    val defaultName = remember(initialTitle) {
        if (initialTitle == "Custom I/O Sandbox") "My Ladder Circuit" else initialTitle
    }
    var name by remember { mutableStateOf(defaultName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalSurface,
        title = {
            Text(
                text = if (activeSavedProgramId != null) "Save or Update Circuit" else "Save Circuit Locally",
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$rungCount rung${if (rungCount == 1) "" else "s"} • $tagCount tags",
                            style = MaterialTheme.typography.labelMedium,
                            color = IndustrialCyan
                        )
                        Text(
                            text = "Stored on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Program Name") },
                    placeholder = { Text("e.g. Conveyor Start-Stop") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LogixGreen,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText,
                        focusedLabelColor = LogixGreen,
                        unfocusedLabelColor = SteelMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_save_program_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (optional)") },
                    placeholder = { Text("Latching motor starter with pot alarm") },
                    maxLines = 2,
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
                        .testTag("dialog_save_program_notes_input")
                )

                if (activeSavedProgramId != null) {
                    OutlinedButton(
                        onClick = { onConfirmSave(name, description, true) },
                        enabled = name.isNotBlank(),
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("dialog_confirm_save_new_program")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            tint = IndustrialCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save as New Copy", color = IndustrialCyan)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(name, description, activeSavedProgramId == null) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                modifier = Modifier.testTag("dialog_confirm_save_program")
            ) {
                Text(if (activeSavedProgramId != null) "Update" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SteelMuted)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedProgramsSheet(
    savedPrograms: List<SavedProgramSummary>,
    activeSavedProgramId: Long?,
    onDismiss: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onImportJson: () -> Unit,
    onExportProgram: (SavedProgramSummary) -> Unit,
    onLoadProgram: (Long) -> Unit,
    onDeleteProgram: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingDelete by remember { mutableStateOf<SavedProgramSummary?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Saved (${savedPrograms.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText
                    )
                    ExpandableDetailsBlock(
                        fullText = "Stored on this device. Export or import JSON circuits from here.",
                        collapsedLabel = "Details",
                        expandedLabel = "Hide Details"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onImportJson()
                        },
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_import_json_button")
                    ) {
                        Icon(
                            Icons.Filled.FileDownload,
                            contentDescription = "Import JSON",
                            tint = IndustrialCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenSaveDialog()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LogixGreenDim,
                            contentColor = LogixGreen
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_save_current_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (savedPrograms.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = IndustrialCyan,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No Saved Circuits Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = OffWhiteText
                        )
                        Text(
                            text = "Build a ladder rung or drop a pattern, then tap Save to keep your tags, rungs, and pot settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(savedPrograms, key = { it.id }) { item ->
                        val isActive = item.id == activeSavedProgramId
                        SavedProgramRow(
                            item = item,
                            isActive = isActive,
                            onExport = { onExportProgram(item) },
                            onLoad = {
                                onLoadProgram(item.id)
                                onDismiss()
                            },
                            onRequestDelete = { pendingDelete = item }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = GunmetalSurface,
            title = {
                Text("Delete Saved Circuit?", style = MaterialTheme.typography.titleLarge, color = OffWhiteText)
            },
            text = {
                Text(
                    text = "Remove '${target.name}' from saved circuits? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProgram(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FaultRed, contentColor = OffWhiteText),
                    modifier = Modifier.testTag("confirm_delete_saved_program")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = SteelMuted)
                }
            }
        )
    }
}

@Composable
private fun SavedProgramRow(
    item: SavedProgramSummary,
    isActive: Boolean,
    onExport: () -> Unit,
    onLoad: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (isActive) LogixGreen.copy(alpha = 0.7f) else BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_program_row_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LogixGreenDim
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BookmarkAdded,
                                    contentDescription = null,
                                    tint = LogixGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "OPEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LogixGreen
                                )
                            }
                        }
                    }
                }

                if (item.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${item.rungCount} rung${if (item.rungCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan
                    )
                    Text(
                        text = "${item.tagCount} tags",
                        style = MaterialTheme.typography.labelSmall,
                        color = PanelAmber
                    )
                    Text(
                        text = formatSavedTimestamp(item.updatedAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onExport,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("export_saved_program_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileUpload,
                        contentDescription = "Export ${item.name} as JSON",
                        tint = IndustrialCyan
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_saved_program_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete ${item.name}",
                        tint = FaultRed
                    )
                }

                Button(
                    onClick = onLoad,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndustrialCyanDim,
                        contentColor = IndustrialCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("load_saved_program_${item.id}")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Load", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun formatSavedTimestamp(millis: Long): String {
    val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${diff / 60_000L}m ago"
        diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }
}
