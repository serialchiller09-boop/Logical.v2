package com.logicalladder.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        NodeProgressEntity::class,
        ConceptMasteryEntity::class,
        UserStatsEntity::class,
        SavedProgramEntity::class,
        SandboxDraftEntity::class,
        ChallengeProgressEntity::class,
        ExamAttemptEntity::class
    ],
    version = LogicalDatabase.VERSION,
    exportSchema = true
)
abstract class LogicalDatabase : RoomDatabase() {
    abstract fun logicalDao(): LogicalDao

    companion object {
        /** Current Room schema version; keep exported JSON under app/schemas in lockstep. */
        const val VERSION = 4

        /** On-disk name under the app databases directory; keep backup XML in sync. */
        const val DATABASE_NAME = "logical_plc.db"

        @Volatile
        private var INSTANCE: LogicalDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_programs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `rungCount` INTEGER NOT NULL,
                        `tagCount` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sandbox_draft` (
                        `id` INTEGER NOT NULL,
                        `activeSavedProgramId` INTEGER,
                        `hasUnsavedChanges` INTEGER NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `challenge_progress` (
                        `challengeId` TEXT NOT NULL,
                        `isSolved` INTEGER NOT NULL,
                        `bestAttempts` INTEGER NOT NULL,
                        `solvedAtMillis` INTEGER,
                        PRIMARY KEY(`challengeId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_attempts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `examId` TEXT NOT NULL,
                        `examTitle` TEXT NOT NULL,
                        `scorePercent` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `totalCount` INTEGER NOT NULL,
                        `passed` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `timedOut` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /** Ordered upgrade path from the oldest shipped schema to [Database.version]. */
        val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        fun getInstance(context: Context): LogicalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LogicalDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
