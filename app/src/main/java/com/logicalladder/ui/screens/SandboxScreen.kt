package com.logicalladder.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.GuidedBuildAction
import com.logicalladder.plc.GuidedMissionEvaluation
import com.logicalladder.plc.GuidedSandboxMissionCatalog
import com.logicalladder.plc.GuidedStepHint
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderPattern
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MachineScenario
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.OutputInstruction
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PatternCategory
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.components.CrossReferenceSheet
import com.logicalladder.ui.components.HardwareRackPanel
import com.logicalladder.ui.components.IoControlDeck
import com.logicalladder.ui.components.LadderCanvasCard
import com.logicalladder.ui.components.MachineVisualizerCard
import com.logicalladder.ui.components.PatternDragGhost
import com.logicalladder.ui.components.PatternLibraryPanel
import com.logicalladder.ui.components.ProcessModelSelectorRow
import com.logicalladder.ui.components.RoutineNameDialog
import com.logicalladder.ui.components.RoutineTabStrip
import com.logicalladder.ui.components.SaveProgramDialog
import com.logicalladder.ui.components.SavedProgramsSheet
import com.logicalladder.ui.components.ScanDiagnosticsPanel
import com.logicalladder.ui.components.TrendChartPanel
import com.logicalladder.ui.components.WatchAndForcePanel
import com.logicalladder.ui.components.WatchdogFaultBanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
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
import com.logicalladder.ui.viewmodel.SandboxInputType
import com.logicalladder.ui.viewmodel.SandboxOutputType
import com.logicalladder.ui.viewmodel.SandboxTagKind
import com.logicalladder.ui.viewmodel.SandboxLiveScan
import com.logicalladder.ui.viewmodel.SandboxUiState
import com.logicalladder.ui.viewmodel.SandboxViewModel

private enum class SandboxSubTab(val label: String, val compactLabel: String, val tag: String) {
    BUILD("Build", "Build", "sandbox_tab_build"),
    WATCH("Watch & I/O", "Watch", "sandbox_tab_watch"),
    TREND("Trend & PID", "Trend", "sandbox_tab_trend"),
    SCAN_TIMER("Scan", "Scan", "sandbox_tab_scan")
}

@Composable
private fun SandboxLiveSnapshot(
    viewModel: SandboxViewModel,
    content: @Composable (SandboxLiveScan) -> Unit
) {
    val live by viewModel.liveScan.collectAsStateWithLifecycle()
    content(live)
}

