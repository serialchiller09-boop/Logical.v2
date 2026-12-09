package com.logicalladder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.logicalladder.data.local.LogicalDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Locks Auto Backup / device-transfer XML to the Room progress database so
 * upgrades and restores keep pathway, mastery, sandbox, challenge, and exam rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRulesTest {

    @Test
    fun `backup_rules includes the Room database and WAL companions`() {
        val includes = parseIncludes(R.xml.backup_rules, rootTag = "full-backup-content")
        assertDatabaseIncludes(includes)
    }

    @Test
    fun `data_extraction_rules includes Room DB for cloud backup and device transfer`() {
        val cloud = parseIncludes(
            R.xml.data_extraction_rules,
            rootTag = "data-extraction-rules",
            sectionTag = "cloud-backup"
        )
        val transfer = parseIncludes(
            R.xml.data_extraction_rules,
            rootTag = "data-extraction-rules",
            sectionTag = "device-transfer"
        )
        assertDatabaseIncludes(cloud)
        assertDatabaseIncludes(transfer)
    }

    @Test
    fun `manifest allows backup and both rule XML resources resolve`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertTrue(info.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP != 0)

        // Resource ids must resolve; content is asserted by the include-path tests above.
        context.resources.getXml(R.xml.backup_rules).close()
        context.resources.getXml(R.xml.data_extraction_rules).close()
    }

    @Test
    fun `backup paths stay in sync with LogicalDatabase DATABASE_NAME`() {
        val name = LogicalDatabase.DATABASE_NAME
        assertEquals("logical_plc.db", name)
        val includes = parseIncludes(R.xml.backup_rules, rootTag = "full-backup-content")
        assertTrue(includes.any { it.domain == "database" && it.path == name })
    }

    private fun assertDatabaseIncludes(includes: List<IncludeRule>) {
        val dbPaths = includes.filter { it.domain == "database" }.map { it.path }.toSet()
        assertTrue(
            "Expected ${LogicalDatabase.DATABASE_NAME} in $dbPaths",
            dbPaths.contains(LogicalDatabase.DATABASE_NAME)
        )
        assertTrue(dbPaths.contains("${LogicalDatabase.DATABASE_NAME}-wal"))
        assertTrue(dbPaths.contains("${LogicalDatabase.DATABASE_NAME}-shm"))
    }

    private data class IncludeRule(val domain: String, val path: String)

    private fun parseIncludes(
        xmlRes: Int,
        rootTag: String,
        sectionTag: String? = null
    ): List<IncludeRule> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser = context.resources.getXml(xmlRes)
        val rules = mutableListOf<IncludeRule>()
        var inRoot = false
        var inSection = sectionTag == null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    rootTag -> inRoot = true
                    sectionTag -> if (inRoot) inSection = true
                    "include" -> if (inRoot && inSection) {
                        rules += IncludeRule(
                            domain = parser.getAttributeValue(null, "domain").orEmpty(),
                            path = parser.getAttributeValue(null, "path").orEmpty()
                        )
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    sectionTag -> inSection = false
                    rootTag -> inRoot = false
                }
            }
            event = parser.next()
        }
        return rules
    }
}
