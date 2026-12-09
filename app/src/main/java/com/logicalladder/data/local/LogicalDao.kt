package com.logicalladder.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LogicalDao {

    @Query("SELECT * FROM node_progress")
    fun observeAllNodeProgress(): Flow<List<NodeProgressEntity>>

    @Query("SELECT * FROM node_progress WHERE nodeId = :nodeId LIMIT 1")
    suspend fun getNodeProgress(nodeId: String): NodeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNodeProgress(progress: NodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNodeProgressIfMissing(items: List<NodeProgressEntity>)

    @Query("SELECT * FROM concept_mastery ORDER BY nextReviewMillis ASC")
    fun observeConceptMastery(): Flow<List<ConceptMasteryEntity>>

    @Query("SELECT * FROM concept_mastery WHERE conceptId = :conceptId LIMIT 1")
    suspend fun getConceptMastery(conceptId: String): ConceptMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConceptMastery(mastery: ConceptMasteryEntity)

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    fun observeUserStats(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    suspend fun getUserStats(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserStats(stats: UserStatsEntity)

    @Query("SELECT * FROM saved_programs ORDER BY updatedAtMillis DESC")
    fun observeSavedPrograms(): Flow<List<SavedProgramEntity>>

    @Query("SELECT * FROM saved_programs WHERE id = :id LIMIT 1")
    suspend fun getSavedProgram(id: Long): SavedProgramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedProgram(program: SavedProgramEntity): Long

    @Query("DELETE FROM saved_programs WHERE id = :id")
    suspend fun deleteSavedProgram(id: Long)

    @Query("SELECT * FROM sandbox_draft WHERE id = 1 LIMIT 1")
    suspend fun getSandboxDraft(): SandboxDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSandboxDraft(draft: SandboxDraftEntity)

    @Query("SELECT * FROM challenge_progress")
    fun observeAllChallengeProgress(): Flow<List<ChallengeProgressEntity>>

    @Query("SELECT * FROM challenge_progress WHERE challengeId = :challengeId LIMIT 1")
    suspend fun getChallengeProgress(challengeId: String): ChallengeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallengeProgress(progress: ChallengeProgressEntity)

    @Query("SELECT * FROM exam_attempts ORDER BY completedAtMillis DESC")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE examId = :examId ORDER BY completedAtMillis DESC")
    suspend fun getExamAttemptsForExam(examId: String): List<ExamAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity): Long
}
