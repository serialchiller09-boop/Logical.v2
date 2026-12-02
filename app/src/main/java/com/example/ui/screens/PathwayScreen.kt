package com.example.ui.screens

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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.LessonNode
import com.example.data.curriculum.Pathway
import com.example.data.curriculum.PathwayTheme
import com.example.data.curriculum.TroubleshootingCatalog
import com.example.data.local.NodeProgressEntity
import com.example.plc.TechnicianRankCatalog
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
import kotlinx.coroutines.launch

@Composable
fun PathwayScreen(
    uiState: MainUiState,
    onOpenLesson: (String) -> Unit,
    onOpenMemoryTab: () -> Unit,
    onOpenTroubleshooting: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val solvedChallenges = uiState.challengeProgress.values.count { it.isSolved }
    val totalChallenges = TroubleshootingCatalog.challenges.size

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
                    QuickModesActionRow(
                        solvedCount = solvedChallenges,
                        totalCount = totalChallenges,
                        dueCount = uiState.dueConceptsCount,
                        shieldPercent = uiState.overallShieldPercent,
                        onOpenTroubleshooting = onOpenTroubleshooting,
                        onOpenMemory = onOpenMemoryTab
                    )
                }
            }

            items(uiState.pathways, key = { it.id }) { pathway ->
                PathwaySectionCard(
                    pathway = pathway,
                    nodeProgress = uiState.nodeProgress,
                    onNodeClick = { node, unlocked ->
                        if (unlocked) {
                            onOpenLesson(node.id)
                        } else {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    "Complete the previous module to unlock ${node.title}"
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
                        maxLines = 1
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
                color = SteelMuted
            )
            Text(
                text = "$completedCount/$totalNodes Missions",
                style = MaterialTheme.typography.labelSmall,
                color = LogixGreen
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
        else -> "Keep Skills Sharp in 60s Drills"
    }
    val summary = when {
        nextNode != null -> nextNode.summary
        !allFaultsSolved -> "Every core lesson is complete. Jump into the Fault-Finding Lab to repair live machine bugs."
        else -> "You cleared all lessons and faults. Run a quick drill or experiment in the Sandbox."
    }
    val ctaText = when {
        nextNode != null -> "Start Mission (${nextNode.durationMinutes} min)"
        !allFaultsSolved -> "Open Fault Lab"
        else -> "Run 60s Drill"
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
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                maxLines = 2,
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
                        contentDescription = "60s Drill",
                        tint = drillAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "60s Drill",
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
private fun PathwaySectionCard(
    pathway: Pathway,
    nodeProgress: Map<String, NodeProgressEntity>,
    onNodeClick: (LessonNode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (pathway.theme) {
        PathwayTheme.EMERALD -> LogixGreen
        PathwayTheme.CYAN -> IndustrialCyan
        PathwayTheme.AMBER -> PanelAmber
    }
    val completedInPath = pathway.nodes.count { nodeProgress[it.id]?.isCompleted == true }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                    Column {
                        Text(
                            text = pathway.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OffWhiteText
                        )
                        Text(
                            text = pathway.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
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
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column {
                pathway.nodes.forEachIndexed { index, node ->
                    val progress = nodeProgress[node.id]
                    val isUnlocked = progress?.isUnlocked ?: (pathway.order == 1 && index == 0)
                    val isCompleted = progress?.isCompleted ?: false

                    PathwayNodeRow(
                        node = node,
                        accent = accent,
                        isUnlocked = isUnlocked,
                        isCompleted = isCompleted,
                        onClick = { onNodeClick(node, isUnlocked) }
                    )

                    if (index < pathway.nodes.lastIndex) {
                        Box(
                            modifier = Modifier
                                .padding(start = 33.dp)
                                .width(2.dp)
                                .height(10.dp)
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

@Composable
private fun PathwayNodeRow(
    node: LessonNode,
    accent: Color,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isCompleted -> LogixGreenDim.copy(alpha = 0.55f)
        isUnlocked -> ElevatedCard
        else -> RecessedRail.copy(alpha = 0.65f)
    }
    val borderColor = when {
        isCompleted -> LogixGreen.copy(alpha = 0.65f)
        isUnlocked -> accent.copy(alpha = 0.65f)
        else -> BorderSlate.copy(alpha = 0.5f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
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
                Text(
                    text = node.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
