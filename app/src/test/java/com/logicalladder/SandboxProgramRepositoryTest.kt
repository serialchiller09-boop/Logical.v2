package com.logicalladder

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.logicalladder.data.local.LogicalDatabase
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * JVM Room coverage for the highest-risk sandbox persistence path:
 * save → load → update → export JSON → import payload → draft autosave.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SandboxProgramRepositoryTest {

    private lateinit var database: LogicalDatabase
    private lateinit var repository: RoomSandboxProgramRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LogicalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomSandboxProgramRepository(database.logicalDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `room save load update delete preserves workspace payload and metadata`() = runTest {
        val workspace = sampleWorkspace(title = "Conveyor Soft-Start")

        val id = repository.saveNewProgram(
            name = "  Conveyor Soft-Start  ",
            description = " Seal-in + pot trip ",
            workspace = workspace,
            nowMillis = 1_700_000_000_000L
        )
        assertTrue(id > 0L)

        val loaded = repository.loadProgram(id)
        assertNotNull(loaded)
        assertEquals("Conveyor Soft-Start", loaded!!.summary.name)
        assertEquals("Seal-in + pot trip", loaded.summary.description)
        assertEquals(2, loaded.summary.rungCount)
        assertEquals(workspace.tags.size, loaded.summary.tagCount)
        assertEquals("Conveyor Soft-Start", loaded.workspace.programTitle)
        assertEquals(workspace.rungs, loaded.workspace.rungs)
        assertEquals(workspace.tags, loaded.workspace.tags)
        assertEquals(workspace.analogValues, loaded.workspace.analogValues)
        assertEquals(workspace.inputStates, loaded.workspace.inputStates)
        assertEquals(workspace.forcedTags, loaded.workspace.forcedTags)
        assertEquals(workspace.intValues, loaded.workspace.intValues)
        assertEquals(workspace.subroutines, loaded.workspace.subroutines)
        assertEquals(ProcessPlantModel.TANK_FILL, loaded.workspace.processModel)

        val listed = repository.savedPrograms.first()
        assertEquals(1, listed.size)
        assertEquals(id, listed.first().id)

        val revised = workspace.copy(
            programTitle = "Conveyor Soft-Start Rev B",
            analogValues = mapOf("AO_Pot_1" to 42),
            forcedTags = mapOf("Start_PB" to true)
        )
        repository.updateProgram(
            id = id,
            name = "Conveyor Soft-Start Rev B",
            description = "Updated trip point",
            workspace = revised,
            nowMillis = 1_700_000_100_000L
        )

        val updated = repository.loadProgram(id)
        assertEquals("Conveyor Soft-Start Rev B", updated?.summary?.name)
        assertEquals("Updated trip point", updated?.summary?.description)
        assertEquals(42, updated?.workspace?.analogValues?.get("AO_Pot_1"))
        assertEquals(mapOf("Start_PB" to true), updated?.workspace?.forcedTags)
        assertEquals(1_700_000_100_000L, updated?.summary?.updatedAtMillis)

        repository.deleteProgram(id)
        assertNull(repository.loadProgram(id))
        assertTrue(repository.savedPrograms.first().isEmpty())
    }

    @Test
    fun `room draft autosave round-trips active program id and dirty flag`() = runTest {
        val workspace = sampleWorkspace(title = "Draft Circuit")
        val savedId = repository.saveNewProgram(
            name = "Draft Circuit",
            description = "",
            workspace = workspace,
            nowMillis = 10L
        )

        repository.saveDraft(
            workspace = workspace.copy(analogValues = mapOf("AO_Pot_1" to 88)),
            activeSavedProgramId = savedId,
            hasUnsavedChanges = true,
            nowMillis = 20L
        )

        val draft = repository.loadDraft()
        assertNotNull(draft)
        assertEquals(savedId, draft!!.activeSavedProgramId)
        assertTrue(draft.hasUnsavedChanges)
        assertEquals(88, draft.workspace.analogValues["AO_Pot_1"])
        assertEquals(workspace.rungs, draft.workspace.rungs)
    }

    @Test
    fun `export then import payload through room library keeps advanced nodes intact`() = runTest {
        val workspace = sampleWorkspace(title = "Export Import Plant")
        val sourceId = repository.saveNewProgram(
            name = "Export Import Plant",
            description = "Source slot",
            workspace = workspace,
            nowMillis = 30L
        )
        val source = repository.loadProgram(sourceId)
        assertNotNull(source)

        val exportedJson = SandboxSerializer.encode(source!!.workspace)
        val decoded = SandboxSerializer.decode(exportedJson)
        assertNotNull(decoded)
        assertEquals(workspace.rungs, decoded!!.rungs)
        assertEquals(workspace.subroutines, decoded.subroutines)
        assertTrue(decoded.rungs[1].outputs.any { it is MathNode })

        val importedId = repository.saveNewProgram(
            name = decoded.programTitle,
            description = "Imported JSON circuit",
            workspace = decoded,
            nowMillis = 40L
        )
        val imported = repository.loadProgram(importedId)
        assertNotNull(imported)
        assertEquals(2, repository.savedPrograms.first().size)
        assertEquals(decoded.rungs, imported!!.workspace.rungs)
        assertEquals(decoded.subroutines, imported.workspace.subroutines)
        assertEquals(ProcessPlantModel.TANK_FILL, imported.workspace.processModel)
        assertEquals(mapOf("Batch_Count" to 7), imported.workspace.intValues)
    }

    @Test
    fun `corrupt saved payload returns null instead of crashing`() = runTest {
        val dao = database.logicalDao()
        val id = dao.upsertSavedProgram(
            com.logicalladder.data.local.SavedProgramEntity(
                id = 0L,
                name = "Broken",
                description = "bad json",
                payloadJson = "{not-valid-json",
                rungCount = 0,
                tagCount = 0,
                updatedAtMillis = 1L
            )
        )
        assertNull(repository.loadProgram(id))
    }

    @Test
    fun `corrupt draft and corrupt sibling leave a valid saved program readable`() = runTest {
        val workspace = sampleWorkspace(title = "Still Here")
        val id = repository.saveNewProgram(
            name = "Still Here",
            description = "good row",
            workspace = workspace,
            nowMillis = 60L
        )
        val dao = database.logicalDao()
        dao.upsertSandboxDraft(
            com.logicalladder.data.local.SandboxDraftEntity(
                id = 1,
                activeSavedProgramId = id,
                hasUnsavedChanges = true,
                payloadJson = "{truncated",
                updatedAtMillis = 61L
            )
        )
        val corruptId = dao.upsertSavedProgram(
            com.logicalladder.data.local.SavedProgramEntity(
                id = 0L,
                name = "Broken sibling",
                description = "bad json",
                payloadJson = "{not-valid-json",
                rungCount = 1,
                tagCount = 1,
                updatedAtMillis = 62L
            )
        )

        assertNull(repository.loadDraft())
        assertNull(repository.loadProgram(corruptId))
        val loaded = repository.loadProgram(id)
        assertNotNull(loaded)
        assertEquals(workspace.rungs, loaded!!.workspace.rungs)
        assertEquals(workspace.tags, loaded.workspace.tags)
        assertEquals(2, repository.savedPrograms.first().size)

        val reopened = RoomSandboxProgramRepository(database.logicalDao())
        assertEquals(workspace.rungs, reopened.loadProgram(id)?.workspace?.rungs)
        assertNull(reopened.loadDraft())
    }

    @Test
    fun `blank program name falls back to Saved Circuit`() = runTest {
        val id = repository.saveNewProgram(
            name = "   ",
            description = "",
            workspace = sampleWorkspace(title = "Untitled"),
            nowMillis = 50L
        )
        val loaded = repository.loadProgram(id)
        assertEquals("Saved Circuit", loaded?.summary?.name)
        assertEquals("Saved Circuit", loaded?.workspace?.programTitle)
    }

    private fun sampleWorkspace(title: String): SandboxWorkspaceSnapshot {
        return SandboxWorkspaceSnapshot(
            programTitle = title,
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
                    comment = "Seal-in",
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
                    outputs = listOf(
                        OteNode("o1", "Motor_Seal"),
                        OteNode("o2", "LED_G1")
                    )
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
            forcedTags = emptyMap(),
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
}
