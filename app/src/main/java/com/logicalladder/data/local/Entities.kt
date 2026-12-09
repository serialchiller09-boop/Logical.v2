package com.logicalladder.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "node_progress")
data class NodeProgressEntity(
    @PrimaryKey val nodeId: String,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val bestScorePercent: Int,
    val completedAtMillis: Long? = null
)

@Entity(tableName = "concept_mastery")
data class ConceptMasteryEntity(
    @PrimaryKey val conceptId: String,
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val nextReviewMillis: Long,
    val strengthPercent: Int,
    val lastReviewedMillis: Long
)

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val currentStreakDays: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val completedLessonsCount: Int = 0,
    val totalLabsSolved: Int = 0
)

@Entity(tableName = "saved_programs")
data class SavedProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val payloadJson: String,
    val rungCount: Int,
    val tagCount: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "sandbox_draft")
data class SandboxDraftEntity(
    @PrimaryKey val id: Int = 1,
    val activeSavedProgramId: Long? = null,
    val hasUnsavedChanges: Boolean = false,
    val payloadJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "challenge_progress")
data class ChallengeProgressEntity(
    @PrimaryKey val challengeId: String,
    val isSolved: Boolean,
    val bestAttempts: Int = 1,
    val solvedAtMillis: Long? = null
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val examId: String,
    val examTitle: String,
    val scorePercent: Int,
    val correctCount: Int,
    val totalCount: Int,
    val passed: Boolean,
    val durationSeconds: Int,
    val timedOut: Boolean,
    val completedAtMillis: Long
)