@Composable
private fun CompactSandboxActionRow(
    hasUnsavedChanges: Boolean,
    hasActiveProgram: Boolean,
    savedCount: Int,
    menuExpanded: Boolean,
    onMenuExpanded: (Boolean) -> Unit,
    onSave: () -> Unit,
    onAddTag: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenCrossRef: () -> Unit,
    onExport: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasUnsavedChanges) LogixGreen else LogixGreenDim,
                contentColor = if (hasUnsavedChanges) ObsidianBg else LogixGreen
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .minimumInteractiveComponentSize()
                .testTag("sandbox_save_button")
        ) {
            Icon(Icons.Filled.Save, contentDescription = "Save", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (hasUnsavedChanges) "Save" else "Saved",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
        OutlinedButton(
            onClick = onAddTag,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .minimumInteractiveComponentSize()
                .testTag("sandbox_add_tag_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add tag", tint = IndustrialCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tag", color = IndustrialCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        Box {
            OutlinedButton(
                onClick = { onMenuExpanded(true) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .minimumInteractiveComponentSize()
                    .testTag("sandbox_more_actions_button")
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More actions", tint = OffWhiteText)
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { onMenuExpanded(false) }
            ) {
                DropdownMenuItem(
                    text = { Text(if (hasActiveProgram) "Saved ($savedCount)" else "Saved") },
                    onClick = {
                        onMenuExpanded(false)
                        onOpenSaved()
                    },
                    modifier = Modifier.testTag("sandbox_saved_button")
                )
                DropdownMenuItem(
                    text = { Text("Cross reference") },
                    onClick = {
                        onMenuExpanded(false)
                        onOpenCrossRef()
                    },
                    modifier = Modifier.testTag("sandbox_xref_button")
                )
                DropdownMenuItem(
                    text = { Text("Export JSON") },
                    onClick = {
                        onMenuExpanded(false)
                        onExport()
                    },
                    modifier = Modifier.testTag("sandbox_export_json_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SandboxScreen(
    viewModel: SandboxViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAddTagDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var showAddInputSheet by remember { mutableStateOf(false) }
    var showAddOutputSheet by remember { mutableStateOf(false) }
    var showAddBranchDialog by remember { mutableStateOf(false) }
    var editingNodeTarget by remember { mutableStateOf<Pair<Int, LadderNode>?>(null) }
    var selectedPatternCategory by remember { mutableStateOf(PatternCategory.ALL) }
    var showPatternsPanel by remember { mutableStateOf(false) }
    var isMachineCompact by remember { mutableStateOf(false) }
    var editingCommentRungIdx by remember { mutableStateOf<Int?>(null) }
    var activeSubTab by remember { mutableStateOf(SandboxSubTab.BUILD) }
    var selectedMachineScenario by remember { mutableStateOf(MachineScenario.AUTO) }
    var showMoreActions by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var showCrossRefSheet by remember { mutableStateOf(false) }
    var showNewRoutineDialog by remember { mutableStateOf(false) }
    var editingSubroutine by remember { mutableStateOf<PlcRoutine?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonPayload = pendingExportJson
        pendingExportJson = null
        if (uri != null && jsonPayload != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(jsonPayload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) "Exported circuit JSON" else "Could not write JSON file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                if (jsonText != null) {
                    val imported = viewModel.importProgramJson(jsonText, saveToLibrary = true)
                    val feedback = viewModel.uiState.value.statusMessage
                        ?: if (imported) "Imported PLC circuit" else "Import failed"
                    Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not read selected file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var activeDragPattern by remember { mutableStateOf<LadderPattern?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var dropZoneBounds by remember { mutableStateOf<Rect?>(null) }

    val isOverDropZone = activeDragPattern != null &&
        (dropZoneBounds?.contains(dragPointerRoot) == true)

    LaunchedEffect(Unit) {
        if (state.isScanning) viewModel.startScanLoop()
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopScanLoop() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
            }
    ) {
        val isWideWorkbench = maxWidth >= 760.dp
        val pinWorkbench = !isWideWorkbench && activeSubTab == SandboxSubTab.BUILD
        val shortWorkbench = maxHeight < 760.dp
        val machineCap = if (shortWorkbench) 72.dp else 148.dp
        val builderCap = if (shortWorkbench) 96.dp else 210.dp
        val ladderMin = if (shortWorkbench) 72.dp else 160.dp
        val maxContentWidth = if (isWideWorkbench) 1180.dp else 640.dp
        val pageScroll = rememberScrollState()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .then(if (pinWorkbench) Modifier else Modifier.verticalScroll(pageScroll))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .then(if (pinWorkbench) Modifier.weight(1f) else Modifier)
            ) {
            // Compact Header
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "I/O Sandbox",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (state.ultraCompactMode) IndustrialCyanDim else RecessedRail,
                            border = BorderStroke(
                                1.dp,
                                if (state.ultraCompactMode) IndustrialCyan else BorderSlate
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.toggleUltraCompactMode() }
                                .testTag("sandbox_ultra_compact_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ViewCompact,
                                    contentDescription = "Toggle Compact Phone Mode",
                                    tint = if (state.ultraCompactMode) IndustrialCyan else SteelMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (state.ultraCompactMode) "Compact" else "Full",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (state.ultraCompactMode) IndustrialCyan else SteelMuted
                                )
                            }
                        }
                        if (state.technicianTotalXp > 0 || state.sessionBonusXp > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = LogixGreenDim,
                                border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = "Technician XP",
                                        tint = LogixGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "${state.technicianTotalXp} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LogixGreen
                                    )
                                }
                            }
                        }
                        val statusLabel = when {
                            state.activeSavedProgramId != null && !state.hasUnsavedChanges -> "SAVED"
                            state.hasUnsavedChanges -> "MODIFIED"
                            else -> "DRAFT"
                        }
                        val statusColor = when {
                            state.activeSavedProgramId != null && !state.hasUnsavedChanges -> LogixGreen
                            state.hasUnsavedChanges -> PanelAmber
                            else -> IndustrialCyan
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Compact Workspace Actions Bar: Save, Saved Library, Add Tag, Export
                if (isWideWorkbench) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Button(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.hasUnsavedChanges) LogixGreen else LogixGreenDim,
                            contentColor = if (state.hasUnsavedChanges) ObsidianBg else LogixGreen
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (state.activeSavedProgramId != null && state.hasUnsavedChanges) "Save*" else "Save",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showSavedSheet = true },
                        border = BorderStroke(1.dp, BorderSlate),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_saved_button")
                    ) {
                        Icon(
                            Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = OffWhiteText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Saved (${state.savedPrograms.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showAddTagDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndustrialCyanDim,
                            contentColor = IndustrialCyan
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_add_tag_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Tag",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showCrossRefSheet = true },
                        border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_xref_button")
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Tag Cross-Reference",
                            tint = PanelAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "X-Ref",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = PanelAmber,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pendingExportJson = viewModel.exportCurrentWorkspaceJson()
                            exportJsonLauncher.launch(sanitizeJsonFileName(state.programTitle))
                        },
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_export_json_button")
                    ) {
                        Icon(
                            Icons.Filled.FileUpload,
                            contentDescription = "Export JSON",
                            tint = IndustrialCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "JSON",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = IndustrialCyan,
                            maxLines = 1
                        )
                    }
                }
                } else {
                    CompactSandboxActionRow(
                        hasUnsavedChanges = state.hasUnsavedChanges,
                        hasActiveProgram = state.activeSavedProgramId != null,
                        savedCount = state.savedPrograms.size,
                        menuExpanded = showMoreActions,
                        onMenuExpanded = { showMoreActions = it },
                        onSave = { showSaveDialog = true },
                        onAddTag = { showAddTagDialog = true },
                        onOpenSaved = { showSavedSheet = true },
                        onOpenCrossRef = { showCrossRefSheet = true },
                        onExport = {
                            pendingExportJson = viewModel.exportCurrentWorkspaceJson()
                            exportJsonLauncher.launch(sanitizeJsonFileName(state.programTitle))
                        }
                    )
                }

                // Compact Sub-tab Switcher (Build | Watch & I/O | Scan Timer)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RecessedRail,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(3.dp)
                    ) {
                        SandboxSubTab.entries.forEach { tab ->
                            val selected = activeSubTab == tab
                            val baseLabel = if (isWideWorkbench) tab.label else tab.compactLabel
                            val label = if (tab == SandboxSubTab.WATCH && state.forcedTags.isNotEmpty()) {
                                "$baseLabel (${state.forcedTags.size})"
                            } else {
                                baseLabel
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    selected && tab == SandboxSubTab.WATCH && state.forcedTags.isNotEmpty() -> PanelAmberDim
                                    selected -> IndustrialCyanDim
                                    else -> RecessedRail
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeSubTab = tab }
                                    .testTag(tab.tag)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected && tab == SandboxSubTab.WATCH && state.forcedTags.isNotEmpty() -> PanelAmber
                                        selected -> IndustrialCyan
                                        else -> SteelMuted
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            SandboxLiveSnapshot(viewModel) { live ->
                live.snapshot.watchdogFault?.let { fault ->
                    WatchdogFaultBanner(
                        fault = fault,
                        onClearFault = viewModel::clearWatchdogFault
                    )
                }
            }

            when (activeSubTab) {
                SandboxSubTab.BUILD -> {
                    val guidedHint = state.missionEvaluation?.nextHint
                    // On a short phone this strip scrolls so the ladder and field I/O stay in view.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (shortWorkbench) {
                                    Modifier.heightIn(max = 72.dp).verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                    if (!state.ultraCompactMode) {
                        // Preset Strip + Toggleable Pattern Library Chip
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = showPatternsPanel,
                                onClick = { showPatternsPanel = !showPatternsPanel },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Extension,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(if (showPatternsPanel) "Hide Patterns" else "Patterns") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LogixGreenDim,
                                    selectedLabelColor = LogixGreen,
                                    selectedLeadingIconColor = LogixGreen,
                                    containerColor = GunmetalSurface,
                                    labelColor = IndustrialCyan,
                                    iconColor = IndustrialCyan
                                ),
                                modifier = Modifier.testTag("sandbox_toggle_patterns_chip")
                            )
                            FilterChip(
                                selected = state.programTitle == "Custom I/O Sandbox",
                                onClick = viewModel::loadBlankStarter,
                                label = { Text("Starter Rung") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LogixGreenDim,
                                    selectedLabelColor = LogixGreen,
                                    containerColor = GunmetalSurface,
                                    labelColor = SteelMuted
                                )
                            )
                            FilterChip(
                                selected = state.programTitle == "LEDs & Analog Pots",
                                onClick = viewModel::loadAnalogLedDemo,
                                label = { Text("LEDs & Pots") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PanelAmberDim,
                                    selectedLabelColor = PanelAmber,
                                    containerColor = GunmetalSurface,
                                    labelColor = SteelMuted
                                )
                            )
                            CurriculumCatalog.benchTemplates.forEach { tmpl ->
                                FilterChip(
                                    selected = state.programTitle == tmpl.title,
                                    onClick = { viewModel.loadPresetTemplate(tmpl.id) },
                                    label = { Text(tmpl.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IndustrialCyanDim,
                                        selectedLabelColor = IndustrialCyan,
                                        containerColor = GunmetalSurface,
                                        labelColor = SteelMuted
                                    )
                                )
                            }
                        }

                        ProcessModelSelectorRow(
                            selected = state.processModel,
                            onSelect = viewModel::setProcessModel
                        )

                        // Interactive Guided Sandbox Mission Bar (step-by-step build + bonus XP)
                        GuidedMissionBanner(
                            activeMissionId = state.activeMissionId,
                            evaluation = state.missionEvaluation,
                            awardedMilestoneKeys = state.awardedMilestoneKeys,
                            recentXpBanner = state.recentXpBanner,
                            onStartMission = { mission ->
                                selectedMachineScenario = mission.scenario
                                viewModel.startGuidedMission(mission.id)
                            },
                            onExitMission = viewModel::exitGuidedMission,
                            onDismissXpBanner = viewModel::dismissXpBanner
                        )

                        // Collapsible Draggable Pre-Built Pattern Library
                        AnimatedVisibility(visible = showPatternsPanel) {
                            PatternLibraryPanel(
                                selectedCategory = selectedPatternCategory,
                                onSelectCategory = { selectedPatternCategory = it },
                                onInsertPattern = { pattern, replace ->
                                    viewModel.insertPattern(pattern, replaceWorkspace = replace)
                                },
                                onDragStart = { pattern, rootPos ->
                                    activeDragPattern = pattern
                                    dragPointerRoot = rootPos
                                },
                                onDragMove = { rootPos ->
                                    dragPointerRoot = rootPos
                                },
                                onDragEnd = {
                                    val dragged = activeDragPattern
                                    val droppedInside = dragged != null &&
                                        (dropZoneBounds?.contains(dragPointerRoot) == true)
                                    if (droppedInside && dragged != null) {
                                        viewModel.insertPattern(dragged, replaceWorkspace = false)
                                    }
                                    activeDragPattern = null
                                },
                                onDragCancel = {
                                    activeDragPattern = null
                                }
                            )
                        }
                    }

                    // Multi-Routine Tabs (MainRoutine + Subroutines)
                    SandboxLiveSnapshot(viewModel) { live ->
                        RoutineTabStrip(
                            program = state.program,
                            activeRoutineId = state.activeRoutineId,
                            executedRoutineIds = live.snapshot.executedRoutineIds,
                            onSelectRoutine = viewModel::selectRoutine,
                            onAddSubroutine = { showNewRoutineDialog = true },
                            onEditSubroutine = { editingSubroutine = it }
                        )
                    }
                    }

                    // Live Plant Floor Machine Visualizer
                    val activeForcesBanner: @Composable () -> Unit = {
                        if (state.forcedTags.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PanelAmberDim,
                                border = BorderStroke(1.dp, PanelAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sandbox_active_forces_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = PanelAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "FORCES (${state.forcedTags.size}) ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PanelAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = viewModel::clearAllForces,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.testTag("sandbox_banner_clear_forces")
                                    ) {
                                        Text("Clear", color = OffWhiteText, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    val machineCard: @Composable () -> Unit = {
                        SandboxLiveSnapshot(viewModel) { live ->
                        MachineVisualizerCard(
                            snapshot = live.snapshot,
                            programTags = state.tags.map { it.name },
                            hasValidationErrors = state.validationIssues.any {
                                it.severity == ValidationSeverity.ERROR
                            },
                            selectedScenario = selectedMachineScenario,
                            onSelectScenario = { selectedMachineScenario = it },
                            onLoadScenarioDemo = { scenario ->
                                selectedMachineScenario = scenario
                                viewModel.loadScenarioDemo(scenario)
                            },
                            compactMode = isMachineCompact,
                            onToggleCompact = { isMachineCompact = !isMachineCompact }
                        )
                        }
                    }

                    val ladderCard: @Composable (Modifier) -> Unit = { extraModifier ->
                        SandboxLiveSnapshot(viewModel) { live ->
                        LadderCanvasCard(
                            program = state.program,
                            snapshot = live.snapshot,
                            selectedRungIndex = state.selectedRungIndex,
                            onSelectRung = viewModel::selectRung,
                            onNodeClick = { rungIdx, node ->
                                viewModel.selectRung(rungIdx)
                                editingNodeTarget = rungIdx to node
                            },
                            routineId = state.activeRoutineId,
                            highlightedRungIndex = state.highlightedRungIndex,
                            isDropTargetActive = isOverDropZone,
                            validationIssues = state.validationIssues,
                            modifier = extraModifier.onGloballyPositioned { coords ->
                                dropZoneBounds = coords.boundsInRoot()
                            }
                        )
                        }
                    }

                    val activeRung = state.rungs.getOrNull(state.selectedRungIndex)
                    val builderCard: @Composable () -> Unit = {
                        RungBuilderCard(
                            state = state,
                            activeRung = activeRung,
                            guidedHint = guidedHint,
                            onSelectRung = viewModel::selectRung,
                            onAddRung = { viewModel.addRung() },
                            onDuplicateRung = { idx -> viewModel.duplicateRung(idx) },
                            onMoveRungUp = { idx -> viewModel.moveRung(idx, idx - 1) },
                            onMoveRungDown = { idx -> viewModel.moveRung(idx, idx + 1) },
                            onEditRungComment = { idx -> editingCommentRungIdx = idx },
                            onDeleteRung = { idx -> viewModel.deleteRung(idx) },
                            onOpenAddInput = { showAddInputSheet = true },
                            onOpenAddBranch = { showAddBranchDialog = true },
                            onOpenAddOutput = { showAddOutputSheet = true },
                            onRemoveInput = { nodeId ->
                                viewModel.removeInputElement(state.selectedRungIndex, nodeId)
                            },
                            onRemoveOutput = { outId ->
                                viewModel.removeOutputElement(state.selectedRungIndex, outId)
                            }
                        )
                    }

                    val ioDeck: @Composable () -> Unit = {
                        SandboxLiveSnapshot(viewModel) { live ->
                        IoControlDeck(
                            controls = state.ioControls,
                            inputStates = state.inputStates,
                            snapshot = live.snapshot,
                            onSetInput = viewModel::setIoState,
                            onPulseInput = viewModel::pulseIo,
                            onResetPlc = viewModel::resetPlc,
                            highlightedInputTag = if (guidedHint?.action == GuidedBuildAction.TEST_IO) {
                                guidedHint.recommendedTag
                            } else {
                                null
                            }
                        )
                        }
                    }

                    if (isWideWorkbench) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(0.92f)
                            ) {
                                if (!state.ultraCompactMode) {
                                    machineCard()
                                }
                                activeForcesBanner()
                                ioDeck()
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1.25f)
                            ) {
                                ladderCard(Modifier)
                                builderCard()
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("sandbox_workbench")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (shortWorkbench) {
                                            Modifier.height(40.dp)
                                        } else {
                                            Modifier.weight(0.22f).heightIn(max = machineCap)
                                        }
                                    )
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (!state.ultraCompactMode) {
                                    machineCard()
                                }
                                activeForcesBanner()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .then(if (shortWorkbench) Modifier else Modifier.heightIn(min = ladderMin))
                                    .testTag("sandbox_ladder_slot")
                            ) {
                                ladderCard(Modifier.fillMaxSize())
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (shortWorkbench) {
                                            Modifier.height(48.dp)
                                        } else {
                                            Modifier.weight(0.28f).heightIn(max = builderCap)
                                        }
                                    )
                                    .verticalScroll(rememberScrollState())
                            ) {
                                builderCard()
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (shortWorkbench) {
                                            Modifier.height(72.dp)
                                        } else {
                                            Modifier.weight(0.8f).heightIn(min = 48.dp, max = 240.dp)
                                        }
                                    )
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ioDeck()
                            }
                        }
                    }
                }

                SandboxSubTab.WATCH -> {
                    // Hardware Rack: 6 Green LEDs, 2 Amber LEDs, 2 Analog Out Potentiometers
                    SandboxLiveSnapshot(viewModel) { live ->
                    HardwareRackPanel(
                        tags = state.tags,
                        snapshot = live.snapshot,
                        analogValues = state.analogValues,
                        onSetAnalogValue = viewModel::setAnalogValue
                    )
                    }

                    SandboxLiveSnapshot(viewModel) { live ->
                    WatchAndForcePanel(
                        tags = state.tags,
                        snapshot = live.snapshot,
                        forcedTags = state.forcedTags,
                        onSetForce = viewModel::setTagForce,
                        onClearAllForces = viewModel::clearAllForces
                    )
                    }

                    // Tag Directory Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "DEFINED TAGS (${state.tags.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IndustrialCyan
                                )
                                state.statusMessage?.let { msg ->
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LogixGreen,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .clickable { viewModel.clearStatusMessage() }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ElevatedCard,
                                        border = BorderStroke(1.dp, BorderSlate)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        ) {
                                            Text(
                                                text = tag.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OffWhiteText
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = tag.kind.shortCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (tag.kind) {
                                                    SandboxTagKind.LED_GREEN, SandboxTagKind.COIL_BOOL -> LogixGreen
                                                    SandboxTagKind.LED_AMBER -> PanelAmber
                                                    else -> IndustrialCyan
                                                }
                                            )
                                            if (state.tags.size > 1) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .padding(start = 2.dp)
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { viewModel.removeTag(tag.name) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Remove ${tag.name}",
                                                        tint = SteelMuted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SandboxSubTab.TREND -> {
                    SandboxLiveSnapshot(viewModel) { live ->
                    TrendChartPanel(
                        channels = live.trendChannels,
                        samples = live.trendSamples,
                        snapshot = live.snapshot,
                        isScanning = state.isScanning,
                        onToggleScan = viewModel::toggleScanning,
                        onStepScan = viewModel::stepSingleScan,
                        onUpdatePidTuning = viewModel::updatePidTuning
                    )
                    }
                }

                SandboxSubTab.SCAN_TIMER -> {
                    // Scan Execution Controls (moved out of Build view)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Button(
                            onClick = viewModel::toggleScanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isScanning) LogixGreenDim else PanelAmberDim,
                                contentColor = if (state.isScanning) LogixGreen else PanelAmber
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .testTag("sandbox_run_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.isScanning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isScanning) "Pause Scan" else "Run Scan"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isScanning) "RUN MODE" else "PROGRAM (EDIT)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = viewModel::stepSingleScan,
                            enabled = !state.isScanning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .testTag("sandbox_step_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Step 1 Scan",
                                tint = if (!state.isScanning) IndustrialCyan else SteelMuted
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+1 Scan",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!state.isScanning) IndustrialCyan else SteelMuted,
                                maxLines = 1
                            )
                        }
                    }

                    // PLC Scan Cycle & Current Rung Scan-Time Diagnostics
                    SandboxLiveSnapshot(viewModel) { live ->
                    ScanDiagnosticsPanel(
                        rungs = state.rungs,
                        selectedRungIndex = state.selectedRungIndex,
                        snapshot = live.snapshot,
                        isScanning = state.isScanning,
                        onSelectRung = viewModel::selectRung
                    )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }

        // Floating Drag Ghost Overlay
        activeDragPattern?.let { dragged ->
            val density = LocalDensity.current
            val halfWidthPx = with(density) { 110.dp.toPx() }
            val liftHeightPx = with(density) { 56.dp.toPx() }
            PatternDragGhost(
                pattern = dragged,
                isOverDropTarget = isOverDropZone,
                modifier = Modifier.offset {
                    IntOffset(
                        x = (dragPointerRoot.x - rootOrigin.x - halfWidthPx).roundToInt(),
                        y = (dragPointerRoot.y - rootOrigin.y - liftHeightPx).roundToInt()
                    )
                }
            )
        }
    }

    if (showAddTagDialog) {
        AddTagDialog(
            onDismiss = { showAddTagDialog = false },
            onConfirm = { name, kind ->
                viewModel.addTag(name, kind)
                showAddTagDialog = false
            }
        )
    }

    if (showSaveDialog) {
        SaveProgramDialog(
            initialTitle = state.programTitle,
            initialDescription = state.activeSavedDescription,
            activeSavedProgramId = state.activeSavedProgramId,
            rungCount = state.allProgramRungs.size,
            tagCount = state.tags.size,
            onDismiss = { showSaveDialog = false },
            onConfirmSave = { name, desc, saveAsNew ->
                viewModel.saveProgram(name = name, description = desc, saveAsNew = saveAsNew)
                showSaveDialog = false
            }
        )
    }

    if (showSavedSheet) {
        SavedProgramsSheet(
            savedPrograms = state.savedPrograms,
            activeSavedProgramId = state.activeSavedProgramId,
            onDismiss = { showSavedSheet = false },
            onOpenSaveDialog = { showSaveDialog = true },
            onImportJson = {
                importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onExportProgram = { summary ->
                scope.launch {
                    val exported = viewModel.exportSavedProgramJson(summary.id)
                    if (exported != null) {
                        val (name, json) = exported
                        pendingExportJson = json
                        showSavedSheet = false
                        exportJsonLauncher.launch(sanitizeJsonFileName(name))
                    } else {
                        Toast.makeText(context, "Could not export program", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onLoadProgram = viewModel::loadSavedProgram,
            onDeleteProgram = viewModel::deleteSavedProgram
        )
    }

    if (showCrossRefSheet) {
        CrossReferenceSheet(
            program = state.program,
            onDismiss = { showCrossRefSheet = false },
            onJumpTo = { routineId, rungIndex ->
                viewModel.jumpToCrossReference(routineId, rungIndex)
                showCrossRefSheet = false
                activeSubTab = SandboxSubTab.BUILD
            }
        )
    }

    if (showNewRoutineDialog) {
        RoutineNameDialog(
            title = "Create Subroutine",
            initialName = "Sub_${state.subroutines.size + 1}",
            confirmLabel = "Create",
            onDismiss = { showNewRoutineDialog = false },
            onConfirm = { name ->
                viewModel.addSubroutine(name)
                showNewRoutineDialog = false
            }
        )
    }

    editingSubroutine?.let { sub ->
        RoutineNameDialog(
            title = "Subroutine Settings",
            initialName = sub.name,
            confirmLabel = "Rename",
            canDelete = true,
            onDelete = {
                viewModel.deleteSubroutine(sub.id)
                editingSubroutine = null
            },
            onDismiss = { editingSubroutine = null },
            onConfirm = { newName ->
                viewModel.renameSubroutine(sub.id, newName)
                editingSubroutine = null
            }
        )
    }

    val guidedHint = state.missionEvaluation?.nextHint

    if (showAddInputSheet) {
        AddInputElementSheet(
            state = state,
            guidedHint = guidedHint,
            onDismiss = { showAddInputSheet = false },
            onAddInput = { inputType, tag, branchSlot, threshold, osrStorageTag, highLimit ->
                viewModel.addInputElement(
                    rungIndex = state.selectedRungIndex,
                    inputType = inputType,
                    tag = tag,
                    targetBranchSlot = branchSlot,
                    compareThreshold = threshold,
                    osrStorageTag = osrStorageTag,
                    compareHighLimit = highLimit
                )
                showAddInputSheet = false
            }
        )
    }

    if (showAddOutputSheet) {
        AddOutputElementSheet(
            state = state,
            guidedHint = guidedHint,
            onDismiss = { showAddOutputSheet = false },
            onAddOutput = { outputType, tag, preset, srcATag, srcBTag, srcBLit, sqoSteps, sqoMask, pidSpTag, pidCvTag ->
                viewModel.addOutputElement(
                    rungIndex = state.selectedRungIndex,
                    outputType = outputType,
                    tagName = tag,
                    presetValue = preset,
                    movSourceTag = srcATag,
                    mathSourceBTag = srcBTag,
                    mathSourceBLiteral = srcBLit,
                    sqoSteps = sqoSteps,
                    sqoMask = sqoMask,
                    pidSpTag = pidSpTag,
                    pidCvTag = pidCvTag
                )
                showAddOutputSheet = false
            }
        )
    }

    if (showAddBranchDialog) {
        AddBranchDialog(
            availableTags = state.addressableBoolTags,
            recommendedBranchTags = guidedHint?.recommendedBranchTags,
            onDismiss = { showAddBranchDialog = false },
            onConfirm = { tagA, tagB ->
                viewModel.addParallelBranchToRung(state.selectedRungIndex, tagA, tagB)
                showAddBranchDialog = false
            }
        )
    }

    editingNodeTarget?.let { (rungIdx, targetNode) ->
        EditLadderNodeSheet(
            rungIndex = rungIdx,
            node = targetNode,
            state = state,
            guidedHint = guidedHint,
            onDismiss = { editingNodeTarget = null },
            onSaveInput = { type, tag, threshold, osrStorage, highLimit ->
                viewModel.editInputNode(
                    rungIndex = rungIdx,
                    nodeId = targetNode.id,
                    inputType = type,
                    tag = tag,
                    compareThreshold = threshold,
                    osrStorageTag = osrStorage,
                    compareHighLimit = highLimit
                )
                editingNodeTarget = null
            },
            onSaveOutput = { type, tag, preset, srcATag, srcBTag, srcBLit, sqoSteps, sqoMask, pidSpTag, pidCvTag ->
                viewModel.editOutputNode(
                    rungIndex = rungIdx,
                    outputId = targetNode.id,
                    outputType = type,
                    tagName = tag,
                    presetValue = preset,
                    movSourceTag = srcATag,
                    mathSourceBTag = srcBTag,
                    mathSourceBLiteral = srcBLit,
                    sqoSteps = sqoSteps,
                    sqoMask = sqoMask,
                    pidSpTag = pidSpTag,
                    pidCvTag = pidCvTag
                )
                editingNodeTarget = null
            },
            onDeleteNode = { idToDelete ->
                if (targetNode is OutputInstruction) {
                    viewModel.removeOutputElement(rungIdx, idToDelete)
                } else {
                    viewModel.removeInputElement(rungIdx, idToDelete)
                }
                editingNodeTarget = null
            }
        )
    }

    editingCommentRungIdx?.let { rungIdx ->
        val currentComment = state.rungs.getOrNull(rungIdx)?.comment.orEmpty()
        EditRungCommentDialog(
            rungIndex = rungIdx,
            initialComment = currentComment,
            onDismiss = { editingCommentRungIdx = null },
            onConfirm = { newComment ->
                viewModel.updateRungComment(rungIdx, newComment)
                editingCommentRungIdx = null
            }
        )
    }
}

@Composable
private fun GuidedMissionBanner(
    activeMissionId: String?,
    evaluation: GuidedMissionEvaluation?,
    awardedMilestoneKeys: Set<String>,
    recentXpBanner: String?,
    onStartMission: (com.logicalladder.plc.GuidedSandboxMission) -> Unit,
    onExitMission: () -> Unit,
    onDismissXpBanner: () -> Unit
) {
    val activeEval = evaluation
    val isComplete = activeEval?.isMissionComplete == true
    var bannerExpanded by remember(activeMissionId) { mutableStateOf(activeEval != null) }
    var hintExpanded by remember(activeEval?.nextHint?.prompt) { mutableStateOf(false) }
    val borderColor = when {
        isComplete -> LogixGreen.copy(alpha = 0.75f)
        activeEval != null -> IndustrialCyan.copy(alpha = 0.65f)
        else -> BorderSlate
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isComplete) LogixGreenDim.copy(alpha = 0.35f) else GunmetalSurface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sandbox_goal_banner")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { bannerExpanded = !bannerExpanded }
                    .padding(vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isComplete) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                        contentDescription = null,
                        tint = if (isComplete) LogixGreen else IndustrialCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (activeEval != null) {
                            "${activeEval.mission.title} (${activeEval.earnedXpPossible}/${activeEval.totalXpPossible} XP)"
                        } else {
                            "Guided Challenges (+XP) • Tap to pick"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isComplete) LogixGreen else OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeEval != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RecessedRail,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onStartMission(activeEval.mission) }
                                .testTag("sandbox_restart_mission_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Restart Mission", tint = SteelMuted, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Reset", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SteelMuted)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RecessedRail,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onExitMission)
                                .testTag("sandbox_exit_mission_chip")
                        ) {
                            Text(
                                text = "Free",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = IndustrialCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (bannerExpanded) "Hide" else "Show",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            AnimatedVisibility(visible = bannerExpanded || activeEval != null) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Mission picker strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        GuidedSandboxMissionCatalog.missions.forEach { mission ->
                            val selected = activeMissionId == mission.id
                            val earnedBefore = (0..2).count { idx ->
                                "sandbox_rung_${mission.id}_$idx" in awardedMilestoneKeys
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    selected -> IndustrialCyanDim
                                    earnedBefore > 0 -> LogixGreenDim.copy(alpha = 0.45f)
                                    else -> RecessedRail
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        selected -> IndustrialCyan
                                        earnedBefore > 0 -> LogixGreen.copy(alpha = 0.55f)
                                        else -> BorderSlate
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onStartMission(mission) }
                                    .testTag("sandbox_mission_${mission.id}")
                            ) {
                                Text(
                                    text = "${mission.shortTitle} +${mission.totalXp}XP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected -> IndustrialCyan
                                        earnedBefore > 0 -> LogixGreen
                                        else -> OffWhiteText
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (activeEval != null) {
                        // Rung pass status pills + XP per rung
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            activeEval.rungResults.forEach { rungRes ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (rungRes.passed) LogixGreenDim else ElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (rungRes.passed) LogixGreen.copy(alpha = 0.7f) else BorderSlate
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (rungRes.passed) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = if (rungRes.passed) LogixGreen else SteelMuted,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "${rungRes.title} +${rungRes.xpReward}XP",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (rungRes.passed) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (rungRes.passed) LogixGreen else SteelMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Active step-by-step highlight prompt (tap to expand if long)
                        activeEval.nextHint?.let { hint ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IndustrialCyanDim.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { hintExpanded = !hintExpanded }
                                    .testTag("sandbox_guided_next_hint")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = PanelAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "NEXT: ${hint.prompt}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OffWhiteText,
                                        maxLines = if (hintExpanded) 4 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentXpBanner != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LogixGreenDim,
                    border = BorderStroke(1.dp, LogixGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismissXpBanner)
                        .testTag("sandbox_xp_reward_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = LogixGreen, modifier = Modifier.size(14.dp))
                            Text(
                                text = recentXpBanner,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LogixGreen
                            )
                        }
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = LogixGreen, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RungBuilderCard(
    state: SandboxUiState,
    activeRung: LadderRung?,
    guidedHint: GuidedStepHint?,
    onSelectRung: (Int) -> Unit,
    onAddRung: () -> Unit,
    onDuplicateRung: (Int) -> Unit,
    onMoveRungUp: (Int) -> Unit,
    onMoveRungDown: (Int) -> Unit,
    onEditRungComment: (Int) -> Unit,
    onDeleteRung: (Int) -> Unit,
    onOpenAddInput: () -> Unit,
    onOpenAddBranch: () -> Unit,
    onOpenAddOutput: () -> Unit,
    onRemoveInput: (String) -> Unit,
    onRemoveOutput: (String) -> Unit
) {
    val highlightAddRung = guidedHint?.action == GuidedBuildAction.ADD_RUNG
    val highlightContact = guidedHint?.action == GuidedBuildAction.ADD_CONTACT
    val highlightBranch = guidedHint?.action == GuidedBuildAction.ADD_BRANCH
    val highlightOutput = guidedHint?.action == GuidedBuildAction.ADD_OUTPUT

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RUNG BUILDER",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LogixGreen,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    IconButton(
                        onClick = { onMoveRungUp(state.selectedRungIndex) },
                        enabled = state.selectedRungIndex > 0,
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_move_rung_up_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Move Rung Up",
                            tint = if (state.selectedRungIndex > 0) IndustrialCyan else SteelMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = { onMoveRungDown(state.selectedRungIndex) },
                        enabled = state.selectedRungIndex < state.rungs.lastIndex,
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_move_rung_down_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Move Rung Down",
                            tint = if (state.selectedRungIndex < state.rungs.lastIndex) IndustrialCyan else SteelMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = { onEditRungComment(state.selectedRungIndex) },
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_edit_rung_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Rung Comment",
                            tint = OffWhiteText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDuplicateRung(state.selectedRungIndex) },
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_duplicate_rung_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Duplicate Selected Rung",
                            tint = PanelAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (state.rungs.size > 1) {
                        IconButton(
                            onClick = { onDeleteRung(state.selectedRungIndex) },
                            modifier = Modifier
                                .size(28.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("sandbox_delete_rung_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete Selected Rung",
                                tint = FaultRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                OutlinedButton(
                    onClick = onAddRung,
                    border = BorderStroke(
                        if (highlightAddRung) 2.dp else 1.dp,
                        if (highlightAddRung) IndustrialCyan else LogixGreen.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sandbox_add_rung_button")
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        tint = if (highlightAddRung) IndustrialCyan else LogixGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (highlightAddRung) "+ Rung ★" else "Rung",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlightAddRung) IndustrialCyan else LogixGreen,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                state.rungs.forEachIndexed { idx, _ ->
                    val selected = idx == state.selectedRungIndex
                    val highlightSelect = guidedHint?.action == GuidedBuildAction.SELECT_RUNG &&
                        guidedHint.targetRungIndex == idx
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectRung(idx) },
                        label = {
                            Text(
                                text = if (highlightSelect) "R${idx.toString().padStart(4, '0')} ★" else "R${idx.toString().padStart(4, '0')}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        border = if (highlightSelect) BorderStroke(1.5.dp, PanelAmber) else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LogixGreenDim,
                            selectedLabelColor = LogixGreen,
                            containerColor = RecessedRail,
                            labelColor = if (highlightSelect) PanelAmber else SteelMuted
                        )
                    )
                }
            }

            if (activeRung != null) {
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Button(
                        onClick = onOpenAddInput,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (highlightContact) IndustrialCyan else IndustrialCyanDim,
                            contentColor = if (highlightContact) ObsidianBg else IndustrialCyan
                        ),
                        border = if (highlightContact) BorderStroke(1.5.dp, OffWhiteText) else null,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_add_input_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = if (highlightContact) "Contact ★" else "Contact",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onOpenAddBranch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (highlightBranch) PanelAmber else PanelAmberDim,
                            contentColor = if (highlightBranch) ObsidianBg else PanelAmber
                        ),
                        border = if (highlightBranch) BorderStroke(1.5.dp, OffWhiteText) else null,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_add_branch_button")
                    ) {
                        Icon(Icons.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = if (highlightBranch) "Branch ★" else "OR Branch",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onOpenAddOutput,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (highlightOutput) LogixGreen else LogixGreenDim,
                            contentColor = if (highlightOutput) ObsidianBg else LogixGreen
                        ),
                        border = if (highlightOutput) BorderStroke(1.5.dp, OffWhiteText) else null,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_add_output_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = when {
                                highlightOutput -> "Output ★"
                                activeRung.outputs.isNotEmpty() -> "+ Out Br"
                                else -> "Output"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (activeRung.inputs.isNotEmpty() || activeRung.outputs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        flattenInputNodes(activeRung.inputs).forEach { (label, nodeId) ->
                            ElementChip(
                                label = label,
                                accent = IndustrialCyan,
                                canRemove = true,
                                onRemove = { onRemoveInput(nodeId) }
                            )
                        }
                        activeRung.outputs.forEach { out ->
                            ElementChip(
                                label = formatOutputLabel(out),
                                accent = LogixGreen,
                                canRemove = activeRung.outputs.size > 1,
                                onRemove = { onRemoveOutput(out.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElementChip(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = if (canRemove) 4.dp else 10.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OffWhiteText
            )
            if (canRemove) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onRemove)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove $label",
                        tint = SteelMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTagDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, SandboxTagKind) -> Unit
) {
    var tagName by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(SandboxTagKind.INPUT_NO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalSurface,
        title = {
            Text("Create PLC Tag", style = MaterialTheme.typography.titleLarge, color = OffWhiteText)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = tagName,
                    onValueChange = { tagName = it },
                    label = { Text("Tag Name (e.g. LED_G7 or AO_Pot_3)") },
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
                        .testTag("dialog_tag_name_input")
                )

                Text("Tag Role", style = MaterialTheme.typography.labelMedium, color = SteelMuted)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SandboxTagKind.entries.forEach { kind ->
                        val selected = selectedKind == kind
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) IndustrialCyanDim else RecessedRail,
                            border = BorderStroke(1.dp, if (selected) IndustrialCyan else BorderSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedKind = kind }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(kind.label, style = MaterialTheme.typography.bodyMedium, color = OffWhiteText)
                                Text(kind.shortCode, style = MaterialTheme.typography.labelSmall, color = IndustrialCyan)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tagName, selectedKind) },
                enabled = tagName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                modifier = Modifier.testTag("dialog_confirm_add_tag")
            ) {
                Text("Add Tag")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SteelMuted)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddInputElementSheet(
    state: SandboxUiState,
    guidedHint: GuidedStepHint? = null,
    onDismiss: () -> Unit,
    onAddInput: (SandboxInputType, String, Int?, Int, String?, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val guidedContact = guidedHint?.takeIf { it.action == GuidedBuildAction.ADD_CONTACT }
    val recommendedType = guidedContact?.recommendedInputMnemonic?.let { mnemonic ->
        SandboxInputType.entries.firstOrNull { it.mnemonic == mnemonic }
    }
    var selectedType by remember(recommendedType) {
        mutableStateOf(recommendedType ?: SandboxInputType.XIC)
    }
    val isNumericCompare = selectedType in setOf(
        SandboxInputType.GRT,
        SandboxInputType.LES,
        SandboxInputType.EQU,
        SandboxInputType.LIM
    )
    val isLim = selectedType == SandboxInputType.LIM
    val isOneShotWithOb = selectedType == SandboxInputType.OSR || selectedType == SandboxInputType.OSF
    val isOns = selectedType == SandboxInputType.ONS
    val isEdge = isOneShotWithOb || isOns
    val availableTags = when {
        isNumericCompare -> state.numericTags
        isOneShotWithOb -> state.writableCoilTags.ifEmpty { listOf("OneShot_Pulse") }
        else -> state.addressableBoolTags
    }
    val recommendedTag = guidedContact?.recommendedTag
    var selectedTag by remember(isNumericCompare, isOneShotWithOb, availableTags, recommendedTag) {
        mutableStateOf(
            recommendedTag?.takeIf { it in availableTags }
                ?: availableTags.firstOrNull().orEmpty()
        )
    }
    var osrStorageTag by remember(selectedType) {
        mutableStateOf(
            when (selectedType) {
                SandboxInputType.OSF -> "OSF_SB_1"
                SandboxInputType.ONS -> "ONS_1"
                else -> "OSR_SB_1"
            }
        )
    }
    val recommendedThreshold = guidedContact?.recommendedThreshold
    val recommendedHighLimit = guidedContact?.recommendedHighLimit
    var thresholdText by remember(recommendedThreshold, selectedType) {
        val defaultVal = recommendedThreshold ?: when (selectedType) {
            SandboxInputType.EQU -> 10
            SandboxInputType.LIM -> 20
            else -> 50
        }
        mutableStateOf(defaultVal.toString())
    }
    var highLimitText by remember(recommendedHighLimit, selectedType) {
        mutableStateOf((recommendedHighLimit ?: 75).toString())
    }
    val thresholdInt = thresholdText.trim().toIntOrNull()
    val highLimitInt = highLimitText.trim().toIntOrNull()
    val activeRung = state.rungs.getOrNull(state.selectedRungIndex)
    val hasBranch = activeRung?.inputs?.any { it is ParallelBranchNode } == true
    var targetBranchSlot by remember { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text("Add Input Contact / Compare", style = MaterialTheme.typography.titleLarge, color = OffWhiteText)

            if (guidedContact != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndustrialCyanDim,
                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = IndustrialCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "NEXT: ${guidedContact.prompt}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IndustrialCyan
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SandboxInputType.entries.forEach { type ->
                    val isRecommended = recommendedType == type
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        border = if (isRecommended) {
                            FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedType == type,
                                borderColor = IndustrialCyan,
                                selectedBorderColor = IndustrialCyan,
                                borderWidth = 1.5.dp,
                                selectedBorderWidth = 1.5.dp
                            )
                        } else {
                            FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedType == type
                            )
                        },
                        label = {
                            Text(
                                text = if (isRecommended) "★ ${type.mnemonic} — ${type.title}" else "${type.mnemonic} — ${type.title}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndustrialCyanDim,
                            selectedLabelColor = IndustrialCyan,
                            containerColor = RecessedRail,
                            labelColor = if (isRecommended) IndustrialCyan else SteelMuted
                        )
                    )
                }
            }

            if (hasBranch) {
                Text("Placement", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = targetBranchSlot == null, onClick = { targetBranchSlot = null }, label = { Text("Main Rung") })
                    FilterChip(selected = targetBranchSlot == 0, onClick = { targetBranchSlot = 0 }, label = { Text("Top Branch") })
                    FilterChip(selected = targetBranchSlot == 1, onClick = { targetBranchSlot = 1 }, label = { Text("Bottom Branch") })
                }
            }

            if (isEdge) {
                OutlinedTextField(
                    value = osrStorageTag,
                    onValueChange = { osrStorageTag = it },
                    label = {
                        Text(if (isOns) "ONS Edge Storage Bit" else "Storage Bit (SB)")
                    },
                    placeholder = { Text(if (isOns) "e.g. ONS_1" else "e.g. OSR_SB_1") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndustrialCyan,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText,
                        focusedLabelColor = IndustrialCyan,
                        unfocusedLabelColor = SteelMuted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isNumericCompare) {
                if (isLim) {
                    Text("Limit Window (Low .. High)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { thresholdText = it },
                            label = { Text("Low Limit") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = highLimitText,
                            onValueChange = { highLimitText = it },
                            label = { Text("High Limit") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(10 to 40, 30 to 70, 71 to 29).forEach { (lo, hi) ->
                            FilterChip(
                                selected = thresholdInt == lo && highLimitInt == hi,
                                onClick = {
                                    thresholdText = lo.toString()
                                    highLimitText = hi.toString()
                                },
                                label = { Text(if (lo <= hi) "$lo..$hi" else "$lo..$hi (Wrap)") }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (selectedType == SandboxInputType.EQU) "Match Value (==)" else "Compare Value",
                        style = MaterialTheme.typography.labelMedium,
                        color = PanelAmber
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it },
                        label = { Text("Integer Value") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PanelAmber,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val thresholdOptions = remember(recommendedThreshold, selectedType) {
                        val defaults = if (selectedType == SandboxInputType.EQU) {
                            listOf(0, 10, 20, 30, 50)
                        } else {
                            listOf(20, 40, 50, 75, 85)
                        }
                        (defaults + listOfNotNull(recommendedThreshold)).distinct().sorted()
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        thresholdOptions.forEach { num ->
                            val isRecommendedVal = recommendedThreshold == num
                            FilterChip(
                                selected = thresholdInt == num,
                                onClick = { thresholdText = num.toString() },
                                border = if (isRecommendedVal) {
                                    FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = thresholdInt == num,
                                        borderColor = PanelAmber,
                                        selectedBorderColor = PanelAmber,
                                        borderWidth = 1.5.dp,
                                        selectedBorderWidth = 1.5.dp
                                    )
                                } else {
                                    FilterChipDefaults.filterChipBorder(enabled = true, selected = thresholdInt == num)
                                },
                                label = { Text(if (isRecommendedVal) "★ $num" else "$num") }
                            )
                        }
                    }
                }
            }

            if (!isOns) {
                Text(
                    text = when {
                        isNumericCompare -> "Select Numeric / INT / Analog / .ACC Tag"
                        isOneShotWithOb -> "Select Output Bit (OB)"
                        else -> "Select Tag"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTags.forEach { tag ->
                        val isRecommendedTag = recommendedTag == tag
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            border = if (isRecommendedTag) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedTag == tag,
                                    borderColor = LogixGreen,
                                    selectedBorderColor = LogixGreen,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedTag == tag)
                            },
                            label = { Text(if (isRecommendedTag) "★ $tag" else tag) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LogixGreenDim,
                                selectedLabelColor = LogixGreen,
                                containerColor = RecessedRail,
                                labelColor = if (isRecommendedTag) LogixGreen else OffWhiteText
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onAddInput(
                        selectedType,
                        if (isOns) osrStorageTag else selectedTag,
                        targetBranchSlot,
                        thresholdInt ?: 0,
                        if (isEdge) osrStorageTag else null,
                        highLimitInt ?: 75
                    )
                },
                enabled = (isOns || availableTags.isNotEmpty()) &&
                    (!isEdge || osrStorageTag.isNotBlank()) &&
                    (!isNumericCompare || (thresholdInt != null && (!isLim || highLimitInt != null))),
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sheet_confirm_add_input")
            ) {
                val label = when (selectedType) {
                    SandboxInputType.GRT -> "Insert GRT($selectedTag > ${thresholdInt ?: 0})"
                    SandboxInputType.LES -> "Insert LES($selectedTag < ${thresholdInt ?: 0})"
                    SandboxInputType.EQU -> "Insert EQU($selectedTag == ${thresholdInt ?: 0})"
                    SandboxInputType.LIM -> "Insert LIM(${thresholdInt ?: 0}..${highLimitInt ?: 75}, $selectedTag)"
                    SandboxInputType.OSR -> "Insert OSR(SB:$osrStorageTag, OB:$selectedTag)"
                    SandboxInputType.OSF -> "Insert OSF(SB:$osrStorageTag, OB:$selectedTag)"
                    SandboxInputType.ONS -> "Insert ONS($osrStorageTag)"
                    else -> "Insert ${selectedType.mnemonic}($selectedTag)"
                }
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddOutputElementSheet(
    state: SandboxUiState,
    guidedHint: GuidedStepHint? = null,
    onDismiss: () -> Unit,
    onAddOutput: (SandboxOutputType, String, Long, String?, String?, Int, List<Int>, Int, String?, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val guidedOutput = guidedHint?.takeIf { it.action == GuidedBuildAction.ADD_OUTPUT }
    val recommendedType = guidedOutput?.recommendedOutputMnemonic?.let { mnemonic ->
        SandboxOutputType.entries.firstOrNull { it.mnemonic == mnemonic }
    }
    var selectedType by remember(recommendedType) {
        mutableStateOf(recommendedType ?: SandboxOutputType.OTE)
    }
    val existingBoolCoils = state.writableCoilTags
    val existingTimersCounters = state.timerAndCounterTags
    val existingIntTags = state.intRegisterTags
    val recommendedTag = guidedOutput?.recommendedTag
    val recommendedPreset = guidedOutput?.recommendedPreset
    val isInitialMath = selectedType in setOf(
        SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
    )
    var customName by remember(recommendedTag, existingBoolCoils, existingIntTags) {
        mutableStateOf(
            recommendedTag
                ?: if (isInitialMath) (existingIntTags.firstOrNull() ?: "Scaled_Val")
                else (existingBoolCoils.firstOrNull() ?: "LED_G1")
        )
    }
    var presetValue by remember(recommendedPreset, selectedType) {
        mutableStateOf(
            recommendedPreset ?: when (selectedType) {
                SandboxOutputType.CTU -> 3L
                SandboxOutputType.CTD -> 0L
                SandboxOutputType.MOV -> 10L
                SandboxOutputType.BSL -> 8L
                SandboxOutputType.FFL, SandboxOutputType.FFU -> 6L
                else -> 1500L
            }
        )
    }
    var movUseSourceTag by remember { mutableStateOf(false) }
    var movSourceTag by remember(state.numericTags, state.addressableBoolTags) {
        mutableStateOf(state.numericTags.firstOrNull() ?: state.addressableBoolTags.firstOrNull().orEmpty())
    }
    var movLiteralText by remember(recommendedPreset, selectedType) {
        mutableStateOf((recommendedPreset ?: 10L).toString())
    }
    var mathUseSourceATag by remember(state.numericTags) {
        mutableStateOf(state.numericTags.isNotEmpty())
    }
    var mathSourceATag by remember(state.numericTags) {
        mutableStateOf(
            state.numericTags.firstOrNull { it == "AO_Pot_1" }
                ?: state.numericTags.firstOrNull().orEmpty()
        )
    }
    var mathSourceALiteralText by remember { mutableStateOf("0") }
    var mathUseSourceBTag by remember { mutableStateOf(false) }
    var mathSourceBTag by remember(state.numericTags, state.intRegisterTags) {
        mutableStateOf(state.intRegisterTags.firstOrNull() ?: state.numericTags.firstOrNull().orEmpty())
    }
    var mathSourceBLiteralText by remember(recommendedPreset, selectedType) {
        mutableStateOf(
            when {
                recommendedPreset != null -> recommendedPreset.toString()
                selectedType == SandboxOutputType.MUL || selectedType == SandboxOutputType.DIV -> "2"
                else -> "10"
            }
        )
    }
    var sqoStepsText by remember { mutableStateOf("1, 2, 4, 8") }
    var sqoMaskText by remember { mutableStateOf("255") }
    var pidSpTag by remember(state.numericTags) {
        mutableStateOf(state.numericTags.firstOrNull { it == "AO_Pot_1" } ?: state.numericTags.firstOrNull() ?: "AO_Pot_1")
    }
    var pidCvTag by remember(state.intRegisterTags) {
        mutableStateOf("Valve_CV")
    }

    val activeRungHasOutputs = state.rungs.getOrNull(state.selectedRungIndex)?.outputs?.isNotEmpty() == true
    val isMathType = selectedType in setOf(
        SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (activeRungHasOutputs) "Add Parallel Output Branch" else "Add Output Instruction",
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )

            if (activeRungHasOutputs) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IndustrialCyanDim.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Adds a parallel output branch below existing output(s) on this rung.",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (guidedOutput != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LogixGreenDim,
                    border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = LogixGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "NEXT: ${guidedOutput.prompt}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LogixGreen
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SandboxOutputType.entries.forEach { type ->
                    val isRecommended = recommendedType == type
                    val typeIsMath = type in setOf(
                        SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
                    )
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            customName = when {
                                isRecommended && !recommendedTag.isNullOrBlank() -> recommendedTag
                                type == SandboxOutputType.TON || type == SandboxOutputType.TOF || type == SandboxOutputType.RTO -> "Timer_1"
                                type == SandboxOutputType.CTU || type == SandboxOutputType.CTD -> "Counter_1"
                                type == SandboxOutputType.RES -> existingTimersCounters.firstOrNull() ?: "Timer_1"
                                type == SandboxOutputType.MOV -> existingIntTags.firstOrNull() ?: "Step_No"
                                typeIsMath -> existingIntTags.firstOrNull() ?: "Scaled_Val"
                                type == SandboxOutputType.JSR -> state.subroutines.firstOrNull()?.name ?: "Sub_1"
                                type == SandboxOutputType.SBR -> state.subroutines.firstOrNull { it.id == state.activeRoutineId }?.name ?: "Sub_1"
                                type == SandboxOutputType.LBL || type == SandboxOutputType.JMP -> "STEP_1"
                                type == SandboxOutputType.BSL -> "Conveyor_SR"
                                type == SandboxOutputType.SQO -> "Step_SQO"
                                type == SandboxOutputType.FFL || type == SandboxOutputType.FFU -> "Part_Queue"
                                type == SandboxOutputType.PID -> "Tank_PID"
                                else -> existingBoolCoils.firstOrNull() ?: "LED_G1"
                            }
                            if (type == SandboxOutputType.BSL) {
                                movSourceTag = state.addressableBoolTags.firstOrNull() ?: "Start_PB"
                            } else if (type == SandboxOutputType.PID) {
                                movSourceTag = state.intRegisterTags.firstOrNull { it.contains("PV", ignoreCase = true) }
                                    ?: "Tank_Level_PV"
                                pidSpTag = state.numericTags.firstOrNull { it == "AO_Pot_1" } ?: "AO_Pot_1"
                                pidCvTag = "Valve_CV"
                            } else if (type == SandboxOutputType.FFL) {
                                movSourceTag = state.numericTags.firstOrNull() ?: "AO_Pot_1"
                            }
                            presetValue = when {
                                isRecommended && recommendedPreset != null -> recommendedPreset
                                type == SandboxOutputType.CTU -> 3L
                                type == SandboxOutputType.CTD -> 0L
                                type == SandboxOutputType.MOV -> 10L
                                type == SandboxOutputType.BSL -> 8L
                                type == SandboxOutputType.FFL || type == SandboxOutputType.FFU -> 6L
                                else -> 1500L
                            }
                            if (typeIsMath) {
                                mathSourceBLiteralText = (
                                    if (isRecommended && recommendedPreset != null) recommendedPreset
                                    else if (type == SandboxOutputType.MUL || type == SandboxOutputType.DIV) 2L
                                    else 10L
                                    ).toString()
                            }
                        },
                        border = if (isRecommended) {
                            FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedType == type,
                                borderColor = LogixGreen,
                                selectedBorderColor = LogixGreen,
                                borderWidth = 1.5.dp,
                                selectedBorderWidth = 1.5.dp
                            )
                        } else {
                            FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedType == type)
                        },
                        label = { Text(if (isRecommended) "★ ${type.mnemonic}" else type.mnemonic) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LogixGreenDim,
                            selectedLabelColor = LogixGreen,
                            containerColor = RecessedRail,
                            labelColor = if (isRecommended) LogixGreen else OffWhiteText
                        )
                    )
                }
            }

            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = {
                    Text(
                        when {
                            selectedType == SandboxOutputType.MOV || isMathType -> "Destination Tag (DEST)"
                            selectedType == SandboxOutputType.JSR -> "Target Subroutine"
                            selectedType == SandboxOutputType.SBR -> "Subroutine Header Name"
                            selectedType == SandboxOutputType.LBL || selectedType == SandboxOutputType.JMP -> "Jump Label"
                            selectedType == SandboxOutputType.BSL -> "Bit Shift Array Tag"
                            selectedType == SandboxOutputType.SQO -> "Sequencer Control Tag"
                            selectedType == SandboxOutputType.FFL || selectedType == SandboxOutputType.FFU -> "FIFO Queue Tag"
                            selectedType == SandboxOutputType.PID -> "PID Loop Tag"
                            else -> "Target Tag Name"
                        }
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LogixGreen,
                    unfocusedBorderColor = BorderSlate,
                    focusedTextColor = OffWhiteText,
                    unfocusedTextColor = OffWhiteText,
                    focusedLabelColor = LogixGreen,
                    unfocusedLabelColor = SteelMuted
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val baseQuickPicks = when {
                selectedType == SandboxOutputType.RES -> existingTimersCounters
                selectedType == SandboxOutputType.MOV || isMathType -> existingIntTags
                selectedType == SandboxOutputType.JSR || selectedType == SandboxOutputType.SBR -> state.subroutines.map { it.name }
                selectedType == SandboxOutputType.LBL || selectedType == SandboxOutputType.JMP -> listOf("STEP_1", "BYPASS", "LOOP_1")
                selectedType == SandboxOutputType.BSL -> listOf("Conveyor_SR", "Reject_SR")
                selectedType == SandboxOutputType.SQO -> listOf("Step_SQO", "Turret_SQO")
                selectedType == SandboxOutputType.FFL || selectedType == SandboxOutputType.FFU -> listOf("Part_Queue", "Batch_FIFO")
                selectedType == SandboxOutputType.PID -> listOf("Tank_PID", "Flow_PID")
                else -> existingBoolCoils
            }
            val quickPicks = remember(baseQuickPicks, recommendedTag) {
                if (!recommendedTag.isNullOrBlank() && recommendedTag !in baseQuickPicks) {
                    listOf(recommendedTag) + baseQuickPicks
                } else {
                    baseQuickPicks
                }
            }
            if (quickPicks.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickPicks.forEach { tag ->
                        val isRecommendedTag = recommendedTag == tag
                        FilterChip(
                            selected = customName == tag,
                            onClick = { customName = tag },
                            border = if (isRecommendedTag) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = customName == tag,
                                    borderColor = LogixGreen,
                                    selectedBorderColor = LogixGreen,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = customName == tag)
                            },
                            label = { Text(if (isRecommendedTag) "★ $tag" else tag) }
                        )
                    }
                }
            }

            if (selectedType == SandboxOutputType.MOV) {
                Text("Source (SRC)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !movUseSourceTag,
                        onClick = { movUseSourceTag = false },
                        label = { Text("Constant Literal") }
                    )
                    FilterChip(
                        selected = movUseSourceTag,
                        onClick = { movUseSourceTag = true },
                        label = { Text("Copy From Tag") }
                    )
                }
                if (movUseSourceTag) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.numericTags.forEach { src ->
                            FilterChip(
                                selected = movSourceTag == src,
                                onClick = { movSourceTag = src },
                                label = { Text(src) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = movLiteralText,
                        onValueChange = { movLiteralText = it },
                        label = { Text("Integer Constant") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndustrialCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0, 10, 20, 30, 50).forEach { v ->
                            FilterChip(
                                selected = movLiteralText.trim().toIntOrNull() == v,
                                onClick = { movLiteralText = v.toString() },
                                label = { Text("$v") }
                            )
                        }
                    }
                }
            }

            if (isMathType) {
                Text("Source A (IN A)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mathUseSourceATag,
                        onClick = { mathUseSourceATag = true },
                        label = { Text("Numeric Tag") }
                    )
                    FilterChip(
                        selected = !mathUseSourceATag,
                        onClick = { mathUseSourceATag = false },
                        label = { Text("Constant") }
                    )
                }
                if (mathUseSourceATag) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.numericTags.forEach { src ->
                            FilterChip(
                                selected = mathSourceATag == src,
                                onClick = { mathSourceATag = src },
                                label = { Text(src) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = mathSourceALiteralText,
                        onValueChange = { mathSourceALiteralText = it },
                        label = { Text("Source A Integer") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndustrialCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Source B (IN B)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !mathUseSourceBTag,
                        onClick = { mathUseSourceBTag = false },
                        label = { Text("Constant") }
                    )
                    FilterChip(
                        selected = mathUseSourceBTag,
                        onClick = { mathUseSourceBTag = true },
                        label = { Text("Numeric Tag") }
                    )
                }
                if (mathUseSourceBTag) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.numericTags.forEach { src ->
                            FilterChip(
                                selected = mathSourceBTag == src,
                                onClick = { mathSourceBTag = src },
                                label = { Text(src) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = mathSourceBLiteralText,
                        onValueChange = { mathSourceBLiteralText = it },
                        label = { Text(if (selectedType == SandboxOutputType.DIV) "Divisor (Non-Zero)" else "Source B Integer") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PanelAmber,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val mathBPresets = remember(recommendedPreset) {
                        val base = listOf(1, 2, 5, 10, 100)
                        val rec = recommendedPreset?.toInt()
                        if (rec != null && rec !in base) (base + rec).sorted() else base
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        mathBPresets.forEach { v ->
                            FilterChip(
                                selected = mathSourceBLiteralText.trim().toIntOrNull() == v,
                                onClick = { mathSourceBLiteralText = v.toString() },
                                label = { Text("$v") }
                            )
                        }
                    }
                }
            }

            if (selectedType == SandboxOutputType.BSL) {
                Text("Bit Input (BIT)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.addressableBoolTags.forEach { bTag ->
                        FilterChip(
                            selected = movSourceTag == bTag,
                            onClick = { movSourceTag = bTag },
                            label = { Text(bTag) }
                        )
                    }
                }
                Text("Shift Length (Bits)", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(4L, 8L, 12L, 16L).forEach { len ->
                        FilterChip(
                            selected = presetValue == len,
                            onClick = { presetValue = len },
                            label = { Text("${len}b") }
                        )
                    }
                }
            }

            if (selectedType == SandboxOutputType.SQO) {
                Text("Destination Integer Tag (DEST)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (state.intRegisterTags + "Step_No").distinct().forEach { dTag ->
                        FilterChip(
                            selected = mathSourceBTag == dTag,
                            onClick = { mathSourceBTag = dTag },
                            label = { Text(dTag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sqoStepsText,
                    onValueChange = { sqoStepsText = it },
                    label = { Text("Step Table (comma-separated ints)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndustrialCyan,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sqoMaskText,
                    onValueChange = { sqoMaskText = it },
                    label = { Text("Bit Mask (dec or 0xFF)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PanelAmber,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectedType == SandboxOutputType.FFL) {
                Text("Source Register (SRC)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.numericTags.forEach { src ->
                        FilterChip(
                            selected = movSourceTag == src,
                            onClick = { movSourceTag = src },
                            label = { Text(src) }
                        )
                    }
                }
                Text("Queue Capacity", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(4L, 6L, 8L, 12L).forEach { cap ->
                        FilterChip(
                            selected = presetValue == cap,
                            onClick = { presetValue = cap },
                            label = { Text("$cap") }
                        )
                    }
                }
            }

            if (selectedType == SandboxOutputType.FFU) {
                Text("Destination Register (DEST)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (state.intRegisterTags + "Step_No").distinct().forEach { dTag ->
                        FilterChip(
                            selected = mathSourceBTag == dTag,
                            onClick = { mathSourceBTag = dTag },
                            label = { Text(dTag) }
                        )
                    }
                }
                Text("Queue Capacity", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(4L, 6L, 8L, 12L).forEach { cap ->
                        FilterChip(
                            selected = presetValue == cap,
                            onClick = { presetValue = cap },
                            label = { Text("$cap") }
                        )
                    }
                }
            }

            if (selectedType == SandboxOutputType.PID) {
                Text("Process Variable (PV)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (state.numericTags + "Tank_Level_PV").distinct().forEach { pTag ->
                        FilterChip(
                            selected = movSourceTag == pTag,
                            onClick = { movSourceTag = pTag },
                            label = { Text(pTag) }
                        )
                    }
                }
                Text("Setpoint (SP)", style = MaterialTheme.typography.labelMedium, color = LogixGreen)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.numericTags.forEach { sTag ->
                        FilterChip(
                            selected = pidSpTag == sTag,
                            onClick = { pidSpTag = sTag },
                            label = { Text(sTag) }
                        )
                    }
                }
                Text("Control Output (CV)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (state.intRegisterTags + "Valve_CV").distinct().forEach { cTag ->
                        FilterChip(
                            selected = pidCvTag == cTag,
                            onClick = { pidCvTag = cTag },
                            label = { Text(cTag) }
                        )
                    }
                }
            }

            val isTimerType = selectedType in setOf(SandboxOutputType.TON, SandboxOutputType.TOF, SandboxOutputType.RTO)
            val isCounterType = selectedType in setOf(SandboxOutputType.CTU, SandboxOutputType.CTD)
            if (isTimerType || isCounterType) {
                val baseOptions = when (selectedType) {
                    SandboxOutputType.CTU -> listOf(2L, 3L, 5L, 10L)
                    SandboxOutputType.CTD -> listOf(0L, 2L, 3L, 5L)
                    else -> listOf(500L, 1000L, 1500L, 2500L, 5000L)
                }
                val options = remember(baseOptions, recommendedPreset) {
                    if (recommendedPreset != null && recommendedPreset !in baseOptions) {
                        (baseOptions + recommendedPreset).sorted()
                    } else {
                        baseOptions
                    }
                }
                Text(
                    text = if (isCounterType) "Preset Count (PRE)" else "Preset Duration (ms)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.forEach { opt ->
                        val isRecommendedPreset = recommendedPreset == opt
                        val txt = if (isCounterType) "$opt" else "${opt}ms"
                        FilterChip(
                            selected = presetValue == opt,
                            onClick = { presetValue = opt },
                            border = if (isRecommendedPreset) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = presetValue == opt,
                                    borderColor = LogixGreen,
                                    selectedBorderColor = LogixGreen,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = presetValue == opt)
                            },
                            label = { Text(if (isRecommendedPreset) "★ $txt" else txt) }
                        )
                    }
                }
            }

            val movLitInt = movLiteralText.trim().toIntOrNull()
            val mathLitA = mathSourceALiteralText.trim().toIntOrNull()
            val mathLitB = mathSourceBLiteralText.trim().toIntOrNull()
            val movReady = selectedType != SandboxOutputType.MOV ||
                (if (movUseSourceTag) movSourceTag.isNotBlank() else movLitInt != null)
            val mathReady = !isMathType || (
                (if (mathUseSourceATag) mathSourceATag.isNotBlank() else mathLitA != null) &&
                    (if (mathUseSourceBTag) mathSourceBTag.isNotBlank() else mathLitB != null)
                )

            Button(
                onClick = {
                    val effectivePreset = when {
                        selectedType == SandboxOutputType.MOV -> (movLitInt ?: 0).toLong()
                        isMathType -> (mathLitA ?: 0).toLong()
                        else -> presetValue
                    }
                    val srcATag = when {
                        selectedType == SandboxOutputType.MOV && movUseSourceTag -> movSourceTag
                        isMathType && mathUseSourceATag -> mathSourceATag
                        selectedType in setOf(SandboxOutputType.BSL, SandboxOutputType.FFL, SandboxOutputType.PID) -> movSourceTag
                        else -> null
                    }
                    val srcBTag = when {
                        isMathType && mathUseSourceBTag -> mathSourceBTag
                        selectedType in setOf(SandboxOutputType.SQO, SandboxOutputType.FFU) -> mathSourceBTag
                        else -> null
                    }
                    val srcBLit = if (isMathType) (mathLitB ?: 1) else 1
                    onAddOutput(
                        selectedType,
                        customName,
                        effectivePreset,
                        srcATag,
                        srcBTag,
                        srcBLit,
                        parseSqoSteps(sqoStepsText),
                        parseSqoMask(sqoMaskText),
                        if (selectedType == SandboxOutputType.PID) pidSpTag else null,
                        if (selectedType == SandboxOutputType.PID) pidCvTag else null
                    )
                },
                enabled = customName.isNotBlank() && movReady && mathReady,
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sheet_confirm_add_output")
            ) {
                val btnText = when {
                    selectedType == SandboxOutputType.MOV -> {
                        val srcDesc = if (movUseSourceTag) movSourceTag else "${movLitInt ?: 0}"
                        "Insert MOV($srcDesc -> $customName)"
                    }
                    isMathType -> {
                        val opSym = when (selectedType) {
                            SandboxOutputType.ADD -> "+"
                            SandboxOutputType.SUB -> "-"
                            SandboxOutputType.MUL -> "×"
                            else -> "÷"
                        }
                        val aDesc = if (mathUseSourceATag) mathSourceATag else "${mathLitA ?: 0}"
                        val bDesc = if (mathUseSourceBTag) mathSourceBTag else "${mathLitB ?: 1}"
                        "Insert ${selectedType.mnemonic}($aDesc $opSym $bDesc -> $customName)"
                    }
                    else -> "Insert ${selectedType.mnemonic}($customName)"
                }
                Text(btnText, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBranchDialog(
    availableTags: List<String>,
    recommendedBranchTags: Pair<String, String>? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var topTag by remember(availableTags, recommendedBranchTags) {
        mutableStateOf(
            recommendedBranchTags?.first?.takeIf { it in availableTags }
                ?: availableTags.firstOrNull()
                ?: "Start_PB"
        )
    }
    var bottomTag by remember(availableTags, recommendedBranchTags) {
        mutableStateOf(
            recommendedBranchTags?.second?.takeIf { it in availableTags }
                ?: availableTags.getOrNull(1)
                ?: availableTags.firstOrNull()
                ?: "LED_G1"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalSurface,
        title = {
            Text("Insert Parallel OR Branch", style = MaterialTheme.typography.titleLarge, color = OffWhiteText)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (recommendedBranchTags != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndustrialCyanDim,
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Guided Branch: ${recommendedBranchTags.first} || ${recommendedBranchTags.second}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IndustrialCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                Text("Top Branch XIC Tag", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableTags.forEach { tag ->
                        val isRecommendedTop = recommendedBranchTags?.first == tag
                        FilterChip(
                            selected = topTag == tag,
                            onClick = { topTag = tag },
                            border = if (isRecommendedTop) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = topTag == tag,
                                    borderColor = IndustrialCyan,
                                    selectedBorderColor = IndustrialCyan,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = topTag == tag)
                            },
                            label = { Text(if (isRecommendedTop) "★ $tag" else tag) }
                        )
                    }
                }

                Text("Bottom Branch XIC Tag", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableTags.forEach { tag ->
                        val isRecommendedBottom = recommendedBranchTags?.second == tag
                        FilterChip(
                            selected = bottomTag == tag,
                            onClick = { bottomTag = tag },
                            border = if (isRecommendedBottom) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = bottomTag == tag,
                                    borderColor = PanelAmber,
                                    selectedBorderColor = PanelAmber,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = bottomTag == tag)
                            },
                            label = { Text(if (isRecommendedBottom) "★ $tag" else tag) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(topTag, bottomTag) },
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                modifier = Modifier.testTag("dialog_confirm_add_branch")
            ) {
                Text("Add Branch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SteelMuted)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditLadderNodeSheet(
    rungIndex: Int,
    node: LadderNode,
    state: SandboxUiState,
    guidedHint: GuidedStepHint?,
    onDismiss: () -> Unit,
    onSaveInput: (SandboxInputType, String, Int, String?, Int) -> Unit,
    onSaveOutput: (SandboxOutputType, String, Long, String?, String?, Int, List<Int>, Int, String?, String?) -> Unit,
    onDeleteNode: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rung = state.rungs.getOrNull(rungIndex)
    val parentBranchId = remember(rung, node.id) {
        rung?.inputs
            ?.filterIsInstance<ParallelBranchNode>()
            ?.firstOrNull { br -> br.branches.flatten().any { it.id == node.id } }
            ?.id
    }
    val rungLabel = "R${rungIndex.toString().padStart(4, '0')}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GunmetalSurface
    ) {
        if (node is OutputInstruction) {
            val initialType = when (node) {
                is OteNode -> SandboxOutputType.OTE
                is OtlNode -> SandboxOutputType.OTL
                is OtuNode -> SandboxOutputType.OTU
                is TonNode -> SandboxOutputType.TON
                is TofNode -> SandboxOutputType.TOF
                is RtoNode -> SandboxOutputType.RTO
                is CtuNode -> SandboxOutputType.CTU
                is CtdNode -> SandboxOutputType.CTD
                is ResNode -> SandboxOutputType.RES
                is MovNode -> SandboxOutputType.MOV
                is MathNode -> when (node.op) {
                    MathOp.ADD -> SandboxOutputType.ADD
                    MathOp.SUB -> SandboxOutputType.SUB
                    MathOp.MUL -> SandboxOutputType.MUL
                    MathOp.DIV -> SandboxOutputType.DIV
                }
                is JsrNode -> SandboxOutputType.JSR
                is SbrNode -> SandboxOutputType.SBR
                is LblNode -> SandboxOutputType.LBL
                is JmpNode -> SandboxOutputType.JMP
                is BslNode -> SandboxOutputType.BSL
                is SqoNode -> SandboxOutputType.SQO
                is FflNode -> SandboxOutputType.FFL
                is FfuNode -> SandboxOutputType.FFU
                is PidNode -> SandboxOutputType.PID
            }
            val initialTag = when (node) {
                is OteNode -> node.tag
                is OtlNode -> node.tag
                is OtuNode -> node.tag
                is TonNode -> node.tag
                is TofNode -> node.tag
                is RtoNode -> node.tag
                is CtuNode -> node.tag
                is CtdNode -> node.tag
                is ResNode -> node.tag
                is MovNode -> node.destTag
                is MathNode -> node.destTag
                is JsrNode -> node.targetRoutineName
                is SbrNode -> node.routineName
                is LblNode -> node.labelName
                is JmpNode -> node.targetLabel
                is BslNode -> node.arrayTag
                is SqoNode -> node.sequencerTag
                is FflNode -> node.fifoTag
                is FfuNode -> node.fifoTag
                is PidNode -> node.loopTag
            }
            val initialPreset = when (node) {
                is TonNode -> node.presetMs
                is TofNode -> node.presetMs
                is RtoNode -> node.presetMs
                is CtuNode -> node.presetCount.toLong()
                is CtdNode -> node.presetCount.toLong()
                is MovNode -> node.sourceLiteral.toLong()
                is MathNode -> node.sourceALiteral.toLong()
                is BslNode -> node.length.toLong()
                is FflNode -> node.capacity.toLong()
                is FfuNode -> node.capacity.toLong()
                else -> 1500L
            }
            var selectedType by remember(node.id) { mutableStateOf(initialType) }
            var tagText by remember(node.id) { mutableStateOf(initialTag) }
            var presetValue by remember(node.id) { mutableStateOf(initialPreset) }
            var movUseSourceTag by remember(node.id) { mutableStateOf((node as? MovNode)?.sourceTag != null) }
            var movSourceTag by remember(node.id) {
                mutableStateOf(
                    when (node) {
                        is MovNode -> node.sourceTag ?: state.numericTags.firstOrNull().orEmpty()
                        is BslNode -> node.bitTag
                        is FflNode -> node.sourceTag
                        is PidNode -> node.pvTag
                        else -> state.numericTags.firstOrNull().orEmpty()
                    }
                )
            }
            var movLiteralText by remember(node.id) {
                mutableStateOf(((node as? MovNode)?.sourceLiteral ?: 10).toString())
            }
            var mathUseSourceATag by remember(node.id) {
                mutableStateOf((node as? MathNode)?.let { it.sourceATag != null } ?: state.numericTags.isNotEmpty())
            }
            var mathSourceATag by remember(node.id) {
                mutableStateOf(
                    (node as? MathNode)?.sourceATag
                        ?: state.numericTags.firstOrNull { it == "AO_Pot_1" }
                        ?: state.numericTags.firstOrNull().orEmpty()
                )
            }
            var mathSourceALiteralText by remember(node.id) {
                mutableStateOf(((node as? MathNode)?.sourceALiteral ?: 0).toString())
            }
            var mathUseSourceBTag by remember(node.id) {
                mutableStateOf((node as? MathNode)?.sourceBTag != null)
            }
            var mathSourceBTag by remember(node.id) {
                mutableStateOf(
                    when (node) {
                        is MathNode -> node.sourceBTag ?: state.numericTags.firstOrNull().orEmpty()
                        is SqoNode -> node.destTag
                        is FfuNode -> node.destTag
                        else -> state.intRegisterTags.firstOrNull() ?: state.numericTags.firstOrNull().orEmpty()
                    }
                )
            }
            var mathSourceBLiteralText by remember(node.id) {
                mutableStateOf(((node as? MathNode)?.sourceBLiteral ?: 2).toString())
            }
            var sqoStepsText by remember(node.id) {
                mutableStateOf(((node as? SqoNode)?.steps ?: listOf(1, 2, 4, 8)).joinToString(", "))
            }
            var sqoMaskText by remember(node.id) {
                mutableStateOf(((node as? SqoNode)?.mask ?: 0xFF).toString())
            }
            var pidSpTag by remember(node.id) {
                mutableStateOf((node as? PidNode)?.spTag ?: state.numericTags.firstOrNull { it == "AO_Pot_1" } ?: "AO_Pot_1")
            }
            var pidCvTag by remember(node.id) {
                mutableStateOf((node as? PidNode)?.cvTag ?: "Valve_CV")
            }

            val isMathType = selectedType in setOf(
                SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
            )
            val canDeleteOutput = (rung?.outputs?.size ?: 0) > 1
            val baseQuickPicks = when {
                selectedType == SandboxOutputType.RES -> state.timerAndCounterTags
                selectedType == SandboxOutputType.MOV || isMathType -> state.intRegisterTags
                selectedType == SandboxOutputType.JSR || selectedType == SandboxOutputType.SBR -> state.subroutines.map { it.name }
                selectedType == SandboxOutputType.LBL || selectedType == SandboxOutputType.JMP -> listOf("STEP_1", "BYPASS", "LOOP_1")
                selectedType == SandboxOutputType.BSL -> listOf("Conveyor_SR", "Reject_SR")
                selectedType == SandboxOutputType.SQO -> listOf("Step_SQO", "Turret_SQO")
                selectedType == SandboxOutputType.FFL || selectedType == SandboxOutputType.FFU -> listOf("Part_Queue", "Batch_FIFO")
                selectedType == SandboxOutputType.PID -> listOf("Tank_PID", "Flow_PID")
                else -> state.writableCoilTags
            }
            val quickPicks = remember(baseQuickPicks, tagText) {
                if (tagText.isNotBlank() && tagText !in baseQuickPicks) {
                    listOf(tagText) + baseQuickPicks
                } else {
                    baseQuickPicks
                }
            }
            val guidedOut = guidedHint?.takeIf {
                it.action == GuidedBuildAction.ADD_OUTPUT && it.targetRungIndex == rungIndex
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Output ($rungLabel)",
                        style = MaterialTheme.typography.titleLarge,
                        color = OffWhiteText
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LogixGreenDim
                    ) {
                        Text(
                            text = initialType.mnemonic,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LogixGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (guidedOut != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LogixGreenDim,
                        border = BorderStroke(1.dp, LogixGreen.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "NEXT: ${guidedOut.prompt}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LogixGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SandboxOutputType.entries.forEach { type ->
                        val typeIsMath = type in setOf(
                            SandboxOutputType.ADD, SandboxOutputType.SUB, SandboxOutputType.MUL, SandboxOutputType.DIV
                        )
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (type in setOf(SandboxOutputType.CTU, SandboxOutputType.CTD) && presetValue > 99L) {
                                    presetValue = 3L
                                } else if (type in setOf(SandboxOutputType.TON, SandboxOutputType.TOF, SandboxOutputType.RTO) && presetValue < 200L) {
                                    presetValue = 1500L
                                }
                                if (type == SandboxOutputType.MOV && tagText in state.writableCoilTags) {
                                    tagText = state.intRegisterTags.firstOrNull() ?: "Step_No"
                                } else if (typeIsMath && tagText in state.writableCoilTags) {
                                    tagText = state.intRegisterTags.firstOrNull() ?: "Scaled_Val"
                                }
                            },
                            label = { Text(type.mnemonic) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LogixGreenDim,
                                selectedLabelColor = LogixGreen,
                                containerColor = RecessedRail,
                                labelColor = OffWhiteText
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = tagText,
                    onValueChange = { tagText = it },
                    label = {
                        Text(if (selectedType == SandboxOutputType.MOV || isMathType) "Destination Tag (DEST)" else "Target Tag Name")
                    },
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
                        .testTag("edit_node_tag_input")
                )

                if (quickPicks.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickPicks.forEach { tag ->
                            FilterChip(
                                selected = tagText == tag,
                                onClick = { tagText = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                if (selectedType == SandboxOutputType.MOV) {
                    Text("Source (SRC)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !movUseSourceTag,
                            onClick = { movUseSourceTag = false },
                            label = { Text("Constant Literal") }
                        )
                        FilterChip(
                            selected = movUseSourceTag,
                            onClick = { movUseSourceTag = true },
                            label = { Text("Copy From Tag") }
                        )
                    }
                    if (movUseSourceTag) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.numericTags.forEach { src ->
                                FilterChip(
                                    selected = movSourceTag == src,
                                    onClick = { movSourceTag = src },
                                    label = { Text(src) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = movLiteralText,
                            onValueChange = { movLiteralText = it },
                            label = { Text("Integer Constant") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndustrialCyan,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(0, 10, 20, 30, 50).forEach { v ->
                                FilterChip(
                                    selected = movLiteralText.trim().toIntOrNull() == v,
                                    onClick = { movLiteralText = v.toString() },
                                    label = { Text("$v") }
                                )
                            }
                        }
                    }
                }

                if (isMathType) {
                    Text("Source A (IN A)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mathUseSourceATag,
                            onClick = { mathUseSourceATag = true },
                            label = { Text("Numeric Tag") }
                        )
                        FilterChip(
                            selected = !mathUseSourceATag,
                            onClick = { mathUseSourceATag = false },
                            label = { Text("Constant") }
                        )
                    }
                    if (mathUseSourceATag) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.numericTags.forEach { src ->
                                FilterChip(
                                    selected = mathSourceATag == src,
                                    onClick = { mathSourceATag = src },
                                    label = { Text(src) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = mathSourceALiteralText,
                            onValueChange = { mathSourceALiteralText = it },
                            label = { Text("Source A Integer") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndustrialCyan,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Source B (IN B)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !mathUseSourceBTag,
                            onClick = { mathUseSourceBTag = false },
                            label = { Text("Constant") }
                        )
                        FilterChip(
                            selected = mathUseSourceBTag,
                            onClick = { mathUseSourceBTag = true },
                            label = { Text("Numeric Tag") }
                        )
                    }
                    if (mathUseSourceBTag) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.numericTags.forEach { src ->
                                FilterChip(
                                    selected = mathSourceBTag == src,
                                    onClick = { mathSourceBTag = src },
                                    label = { Text(src) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = mathSourceBLiteralText,
                            onValueChange = { mathSourceBLiteralText = it },
                            label = { Text(if (selectedType == SandboxOutputType.DIV) "Divisor (Non-Zero)" else "Source B Integer") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(1, 2, 5, 10, 100).forEach { v ->
                                FilterChip(
                                    selected = mathSourceBLiteralText.trim().toIntOrNull() == v,
                                    onClick = { mathSourceBLiteralText = v.toString() },
                                    label = { Text("$v") }
                                )
                            }
                        }
                    }
                }

                if (selectedType == SandboxOutputType.BSL) {
                    Text("Bit Input (BIT)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.addressableBoolTags.forEach { bTag ->
                            FilterChip(selected = movSourceTag == bTag, onClick = { movSourceTag = bTag }, label = { Text(bTag) })
                        }
                    }
                    Text("Shift Length (Bits)", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4L, 8L, 12L, 16L).forEach { len ->
                            FilterChip(selected = presetValue == len, onClick = { presetValue = len }, label = { Text("${len}b") })
                        }
                    }
                }

                if (selectedType == SandboxOutputType.SQO) {
                    Text("Destination Integer Tag (DEST)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (state.intRegisterTags + "Step_No").distinct().forEach { dTag ->
                            FilterChip(selected = mathSourceBTag == dTag, onClick = { mathSourceBTag = dTag }, label = { Text(dTag) })
                        }
                    }
                    OutlinedTextField(
                        value = sqoStepsText,
                        onValueChange = { sqoStepsText = it },
                        label = { Text("Step Table (comma-separated ints)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndustrialCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sqoMaskText,
                        onValueChange = { sqoMaskText = it },
                        label = { Text("Bit Mask (dec or 0xFF)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PanelAmber,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedType == SandboxOutputType.FFL) {
                    Text("Source Register (SRC)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.numericTags.forEach { src ->
                            FilterChip(selected = movSourceTag == src, onClick = { movSourceTag = src }, label = { Text(src) })
                        }
                    }
                    Text("Queue Capacity", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4L, 6L, 8L, 12L).forEach { cap ->
                            FilterChip(selected = presetValue == cap, onClick = { presetValue = cap }, label = { Text("$cap") })
                        }
                    }
                }

                if (selectedType == SandboxOutputType.FFU) {
                    Text("Destination Register (DEST)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (state.intRegisterTags + "Step_No").distinct().forEach { dTag ->
                            FilterChip(selected = mathSourceBTag == dTag, onClick = { mathSourceBTag = dTag }, label = { Text(dTag) })
                        }
                    }
                    Text("Queue Capacity", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4L, 6L, 8L, 12L).forEach { cap ->
                            FilterChip(selected = presetValue == cap, onClick = { presetValue = cap }, label = { Text("$cap") })
                        }
                    }
                }

                if (selectedType == SandboxOutputType.PID) {
                    Text("Process Variable (PV)", style = MaterialTheme.typography.labelMedium, color = IndustrialCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (state.numericTags + "Tank_Level_PV").distinct().forEach { pTag ->
                            FilterChip(selected = movSourceTag == pTag, onClick = { movSourceTag = pTag }, label = { Text(pTag) })
                        }
                    }
                    Text("Setpoint (SP)", style = MaterialTheme.typography.labelMedium, color = LogixGreen)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.numericTags.forEach { sTag ->
                            FilterChip(selected = pidSpTag == sTag, onClick = { pidSpTag = sTag }, label = { Text(sTag) })
                        }
                    }
                    Text("Control Output (CV)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (state.intRegisterTags + "Valve_CV").distinct().forEach { cTag ->
                            FilterChip(selected = pidCvTag == cTag, onClick = { pidCvTag = cTag }, label = { Text(cTag) })
                        }
                    }
                }

                val isTimer = selectedType in setOf(SandboxOutputType.TON, SandboxOutputType.TOF, SandboxOutputType.RTO)
                val isCounter = selectedType in setOf(SandboxOutputType.CTU, SandboxOutputType.CTD)
                if (isTimer || isCounter) {
                    val baseOpts = when (selectedType) {
                        SandboxOutputType.CTU -> listOf(2L, 3L, 4L, 5L, 10L)
                        SandboxOutputType.CTD -> listOf(0L, 2L, 3L, 5L)
                        else -> listOf(500L, 1000L, 1500L, 2000L, 2500L, 5000L)
                    }
                    val opts = remember(baseOpts, presetValue) {
                        if (presetValue !in baseOpts) (baseOpts + presetValue).sorted() else baseOpts
                    }
                    Text(
                        text = if (isCounter) "Preset Count (PRE)" else "Preset Duration (ms)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SteelMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        opts.forEach { opt ->
                            FilterChip(
                                selected = presetValue == opt,
                                onClick = { presetValue = opt },
                                label = { Text(if (isCounter) "$opt" else "${opt}ms") }
                            )
                        }
                    }
                }

                val movLitInt = movLiteralText.trim().toIntOrNull()
                val mathLitA = mathSourceALiteralText.trim().toIntOrNull()
                val mathLitB = mathSourceBLiteralText.trim().toIntOrNull()
                val movReady = selectedType != SandboxOutputType.MOV ||
                    (if (movUseSourceTag) movSourceTag.isNotBlank() else movLitInt != null)
                val mathReady = !isMathType || (
                    (if (mathUseSourceATag) mathSourceATag.isNotBlank() else mathLitA != null) &&
                        (if (mathUseSourceBTag) mathSourceBTag.isNotBlank() else mathLitB != null)
                    )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onDeleteNode(node.id) },
                        enabled = canDeleteOutput,
                        border = BorderStroke(1.dp, if (canDeleteOutput) FaultRed else BorderSlate),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = FaultRed,
                            disabledContentColor = SteelMuted
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_node_delete_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Output", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (canDeleteOutput) "Delete" else "Last Output")
                    }

                    Button(
                        onClick = {
                            val effectivePreset = when {
                                selectedType == SandboxOutputType.MOV -> (movLitInt ?: 0).toLong()
                                isMathType -> (mathLitA ?: 0).toLong()
                                else -> presetValue
                            }
                            val srcATag = when {
                                selectedType == SandboxOutputType.MOV && movUseSourceTag -> movSourceTag
                                isMathType && mathUseSourceATag -> mathSourceATag
                                selectedType in setOf(SandboxOutputType.BSL, SandboxOutputType.FFL, SandboxOutputType.PID) -> movSourceTag
                                else -> null
                            }
                            val srcBTag = when {
                                isMathType && mathUseSourceBTag -> mathSourceBTag
                                selectedType in setOf(SandboxOutputType.SQO, SandboxOutputType.FFU) -> mathSourceBTag
                                else -> null
                            }
                            val srcBLit = if (isMathType) (mathLitB ?: 1) else 1
                            onSaveOutput(
                                selectedType,
                                tagText,
                                effectivePreset,
                                srcATag,
                                srcBTag,
                                srcBLit,
                                parseSqoSteps(sqoStepsText),
                                parseSqoMask(sqoMaskText),
                                if (selectedType == SandboxOutputType.PID) pidSpTag else null,
                                if (selectedType == SandboxOutputType.PID) pidCvTag else null
                            )
                        },
                        enabled = tagText.isNotBlank() && movReady && mathReady,
                        colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("edit_node_save_button")
                    ) {
                        Text("Save ${selectedType.mnemonic}($tagText)")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        } else {
            val initialType = when (node) {
                is XicNode -> SandboxInputType.XIC
                is XioNode -> SandboxInputType.XIO
                is OsrNode -> SandboxInputType.OSR
                is OsfNode -> SandboxInputType.OSF
                is OnsNode -> SandboxInputType.ONS
                is GrtNode -> SandboxInputType.GRT
                is LesNode -> SandboxInputType.LES
                is EquNode -> SandboxInputType.EQU
                is LimNode -> SandboxInputType.LIM
                else -> SandboxInputType.XIC
            }
            val initialTag = when (node) {
                is XicNode -> node.tag
                is XioNode -> node.tag
                is OsrNode -> node.outputBitTag
                is OsfNode -> node.outputBitTag
                is OnsNode -> node.tag
                is GrtNode -> node.tag
                is LesNode -> node.tag
                is EquNode -> node.tag
                is LimNode -> node.tag
                else -> state.addressableBoolTags.firstOrNull().orEmpty()
            }
            val initialThreshold = when (node) {
                is GrtNode -> node.threshold
                is LesNode -> node.threshold
                is EquNode -> node.compareValue
                is LimNode -> node.lowLimit
                else -> 50
            }
            val initialHighLimit = (node as? LimNode)?.highLimit ?: 75
            val initialOsrStorage = when (node) {
                is OsrNode -> node.storageTag
                is OsfNode -> node.storageTag
                is OnsNode -> node.tag
                else -> "OSR_SB_1"
            }

            var selectedType by remember(node.id) { mutableStateOf(initialType) }
            val isNumeric = selectedType in setOf(
                SandboxInputType.GRT,
                SandboxInputType.LES,
                SandboxInputType.EQU,
                SandboxInputType.LIM
            )
            val isLim = selectedType == SandboxInputType.LIM
            val isOneShotWithOb = selectedType == SandboxInputType.OSR || selectedType == SandboxInputType.OSF
            val isOns = selectedType == SandboxInputType.ONS
            val isEdge = isOneShotWithOb || isOns
            val baseTags = when {
                isNumeric -> state.numericTags
                isOneShotWithOb -> state.writableCoilTags.ifEmpty { listOf("OneShot_Pulse") }
                else -> state.addressableBoolTags
            }
            val availableTags = remember(baseTags, initialTag, isNumeric, isOneShotWithOb) {
                val matchesKind = (isNumeric && initialType in setOf(SandboxInputType.GRT, SandboxInputType.LES, SandboxInputType.EQU, SandboxInputType.LIM)) ||
                    (isOneShotWithOb && (initialType == SandboxInputType.OSR || initialType == SandboxInputType.OSF)) ||
                    (!isNumeric && !isOneShotWithOb && initialType in setOf(SandboxInputType.XIC, SandboxInputType.XIO))
                if (matchesKind && initialTag.isNotBlank() && initialTag !in baseTags) {
                    listOf(initialTag) + baseTags
                } else {
                    baseTags
                }
            }
            var selectedTag by remember(node.id, isNumeric, isOneShotWithOb, availableTags) {
                mutableStateOf(
                    initialTag.takeIf { it in availableTags }
                        ?: availableTags.firstOrNull().orEmpty()
                )
            }
            var thresholdText by remember(node.id) { mutableStateOf(initialThreshold.toString()) }
            var highLimitText by remember(node.id) { mutableStateOf(initialHighLimit.toString()) }
            var osrStorageTag by remember(node.id) { mutableStateOf(initialOsrStorage) }
            val thresholdInt = thresholdText.trim().toIntOrNull()
            val highLimitInt = highLimitText.trim().toIntOrNull()

            val guidedContact = guidedHint?.takeIf {
                it.action == GuidedBuildAction.ADD_CONTACT && it.targetRungIndex == rungIndex
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Contact ($rungLabel)",
                        style = MaterialTheme.typography.titleLarge,
                        color = OffWhiteText
                    )
                    if (parentBranchId != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PanelAmberDim,
                            border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "OR Branch Leg",
                                style = MaterialTheme.typography.labelSmall,
                                color = PanelAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (guidedContact != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndustrialCyanDim,
                        border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "NEXT: ${guidedContact.prompt}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IndustrialCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SandboxInputType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text("${type.mnemonic} — ${type.title}", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IndustrialCyanDim,
                                selectedLabelColor = IndustrialCyan,
                                containerColor = RecessedRail,
                                labelColor = SteelMuted
                            )
                        )
                    }
                }

                if (isEdge) {
                    OutlinedTextField(
                        value = osrStorageTag,
                        onValueChange = { osrStorageTag = it },
                        label = { Text(if (isOns) "ONS Edge Storage Bit" else "Storage Bit (SB)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndustrialCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText,
                            focusedLabelColor = IndustrialCyan,
                            unfocusedLabelColor = SteelMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isNumeric) {
                    if (isLim) {
                        Text("Limit Window (Low .. High)", style = MaterialTheme.typography.labelMedium, color = PanelAmber)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = thresholdText,
                                onValueChange = { thresholdText = it },
                                label = { Text("Low Limit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PanelAmber,
                                    unfocusedBorderColor = BorderSlate,
                                    focusedTextColor = OffWhiteText,
                                    unfocusedTextColor = OffWhiteText
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = highLimitText,
                                onValueChange = { highLimitText = it },
                                label = { Text("High Limit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PanelAmber,
                                    unfocusedBorderColor = BorderSlate,
                                    focusedTextColor = OffWhiteText,
                                    unfocusedTextColor = OffWhiteText
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = if (selectedType == SandboxInputType.EQU) "Match Value (==)" else "Compare Value",
                            style = MaterialTheme.typography.labelMedium,
                            color = PanelAmber
                        )
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { thresholdText = it },
                            label = { Text("Integer Value") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PanelAmber,
                                unfocusedBorderColor = BorderSlate,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val thresholdOpts = remember(thresholdInt, selectedType) {
                            val defaults = if (selectedType == SandboxInputType.EQU) {
                                listOf(0, 10, 20, 30, 50)
                            } else {
                                listOf(20, 40, 50, 75, 85)
                            }
                            (defaults + listOfNotNull(thresholdInt)).distinct().sorted()
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            thresholdOpts.forEach { num ->
                                FilterChip(
                                    selected = thresholdInt == num,
                                    onClick = { thresholdText = num.toString() },
                                    label = { Text("$num") }
                                )
                            }
                        }
                    }
                }

                if (!isOns) {
                    Text(
                        text = when {
                            isNumeric -> "Numeric / INT / Analog Tag"
                            isOneShotWithOb -> "Output Bit (OB)"
                            else -> "Address Tag"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SteelMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableTags.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LogixGreenDim,
                                    selectedLabelColor = LogixGreen,
                                    containerColor = RecessedRail,
                                    labelColor = OffWhiteText
                                )
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onDeleteNode(node.id) },
                        border = BorderStroke(1.dp, FaultRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FaultRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_node_delete_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Contact", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }

                    if (parentBranchId != null) {
                        OutlinedButton(
                            onClick = { onDeleteNode(parentBranchId) },
                            border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PanelAmber),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_node_delete_branch_button")
                        ) {
                            Text("Drop OR")
                        }
                    }

                    Button(
                        onClick = {
                            onSaveInput(
                                selectedType,
                                if (isOns) osrStorageTag else selectedTag,
                                thresholdInt ?: 0,
                                if (isEdge) osrStorageTag else null,
                                highLimitInt ?: 75
                            )
                        },
                        enabled = (isOns || selectedTag.isNotBlank()) &&
                            (!isEdge || osrStorageTag.isNotBlank()) &&
                            (!isNumeric || (thresholdInt != null && (!isLim || highLimitInt != null))),
                        colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("edit_node_save_button")
                    ) {
                        Text("Save ${selectedType.mnemonic}")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

private fun parseSqoSteps(text: String): List<Int> {
    val parsed = text.split(',', ' ')
        .mapNotNull { it.trim().toIntOrNull() }
    return if (parsed.isEmpty()) listOf(1, 2, 4, 8) else parsed
}

private fun parseSqoMask(text: String): Int {
    val trimmed = text.trim()
    return if (trimmed.startsWith("0x", ignoreCase = true)) {
        trimmed.substring(2).toIntOrNull(16) ?: 0xFF
    } else {
        trimmed.toIntOrNull() ?: 0xFF
    }
}

private fun flattenInputNodes(nodes: List<LadderNode>): List<Pair<String, String>> {
    val result = mutableListOf<Pair<String, String>>()
    nodes.forEach { node ->
        when (node) {
            is XicNode -> result += "XIC(${node.tag})" to node.id
            is XioNode -> result += "XIO(${node.tag})" to node.id
            is OsrNode -> result += "OSR(${node.storageTag}->${node.outputBitTag})" to node.id
            is OsfNode -> result += "OSF(${node.storageTag}->${node.outputBitTag})" to node.id
            is OnsNode -> result += "ONS(${node.tag})" to node.id
            is GrtNode -> result += "GRT(${node.tag} > ${node.threshold})" to node.id
            is LesNode -> result += "LES(${node.tag} < ${node.threshold})" to node.id
            is EquNode -> result += "EQU(${node.tag} == ${node.compareValue})" to node.id
            is LimNode -> result += "LIM(${node.lowLimit}..${node.highLimit}, ${node.tag})" to node.id
            is ParallelBranchNode -> {
                result += "OR Branch" to node.id
                node.branches.forEachIndexed { idx, branch ->
                    branch.forEach { child ->
                        when (child) {
                            is XicNode -> result += "Br${idx + 1}: XIC(${child.tag})" to child.id
                            is XioNode -> result += "Br${idx + 1}: XIO(${child.tag})" to child.id
                            is OsrNode -> result += "Br${idx + 1}: OSR(${child.storageTag}->${child.outputBitTag})" to child.id
                            is OsfNode -> result += "Br${idx + 1}: OSF(${child.storageTag}->${child.outputBitTag})" to child.id
                            is OnsNode -> result += "Br${idx + 1}: ONS(${child.tag})" to child.id
                            is GrtNode -> result += "Br${idx + 1}: GRT(${child.tag} > ${child.threshold})" to child.id
                            is LesNode -> result += "Br${idx + 1}: LES(${child.tag} < ${child.threshold})" to child.id
                            is EquNode -> result += "Br${idx + 1}: EQU(${child.tag} == ${child.compareValue})" to child.id
                            is LimNode -> result += "Br${idx + 1}: LIM(${child.lowLimit}..${child.highLimit}, ${child.tag})" to child.id
                            else -> Unit
                        }
                    }
                }
            }
            is OutputInstruction -> Unit
        }
    }
    return result
}

private fun formatOutputLabel(out: OutputInstruction): String = when (out) {
    is OteNode -> "OTE(${out.tag})"
    is OtlNode -> "OTL(${out.tag})"
    is OtuNode -> "OTU(${out.tag})"
    is TonNode -> "TON(${out.tag}, ${out.presetMs}ms)"
    is TofNode -> "TOF(${out.tag}, ${out.presetMs}ms)"
    is RtoNode -> "RTO(${out.tag}, ${out.presetMs}ms)"
    is CtuNode -> "CTU(${out.tag}, ${out.presetCount})"
    is CtdNode -> "CTD(${out.tag}, ${out.presetCount})"
    is ResNode -> "RES(${out.tag})"
    is MovNode -> "MOV(${out.sourceTag ?: out.sourceLiteral} -> ${out.destTag})"
    is MathNode -> "${out.op.mnemonic}(${out.sourceATag ?: out.sourceALiteral} ${out.op.symbol} ${out.sourceBTag ?: out.sourceBLiteral} -> ${out.destTag})"
    is JsrNode -> "JSR(${out.targetRoutineName})"
    is SbrNode -> "SBR(${out.routineName})"
    is LblNode -> "LBL(${out.labelName})"
    is JmpNode -> "JMP(${out.targetLabel})"
    is BslNode -> "BSL(${out.arrayTag}, ${out.bitTag})"
    is SqoNode -> "SQO(${out.sequencerTag} -> ${out.destTag})"
    is FflNode -> "FFL(${out.sourceTag} -> ${out.fifoTag})"
    is FfuNode -> "FFU(${out.fifoTag} -> ${out.destTag})"
    is PidNode -> "PID(${out.loopTag})"
}

@Composable
private fun EditRungCommentDialog(
    rungIndex: Int,
    initialComment: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var commentText by remember(rungIndex, initialComment) { mutableStateOf(initialComment) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalSurface,
        title = {
            Text(
                text = "R${rungIndex.toString().padStart(4, '0')} Comment",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText
            )
        },
        text = {
            OutlinedTextField(
                value = commentText,
                onValueChange = { commentText = it },
                label = { Text("Describe rung purpose") },
                singleLine = false,
                maxLines = 3,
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
                    .testTag("dialog_rung_comment_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(commentText) },
                colors = ButtonDefaults.buttonColors(containerColor = LogixGreen, contentColor = ObsidianBg),
                modifier = Modifier.testTag("dialog_confirm_rung_comment")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SteelMuted)
            }
        }
    )
}

private fun sanitizeJsonFileName(title: String): String {
    val slug = title.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifEmpty { "logical_circuit" }
    return "$slug.json"
}
