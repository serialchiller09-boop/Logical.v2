package com.example.data.local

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
        ChallengeProgressEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LogicalDatabase : RoomDatabase() {
    abstract fun logicalDao(): LogicalDao

    companion object {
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

        fun getInstance(context: Context): LogicalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LogicalDatabase::class.java,
                    "logical_plc.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
