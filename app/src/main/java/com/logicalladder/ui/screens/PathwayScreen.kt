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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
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
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    TopTelemetryHeader(
                        streakDays = uiState.userStats.currentStreakDays,
                        totalXp = uiState.userStats.totalXp,
                        completedCount = uiState.userStats.completedLessonsCount,
                        totalNodes = uiState.pathways.sumOf { it.nodes.size }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NextShiftMissionHeroCard(
                        nextNode = nextMissionNode,
                        solvedChallenges = solvedChallenges,
                        totalChallenges = totalChallenges,
                        onStartLesson = onOpenLesson,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenMemory = onOpenMemoryTab
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ProgressFeedbackCard(
                        dueConcepts = uiState.dueConcepts,
                        nextActions = uiState.nextPracticeActions,
                        onOpenMemory = onOpenMemoryTab,
                        onOpenLesson = onOpenLesson,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenCertification = onOpenCertification
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuickModesActionRow(
                        solvedCount = solvedChallenges,
                        totalCount = totalChallenges,
                        dueCount = uiState.dueConceptsCount,
                        shieldPercent = uiState.overallShieldPercent,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenMemory = onOpenMemoryTab
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CertificationBannerRow(
                        passedCount = passedExamsCount,
                        totalCount = totalExamsCount,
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

    Column(modifier = Modifier.fillMaxWidth()) {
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
                        .size(36.dp)
                        .background(LogixGreenDim, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Memory,
                        contentDescription = "Logical PLC",
                        tint = LogixGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Logical",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OffWhiteText,
                        maxLines = 1
                    )
                    Text(
                        text = "Lvl ${rank.levelNumber} • ${rank.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndustrialCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryPill(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${streakDays}d",
                    bg = PanelAmberDim,
                    fg = PanelAmber,
                    contentDesc = "Daily Streak"
                )
                TelemetryPill(
                    icon = Icons.Filled.Bolt,
                    value = "$totalXp XP",
                    bg = LogixGreenDim,
                    fg = LogixGreen,
                    contentDesc = "Total XP"
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rank.nextRankTitle?.let { "Next Rank: $it (${rank.nextRankXp} XP)" }
                    ?: "Max Rank Reached • Automation Ace",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$completedCount/$totalNodes Missions",
                style = MaterialTheme.typography.labelSmall,
                color = LogixGreen,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { rank.progressToNext },
            color = LogixGreen,
            trackColor = RecessedRail,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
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
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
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
        nextNode != null -> "YOUR NEXT MISSION • +${nextNode.xpReward} XP"
        !allFaultsSolved -> "PLANT FLOOR ALERT • $solvedChallenges/$totalChallenges CLEARED"
        else -> "ALL SHIFT MISSIONS CLEARED"
    }
    val headline = when {
        nextNode != null -> nextNode.title
        !allFaultsSolved -> "Diagnose Broken PLC Rungs"
        else -> "Keep Skills Sharp"
    }
    val summary = when {
        nextNode != null -> summarizeForScan(nextNode.summary, 78)
        !allFaultsSolved -> "Core lessons done — jump into Fault Lab."
        else -> "All clear! Run a drill or build in Sandbox."
    }
    val ctaText = when {
        nextNode != null -> "Start Mission (${nextNode.durationMinutes} min)"
        !allFaultsSolved -> "Open Fault Lab"
        else -> "Run Drill"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_next_mission_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(12.dp)
        ) {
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

            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OffWhiteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
                contentPadding = PaddingValues(vertical = 9.dp),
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
private fun ProgressFeedbackCard(
    dueConcepts: List<MemoryShieldConceptItem>,
    nextActions: List<ProgressNextAction>,
    onOpenMemory: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onOpenCertification: () -> Unit
) {
    if (dueConcepts.isEmpty() && nextActions.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_feedback_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "PROGRESS FEEDBACK",
                style = MaterialTheme.typography.labelMedium,
                color = IndustrialCyan
            )

            if (dueConcepts.isNotEmpty()) {
                Text(
                    text = "${dueConcepts.size} concept${if (dueConcepts.size == 1) "" else "s"} due",
                    style = MaterialTheme.typography.titleSmall,
                    color = OffWhiteText
                )
                dueConcepts.take(3).forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_due_${item.reference.id}")
                    ) {
                        Text(
                            text = "${item.reference.mnemonic} • ${item.reference.fullName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.dueSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = PanelAmber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "Open Memory Shield",
                    style = MaterialTheme.typography.labelMedium,
                    color = IndustrialCyan,
                    modifier = Modifier
                        .clickable(onClick = onOpenMemory)
                        .padding(vertical = 2.dp)
                        .testTag("progress_open_memory")
                )
            }

            if (nextActions.isNotEmpty()) {
                Text(
                    text = "Work on next",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelMuted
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClick)
                            .testTag("progress_next_action_$index")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = action.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = OffWhiteText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = action.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModesActionRow(
    solvedCount: Int,
    totalCount: Int,
    dueCount: Int,
    shieldPercent: Int,
    onOpenTroubleshooting: () -> Unit,
    onOpenMemory: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, PanelAmber.copy(alpha = 0.45f)),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenTroubleshooting)
                .testTag("banner_troubleshooting_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(PanelAmberDim, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BugReport,
                        contentDescription = "Fault-Finding Lab",
                        tint = PanelAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Fix Faults",
                        style = MaterialTheme.typography.labelMedium,
                        color = OffWhiteText,
                        maxLines = 1
                    )
                    Text(
                        text = "$solvedCount/$totalCount cleared",
                        style = MaterialTheme.typography.labelSmall,
                        color = PanelAmber,
                        maxLines = 1
                    )
                }
            }
        }

        val drillAccent = if (dueCount > 0) PanelAmber else IndustrialCyan
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.dp, drillAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenMemory)
                .testTag("banner_memory_shield_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(drillAccent.copy(alpha = 0.18f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Drill",
                        tint = drillAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Drill",
                        style = MaterialTheme.typography.labelMedium,
                        color = OffWhiteText,
                        maxLines = 1
                    )
                    Text(
                        text = if (dueCount > 0) "$dueCount due" else "$shieldPercent% shield",
                        style = MaterialTheme.typography.labelSmall,
                        color = drillAccent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CertificationBannerRow(
    passedCount: Int,
    totalCount: Int,
    onOpenCertification: () -> Unit
) {
    val allPassed = totalCount > 0 && passedCount >= totalCount
    val accent = if (allPassed) LogixGreen else IndustrialCyan
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenCertification)
            .testTag("banner_certification_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "Technician Certification Exams",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Certification Exams",
                    style = MaterialTheme.typography.labelLarge,
                    color = OffWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$passedCount/$totalCount Certified • Timed MCQ & Repair",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = accent
            )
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
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(
            1.dp,
            if (hasActiveNode) accent.copy(alpha = 0.65f) else BorderSlate
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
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
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pathway.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isExpanded) {
                            Text(
                                text = summarizeForScan(pathway.subtitle, 64),
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { pathRatio },
                                color = if (completedInPath == pathway.nodes.size) LogixGreen else accent,
                                trackColor = RecessedRail,
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(4.dp)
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
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse pathway" else "Expand pathway",
                        tint = SteelMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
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
                                    .padding(start = 33.dp)
                                    .width(2.dp)
                                    .height(8.dp)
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
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isActiveMission) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("pathway_node_${node.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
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
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isUnlocked) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isUnlocked) OffWhiteText else SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isUnlocked) {
                    Text(
                        text = summarizeForScan(node.summary, 66),
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = SteelMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${node.durationMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted
                        )
                    }
                    Text(
                        text = "+${node.xpReward} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnlocked) accent else SteelMuted
                    )
                }
            }

            if (isUnlocked) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (isCompleted) LogixGreen else accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
