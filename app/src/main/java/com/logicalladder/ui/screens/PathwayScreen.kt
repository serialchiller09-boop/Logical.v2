package com.logicalladder.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicalladder.data.curriculum.CertificationCatalog
import com.logicalladder.data.curriculum.LessonNode
import com.logicalladder.data.curriculum.Pathway
import com.logicalladder.data.curriculum.PathwayTheme
import com.logicalladder.data.curriculum.TroubleshootingCatalog
import com.logicalladder.data.local.NodeProgressEntity
import com.logicalladder.plc.TechnicianRankCatalog
import com.logicalladder.ui.components.ExpandableDetailsBlock
import com.logicalladder.ui.components.summarizeForScan
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.GunmetalSurface
import com.logicalladder.ui.theme.IndustrialCyan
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
import com.logicalladder.ui.viewmodel.MemoryShieldConceptItem
import com.logicalladder.ui.viewmodel.ProgressNextAction
import com.logicalladder.ui.viewmodel.ProgressNextActionKind
import kotlinx.coroutines.launch

@Composable
fun PathwayScreen(
    uiState: MainUiState,
    onOpenLesson: (String) -> Unit,
    onOpenMemoryTab: () -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onOpenCertification: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val solvedChallenges = uiState.challengeProgress.values.count { it.isSolved }
    val totalChallenges = TroubleshootingCatalog.challenges.size
    val passedExamsCount = remember(uiState.examAttempts) {
        uiState.examAttempts.filter { it.passed }.map { it.examId }.distinct().size
    }
    val totalExamsCount = CertificationCatalog.exams.size

    val nextMissionNode = remember(uiState.pathways, uiState.nodeProgress) {
        uiState.pathways.asSequence().flatMap { pathway ->
            pathway.nodes.mapIndexed { idx, node ->
                val progress = uiState.nodeProgress[node.id]
                val unlocked = progress?.isUnlocked ?: (pathway.order == 1 && idx == 0)
                val completed = progress?.isCompleted ?: false
                Triple(node, unlocked, completed)
            }.asSequence()
        }.firstOrNull { (_, unlocked, completed) -> unlocked && !completed }?.first
    }

    val activePathwayId = remember(nextMissionNode, uiState.pathways) {
        nextMissionNode?.pathwayId ?: uiState.pathways.firstOrNull()?.id
    }
    var expandedPathwayIds by remember {
        mutableStateOf(listOfNotNull(activePathwayId).toSet())
    }
    LaunchedEffect(activePathwayId) {
        if (activePathwayId != null && activePathwayId !in expandedPathwayIds) {
            expandedPathwayIds = expandedPathwayIds + activePathwayId
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                horizontal = WorkbenchDensity.PanelPadding,
                vertical = WorkbenchDensity.PanelPaddingCompact
            ),
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                ) {
                    TopTelemetryHeader(
                        streakDays = uiState.userStats.currentStreakDays,
                        totalXp = uiState.userStats.totalXp,
                        completedCount = uiState.userStats.completedLessonsCount,
                        totalNodes = uiState.pathways.sumOf { it.nodes.size }
                    )
                    NextShiftMissionHeroCard(
                        nextNode = nextMissionNode,
                        solvedChallenges = solvedChallenges,
                        totalChallenges = totalChallenges,
                        onStartLesson = onOpenLesson,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenMemory = onOpenMemoryTab
                    )
                    HubShortcutsRow(
                        solvedCount = solvedChallenges,
                        totalCount = totalChallenges,
                        dueCount = uiState.dueConceptsCount,
                        shieldPercent = uiState.overallShieldPercent,
                        passedCount = passedExamsCount,
                        totalExams = totalExamsCount,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenMemory = onOpenMemoryTab,
                        onOpenCertification = onOpenCertification
                    )
                    DueDrillsStrip(
                        dueConcepts = uiState.dueConcepts,
                        nextActions = uiState.nextPracticeActions,
                        onOpenMemory = onOpenMemoryTab,
                        onOpenLesson = onOpenLesson,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenCertification = onOpenCertification
                    )
                }
            }

            items(uiState.pathways, key = { it.id }) { pathway ->
                val isExpanded = pathway.id in expandedPathwayIds
                PathwaySectionCard(
                    pathway = pathway,
                    nodeProgress = uiState.nodeProgress,
                    isExpanded = isExpanded,
                    activeNodeId = nextMissionNode?.id,
                    onToggleExpand = {
                        expandedPathwayIds = if (isExpanded) {
                            expandedPathwayIds - pathway.id
                        } else {
                            expandedPathwayIds + pathway.id
                        }
                    },
                    onNodeClick = { node, unlocked ->
                        if (unlocked) {
                            onOpenLesson(node.id)
                        } else {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    "Finish the previous lesson to unlock ${node.title}"
                                )
                            }
                        }
                    },
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun TopTelemetryHeader(
    streakDays: Int,
    totalXp: Int,
    completedCount: Int,
    totalNodes: Int
) {
    val rank = remember(totalXp) { TechnicianRankCatalog.rankForXp(totalXp) }
    val rankDetails = buildString {
        append("Lvl ${rank.levelNumber} · ${rank.title}")
        append(" · $completedCount/$totalNodes missions")
        rank.nextRankTitle?.let { append("\nNext: $it (${rank.nextRankXp} XP)") }
            ?: append("\nMax rank reached")
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
        modifier = Modifier.fillMaxWidth()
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(LogixGreenDim, RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Memory,
                        contentDescription = "Logical PLC",
                        tint = LogixGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Logical",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText,
                        maxLines = 1
                    )
                    Text(
                        text = "Lvl ${rank.levelNumber} · ${rank.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TelemetryPill(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${streakDays}d",
                    bg = PanelAmberDim,
                    fg = PanelAmber,
                    contentDesc = "Daily Streak"
                )
                TelemetryPill(
                    icon = Icons.Filled.Bolt,
                    value = "$totalXp",
                    bg = LogixGreenDim,
                    fg = LogixGreen,
                    contentDesc = "Total XP"
                )
            }
        }

        LinearProgressIndicator(
            progress = { rank.progressToNext },
            color = LogixGreen,
            trackColor = RecessedRail,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        ExpandableDetailsBlock(
            fullText = rankDetails,
            accent = IndustrialCyan
        )
    }
}

