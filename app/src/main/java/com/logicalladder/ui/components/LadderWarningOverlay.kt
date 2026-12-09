package com.logicalladder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.LadderValidationIssue
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.FaultRed
import com.logicalladder.ui.theme.FaultRedDim
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.SteelMuted

@Composable
fun LadderWarningBadge(
    issues: List<LadderValidationIssue>,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (issues.isEmpty()) return

    val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
    val accent = if (hasError) FaultRed else PanelAmber
    val bgColor = if (hasError) FaultRedDim else PanelAmberDim
    val errorCount = issues.count { it.severity == ValidationSeverity.ERROR }
    val warnCount = issues.count { it.severity == ValidationSeverity.WARNING }

    val badgeLabel = buildString {
        if (errorCount > 0) {
            append("$errorCount Err")
        }
        if (warnCount > 0) {
            if (isNotEmpty()) append(" • ")
            append("$warnCount Warn")
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, accent),
        shadowElevation = 6.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleExpanded)
            .testTag("ladder_warning_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (hasError) Icons.Filled.ErrorOutline else Icons.Filled.WarningAmber,
                contentDescription = "Logic Checker Alert",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isExpanded) "Hide Alerts" else badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LadderWarningOverlay(
    issues: List<LadderValidationIssue>,
    visible: Boolean,
    onDismiss: () -> Unit,
    onSelectRung: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && issues.isNotEmpty(),
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
        modifier = modifier
    ) {
        val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
        val borderColor = if (hasError) FaultRed else PanelAmber

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GunmetalSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.85f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ladder_warning_overlay")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    color = if (hasError) FaultRedDim else PanelAmberDim,
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            Icon(
                                imageVector = if (hasError) Icons.Filled.ErrorOutline else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = borderColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "LOGIC CHECKER • ${issues.size} ISSUE${if (issues.size > 1) "S" else ""}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = borderColor
                            )
                            Text(
                                text = "Tap a rung chip to inspect & fix",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = SteelMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ladder_warning_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss Warning Overlay",
                            tint = SteelMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    issues.forEach { issue ->
                        val isErr = issue.severity == ValidationSeverity.ERROR
                        val issueAccent = if (isErr) FaultRed else PanelAmber
                        val issueBg = if (isErr) FaultRedDim.copy(alpha = 0.45f) else PanelAmberDim.copy(alpha = 0.45f)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, issueAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warning_issue_${issue.code.name}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = issueBg
                                    ) {
                                        Text(
                                            text = issue.severity.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = issueAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = issue.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = OffWhiteText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = issue.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelMuted
                                )

                                if (issue.rungIndices.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        issue.rungIndices.forEach { rungIdx ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = IndustrialCyanDim,
                                                border = BorderStroke(1.dp, IndustrialCyan.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { onSelectRung(rungIdx) }
                                                    .testTag("warning_jump_rung_$rungIdx")
                                            ) {
                                                Text(
                                                    text = "Rung ${rungIdx.toString().padStart(4, '0')}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = IndustrialCyan,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
        }
    }
}
