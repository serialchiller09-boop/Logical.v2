package com.logicalladder.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.GuidedBuildAction
import com.logicalladder.plc.GuidedStepHint
import com.logicalladder.plc.JmpNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LblNode
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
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
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.FaultRed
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
import com.logicalladder.ui.viewmodel.SandboxUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddInputElementSheet(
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
internal fun AddOutputElementSheet(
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
internal fun AddBranchDialog(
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
internal fun EditLadderNodeSheet(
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

internal fun flattenInputNodes(nodes: List<LadderNode>): List<Pair<String, String>> {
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

internal fun formatOutputLabel(out: OutputInstruction): String = when (out) {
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
internal fun EditRungCommentDialog(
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