@Composable
private fun TelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    bg: Color,
    fg: Color,
    contentDesc: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

@Composable
private fun NextShiftMissionHeroCard(
    nextNode: LessonNode?,
    solvedChallenges: Int,
    totalChallenges: Int,
    onStartLesson: (String) -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onOpenMemory: () -> Unit
) {
    val allFaultsSolved = totalChallenges > 0 && solvedChallenges >= totalChallenges
    val accent = when {
        nextNode != null -> LogixGreen
        !allFaultsSolved -> PanelAmber
        else -> IndustrialCyan
    }

    val kicker = when {
        nextNode != null -> "Next · +${nextNode.xpReward} XP"
        !allFaultsSolved -> "Fault Lab · $solvedChallenges/$totalChallenges"
        else -> "All clear"
    }
    val headline = when {
        nextNode != null -> nextNode.title
        !allFaultsSolved -> "Fix broken rungs"
        else -> "Keep skills sharp"
    }
    val details = when {
        nextNode != null -> summarizeForScan(nextNode.summary, 96)
        !allFaultsSolved -> "Lessons done — practice diagnosing faults."
        else -> "Open Drills or build in Sandbox."
    }
    val ctaText = when {
        nextNode != null -> "Start"
        !allFaultsSolved -> "Fault Lab"
        else -> "Open Drills"
    }

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_next_mission_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier.padding(WorkbenchDensity.PanelPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            ExpandableDetailsBlock(
                fullText = details,
                accent = accent
            )

            Button(
                onClick = {
                    when {
                        nextNode != null -> onStartLesson(nextNode.id)
                        !allFaultsSolved -> onOpenTroubleshooting()
                        else -> onOpenMemory()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("hero_next_mission_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun HubShortcutsRow(
    solvedCount: Int,
    totalCount: Int,
    dueCount: Int,
    shieldPercent: Int,
    passedCount: Int,
    totalExams: Int,
    onOpenTroubleshooting: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenCertification: () -> Unit
) {
    val drillAccent = if (dueCount > 0) PanelAmber else IndustrialCyan
    val certAccent = if (totalExams > 0 && passedCount >= totalExams) LogixGreen else IndustrialCyan

    Row(
        horizontalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
        modifier = Modifier.fillMaxWidth()
    ) {
        HubShortcutTile(
            title = "Faults",
            meta = "$solvedCount/$totalCount",
            accent = PanelAmber,
            icon = Icons.Filled.BugReport,
            onClick = onOpenTroubleshooting,
            testTag = "banner_troubleshooting_button",
            modifier = Modifier.weight(1f)
        )
        HubShortcutTile(
            title = "Drills",
            meta = if (dueCount > 0) "$dueCount due" else "$shieldPercent%",
            accent = drillAccent,
            icon = Icons.Filled.Quiz,
            onClick = onOpenMemory,
            testTag = "banner_memory_shield_button",
            modifier = Modifier.weight(1f)
        )
        HubShortcutTile(
            title = "Certs",
            meta = "$passedCount/$totalExams",
            accent = certAccent,
            icon = Icons.Filled.WorkspacePremium,
            onClick = onOpenCertification,
            testTag = "banner_certification_button",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HubShortcutTile(
    title: String,
    meta: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(WorkbenchDensity.PanelCornerCompact))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText,
                maxLines = 1
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DueDrillsStrip(
    dueConcepts: List<MemoryShieldConceptItem>,
    nextActions: List<ProgressNextAction>,
    onOpenMemory: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onOpenCertification: () -> Unit
) {
    if (dueConcepts.isEmpty() && nextActions.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_feedback_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelContentGap),
            modifier = Modifier.padding(WorkbenchDensity.PanelPadding)
        ) {
            if (dueConcepts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${dueConcepts.size} due",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PanelAmber
                    )
                    Text(
                        text = "Open Drills",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialCyan,
                        modifier = Modifier
                            .clickable(onClick = onOpenMemory)
                            .padding(vertical = 2.dp)
                            .testTag("progress_open_memory")
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    dueConcepts.take(4).forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PanelAmberDim,
                            border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("progress_due_${item.reference.id}")
                        ) {
                            Text(
                                text = item.reference.mnemonic,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PanelAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (nextActions.isNotEmpty()) {
                val actionLines = nextActions.joinToString("\n") { "${it.title} — ${it.detail}" }
                ExpandableDetailsBlock(
                    fullText = actionLines,
                    collapsedLabel = "More next steps",
                    expandedLabel = "Hide next steps",
                    accent = IndustrialCyan
                )
                nextActions.forEachIndexed { index, action ->
                    val onClick = {
                        when (action.kind) {
                            ProgressNextActionKind.MEMORY_DRILL -> onOpenMemory()
                            ProgressNextActionKind.LESSON -> action.targetId?.let(onOpenLesson)
                            ProgressNextActionKind.TROUBLESHOOTING -> onOpenTroubleshooting()
                            ProgressNextActionKind.CERTIFICATION -> onOpenCertification()
                        }
                        Unit
                    }
                    // Keep clickable rows for accessibility / tests without stacking tall cards.
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onClick)
                            .padding(vertical = 2.dp)
                            .testTag("progress_next_action_$index")
                    )
                }
            }
        }
    }
}

@Composable
private fun PathwaySectionCard(
    pathway: Pathway,
    nodeProgress: Map<String, NodeProgressEntity>,
    isExpanded: Boolean,
    activeNodeId: String?,
    onToggleExpand: () -> Unit,
    onNodeClick: (LessonNode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (pathway.theme) {
        PathwayTheme.EMERALD -> LogixGreen
        PathwayTheme.CYAN -> IndustrialCyan
        PathwayTheme.AMBER -> PanelAmber
    }
    val completedInPath = pathway.nodes.count { nodeProgress[it.id]?.isCompleted == true }
    val pathRatio = if (pathway.nodes.isEmpty()) 0f else completedInPath.toFloat() / pathway.nodes.size.toFloat()
    val hasActiveNode = activeNodeId != null && pathway.nodes.any { it.id == activeNodeId }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(WorkbenchDensity.PanelCorner),
        color = GunmetalSurface,
        border = BorderStroke(
            1.dp,
            if (hasActiveNode) accent.copy(alpha = 0.65f) else BorderSlate
        )
    ) {
        Column(modifier = Modifier.padding(WorkbenchDensity.PanelPaddingCompact)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 2.dp)
                    .testTag("pathway_header_${pathway.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "0${pathway.order}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pathway.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isExpanded) {
                            Spacer(modifier = Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { pathRatio },
                                color = if (completedInPath == pathway.nodes.size) LogixGreen else accent,
                                trackColor = RecessedRail,
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$completedInPath/${pathway.nodes.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse pathway" else "Expand pathway",
                        tint = SteelMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(WorkbenchDensity.PanelHeaderGap),
                    modifier = Modifier.padding(top = WorkbenchDensity.PanelContentGap)
                ) {
                    ExpandableDetailsBlock(
                        fullText = summarizeForScan(pathway.subtitle, 96),
                        accent = accent
                    )
                    pathway.nodes.forEachIndexed { index, node ->
                        val progress = nodeProgress[node.id]
                        val isUnlocked = progress?.isUnlocked ?: (pathway.order == 1 && index == 0)
                        val isCompleted = progress?.isCompleted ?: false

                        PathwayNodeRow(
                            node = node,
                            accent = accent,
                            isUnlocked = isUnlocked,
                            isCompleted = isCompleted,
                            isActiveMission = node.id == activeNodeId,
                            onClick = { onNodeClick(node, isUnlocked) }
                        )

                        if (index < pathway.nodes.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 28.dp)
                                    .width(2.dp)
                                    .height(6.dp)
                                    .background(
                                        if (isCompleted) LogixGreen.copy(alpha = 0.65f)
                                        else BorderSlate.copy(alpha = 0.65f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PathwayNodeRow(
    node: LessonNode,
    accent: Color,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isActiveMission: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isCompleted -> LogixGreenDim.copy(alpha = 0.55f)
        isUnlocked -> ElevatedCard
        else -> RecessedRail.copy(alpha = 0.65f)
    }
    val borderColor = when {
        isCompleted -> LogixGreen.copy(alpha = 0.65f)
        isActiveMission -> accent
        isUnlocked -> accent.copy(alpha = 0.55f)
        else -> BorderSlate.copy(alpha = 0.5f)
    }

    Surface(
        shape = RoundedCornerShape(WorkbenchDensity.PanelCornerCompact),
        color = bgColor,
        border = BorderStroke(if (isActiveMission) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(WorkbenchDensity.PanelCornerCompact))
            .clickable(onClick = onClick)
            .testTag("pathway_node_${node.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = when {
                            isCompleted -> LogixGreen
                            isUnlocked -> accent.copy(alpha = 0.18f)
                            else -> ObsidianBg
                        },
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = when {
                        isCompleted -> Icons.Filled.CheckCircle
                        isUnlocked -> Icons.Filled.PlayArrow
                        else -> Icons.Filled.Lock
                    },
                    contentDescription = when {
                        isCompleted -> "Completed"
                        isUnlocked -> "Start Module"
                        else -> "Locked"
                    },
                    tint = when {
                        isCompleted -> ObsidianBg
                        isUnlocked -> accent
                        else -> SteelMuted
                    },
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isUnlocked) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isUnlocked) OffWhiteText else SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "+${node.xpReward} XP · ${node.durationMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) accent else SteelMuted,
                    maxLines = 1
                )
            }

            if (isUnlocked) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (isCompleted) LogixGreen else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
