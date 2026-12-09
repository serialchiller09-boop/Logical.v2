package com.logicalladder

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.logicalladder.data.local.LogicalDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies Room migrations that introduced sandbox programs/drafts, challenges,
 * and exam attempts. Protects upgrade safety for existing learner progress.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LogicalDatabaseMigrationTest {

    @Test
    fun `migrations 1 through 4 preserve progress and create sandbox tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("logical_migration_test.db")
                .callback(
                    object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            createV1Schema(db)
                            seedV1Progress(db)
                        }

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int
                        ) = Unit
                    }
                )
                .build()
        )

        helper.writableDatabase.use { db ->
            assertTrue(tableExists(db, "node_progress"))
            assertFalse(tableExists(db, "saved_programs"))

            LogicalDatabase.MIGRATION_1_2.migrate(db)
            assertTrue(tableExists(db, "saved_programs"))
            assertTrue(tableExists(db, "sandbox_draft"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM node_progress"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM concept_mastery"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM user_stats"))
            assertEquals(100, queryInt(db, "SELECT bestScorePercent FROM node_progress WHERE nodeId = 'p1_n1'"))
            assertEquals(120, queryInt(db, "SELECT totalXp FROM user_stats WHERE id = 1"))
            assertEquals(2.5, queryDouble(db, "SELECT easeFactor FROM concept_mastery WHERE conceptId = 'xic_basics'"), 0.0001)

            // Saved-program round-trip after 1→2 migration
            db.execSQL(
                """
                INSERT INTO saved_programs
                (name, description, payloadJson, rungCount, tagCount, updatedAtMillis)
                VALUES ('Migrated Circuit', 'from v1 user', '{"version":1,"programTitle":"Migrated Circuit","tags":[],"rungs":[],"analogValues":{},"inputStates":{}}', 0, 0, 123)
                """.trimIndent()
            )
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM saved_programs"))

            LogicalDatabase.MIGRATION_2_3.migrate(db)
            assertTrue(tableExists(db, "challenge_progress"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM saved_programs"))
            assertEquals(120, queryInt(db, "SELECT totalXp FROM user_stats WHERE id = 1"))

            LogicalDatabase.MIGRATION_3_4.migrate(db)
            assertTrue(tableExists(db, "exam_attempts"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM saved_programs"))
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM node_progress"))
            assertEquals(100, queryInt(db, "SELECT bestScorePercent FROM node_progress WHERE nodeId = 'p1_n1'"))
            assertEquals(120, queryInt(db, "SELECT totalXp FROM user_stats WHERE id = 1"))
            assertEquals(
                "Migrated Circuit",
                queryString(db, "SELECT name FROM saved_programs WHERE id = 1")
            )

            db.execSQL(
                """
                INSERT INTO exam_attempts
                (examId, examTitle, scorePercent, correctCount, totalCount, passed, durationSeconds, timedOut, completedAtMillis)
                VALUES ('exam_core', 'Core Cert', 80, 8, 10, 1, 600, 0, 456)
                """.trimIndent()
            )
            assertEquals(1, queryCount(db, "SELECT COUNT(*) FROM exam_attempts"))
            assertEquals(80, queryInt(db, "SELECT scorePercent FROM exam_attempts WHERE examId = 'exam_core'"))
        }
    }

    private fun createV1Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `node_progress` (
                `nodeId` TEXT NOT NULL,
                `isUnlocked` INTEGER NOT NULL,
                `isCompleted` INTEGER NOT NULL,
                `bestScorePercent` INTEGER NOT NULL,
                `completedAtMillis` INTEGER,
                PRIMARY KEY(`nodeId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `concept_mastery` (
                `conceptId` TEXT NOT NULL,
                `easeFactor` REAL NOT NULL,
                `intervalDays` INTEGER NOT NULL,
                `repetitions` INTEGER NOT NULL,
                `nextReviewMillis` INTEGER NOT NULL,
                `strengthPercent` INTEGER NOT NULL,
                `lastReviewedMillis` INTEGER NOT NULL,
                PRIMARY KEY(`conceptId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `user_stats` (
                `id` INTEGER NOT NULL,
                `totalXp` INTEGER NOT NULL,
                `currentStreakDays` INTEGER NOT NULL,
                `lastActiveEpochDay` INTEGER NOT NULL,
                `completedLessonsCount` INTEGER NOT NULL,
                `totalLabsSolved` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }

    private fun seedV1Progress(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO node_progress
            (nodeId, isUnlocked, isCompleted, bestScorePercent, completedAtMillis)
            VALUES ('p1_n1', 1, 1, 100, 1000)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO concept_mastery
            (conceptId, easeFactor, intervalDays, repetitions, nextReviewMillis, strengthPercent, lastReviewedMillis)
            VALUES ('xic_basics', 2.5, 1, 1, 2000, 40, 1500)
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO user_stats
            (id, totalXp, currentStreakDays, lastActiveEpochDay, completedLessonsCount, totalLabsSolved)
            VALUES (1, 120, 3, 20000, 4, 2)
            """.trimIndent()
        )
    }

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
        db.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(table)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun queryCount(db: SupportSQLiteDatabase, sql: String): Int {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getInt(0)
        }
    }

    private fun queryInt(db: SupportSQLiteDatabase, sql: String): Int {
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            return cursor.getInt(0)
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
}
