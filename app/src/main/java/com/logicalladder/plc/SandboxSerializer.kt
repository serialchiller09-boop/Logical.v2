package com.logicalladder.plc

import com.logicalladder.ui.viewmodel.SandboxTagDef
import com.logicalladder.ui.viewmodel.SandboxTagKind

/**
 * Pure-Kotlin JSON serializer/deserializer (v3) for Sandbox workspaces.
 * Backward compatible with v1/v2 flat `rungs` snapshots while adding multi-routine
 * subroutines, process plant model, and all advanced instruction nodes.
 *
 * Encoding/decoding helpers live in SandboxSerializerCodec; JSON lexer in SandboxJsonReader.
 */
object SandboxSerializer {
    const val MAX_IMPORT_CHARS = 256 * 1024

    fun encode(snapshot: SandboxWorkspaceSnapshot): String = buildString {
        append('{')
        appendKey("version"); append(3); append(',')
        appendKey("programTitle"); appendJsonString(snapshot.programTitle); append(',')
        appendKey("activeRoutineId"); appendJsonString(snapshot.activeRoutineId); append(',')
        appendKey("processModel"); appendJsonString(snapshot.processModel.name); append(',')

        appendKey("tags"); append('[')
        snapshot.tags.forEachIndexed { idx, tag ->
            if (idx > 0) append(',')
            append('{')
            appendKey("name"); appendJsonString(tag.name); append(',')
            appendKey("kind"); appendJsonString(tag.kind.name)
            append('}')
        }
        append("],")

        appendKey("rungs"); append('[')
        snapshot.rungs.forEachIndexed { idx, rung ->
            if (idx > 0) append(',')
            appendRung(rung)
        }
        append("],")

        if (snapshot.subroutines.isNotEmpty()) {
            appendKey("subroutines"); append('[')
            snapshot.subroutines.forEachIndexed { idx, routine ->
                if (idx > 0) append(',')
                append('{')
                appendKey("id"); appendJsonString(routine.id); append(',')
                appendKey("name"); appendJsonString(routine.name); append(',')
                appendKey("kind"); appendJsonString(routine.kind.name); append(',')
                appendKey("rungs"); append('[')
                routine.rungs.forEachIndexed { rIdx, r ->
                    if (rIdx > 0) append(',')
                    appendRung(r)
                }
                append(']')
                append('}')
            }
            append("],")
        }

        appendKey("analogValues"); append('{')
        snapshot.analogValues.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            appendKey(k); append(v)
        }
        append("},")

