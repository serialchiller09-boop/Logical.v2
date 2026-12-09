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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicalladder.data.curriculum.CurriculumCatalog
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
import com.logicalladder.ui.viewmodel.MainUiState
import com.logicalladder.ui.viewmodel.MemoryDrillCopy
import com.logicalladder.ui.viewmodel.MemorySessionState

@Composable
fun MemoryShieldScreen(
    uiState: MainUiState,
    onStartSession: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onCloseSession: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenPathway: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val session = uiState.memorySession

    if (session.isActive) {
        MemoryReviewSessionView(
            session = session,
            onSelectOption = onSelectOption,
            onSubmitAnswer = onSubmitAnswer,
            onNextQuestion = onNextQuestion,
            onCloseSession = onCloseSession,
            onOpenLesson = onOpenLesson,
            onOpenPathway = onOpenPathway,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                Text(
                    text = MemoryDrillCopy.SCREEN_TITLE,
                    style = MaterialTheme.typography.titleLarge,
                    color = OffWhiteText
                )
                Text(
                    text = MemoryDrillCopy.introSubtitle(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_drill_intro_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (uiState.dueConceptsCount > 0) PanelAmberDim else LogixGreenDim,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Shield Status",
                                tint = if (uiState.dueConceptsCount > 0) PanelAmber else LogixGreen,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = MemoryDrillCopy.introStatusTitle(
                                armedCount = uiState.armedConcepts.size,
                                shieldPercent = uiState.overallShieldPercent
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = OffWhiteText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("memory_drill_intro_title")
                        )
                        MemoryDrillCopy.introStrengthLine(
                            armedCount = uiState.armedConcepts.size,
                            shieldPercent = uiState.overallShieldPercent
                        )?.let { strengthLine ->
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = strengthLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.dueConceptsCount > 0) PanelAmber else LogixGreen,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("memory_drill_intro_strength")
                            )
                        }
                        MemoryDrillCopy.introBody(
                            dueCount = uiState.dueConceptsCount,
                            armedCount = uiState.armedConcepts.size
                        )?.takeIf { it.isNotBlank() }?.let { body ->
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("memory_drill_intro_body")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onStartSession,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LogixGreen,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("start_memory_drill_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = MemoryDrillCopy.START_REVIEW_CTA,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        if (uiState.armedConcepts.isNotEmpty()) {
            item {
                Text(
                    text = MemoryDrillCopy.skillsSectionHeading(uiState.armedConcepts.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = IndustrialCyan,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .testTag("memory_skills_section_heading")
                )
            }

            items(uiState.armedConcepts, key = { it.reference.id }) { item ->
                val reviewStatus = MemoryDrillCopy.skillReviewStatus(item.dueReason)
                val statusLabel = MemoryDrillCopy.skillStatusLabel(reviewStatus)
                val statusColor = when (reviewStatus) {
                    MemoryDrillCopy.SkillReviewStatus.STRONG -> LogixGreen
                    MemoryDrillCopy.SkillReviewStatus.DUE -> PanelAmber
                    MemoryDrillCopy.SkillReviewStatus.NEEDS_PRACTICE -> FaultRed
                }
                val statusChipBg = when (reviewStatus) {
                    MemoryDrillCopy.SkillReviewStatus.STRONG -> LogixGreenDim
                    MemoryDrillCopy.SkillReviewStatus.DUE -> PanelAmberDim
                    MemoryDrillCopy.SkillReviewStatus.NEEDS_PRACTICE -> FaultRedDim
                }
                val statusDetail = MemoryDrillCopy.skillStatusDetail(
                    reason = item.dueReason,
                    mastery = item.mastery,
                    nowMillis = System.currentTimeMillis()
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(
                        1.dp,
                        if (item.isDue) PanelAmber.copy(alpha = 0.55f) else BorderSlate
                    ),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .testTag("memory_concept_${item.reference.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = MemoryDrillCopy.skillLabel(
                                    item.reference.mnemonic,
                                    item.reference.fullName
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = OffWhiteText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("memory_skill_name_${item.reference.id}")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = statusChipBg
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("memory_skill_status_${item.reference.id}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = MemoryDrillCopy.skillDescription(item.reference.summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted,
                            modifier = Modifier.testTag("memory_skill_description_${item.reference.id}")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = statusDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isDue) PanelAmber else SteelMuted,
                            modifier = Modifier.testTag("memory_due_reason_${item.reference.id}")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MemoryDrillCopy.skillStrengthLine(item.effectiveStrength),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.testTag("memory_skill_strength_${item.reference.id}")
                        )
                        if (item.isDue && item.relatedLessonId != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Open related lesson",
                                style = MaterialTheme.typography.labelMedium,
                                color = IndustrialCyan,
                                modifier = Modifier
                                    .clickable { onOpenLesson(item.relatedLessonId) }
                                    .padding(vertical = 2.dp)
                                    .testTag("memory_open_lesson_${item.reference.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryReviewSessionView(
    session: MemorySessionState,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onCloseSession: () -> Unit,
    onOpenLesson: (String) -> Unit = {},
    onOpenPathway: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (session.isCompleted) {
        MemoryReviewCompletionView(
            session = session,
            onCloseSession = onCloseSession,
            onOpenLesson = onOpenLesson,
            onOpenPathway = onOpenPathway,
            modifier = modifier
        )
        return
    }

    val question = session.questions.getOrNull(session.currentIndex) ?: return
    val concept = CurriculumCatalog.findConcept(question.conceptId)
    val progressLabel = MemoryDrillCopy.questionProgressLabel(
        currentIndex = session.currentIndex,
        total = session.questions.size
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = IndustrialCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("memory_question_progress")
                )
                IconButton(
                    onClick = onCloseSession,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Review", tint = SteelMuted)
                }
            }

            LinearProgressIndicator(
                progress = {
                    (session.currentIndex + 1).toFloat() / session.questions.size.coerceAtLeast(1)
                },
                color = IndustrialCyan,
                trackColor = RecessedRail,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .semantics {
                        contentDescription = progressLabel
                    }
            )

            if (concept != null) {
                Text(
                    text = MemoryDrillCopy.skillLabel(concept.mnemonic, concept.fullName),
                    style = MaterialTheme.typography.titleSmall,
                    color = OffWhiteText,
                    modifier = Modifier.testTag("memory_question_skill")
                )
            }

            Text(
                text = MemoryDrillCopy.PROMPT_HINT,
                style = MaterialTheme.typography.labelMedium,
                color = SteelMuted,
                modifier = Modifier.testTag("memory_question_prompt")
            )

            Text(
                text = question.question,
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )

            question.ladderSnippet?.let { snippet ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.labelLarge,
                        color = LogixGreen,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { idx, opt ->
                    val isSelected = session.selectedOption == idx
                    val isCorrect = idx == question.correctIndex
                    val bg = when {
                        session.isSubmitted && isCorrect -> LogixGreenDim
                        session.isSubmitted && isSelected && !isCorrect -> FaultRedDim
                        isSelected -> IndustrialCyanDim
                        else -> ElevatedCard
                    }
                    val border = when {
                        session.isSubmitted && isCorrect -> LogixGreen
                        session.isSubmitted && isSelected && !isCorrect -> FaultRed
                        isSelected -> IndustrialCyan
                        else -> BorderSlate
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !session.isSubmitted) { onSelectOption(idx) }
                            .testTag("memory_option_$idx")
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = OffWhiteText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = session.isSubmitted) {
                val wasCorrect = session.lastWasCorrect
                    ?: (session.selectedOption == question.correctIndex)
                val headingColor = if (wasCorrect) LogixGreen else FaultRed
                val correctText = question.options.getOrNull(question.correctIndex).orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (wasCorrect) LogixGreenDim else FaultRedDim,
                    border = BorderStroke(1.dp, headingColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_answer_feedback")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = MemoryDrillCopy.feedbackHeading(wasCorrect),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = headingColor,
                            modifier = Modifier.testTag("memory_feedback_heading")
                        )
                        Text(
                            text = MemoryDrillCopy.correctAnswerLine(correctText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            modifier = Modifier.testTag("memory_feedback_correct_answer")
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            modifier = Modifier.testTag("memory_feedback_explanation")
                        )
                        session.lastSchedulingLine?.let { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelMedium,
                                color = SteelMuted,
                                modifier = Modifier.testTag("memory_feedback_scheduling")
                            )
                        }
                    }
                }
            }

            if (!session.isSubmitted) {
                Button(
                    onClick = onSubmitAnswer,
                    enabled = session.selectedOption != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndustrialCyan,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("memory_submit_button")
                ) {
                    Text(MemoryDrillCopy.CHECK_ANSWER_CTA, style = MaterialTheme.typography.titleMedium)
                }
            } else {
                val isLast = session.currentIndex + 1 >= session.questions.size
                Button(
                    onClick = onNextQuestion,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogixGreen,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("memory_next_button")
                ) {
                    Text(
                        text = if (isLast) MemoryDrillCopy.FINISH_CTA else MemoryDrillCopy.NEXT_QUESTION_CTA,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryReviewCompletionView(
    session: MemorySessionState,
    onCloseSession: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenPathway: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = MemoryDrillCopy.buildCompletionSummary(
        answers = session.answerResults,
        resolveSkill = MemoryDrillCopy::completionSkillFromCatalog
    )
    val next = summary.recommendedNextStep

    // Top-aligned + scroll so large text / short phones do not clip the score or CTAs.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Session Complete",
                tint = LogixGreen,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = summary.title,
                style = MaterialTheme.typography.headlineMedium,
                color = OffWhiteText,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("memory_completion_title")
            )
            Text(
                text = summary.scoreLine,
                style = MaterialTheme.typography.titleMedium,
                color = IndustrialCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("memory_completion_score")
            )
            Text(
                text = summary.practicedLine,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("memory_completion_practiced")
            )
            Text(
                text = summary.revisitLine,
                style = MaterialTheme.typography.bodyMedium,
                color = if (summary.revisitSkills.isEmpty()) LogixGreen else PanelAmber,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("memory_completion_revisit")
            )
            Text(
                text = next.detail,
                style = MaterialTheme.typography.labelMedium,
                color = SteelMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("memory_completion_next_detail")
            )

            Spacer(modifier = Modifier.height(8.dp))

            val primaryClosesToDrills =
                next.kind == MemoryDrillCopy.CompletionNextStepKind.BACK_TO_DRILLS
            Button(
                onClick = {
                    when (next.kind) {
                        MemoryDrillCopy.CompletionNextStepKind.OPEN_LESSON -> {
                            val lessonId = next.lessonId
                            onCloseSession()
                            if (lessonId != null) onOpenLesson(lessonId)
                        }
                        MemoryDrillCopy.CompletionNextStepKind.RETURN_TO_PATHWAY -> {
                            onCloseSession()
                            onOpenPathway()
                        }
                        MemoryDrillCopy.CompletionNextStepKind.BACK_TO_DRILLS -> onCloseSession()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LogixGreen,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .then(
                        if (primaryClosesToDrills) {
                            Modifier.testTag("memory_finish_button")
                        } else {
                            Modifier.testTag("memory_completion_primary")
                        }
                    )
            ) {
                Text(next.label, style = MaterialTheme.typography.titleMedium)
            }

            if (!primaryClosesToDrills) {
                Button(
                    onClick = onCloseSession,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedCard,
                        contentColor = OffWhiteText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("memory_finish_button")
                ) {
                    Text(
                        MemoryDrillCopy.BACK_TO_DRILLS_CTA,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
