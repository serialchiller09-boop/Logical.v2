package com.example.plc

import com.example.ui.viewmodel.SandboxTagDef
import com.example.ui.viewmodel.SandboxTagKind

data class SandboxWorkspaceSnapshot(
    val programTitle: String,
    val tags: List<SandboxTagDef>,
    val rungs: List<LadderRung>,
    val analogValues: Map<String, Int>,
    val inputStates: Map<String, Boolean>,
    val forcedTags: Map<String, Boolean> = emptyMap(),
    val intValues: Map<String, Int> = emptyMap(),
    val subroutines: List<PlcRoutine> = emptyList(),
    val activeRoutineId: String = LadderProgram.MAIN_ROUTINE_ID,
    val processModel: ProcessPlantModel = ProcessPlantModel.NONE
)

/**
 * Controlled parser outcome so bad/damaged program data never surfaces as an uncaught crash.
 */
sealed class SandboxDecodeResult {
    data class Success(val snapshot: SandboxWorkspaceSnapshot) : SandboxDecodeResult()
    data class Failure(val reason: SandboxDecodeFailure) : SandboxDecodeResult()
}

enum class SandboxDecodeFailure(val userMessage: String) {
    EMPTY("Import failed: empty file"),
    TRUNCATED("Import failed: truncated JSON"),
    DAMAGED("Import failed: damaged JSON"),
    INVALID_STRUCTURE("Import failed: not a PLC circuit"),
    NO_CIRCUIT("Import failed: no usable tags or rungs")
}

/**
 * Pure-Kotlin JSON serializer/deserializer (v3) for Sandbox workspaces.
 * Backward compatible with v1/v2 flat `rungs` snapshots while adding multi-routine
 * subroutines, process plant model, and all advanced instruction nodes.
 */
