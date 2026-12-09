package com.logicalladder.plc

enum class TagAccessKind(val label: String) {
    READ("Read"),
    WRITE("Write"),
    EDGE_STORAGE("Edge Bit")
}

data class TagCrossReferenceEntry(
    val tag: String,
    val baseTag: String,
    val routineId: String,
    val routineName: String,
    val rungIndex: Int,
    val nodeId: String,
    val instructionMnemonic: String,
    val accessKind: TagAccessKind,
    val isSubroutine: Boolean
)

/**
 * Cross-reference indexer across MainRoutine and all Subroutines.
 * Supports jumping directly to the exact routine + rung where any tag or member bit is used.
 */
object PlcCrossReferenceIndex {

    fun buildEntries(program: LadderProgram): List<TagCrossReferenceEntry> {
        val entries = mutableListOf<TagCrossReferenceEntry>()

        fun addEntry(
            tag: String,
            routine: PlcRoutine,
            rungIndex: Int,
            nodeId: String,
            mnemonic: String,
            accessKind: TagAccessKind
        ) {
            if (tag.isBlank()) return
            val base = tag.substringBefore('.')
            entries += TagCrossReferenceEntry(
                tag = tag,
                baseTag = base,
                routineId = routine.id,
                routineName = routine.name,
                rungIndex = rungIndex,
                nodeId = nodeId,
                instructionMnemonic = mnemonic,
                accessKind = accessKind,
                isSubroutine = routine.kind == RoutineKind.SUBROUTINE
            )
        }

        fun scanInputs(nodes: List<LadderNode>, routine: PlcRoutine, rungIndex: Int) {
            nodes.forEach { node ->
                when (node) {
                    is XicNode -> addEntry(node.tag, routine, rungIndex, node.id, "XIC", TagAccessKind.READ)
                    is XioNode -> addEntry(node.tag, routine, rungIndex, node.id, "XIO", TagAccessKind.READ)
                    is GrtNode -> addEntry(node.tag, routine, rungIndex, node.id, "GRT", TagAccessKind.READ)
                    is LesNode -> addEntry(node.tag, routine, rungIndex, node.id, "LES", TagAccessKind.READ)
                    is EquNode -> addEntry(node.tag, routine, rungIndex, node.id, "EQU", TagAccessKind.READ)
                    is LimNode -> addEntry(node.tag, routine, rungIndex, node.id, "LIM", TagAccessKind.READ)
                    is OsrNode -> {
                        addEntry(node.storageTag, routine, rungIndex, node.id, "OSR.SB", TagAccessKind.EDGE_STORAGE)
                        addEntry(node.outputBitTag, routine, rungIndex, node.id, "OSR.OB", TagAccessKind.WRITE)
                    }
                    is OsfNode -> {
                        addEntry(node.storageTag, routine, rungIndex, node.id, "OSF.SB", TagAccessKind.EDGE_STORAGE)
                        addEntry(node.outputBitTag, routine, rungIndex, node.id, "OSF.OB", TagAccessKind.WRITE)
                    }
                    is OnsNode -> addEntry(node.tag, routine, rungIndex, node.id, "ONS", TagAccessKind.EDGE_STORAGE)
                    is ParallelBranchNode -> node.branches.forEach { scanInputs(it, routine, rungIndex) }
                    is OutputInstruction -> Unit
                }
            }
        }

        program.allRoutines().forEach { routine ->
            routine.rungs.forEach { rung ->
                scanInputs(rung.inputs, routine, rung.index)
                rung.outputs.forEach { out ->
                    when (out) {
                        is OteNode -> addEntry(out.tag, routine, rung.index, out.id, "OTE", TagAccessKind.WRITE)
                        is OtlNode -> addEntry(out.tag, routine, rung.index, out.id, "OTL", TagAccessKind.WRITE)
                        is OtuNode -> addEntry(out.tag, routine, rung.index, out.id, "OTU", TagAccessKind.WRITE)
                        is TonNode -> addEntry(out.tag, routine, rung.index, out.id, "TON", TagAccessKind.WRITE)
                        is TofNode -> addEntry(out.tag, routine, rung.index, out.id, "TOF", TagAccessKind.WRITE)
                        is RtoNode -> addEntry(out.tag, routine, rung.index, out.id, "RTO", TagAccessKind.WRITE)
                        is CtuNode -> addEntry(out.tag, routine, rung.index, out.id, "CTU", TagAccessKind.WRITE)
                        is CtdNode -> addEntry(out.tag, routine, rung.index, out.id, "CTD", TagAccessKind.WRITE)
                        is ResNode -> addEntry(out.tag, routine, rung.index, out.id, "RES", TagAccessKind.WRITE)
                        is MovNode -> {
                            out.sourceTag?.let { addEntry(it, routine, rung.index, out.id, "MOV.SRC", TagAccessKind.READ) }
                            addEntry(out.destTag, routine, rung.index, out.id, "MOV.DST", TagAccessKind.WRITE)
                        }
                        is MathNode -> {
                            out.sourceATag?.let { addEntry(it, routine, rung.index, out.id, "${out.op.mnemonic}.A", TagAccessKind.READ) }
                            out.sourceBTag?.let { addEntry(it, routine, rung.index, out.id, "${out.op.mnemonic}.B", TagAccessKind.READ) }
                            addEntry(out.destTag, routine, rung.index, out.id, "${out.op.mnemonic}.DST", TagAccessKind.WRITE)
                        }
                        is JsrNode -> addEntry(out.targetRoutineName, routine, rung.index, out.id, "JSR", TagAccessKind.READ)
                        is SbrNode -> addEntry(out.routineName, routine, rung.index, out.id, "SBR", TagAccessKind.READ)
                        is LblNode -> addEntry(out.labelName, routine, rung.index, out.id, "LBL", TagAccessKind.WRITE)
                        is JmpNode -> addEntry(out.targetLabel, routine, rung.index, out.id, "JMP", TagAccessKind.READ)
                        is BslNode -> {
                            addEntry(out.bitTag, routine, rung.index, out.id, "BSL.BIT", TagAccessKind.READ)
                            addEntry(out.arrayTag, routine, rung.index, out.id, "BSL.ARR", TagAccessKind.WRITE)
                        }
                        is SqoNode -> {
                            addEntry(out.sequencerTag, routine, rung.index, out.id, "SQO.CTRL", TagAccessKind.WRITE)
                            addEntry(out.destTag, routine, rung.index, out.id, "SQO.DST", TagAccessKind.WRITE)
                        }
                        is FflNode -> {
                            addEntry(out.sourceTag, routine, rung.index, out.id, "FFL.SRC", TagAccessKind.READ)
                            addEntry(out.fifoTag, routine, rung.index, out.id, "FFL.Q", TagAccessKind.WRITE)
                        }
                        is FfuNode -> {
                            addEntry(out.fifoTag, routine, rung.index, out.id, "FFU.Q", TagAccessKind.WRITE)
                            addEntry(out.destTag, routine, rung.index, out.id, "FFU.DST", TagAccessKind.WRITE)
                        }
                        is PidNode -> {
                            addEntry(out.pvTag, routine, rung.index, out.id, "PID.PV", TagAccessKind.READ)
                            addEntry(out.spTag, routine, rung.index, out.id, "PID.SP", TagAccessKind.READ)
                            addEntry(out.cvTag, routine, rung.index, out.id, "PID.CV", TagAccessKind.WRITE)
                            addEntry(out.loopTag, routine, rung.index, out.id, "PID.LOOP", TagAccessKind.WRITE)
                        }
                    }
                }
            }
        }

        return entries
    }

    fun findUsages(program: LadderProgram, query: String): List<TagCrossReferenceEntry> {
        val entries = buildEntries(program)
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return entries
        return entries.filter { entry ->
            entry.tag.lowercase().contains(normalized) ||
                entry.baseTag.lowercase().contains(normalized) ||
                entry.instructionMnemonic.lowercase().contains(normalized) ||
                entry.routineName.lowercase().contains(normalized)
        }
    }

    fun uniqueBaseTags(program: LadderProgram): List<String> =
        buildEntries(program).map { it.baseTag }.distinct().sorted()
}
