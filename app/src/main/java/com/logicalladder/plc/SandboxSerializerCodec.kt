package com.logicalladder.plc

internal fun classifyParseFailure(error: Throwable): SandboxDecodeFailure {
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
    if (message.contains("maximum nesting depth", ignoreCase = true)) {
        return SandboxDecodeFailure.TOO_LARGE
    }
    if (message.contains("Expected '{'", ignoreCase = true)) {
        return SandboxDecodeFailure.INVALID_STRUCTURE
    }
    return SandboxDecodeFailure.DAMAGED
}

internal fun StringBuilder.appendRung(rung: LadderRung) {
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

internal fun StringBuilder.appendNode(node: LadderNode) {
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

internal fun parseRung(obj: Map<*, *>, fallbackIndex: Int): LadderRung {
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

internal fun parseNode(obj: Map<*, *>): LadderNode? {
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

internal fun StringBuilder.appendKey(key: String) {
    appendJsonString(key)
    append(':')
}

internal fun StringBuilder.appendJsonString(value: String) {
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
