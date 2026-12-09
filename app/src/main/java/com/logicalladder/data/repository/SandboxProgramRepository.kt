package com.logicalladder.data.repository

import com.logicalladder.data.local.LogicalDao
import com.logicalladder.data.local.SandboxDraftEntity
import com.logicalladder.data.local.SavedProgramEntity
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.SandboxWorkspaceSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedProgramSummary(
    val id: Long,
    val name: String,
    val description: String,
    val rungCount: Int,
    val tagCount: Int,
    val updatedAtMillis: Long
)

data class LoadedSavedProgram(
    val summary: SavedProgramSummary,
    val workspace: SandboxWorkspaceSnapshot
)

data class LoadedSandboxDraft(
    val activeSavedProgramId: Long?,
    val hasUnsavedChanges: Boolean,
    val workspace: SandboxWorkspaceSnapshot
)

interface SandboxProgramRepository {
    val savedPrograms: Flow<List<SavedProgramSummary>>

    suspend fun saveNewProgram(
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): Long

    suspend fun updateProgram(
        id: Long,
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    )

    suspend fun loadProgram(id: Long): LoadedSavedProgram?

    suspend fun deleteProgram(id: Long)

    suspend fun saveDraft(
        workspace: SandboxWorkspaceSnapshot,
        activeSavedProgramId: Long?,
        hasUnsavedChanges: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    )

    suspend fun loadDraft(): LoadedSandboxDraft?
}

class RoomSandboxProgramRepository(
    private val dao: LogicalDao
) : SandboxProgramRepository {

    override val savedPrograms: Flow<List<SavedProgramSummary>> =
        dao.observeSavedPrograms().map { entities ->
            entities.map { entity ->
                SavedProgramSummary(
                    id = entity.id,
                    name = entity.name,
                    description = entity.description,
                    rungCount = entity.rungCount,
                    tagCount = entity.tagCount,
                    updatedAtMillis = entity.updatedAtMillis
                )
            }
        }

    override suspend fun saveNewProgram(
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long
    ): Long {
        val cleanName = name.trim().ifEmpty { "Saved Circuit" }
        val payload = SandboxSerializer.encode(workspace.copy(programTitle = cleanName))
        return dao.upsertSavedProgram(
            SavedProgramEntity(
                id = 0L,
                name = cleanName,
                description = description.trim(),
                payloadJson = payload,
                rungCount = workspace.rungs.size,
                tagCount = workspace.tags.size,
                updatedAtMillis = nowMillis
            )
        )
    }

    override suspend fun updateProgram(
        id: Long,
        name: String,
        description: String,
        workspace: SandboxWorkspaceSnapshot,
        nowMillis: Long
    ) {
        val cleanName = name.trim().ifEmpty { "Saved Circuit" }
        val payload = SandboxSerializer.encode(workspace.copy(programTitle = cleanName))
        dao.upsertSavedProgram(
            SavedProgramEntity(
                id = id,
                name = cleanName,
                description = description.trim(),
                payloadJson = payload,
                rungCount = workspace.rungs.size,
                tagCount = workspace.tags.size,
                updatedAtMillis = nowMillis
            )
        )
    }

    override suspend fun loadProgram(id: Long): LoadedSavedProgram? {
        val entity = dao.getSavedProgram(id) ?: return null
        val workspace = SandboxSerializer.decode(entity.payloadJson) ?: return null
        return LoadedSavedProgram(
            summary = SavedProgramSummary(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                rungCount = entity.rungCount,
                tagCount = entity.tagCount,
                updatedAtMillis = entity.updatedAtMillis
            ),
            workspace = workspace.copy(programTitle = entity.name)
        )
    }

    override suspend fun deleteProgram(id: Long) {
        dao.deleteSavedProgram(id)
    }

    override suspend fun saveDraft(
        workspace: SandboxWorkspaceSnapshot,
        activeSavedProgramId: Long?,
        hasUnsavedChanges: Boolean,
        nowMillis: Long
    ) {
        val payload = SandboxSerializer.encode(workspace)
        dao.upsertSandboxDraft(
            SandboxDraftEntity(
                id = 1,
                activeSavedProgramId = activeSavedProgramId,
                hasUnsavedChanges = hasUnsavedChanges,
                payloadJson = payload,
                updatedAtMillis = nowMillis
            )
        )
    }

    override suspend fun loadDraft(): LoadedSandboxDraft? {
        val draft = dao.getSandboxDraft() ?: return null
        val workspace = SandboxSerializer.decode(draft.payloadJson) ?: return null
        return LoadedSandboxDraft(
            activeSavedProgramId = draft.activeSavedProgramId,
            hasUnsavedChanges = draft.hasUnsavedChanges,
            workspace = workspace
        )
    }
}
