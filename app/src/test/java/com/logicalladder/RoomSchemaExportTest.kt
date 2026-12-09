package com.logicalladder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.logicalladder.data.local.LogicalDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Guards the exported Room schemas used by [LogicalDatabaseUpgradeTest].
 * Every version from the oldest (1) through the current annotation must ship
 * as a debug/androidTest asset so MigrationTestHelper can validate upgrades.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomSchemaExportTest {

    @Test
    fun `exported schemas cover oldest through current database version`() {
        val current = LogicalDatabase.VERSION
        assertEquals(4, current)

        val context = ApplicationProvider.getApplicationContext<Context>()
        for (version in 1..current) {
            val path = "com.logicalladder.data.local.LogicalDatabase/$version.json"
            context.assets.open(path).bufferedReader().use { reader ->
                val json = JSONObject(reader.readText())
                assertEquals(version, json.getJSONObject("database").getInt("version"))
                assertTrue(
                    json.getJSONObject("database").getJSONArray("entities").length() > 0
                )
            }
        }
    }

    @Test
    fun `version 1 schema is the learner-progress core without later tables`() {
        val entities = entityNames(1)
        assertTrue(entities.containsAll(listOf("node_progress", "concept_mastery", "user_stats")))
        assertTrue("saved_programs" !in entities)
        assertTrue("sandbox_draft" !in entities)
        assertTrue("challenge_progress" !in entities)
        assertTrue("exam_attempts" !in entities)
    }

    @Test
    fun `version 4 schema includes every progress table`() {
        val entities = entityNames(4)
        assertEquals(
            setOf(
                "node_progress",
                "concept_mastery",
                "user_stats",
                "saved_programs",
                "sandbox_draft",
                "challenge_progress",
                "exam_attempts"
            ),
            entities
        )
    }

    private fun entityNames(version: Int): Set<String> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val path = "com.logicalladder.data.local.LogicalDatabase/$version.json"
        return context.assets.open(path).bufferedReader().use { reader ->
            val entities = JSONObject(reader.readText())
                .getJSONObject("database")
                .getJSONArray("entities")
            buildSet {
                for (i in 0 until entities.length()) {
                    add(entities.getJSONObject(i).getString("tableName"))
                }
            }
        }
    }
}
