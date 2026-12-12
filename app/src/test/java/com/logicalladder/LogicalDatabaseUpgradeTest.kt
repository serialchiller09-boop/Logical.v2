package com.logicalladder

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.logicalladder.data.local.LogicalDatabase
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.data.repository.RoomSandboxProgramRepository
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import com.logicalladder.plc.XicNode
import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Proves each Room upgrade path keeps learner progress and sandbox programs.
 * Schemas live in app/schemas and are loaded from test assets by [MigrationTestHelper].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LogicalDatabaseUpgradeTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LogicalDatabase::class.java
    )

    @Test
    fun `each migration step keeps prior rows and matches the exported schema`() = runTest {
        val name = "upgrade-stepwise.db"
        val savedJson = SandboxSerializer.encode(sampleWorkspace())
        val draftJson = SandboxSerializer.encode(draftWorkspace())

        helper.createDatabase(name, 1).use { db ->
            seedProgress(db)
        }

        helper.runMigrationsAndValidate(name, 2, true, LogicalDatabase.MIGRATION_1_2).use { db ->
            assertProgressRows(db)
            assertFalse(tableExists(db, "challenge_progress"))
            assertFalse(tableExists(db, "exam_attempts"))
            insertSavedProgram(db, savedJson, draftJson)
        }

        helper.runMigrationsAndValidate(name, 3, true, LogicalDatabase.MIGRATION_2_3).use { db ->
            assertProgressRows(db)
            assertEquals(savedJson, queryString(db, "SELECT payloadJson FROM saved_programs WHERE id = 1"))
            assertEquals(draftJson, queryString(db, "SELECT payloadJson FROM sandbox_draft WHERE id = 1"))
            assertEquals(1, queryInt(db, "SELECT hasUnsavedChanges FROM sandbox_draft WHERE id = 1"))
            insertChallenge(db)
        }

        helper.runMigrationsAndValidate(name, 4, true, LogicalDatabase.MIGRATION_3_4).use { db ->
            assertProgressRows(db)
            assertEquals(savedJson, queryString(db, "SELECT payloadJson FROM saved_programs WHERE id = 1"))
            assertEquals(draftJson, queryString(db, "SELECT payloadJson FROM sandbox_draft WHERE id = 1"))
            assertChallengeRow(db)
            insertExam(db)
        }

        withUpgradedDatabase(name) { database ->
            assertLearnerRowsViaRoom(database)
            assertSavedProgramViaRoom(database, sampleWorkspace(), draftAnalog = 99)
            val exam = database.logicalDao().getExamAttemptsForExam(EXAM_ID).single()
            assertEquals("Core Cert", exam.examTitle)
            assertEquals(80, exam.scorePercent)
            assertEquals(true, exam.passed)
            assertEquals(false, exam.timedOut)
            assertEquals(456L, exam.completedAtMillis)
        }
    }

    @Test
    fun `version 1 progress survives a single upgrade to version 4`() = runTest {
        val name = "upgrade-one-shot.db"
        helper.createDatabase(name, 1).use { db ->
            seedProgress(db)
        }
        helper.runMigrationsAndValidate(
            name,
            4,
            true,
            *LogicalDatabase.ALL_MIGRATIONS
        ).close()

        withUpgradedDatabase(name) { database ->
            assertLearnerRowsViaRoom(database)
            val repository = ProgressRepository(database.logicalDao(), database)
            repository.ensureInitialized()
            val kept = database.logicalDao().getNodeProgress(NODE_DONE)
            assertEquals(true, kept?.isCompleted)
            assertEquals(100, kept?.bestScorePercent)
            assertEquals(COMPLETED_AT, kept?.completedAtMillis)
            assertEquals(XP, database.logicalDao().getUserStats()?.totalXp)
            assertEquals(
                EASE,
                database.logicalDao().getConceptMastery(CONCEPT_ID)?.easeFactor ?: 0.0,
                0.0001
            )
        }
    }

    @Test
    fun `production migration list covers every step from version 1 to current`() {
        val current = LogicalDatabase.VERSION
        val migrations = LogicalDatabase.ALL_MIGRATIONS
        assertEquals(current - 1, migrations.size)
        assertEquals(1, migrations.first().startVersion)
        assertEquals(current, migrations.last().endVersion)
        for (i in 0 until migrations.lastIndex) {
            assertEquals(migrations[i].endVersion, migrations[i + 1].startVersion)
        }
    }

    @Test
    fun `saved program and draft created on version 2 survive upgrade to version 4`() = runTest {
        val name = "upgrade-from-v2.db"
        val workspace = sampleWorkspace()
        helper.createDatabase(name, 2).use { db ->
            seedProgress(db)
            insertSavedProgram(
                db,
                SandboxSerializer.encode(workspace),
                SandboxSerializer.encode(draftWorkspace())
            )
        }
        helper.runMigrationsAndValidate(
            name,
            4,
            true,
            LogicalDatabase.MIGRATION_2_3,
            LogicalDatabase.MIGRATION_3_4
        ).close()

        withUpgradedDatabase(name) { database ->
            assertLearnerRowsViaRoom(database)
            assertSavedProgramViaRoom(database, workspace, draftAnalog = 99)
            assertTrue(database.logicalDao().getExamAttemptsForExam(EXAM_ID).isEmpty())
        }
    }

    @Test
    fun `challenge progress created on version 3 survives upgrade to version 4`() = runTest {
        val name = "upgrade-from-v3.db"
        val workspace = sampleWorkspace()
        helper.createDatabase(name, 3).use { db ->
            seedProgress(db)
            insertSavedProgram(
                db,
                SandboxSerializer.encode(workspace),
                SandboxSerializer.encode(draftWorkspace())
            )
            insertChallenge(db)
        }
        helper.runMigrationsAndValidate(name, 4, true, LogicalDatabase.MIGRATION_3_4).close()

        withUpgradedDatabase(name) { database ->
            assertLearnerRowsViaRoom(database)
            assertSavedProgramViaRoom(database, workspace, draftAnalog = 99)
            val challenge = database.logicalDao().getChallengeProgress(CHALLENGE_ID)
            assertEquals(true, challenge?.isSolved)
            assertEquals(2, challenge?.bestAttempts)
            assertEquals(SOLVED_AT, challenge?.solvedAtMillis)
        }
    }

    private fun targetContext(): Context =
        InstrumentationRegistry.getInstrumentation().targetContext

    private fun openUpgradedDatabase(name: String): LogicalDatabase {
        return Room.databaseBuilder(targetContext(), LogicalDatabase::class.java, name)
            .addMigrations(*LogicalDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
    }

    private suspend fun withUpgradedDatabase(
        name: String,
        block: suspend (LogicalDatabase) -> Unit
    ) {
        val database = openUpgradedDatabase(name)
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun seedProgress(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO node_progress
            (nodeId, isUnlocked, isCompleted, bestScorePercent, completedAtMillis)
            VALUES ('$NODE_DONE', 1, 1, 100, $COMPLETED_AT)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO node_progress
            (nodeId, isUnlocked, isCompleted, bestScorePercent, completedAtMillis)
            VALUES ('$NODE_PARTIAL', 1, 0, 40, NULL)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO concept_mastery
            (conceptId, easeFactor, intervalDays, repetitions, nextReviewMillis, strengthPercent, lastReviewedMillis)
            VALUES ('$CONCEPT_ID', $EASE, 6, 3, $NEXT_REVIEW, 80, $LAST_REVIEWED)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO user_stats
            (id, totalXp, currentStreakDays, lastActiveEpochDay, completedLessonsCount, totalLabsSolved)
            VALUES (1, $XP, 4, $EPOCH_DAY, 7, 3)
            """.trimIndent()
        )
    }

    private fun insertSavedProgram(
        db: SupportSQLiteDatabase,
        savedJson: String,
        draftJson: String
    ) {
        db.execSQL(
            """
            INSERT INTO saved_programs
            (name, description, payloadJson, rungCount, tagCount, updatedAtMillis)
            VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(PROGRAM_NAME, "Seal-in + pot trip", savedJson, 2, 6, UPDATED_AT)
        )
        db.execSQL(
            """
            INSERT INTO sandbox_draft
            (id, activeSavedProgramId, hasUnsavedChanges, payloadJson, updatedAtMillis)
            VALUES (?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(1, 1L, 1, draftJson, UPDATED_AT + 100L)
        )
    }

    private fun insertChallenge(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO challenge_progress
            (challengeId, isSolved, bestAttempts, solvedAtMillis)
            VALUES ('$CHALLENGE_ID', 1, 2, $SOLVED_AT)
            """.trimIndent()
        )
    }

    private fun insertExam(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO exam_attempts
            (examId, examTitle, scorePercent, correctCount, totalCount, passed, durationSeconds, timedOut, completedAtMillis)
            VALUES ('$EXAM_ID', 'Core Cert', 80, 8, 10, 1, 600, 0, 456)
            """.trimIndent()
        )
    }

    private fun assertProgressRows(db: SupportSQLiteDatabase) {
        assertEquals(2, queryInt(db, "SELECT COUNT(*) FROM node_progress"))
        assertEquals(100, queryInt(db, "SELECT bestScorePercent FROM node_progress WHERE nodeId = '$NODE_DONE'"))
        assertEquals(1, queryInt(db, "SELECT isCompleted FROM node_progress WHERE nodeId = '$NODE_DONE'"))
        assertEquals(COMPLETED_AT, queryLong(db, "SELECT completedAtMillis FROM node_progress WHERE nodeId = '$NODE_DONE'"))
        assertEquals(40, queryInt(db, "SELECT bestScorePercent FROM node_progress WHERE nodeId = '$NODE_PARTIAL'"))
        assertEquals(0, queryInt(db, "SELECT isCompleted FROM node_progress WHERE nodeId = '$NODE_PARTIAL'"))
        db.query("SELECT completedAtMillis FROM node_progress WHERE nodeId = ?", arrayOf(NODE_PARTIAL)).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
        }
        assertEquals(EASE, queryDouble(db, "SELECT easeFactor FROM concept_mastery WHERE conceptId = '$CONCEPT_ID'"), 0.0001)
        assertEquals(6, queryInt(db, "SELECT intervalDays FROM concept_mastery WHERE conceptId = '$CONCEPT_ID'"))
        assertEquals(80, queryInt(db, "SELECT strengthPercent FROM concept_mastery WHERE conceptId = '$CONCEPT_ID'"))
        assertEquals(XP, queryInt(db, "SELECT totalXp FROM user_stats WHERE id = 1"))
        assertEquals(4, queryInt(db, "SELECT currentStreakDays FROM user_stats WHERE id = 1"))
        assertEquals(7, queryInt(db, "SELECT completedLessonsCount FROM user_stats WHERE id = 1"))
        assertEquals(3, queryInt(db, "SELECT totalLabsSolved FROM user_stats WHERE id = 1"))
    }

    private fun assertChallengeRow(db: SupportSQLiteDatabase) {
        assertEquals(1, queryInt(db, "SELECT isSolved FROM challenge_progress WHERE challengeId = '$CHALLENGE_ID'"))
        assertEquals(2, queryInt(db, "SELECT bestAttempts FROM challenge_progress WHERE challengeId = '$CHALLENGE_ID'"))
        assertEquals(SOLVED_AT, queryLong(db, "SELECT solvedAtMillis FROM challenge_progress WHERE challengeId = '$CHALLENGE_ID'"))
    }

    private suspend fun assertLearnerRowsViaRoom(database: LogicalDatabase) {
        val dao = database.logicalDao()
        val done = dao.getNodeProgress(NODE_DONE)
        assertEquals(true, done?.isUnlocked)
        assertEquals(true, done?.isCompleted)
        assertEquals(100, done?.bestScorePercent)
        assertEquals(COMPLETED_AT, done?.completedAtMillis)

        val partial = dao.getNodeProgress(NODE_PARTIAL)
        assertEquals(true, partial?.isUnlocked)
        assertEquals(false, partial?.isCompleted)
        assertEquals(40, partial?.bestScorePercent)
        assertNull(partial?.completedAtMillis)

        val mastery = dao.getConceptMastery(CONCEPT_ID)
        assertEquals(EASE, mastery?.easeFactor ?: 0.0, 0.0001)
        assertEquals(6, mastery?.intervalDays)
        assertEquals(3, mastery?.repetitions)
        assertEquals(NEXT_REVIEW, mastery?.nextReviewMillis)
        assertEquals(80, mastery?.strengthPercent)
        assertEquals(LAST_REVIEWED, mastery?.lastReviewedMillis)

        val stats = dao.getUserStats()
        assertEquals(XP, stats?.totalXp)
        assertEquals(4, stats?.currentStreakDays)
        assertEquals(EPOCH_DAY, stats?.lastActiveEpochDay)
        assertEquals(7, stats?.completedLessonsCount)
        assertEquals(3, stats?.totalLabsSolved)

        val challenge = dao.getChallengeProgress(CHALLENGE_ID)
        if (challenge != null) {
            assertEquals(true, challenge.isSolved)
            assertEquals(2, challenge.bestAttempts)
            assertEquals(SOLVED_AT, challenge.solvedAtMillis)
        }
    }

    private suspend fun assertSavedProgramViaRoom(
        database: LogicalDatabase,
        workspace: SandboxWorkspaceSnapshot,
        draftAnalog: Int
    ) {
        val repository = RoomSandboxProgramRepository(database.logicalDao())
        val loaded = repository.loadProgram(1L)
        assertNotNull(loaded)
        assertEquals(PROGRAM_NAME, loaded!!.summary.name)
        assertEquals("Seal-in + pot trip", loaded.summary.description)
        assertEquals(2, loaded.summary.rungCount)
        assertEquals(6, loaded.summary.tagCount)
        assertEquals(UPDATED_AT, loaded.summary.updatedAtMillis)
        assertEquals(workspace.rungs, loaded.workspace.rungs)
        assertEquals(workspace.tags, loaded.workspace.tags)
        assertEquals(workspace.analogValues, loaded.workspace.analogValues)
        assertEquals(workspace.inputStates, loaded.workspace.inputStates)
        assertEquals(workspace.forcedTags, loaded.workspace.forcedTags)
        assertEquals(workspace.intValues, loaded.workspace.intValues)
        assertEquals(workspace.subroutines, loaded.workspace.subroutines)
        assertEquals(ProcessPlantModel.TANK_FILL, loaded.workspace.processModel)

        val draft = repository.loadDraft()
        assertNotNull(draft)
        assertEquals(1L, draft!!.activeSavedProgramId)
        assertTrue(draft.hasUnsavedChanges)
        assertEquals(draftAnalog, draft.workspace.analogValues["AO_Pot_1"])
        assertEquals(workspace.rungs, draft.workspace.rungs)
    }

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
        db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(table)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun queryInt(db: SupportSQLiteDatabase, sql: String): Int {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getInt(0)
        }
    }

    private fun queryLong(db: SupportSQLiteDatabase, sql: String): Long {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getLong(0)
        }
    }

    private fun queryDouble(db: SupportSQLiteDatabase, sql: String): Double {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getDouble(0)
        }
    }

    private fun queryString(db: SupportSQLiteDatabase, sql: String): String {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getString(0)
        }
    }

    private fun sampleWorkspace(): SandboxWorkspaceSnapshot {
        return SandboxWorkspaceSnapshot(
            programTitle = PROGRAM_NAME,
            tags = listOf(
                SandboxTagDef("Start_PB", SandboxTagKind.INPUT_NO),
                SandboxTagDef("Stop_NC", SandboxTagKind.INPUT_NC),
                SandboxTagDef("Motor_Seal", SandboxTagKind.COIL_BOOL),
                SandboxTagDef("LED_G1", SandboxTagKind.LED_GREEN),
                SandboxTagDef("AO_Pot_1", SandboxTagKind.ANALOG_POT),
                SandboxTagDef("Batch_Count", SandboxTagKind.INT_REG)
            ),
            rungs = listOf(
                LadderRung(
                    index = 0,
                    comment = "Seal-in \"A\"",
                    inputs = listOf(
                        XicNode("n1", "Stop_NC"),
                        ParallelBranchNode(
                            id = "br1",
                            branches = listOf(
                                listOf(XicNode("n2", "Start_PB")),
                                listOf(XicNode("n3", "Motor_Seal"))
                            )
                        ),
                        GrtNode("n4", "AO_Pot_1", 55)
                    ),
                    outputs = listOf(OteNode("o1", "Motor_Seal"), OteNode("o2", "LED_G1"))
                ),
                LadderRung(
                    index = 1,
                    comment = "Math tally",
                    inputs = listOf(XicNode("n5", "Motor_Seal")),
                    outputs = listOf(
                        MathNode(
                            id = "o3",
                            op = MathOp.ADD,
                            sourceATag = "Batch_Count",
                            sourceALiteral = 0,
                            sourceBTag = null,
                            sourceBLiteral = 1,
                            destTag = "Batch_Count"
                        )
                    )
                )
            ),
            analogValues = mapOf("AO_Pot_1" to 61),
            inputStates = mapOf("Start_PB" to false, "Stop_NC" to true),
            forcedTags = mapOf("Start_PB" to false),
            intValues = mapOf("Batch_Count" to 7),
            subroutines = listOf(
                PlcRoutine(
                    id = "SubA",
                    name = "SubA",
                    kind = RoutineKind.SUBROUTINE,
                    rungs = listOf(
                        LadderRung(
                            index = 0,
                            comment = "Sub latch",
                            inputs = listOf(XicNode("s1", "Start_PB")),
                            outputs = listOf(OteNode("s2", "LED_G1"))
                        )
                    )
                )
            ),
            activeRoutineId = "main",
            processModel = ProcessPlantModel.TANK_FILL
        )
    }

    private fun draftWorkspace(): SandboxWorkspaceSnapshot =
        sampleWorkspace().copy(analogValues = mapOf("AO_Pot_1" to 99))

    private companion object {
        const val NODE_DONE = "lesson_seal_in"
        const val NODE_PARTIAL = "lesson_branch"
        const val CONCEPT_ID = "xic_seal"
        const val CHALLENGE_ID = "ts_seal_in"
        const val EXAM_ID = "exam_core"
        const val PROGRAM_NAME = "Pump Station"
        const val COMPLETED_AT = 1_700_000_000_000L
        const val NEXT_REVIEW = 1_700_000_864_000L
        const val LAST_REVIEWED = 1_699_999_000_000L
        const val EPOCH_DAY = 20_000L
        const val SOLVED_AT = 8_800L
        const val UPDATED_AT = 1_700_000_100_000L
        const val XP = 450
        const val EASE = 2.6
    }
}