object SandboxSerializer {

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
        val root = try {
            JsonReader(json).parseObject()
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

    private fun classifyParseFailure(error: Throwable): SandboxDecodeFailure {
        val message = error.message.orEmpty()
        val truncatedMarkers = listOf(
            "Unexpected end of JSON",
            "Unterminated string",
            "Unterminated escape",
            "Invalid unicode escape"
        )
        if (truncatedMarkers.any { message.contains(it, ignoreCase = true) }) {
            return SandboxDecodeFailure.TRUNCATED
        }
        if (message.contains("Expected '{'", ignoreCase = true)) {
            return SandboxDecodeFailure.INVALID_STRUCTURE
        }
        return SandboxDecodeFailure.DAMAGED
    }

    private fun StringBuilder.appendRung(rung: LadderRung) {
        append('{')
        appendKey("index"); append(rung.index); append(',')
        appendKey("comment"); appendJsonString(rung.comment); append(',')
        appendKey("inputs"); append('[')
        rung.inputs.forEachIndexed { idx, node ->
            if (idx > 0) append(',')
            appendNode(node)
        }
        append("],")
        appendKey("outputs"); append('[')
        rung.outputs.forEachIndexed { idx, out ->
            if (idx > 0) append(',')
            appendNode(out)
        }
        append(']')
        append('}')
    }

    private fun StringBuilder.appendNode(node: LadderNode) {
        append('{')
        when (node) {
            is XicNode -> {
                appendKey("type"); appendJsonString("XIC"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("label"); appendJsonString(node.label)
            }
            is XioNode -> {
                appendKey("type"); appendJsonString("XIO"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("label"); appendJsonString(node.label)
            }
            is GrtNode -> {
                appendKey("type"); appendJsonString("GRT"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("threshold"); append(node.threshold)
            }
            is LesNode -> {
                appendKey("type"); appendJsonString("LES"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("threshold"); append(node.threshold)
            }
            is EquNode -> {
                appendKey("type"); appendJsonString("EQU"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("compareValue"); append(node.compareValue)
            }
            is LimNode -> {
                appendKey("type"); appendJsonString("LIM"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("lowLimit"); append(node.lowLimit); append(',')
                appendKey("highLimit"); append(node.highLimit)
            }
            is OsrNode -> {
                appendKey("type"); appendJsonString("OSR"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("storageTag"); appendJsonString(node.storageTag); append(',')
                appendKey("outputBitTag"); appendJsonString(node.outputBitTag)
            }
            is OsfNode -> {
                appendKey("type"); appendJsonString("OSF"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("storageTag"); appendJsonString(node.storageTag); append(',')
                appendKey("outputBitTag"); appendJsonString(node.outputBitTag)
            }
            is OnsNode -> {
                appendKey("type"); appendJsonString("ONS"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag)
            }
            is ParallelBranchNode -> {
                appendKey("type"); appendJsonString("PARALLEL"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("branches"); append('[')
                node.branches.forEachIndexed { bIdx, branch ->
                    if (bIdx > 0) append(',')
                    append('[')
                    branch.forEachIndexed { nIdx, child ->
                        if (nIdx > 0) append(',')
                        appendNode(child)
                    }
                    append(']')
                }
                append(']')
            }
            is OteNode -> {
                appendKey("type"); appendJsonString("OTE"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag)
            }
            is OtlNode -> {
                appendKey("type"); appendJsonString("OTL"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag)
            }
            is OtuNode -> {
                appendKey("type"); appendJsonString("OTU"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag)
            }
            is TonNode -> {
                appendKey("type"); appendJsonString("TON"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("presetMs"); append(node.presetMs)
            }
            is TofNode -> {
                appendKey("type"); appendJsonString("TOF"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("presetMs"); append(node.presetMs)
            }
            is RtoNode -> {
                appendKey("type"); appendJsonString("RTO"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("presetMs"); append(node.presetMs)
            }
            is CtuNode -> {
                appendKey("type"); appendJsonString("CTU"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("presetCount"); append(node.presetCount)
            }
            is CtdNode -> {
                appendKey("type"); appendJsonString("CTD"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag); append(',')
                appendKey("presetCount"); append(node.presetCount)
            }
            is ResNode -> {
                appendKey("type"); appendJsonString("RES"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("tag"); appendJsonString(node.tag)
            }
            is MovNode -> {
                appendKey("type"); appendJsonString("MOV"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                if (node.sourceTag != null) {
                    appendKey("sourceTag"); appendJsonString(node.sourceTag); append(',')
                }
                appendKey("sourceLiteral"); append(node.sourceLiteral); append(',')
                appendKey("destTag"); appendJsonString(node.destTag)
            }
            is MathNode -> {
                appendKey("type"); appendJsonString("MATH"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("op"); appendJsonString(node.op.name); append(',')
                if (node.sourceATag != null) {
                    appendKey("sourceATag"); appendJsonString(node.sourceATag); append(',')
                }
                appendKey("sourceALiteral"); append(node.sourceALiteral); append(',')
                if (node.sourceBTag != null) {
                    appendKey("sourceBTag"); appendJsonString(node.sourceBTag); append(',')
                }
                appendKey("sourceBLiteral"); append(node.sourceBLiteral); append(',')
                appendKey("destTag"); appendJsonString(node.destTag)
            }
            is JsrNode -> {
                appendKey("type"); appendJsonString("JSR"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("targetRoutineId"); appendJsonString(node.targetRoutineId); append(',')
                appendKey("targetRoutineName"); appendJsonString(node.targetRoutineName)
            }
            is SbrNode -> {
                appendKey("type"); appendJsonString("SBR"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("routineName"); appendJsonString(node.routineName)
            }
            is LblNode -> {
                appendKey("type"); appendJsonString("LBL"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("labelName"); appendJsonString(node.labelName)
            }
            is JmpNode -> {
                appendKey("type"); appendJsonString("JMP"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("targetLabel"); appendJsonString(node.targetLabel)
            }
            is BslNode -> {
                appendKey("type"); appendJsonString("BSL"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("arrayTag"); appendJsonString(node.arrayTag); append(',')
                appendKey("bitTag"); appendJsonString(node.bitTag); append(',')
                appendKey("length"); append(node.length)
            }
            is SqoNode -> {
                appendKey("type"); appendJsonString("SQO"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("sequencerTag"); appendJsonString(node.sequencerTag); append(',')
                appendKey("destTag"); appendJsonString(node.destTag); append(',')
                appendKey("mask"); append(node.mask); append(',')
                appendKey("steps"); append('[')
                node.steps.forEachIndexed { idx, s ->
                    if (idx > 0) append(',')
                    append(s)
                }
                append(']')
            }
            is FflNode -> {
                appendKey("type"); appendJsonString("FFL"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("fifoTag"); appendJsonString(node.fifoTag); append(',')
                appendKey("sourceTag"); appendJsonString(node.sourceTag); append(',')
                appendKey("capacity"); append(node.capacity)
            }
            is FfuNode -> {
                appendKey("type"); appendJsonString("FFU"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("fifoTag"); appendJsonString(node.fifoTag); append(',')
                appendKey("destTag"); appendJsonString(node.destTag); append(',')
                appendKey("capacity"); append(node.capacity)
            }
            is PidNode -> {
                appendKey("type"); appendJsonString("PID"); append(',')
                appendKey("id"); appendJsonString(node.id); append(',')
                appendKey("loopTag"); appendJsonString(node.loopTag); append(',')
                appendKey("pvTag"); appendJsonString(node.pvTag); append(',')
                appendKey("spTag"); appendJsonString(node.spTag); append(',')
                appendKey("cvTag"); appendJsonString(node.cvTag); append(',')
                appendKey("kp"); append(node.kp); append(',')
                appendKey("ki"); append(node.ki); append(',')
                appendKey("kd"); append(node.kd)
            }
        }
        append('}')
    }

    private fun parseRung(obj: Map<*, *>, fallbackIndex: Int): LadderRung {
        val index = (obj["index"] as? Number)?.toInt() ?: fallbackIndex
        val comment = obj["comment"] as? String ?: ""
        val inputs = ((obj["inputs"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { item ->
            (item as? Map<*, *>)?.let(::parseNode)
        }
        val outputs = ((obj["outputs"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { item ->
            (item as? Map<*, *>)?.let(::parseNode) as? OutputInstruction
        }
        return LadderRung(
            index = index,
            comment = comment,
            inputs = inputs,
            outputs = outputs
        )
    }

    private fun parseNode(obj: Map<*, *>): LadderNode? {
        val type = obj["type"] as? String ?: return null
        val id = obj["id"] as? String ?: return null
        return when (type) {
            "XIC" -> {
                val tag = obj["tag"] as? String ?: return null
                val label = obj["label"] as? String ?: tag
                XicNode(id = id, tag = tag, label = label)
            }
            "XIO" -> {
                val tag = obj["tag"] as? String ?: return null
                val label = obj["label"] as? String ?: tag
                XioNode(id = id, tag = tag, label = label)
            }
            "GRT" -> {
                val tag = obj["tag"] as? String ?: return null
                val threshold = (obj["threshold"] as? Number)?.toInt() ?: 50
                GrtNode(id = id, tag = tag, threshold = threshold)
            }
            "LES" -> {
                val tag = obj["tag"] as? String ?: return null
                val threshold = (obj["threshold"] as? Number)?.toInt() ?: 50
                LesNode(id = id, tag = tag, threshold = threshold)
            }
            "EQU" -> {
                val tag = obj["tag"] as? String ?: return null
                val compareValue = (obj["compareValue"] as? Number)?.toInt() ?: 0
                EquNode(id = id, tag = tag, compareValue = compareValue)
            }
            "LIM" -> {
                val tag = obj["tag"] as? String ?: return null
                val lowLimit = (obj["lowLimit"] as? Number)?.toInt() ?: 0
                val highLimit = (obj["highLimit"] as? Number)?.toInt() ?: 50
                LimNode(id = id, tag = tag, lowLimit = lowLimit, highLimit = highLimit)
            }
            "OSR" -> {
                val storageTag = obj["storageTag"] as? String ?: return null
                val outputBitTag = obj["outputBitTag"] as? String ?: return null
                OsrNode(id = id, storageTag = storageTag, outputBitTag = outputBitTag)
            }
            "OSF" -> {
                val storageTag = obj["storageTag"] as? String ?: return null
                val outputBitTag = obj["outputBitTag"] as? String ?: return null
                OsfNode(id = id, storageTag = storageTag, outputBitTag = outputBitTag)
            }
            "ONS" -> {
                val tag = obj["tag"] as? String ?: return null
                OnsNode(id = id, tag = tag)
            }
            "PARALLEL" -> {
                val rawBranches = (obj["branches"] as? List<*>) ?: return null
                val branches = rawBranches.map { branchItem ->
                    val rawNodes = (branchItem as? List<*>) ?: emptyList<Any?>()
                    rawNodes.mapNotNull { child ->
                        (child as? Map<*, *>)?.let(::parseNode)
                    }
                }.filter { it.isNotEmpty() }
                ParallelBranchNode(id = id, branches = branches)
            }
            "OTE" -> OteNode(id = id, tag = obj["tag"] as? String ?: return null)
            "OTL" -> OtlNode(id = id, tag = obj["tag"] as? String ?: return null)
            "OTU" -> OtuNode(id = id, tag = obj["tag"] as? String ?: return null)
            "TON" -> TonNode(
                id = id,
                tag = obj["tag"] as? String ?: return null,
                presetMs = (obj["presetMs"] as? Number)?.toLong() ?: 1500L
            )
            "TOF" -> TofNode(
                id = id,
                tag = obj["tag"] as? String ?: return null,
                presetMs = (obj["presetMs"] as? Number)?.toLong() ?: 1500L
            )
            "RTO" -> RtoNode(
                id = id,
                tag = obj["tag"] as? String ?: return null,
                presetMs = (obj["presetMs"] as? Number)?.toLong() ?: 1500L
            )
            "CTU" -> CtuNode(
                id = id,
                tag = obj["tag"] as? String ?: return null,
                presetCount = (obj["presetCount"] as? Number)?.toInt() ?: 3
            )
            "CTD" -> CtdNode(
                id = id,
                tag = obj["tag"] as? String ?: return null,
                presetCount = (obj["presetCount"] as? Number)?.toInt() ?: 0
            )
            "RES" -> ResNode(id = id, tag = obj["tag"] as? String ?: return null)
            "MOV" -> {
                val destTag = obj["destTag"] as? String ?: return null
                val sourceTag = obj["sourceTag"] as? String
                val sourceLiteral = (obj["sourceLiteral"] as? Number)?.toInt() ?: 0
                MovNode(
                    id = id,
                    sourceTag = sourceTag,
                    sourceLiteral = sourceLiteral,
                    destTag = destTag
                )
            }
            "MATH" -> {
                val opName = obj["op"] as? String ?: "ADD"
                val op = MathOp.entries.firstOrNull { it.name == opName } ?: MathOp.ADD
                val destTag = obj["destTag"] as? String ?: return null
                val sourceATag = obj["sourceATag"] as? String
                val sourceALiteral = (obj["sourceALiteral"] as? Number)?.toInt() ?: 0
                val sourceBTag = obj["sourceBTag"] as? String
                val sourceBLiteral = (obj["sourceBLiteral"] as? Number)?.toInt() ?: 1
                MathNode(
                    id = id,
                    op = op,
                    sourceATag = sourceATag,
                    sourceALiteral = sourceALiteral,
                    sourceBTag = sourceBTag,
                    sourceBLiteral = sourceBLiteral,
                    destTag = destTag
                )
            }
            "JSR" -> {
                val targetRoutineId = obj["targetRoutineId"] as? String ?: return null
                val targetRoutineName = obj["targetRoutineName"] as? String ?: targetRoutineId
                JsrNode(id = id, targetRoutineId = targetRoutineId, targetRoutineName = targetRoutineName)
            }
            "SBR" -> {
                val routineName = obj["routineName"] as? String ?: "SBR"
                SbrNode(id = id, routineName = routineName)
            }
            "LBL" -> {
                val labelName = obj["labelName"] as? String ?: return null
                LblNode(id = id, labelName = labelName)
            }
            "JMP" -> {
                val targetLabel = obj["targetLabel"] as? String ?: return null
                JmpNode(id = id, targetLabel = targetLabel)
            }
            "BSL" -> {
                val arrayTag = obj["arrayTag"] as? String ?: return null
                val bitTag = obj["bitTag"] as? String ?: return null
                val length = (obj["length"] as? Number)?.toInt() ?: 8
                BslNode(id = id, arrayTag = arrayTag, bitTag = bitTag, length = length.coerceIn(1, 16))
            }
            "SQO" -> {
                val sequencerTag = obj["sequencerTag"] as? String ?: return null
                val destTag = obj["destTag"] as? String ?: return null
                val mask = (obj["mask"] as? Number)?.toInt() ?: 0xFF
                val steps = ((obj["steps"] as? List<*>) ?: emptyList<Any?>())
                    .mapNotNull { (it as? Number)?.toInt() }
                    .ifEmpty { listOf(1, 2, 4, 8) }
                SqoNode(id = id, sequencerTag = sequencerTag, destTag = destTag, mask = mask, steps = steps)
            }
            "FFL" -> {
                val fifoTag = obj["fifoTag"] as? String ?: return null
                val sourceTag = obj["sourceTag"] as? String ?: return null
                val capacity = (obj["capacity"] as? Number)?.toInt() ?: 8
                FflNode(id = id, fifoTag = fifoTag, sourceTag = sourceTag, capacity = capacity.coerceIn(1, 16))
            }
            "FFU" -> {
                val fifoTag = obj["fifoTag"] as? String ?: return null
                val destTag = obj["destTag"] as? String ?: return null
                val capacity = (obj["capacity"] as? Number)?.toInt() ?: 8
                FfuNode(id = id, fifoTag = fifoTag, destTag = destTag, capacity = capacity.coerceIn(1, 16))
            }
            "PID" -> {
                val loopTag = obj["loopTag"] as? String ?: return null
                val pvTag = obj["pvTag"] as? String ?: return null
                val spTag = obj["spTag"] as? String ?: return null
                val cvTag = obj["cvTag"] as? String ?: return null
                val kp = (obj["kp"] as? Number)?.toFloat() ?: 1.6f
                val ki = (obj["ki"] as? Number)?.toFloat() ?: 0.35f
                val kd = (obj["kd"] as? Number)?.toFloat() ?: 0.15f
                PidNode(id = id, loopTag = loopTag, pvTag = pvTag, spTag = spTag, cvTag = cvTag, kp = kp, ki = ki, kd = kd)
            }
            else -> null
        }
    }

    private fun StringBuilder.appendKey(key: String) {
        appendJsonString(key)
        append(':')
    }

    private fun StringBuilder.appendJsonString(value: String) {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> {
                    if (ch < ' ') {
                        append("\\u%04x".format(ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    private class JsonReader(private val input: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectLiteral("true")
                    true
                }
                'f' -> {
                    expectLiteral("false")
                    false
                }
                'n' -> {
                    expectLiteral("null")
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '$ch' at position $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) error("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                if (pos + 4 > input.length) error("Invalid unicode escape")
                                val code = input.substring(pos, pos + 4).toInt(16)
                                pos += 4
                                sb.append(code.toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isDouble = false
            if (pos < input.length && input[pos] == '.') {
                isDouble = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isDouble) token.toDouble() else token.toLong()
        }

        private fun expectLiteral(literal: String) {
            if (!input.startsWith(literal, pos)) {
                error("Expected '$literal' at position $pos")
            }
            pos += literal.length
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at position $pos")
            }
            pos++
        }

        private fun peek(): Char {
            if (pos >= input.length) error("Unexpected end of JSON")
            return input[pos]
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