        appendKey("inputStates"); append('{')
        snapshot.inputStates.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            appendKey(k); append(v)
        }
        append('}')

        if (snapshot.forcedTags.isNotEmpty()) {
            append(',')
            appendKey("forcedTags"); append('{')
            snapshot.forcedTags.entries.forEachIndexed { idx, (k, v) ->
                if (idx > 0) append(',')
                appendKey(k); append(v)
            }
            append('}')
        }

        if (snapshot.intValues.isNotEmpty()) {
            append(',')
            appendKey("intValues"); append('{')
            snapshot.intValues.entries.forEachIndexed { idx, (k, v) ->
                if (idx > 0) append(',')
                appendKey(k); append(v)
            }
            append('}')
        }
        append('}')
    }

    fun decode(json: String): SandboxWorkspaceSnapshot? =
        (tryDecode(json) as? SandboxDecodeResult.Success)?.snapshot

    /**
     * Parse sandbox JSON into a controlled success/failure result.
     * Never throws for malformed caller input.
     */
    fun tryDecode(json: String): SandboxDecodeResult {
        if (json.isBlank()) {
            return SandboxDecodeResult.Failure(SandboxDecodeFailure.EMPTY)
        }
        if (json.length > MAX_IMPORT_CHARS) {
            return SandboxDecodeResult.Failure(SandboxDecodeFailure.TOO_LARGE)
        }
        val root = try {
            SandboxJsonReader(json).parseObject()
        } catch (t: Throwable) {
            return SandboxDecodeResult.Failure(classifyParseFailure(t))
        }

        return try {
            val title = root["programTitle"] as? String ?: "Custom I/O Sandbox"
            val activeRoutineId = root["activeRoutineId"] as? String ?: LadderProgram.MAIN_ROUTINE_ID
            val processModelName = root["processModel"] as? String ?: ProcessPlantModel.NONE.name
            val processModel = ProcessPlantModel.entries.firstOrNull { it.name == processModelName }
                ?: ProcessPlantModel.NONE

            val rawTags = (root["tags"] as? List<*>) ?: emptyList<Any?>()
            val tags = rawTags.mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val name = obj["name"] as? String ?: return@mapNotNull null
                val kindName = obj["kind"] as? String ?: return@mapNotNull null
                val kind = SandboxTagKind.entries.firstOrNull { it.name == kindName }
                    ?: return@mapNotNull null
                SandboxTagDef(name = name, kind = kind)
            }

            val rawRungs = (root["rungs"] as? List<*>) ?: emptyList<Any?>()
            val rungs = rawRungs.mapIndexedNotNull { idx, item ->
                val obj = item as? Map<*, *> ?: return@mapIndexedNotNull null
                parseRung(obj, fallbackIndex = idx)
            }

            val rawSubs = (root["subroutines"] as? List<*>) ?: emptyList<Any?>()
            val subroutines = rawSubs.mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: return@mapNotNull null
                val name = obj["name"] as? String ?: id
                val kindStr = obj["kind"] as? String ?: RoutineKind.SUBROUTINE.name
                val kind = RoutineKind.entries.firstOrNull { it.name == kindStr } ?: RoutineKind.SUBROUTINE
                val subRungsRaw = (obj["rungs"] as? List<*>) ?: emptyList<Any?>()
                val subRungs = subRungsRaw.mapIndexedNotNull { rIdx, rItem ->
                    (rItem as? Map<*, *>)?.let { parseRung(it, fallbackIndex = rIdx) }
                }
                PlcRoutine(id = id, name = name, kind = kind, rungs = subRungs)
            }

            val analogObj = (root["analogValues"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
            val analogValues = buildMap {
                analogObj.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val num = (v as? Number)?.toInt() ?: return@forEach
                    put(key, num.coerceIn(0, 100))
                }
            }

            val inputObj = (root["inputStates"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
            val inputStates = buildMap {
                inputObj.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val state = v as? Boolean ?: return@forEach
                    put(key, state)
                }
            }

            val forcedObj = (root["forcedTags"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
            val forcedTags = buildMap {
                forcedObj.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val state = v as? Boolean ?: return@forEach
                    put(key, state)
                }
            }

            val intObj = (root["intValues"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
            val intValues = buildMap {
                intObj.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val num = (v as? Number)?.toInt() ?: return@forEach
                    put(key, num)
                }
            }

            // JSON parsed, but nothing here looks like a sandbox circuit payload.
            val looksLikeCircuit =
                root.containsKey("tags") ||
                    root.containsKey("rungs") ||
                    root.containsKey("programTitle") ||
                    root.containsKey("version")
            if (!looksLikeCircuit) {
                return SandboxDecodeResult.Failure(SandboxDecodeFailure.INVALID_STRUCTURE)
            }

            SandboxDecodeResult.Success(
                SandboxWorkspaceSnapshot(
                    programTitle = title,
                    tags = tags,
                    rungs = rungs,
                    analogValues = analogValues,
                    inputStates = inputStates,
                    forcedTags = forcedTags,
                    intValues = intValues,
                    subroutines = subroutines,
                    activeRoutineId = activeRoutineId,
                    processModel = processModel
                )
            )
        } catch (t: Throwable) {
            SandboxDecodeResult.Failure(classifyParseFailure(t))
        }
    }

    /**
     * Import gate used by the sandbox UI: reject empty / instruction-less payloads that would
     * otherwise synthesize a starter rung and overwrite the open workspace.
     */
    fun evaluateImport(json: String): SandboxDecodeResult {
        return when (val decoded = tryDecode(json)) {
            is SandboxDecodeResult.Failure -> decoded
            is SandboxDecodeResult.Success -> {
                val snapshot = decoded.snapshot
                val hasCircuit =
                    snapshot.tags.isNotEmpty() &&
                        snapshot.rungs.any { it.inputs.isNotEmpty() || it.outputs.isNotEmpty() }
                if (hasCircuit) {
                    decoded
                } else {
                    SandboxDecodeResult.Failure(SandboxDecodeFailure.NO_CIRCUIT)
                }
            }
        }
    }

}
