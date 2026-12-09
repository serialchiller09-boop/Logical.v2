package com.logicalladder.data.repository

import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.local.ChallengeProgressEntity
import com.logicalladder.data.local.ConceptMasteryEntity
import com.logicalladder.data.local.ExamAttemptEntity
import com.logicalladder.data.local.LogicalDao
import com.logicalladder.data.local.NodeProgressEntity
import com.logicalladder.data.local.UserStatsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(private val dao: LogicalDao) {

    val nodeProgressMap: Flow<Map<String, NodeProgressEntity>> =
        dao.observeAllNodeProgress().map { list -> list.associateBy { it.nodeId } }

    val conceptMasteryList: Flow<List<ConceptMasteryEntity>> =
        dao.observeConceptMastery()

    val userStats: Flow<UserStatsEntity> =
        dao.observeUserStats().map { it ?: UserStatsEntity() }

    val challengeProgressMap: Flow<Map<String, ChallengeProgressEntity>> =
        dao.observeAllChallengeProgress().map { list -> list.associateBy { it.challengeId } }

    val examAttempts: Flow<List<ExamAttemptEntity>> =
        dao.observeExamAttempts()

    suspend fun ensureInitialized() {
        val firstNodeId = CurriculumCatalog.allNodes.firstOrNull()?.id ?: return
        val seedList = CurriculumCatalog.allNodes.map { node ->
            NodeProgressEntity(
                nodeId = node.id,
                isUnlocked = node.id == firstNodeId,
                isCompleted = false,
                bestScorePercent = 0
            )
        }
        dao.insertNodeProgressIfMissing(seedList)
        if (dao.getUserStats() == null) {
            dao.upsertUserStats(UserStatsEntity())
        }
    }

    suspend fun completeLesson(
        nodeId: String,
        scorePercent: Int,
        labsSolvedInLesson: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureInitialized()
        val node = CurriculumCatalog.findNode(nodeId) ?: return
        val existing = dao.getNodeProgress(nodeId)
        val wasAlreadyCompleted = existing?.isCompleted == true

        dao.upsertNodeProgress(
            NodeProgressEntity(
                nodeId = nodeId,
                isUnlocked = true,
                isCompleted = true,
                bestScorePercent = maxOf(existing?.bestScorePercent ?: 0, scorePercent),
                completedAtMillis = nowMillis
            )
        )

        // Unlock next sequential node
        CurriculumCatalog.findNextNode(nodeId)?.let { nextNode ->
            val nextExisting = dao.getNodeProgress(nextNode.id)
            dao.upsertNodeProgress(
                NodeProgressEntity(
                    nodeId = nextNode.id,
                    isUnlocked = true,
                    isCompleted = nextExisting?.isCompleted ?: false,
                    bestScorePercent = nextExisting?.bestScorePercent ?: 0,
                    completedAtMillis = nextExisting?.completedAtMillis
                )
            )
        }

        // Arm or reinforce Memory Shield concepts taught by this node
        node.conceptIds.forEach { conceptId ->
            val currentMastery = dao.getConceptMastery(conceptId)
            val updated = if (currentMastery == null) {
                Sm2Scheduler.createInitial(conceptId, nowMillis)
            } else {
                Sm2Scheduler.recordReview(
                    existing = currentMastery,
                    conceptId = conceptId,
                    wasCorrect = scorePercent >= 70,
                    nowMillis = nowMillis
                )
            }
            dao.upsertConceptMastery(updated)
        }

        // Update XP & daily streak
        val stats = dao.getUserStats() ?: UserStatsEntity()
        val todayEpoch = nowMillis / 86_400_000L
        val nextStreak = when {
            stats.lastActiveEpochDay == 0L -> 1
            stats.lastActiveEpochDay == todayEpoch -> stats.currentStreakDays.coerceAtLeast(1)
            stats.lastActiveEpochDay == todayEpoch - 1L -> stats.currentStreakDays + 1
            else -> 1
        }
        val xpBonus = if (wasAlreadyCompleted) node.xpReward / 3 else node.xpReward
        dao.upsertUserStats(
            stats.copy(
                totalXp = stats.totalXp + xpBonus,
                currentStreakDays = nextStreak,
                lastActiveEpochDay = todayEpoch,
                completedLessonsCount = if (wasAlreadyCompleted) stats.completedLessonsCount else stats.completedLessonsCount + 1,
                totalLabsSolved = stats.totalLabsSolved + labsSolvedInLesson
            )
        )
    }

    suspend fun recordMemoryShieldReview(
        conceptId: String,
        wasCorrect: Boolean,
        xpEarned: Int = 15,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureInitialized()
        val existing = dao.getConceptMastery(conceptId)
        val updated = Sm2Scheduler.recordReview(
            existing = existing,
            conceptId = conceptId,
            wasCorrect = wasCorrect,
            nowMillis = nowMillis
        )
        dao.upsertConceptMastery(updated)

        if (wasCorrect) {
            val stats = dao.getUserStats() ?: UserStatsEntity()
            val todayEpoch = nowMillis / 86_400_000L
            val nextStreak = when {
                stats.lastActiveEpochDay == 0L -> 1
                stats.lastActiveEpochDay == todayEpoch -> stats.currentStreakDays.coerceAtLeast(1)
                stats.lastActiveEpochDay == todayEpoch - 1L -> stats.currentStreakDays + 1
                else -> 1
            }
            dao.upsertUserStats(
                stats.copy(
                    totalXp = stats.totalXp + xpEarned,
                    currentStreakDays = nextStreak,
                    lastActiveEpochDay = todayEpoch
                )
            )
        }
    }

    /**
     * Marks related curriculum concepts due after exam or troubleshooting misses.
     * Applies a failed recall so Memory Shield prioritizes them without a new schema.
     */
    suspend fun flagConceptsForReview(
        conceptIds: Collection<String>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (conceptIds.isEmpty()) return
        ensureInitialized()
        conceptIds.distinct().forEach { conceptId ->
            if (CurriculumCatalog.findConcept(conceptId) == null) return@forEach
            val existing = dao.getConceptMastery(conceptId)
            val updated = Sm2Scheduler.recordReview(
                existing = existing,
                conceptId = conceptId,
                wasCorrect = false,
                nowMillis = nowMillis
            )
            dao.upsertConceptMastery(updated)
        }
    }

    suspend fun completeChallenge(
        challengeId: String,
        xpReward: Int,
        attempts: Int = 1,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureInitialized()
        val existing = dao.getChallengeProgress(challengeId)
        val wasAlreadySolved = existing?.isSolved == true
        val safeAttempts = attempts.coerceAtLeast(1)
        val bestAttempts = if (existing == null || existing.bestAttempts <= 0) {
            safeAttempts
        } else {
            minOf(existing.bestAttempts, safeAttempts)
        }

        dao.upsertChallengeProgress(
            ChallengeProgressEntity(
                challengeId = challengeId,
                isSolved = true,
                bestAttempts = bestAttempts,
                solvedAtMillis = existing?.solvedAtMillis ?: nowMillis
            )
        )

        val stats = dao.getUserStats() ?: UserStatsEntity()
        val todayEpoch = nowMillis / 86_400_000L
        val nextStreak = when {
            stats.lastActiveEpochDay == 0L -> 1
            stats.lastActiveEpochDay == todayEpoch -> stats.currentStreakDays.coerceAtLeast(1)
            stats.lastActiveEpochDay == todayEpoch - 1L -> stats.currentStreakDays + 1
            else -> 1
        }
        val xpBonus = if (wasAlreadySolved) (xpReward / 4).coerceAtLeast(10) else xpReward
        dao.upsertUserStats(
            stats.copy(
                totalXp = stats.totalXp + xpBonus,
                currentStreakDays = nextStreak,
                lastActiveEpochDay = todayEpoch,
                totalLabsSolved = stats.totalLabsSolved + 1
            )
        )
    }

    suspend fun awardSandboxRungXp(
        milestoneId: String,
        xpAmount: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (xpAmount <= 0) return false
        ensureInitialized()
        val existing = dao.getChallengeProgress(milestoneId)
        if (existing?.isSolved == true) return false

        dao.upsertChallengeProgress(
            ChallengeProgressEntity(
                challengeId = milestoneId,
                isSolved = true,
                bestAttempts = 1,
                solvedAtMillis = nowMillis
            )
        )

        val stats = dao.getUserStats() ?: UserStatsEntity()
        val todayEpoch = nowMillis / 86_400_000L
        val nextStreak = when {
            stats.lastActiveEpochDay == 0L -> 1
            stats.lastActiveEpochDay == todayEpoch -> stats.currentStreakDays.coerceAtLeast(1)
            stats.lastActiveEpochDay == todayEpoch - 1L -> stats.currentStreakDays + 1
            else -> 1
        }
        dao.upsertUserStats(
            stats.copy(
                totalXp = stats.totalXp + xpAmount,
                currentStreakDays = nextStreak,
                lastActiveEpochDay = todayEpoch
            )
        )
        return true
    }

    suspend fun recordExamAttempt(
        examId: String,
        examTitle: String,
        scorePercent: Int,
        correctCount: Int,
        totalCount: Int,
        passed: Boolean,
        durationSeconds: Int,
        timedOut: Boolean,
        xpReward: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureInitialized()
        val priorPasses = dao.getExamAttemptsForExam(examId).any { it.passed }
        dao.insertExamAttempt(
            ExamAttemptEntity(
                examId = examId,
                examTitle = examTitle,
                scorePercent = scorePercent,
                correctCount = correctCount,
                totalCount = totalCount,
                passed = passed,
                durationSeconds = durationSeconds,
                timedOut = timedOut,
                completedAtMillis = nowMillis
            )
        )
        if (passed && xpReward > 0) {
            val stats = dao.getUserStats() ?: UserStatsEntity()
            val todayEpoch = nowMillis / 86_400_000L
            val nextStreak = when {
                stats.lastActiveEpochDay == 0L -> 1
                stats.lastActiveEpochDay == todayEpoch -> stats.currentStreakDays.coerceAtLeast(1)
                stats.lastActiveEpochDay == todayEpoch - 1L -> stats.currentStreakDays + 1
                else -> 1
            }
            val bonus = if (priorPasses) (xpReward / 4).coerceAtLeast(25) else xpReward
            dao.upsertUserStats(
                stats.copy(
                    totalXp = stats.totalXp + bonus,
                    currentStreakDays = nextStreak,
                    lastActiveEpochDay = todayEpoch
                )
            )
        }
    }
}
