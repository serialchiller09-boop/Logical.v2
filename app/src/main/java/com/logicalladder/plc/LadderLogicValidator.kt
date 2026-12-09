package com.logicalladder.plc

enum class ValidationSeverity(val label: String) {
    ERROR("ERROR"),
    WARNING("WARN")
}

enum class ValidationCode {
    DOUBLE_COIL,
    DANGLING_BRANCH,
    MIXED_OTE_AND_LATCH,
    EMPTY_INPUT_RUNG,
    CONTRADICTORY_SERIES_CONTACTS,
    ORPHAN_RESET,
    DUPLICATE_OSR_STORAGE,
    DIVIDE_BY_ZERO_RISK,
    MISSING_JSR_TARGET,
    RECURSIVE_JSR_CYCLE,
    DUPLICATE_LABEL,
    ORPHAN_JMP_TARGET
}

data class LadderValidationIssue(
    val id: String,
    val severity: ValidationSeverity,
    val code: ValidationCode,
    val title: String,
    val message: String,
    val rungIndices: List<Int>,
    val tag: String? = null,
    val routineId: String = LadderProgram.MAIN_ROUTINE_ID
)

object LadderLogicValidator {

    fun validate(rungs: List<LadderRung>): List<LadderValidationIssue> {
        return validateProgram(
            LadderProgram(title = "Validation", rungs = rungs)
        )
    }

    fun validateProgram(program: LadderProgram): List<LadderValidationIssue> {
        val routines = program.allRoutines()
        if (routines.all { it.rungs.isEmpty() }) return emptyList()

        val issues = mutableListOf<LadderValidationIssue>()
        val subroutineIds = program.subroutines.map { it.id }.toSet()
        val subroutineByName = program.subroutines.associateBy { it.name }

        // Global collections across all routines
        val oteOccurrences = linkedMapOf<String, MutableList<Pair<String, Int>>>()
        val latchTags = mutableSetOf<String>()
        val latchOccurrences = linkedMapOf<String, MutableList<Pair<String, Int>>>()
        val resettableTags = mutableSetOf<String>()
        val edgeStorageOccurrences = linkedMapOf<String, MutableList<Pair<String, Int>>>()
        val callGraph = linkedMapOf<String, MutableList<Triple<String, Int, String>>>() // callerId -> [(targetId, rungIdx, displayName)]

        fun collectEdgeTags(nodes: List<LadderNode>, routineId: String, rungIndex: Int) {
            nodes.forEach { node ->
                when (node) {
                    is OsrNode -> edgeStorageOccurrences.getOrPut(node.storageTag) { mutableListOf() }.add(routineId to rungIndex)
                    is OsfNode -> edgeStorageOccurrences.getOrPut(node.storageTag) { mutableListOf() }.add(routineId to rungIndex)
                    is OnsNode -> edgeStorageOccurrences.getOrPut(node.tag) { mutableListOf() }.add(routineId to rungIndex)
                    is ParallelBranchNode -> node.branches.forEach { collectEdgeTags(it, routineId, rungIndex) }
                    else -> Unit
                }
            }
        }

        routines.forEach { routine ->
            routine.rungs.forEach { rung ->
                collectEdgeTags(rung.inputs, routine.id, rung.index)
                rung.outputs.forEach { out ->
                    when (out) {
                        is OteNode -> oteOccurrences.getOrPut(out.tag) { mutableListOf() }.add(routine.id to rung.index)
                        is OtlNode -> {
                            latchTags += out.tag
                            latchOccurrences.getOrPut(out.tag) { mutableListOf() }.add(routine.id to rung.index)
                        }
                        is OtuNode -> {
                            latchTags += out.tag
                            latchOccurrences.getOrPut(out.tag) { mutableListOf() }.add(routine.id to rung.index)
                        }
                        is TonNode -> resettableTags += out.tag
                        is TofNode -> resettableTags += out.tag
                        is RtoNode -> resettableTags += out.tag
                        is CtuNode -> resettableTags += out.tag
                        is CtdNode -> resettableTags += out.tag
                        is BslNode -> resettableTags += out.arrayTag
                        is SqoNode -> resettableTags += out.sequencerTag
                        is FflNode -> resettableTags += out.fifoTag
                        is FfuNode -> resettableTags += out.fifoTag
                        is PidNode -> resettableTags += out.loopTag
                        is JsrNode -> {
                            val resolvedTarget = when {
                                out.targetRoutineId in subroutineIds -> out.targetRoutineId
                                out.targetRoutineName in subroutineByName -> subroutineByName.getValue(out.targetRoutineName).id
                                else -> null
                            }
                            if (resolvedTarget == null) {
                                issues += LadderValidationIssue(
                                    id = "missing_jsr_${routine.id}_${rung.index}_${out.id}",
                                    severity = ValidationSeverity.ERROR,
                                    code = ValidationCode.MISSING_JSR_TARGET,
                                    title = "Missing JSR Target (${out.targetRoutineName})",
                                    message = "JSR on ${routine.name} R${rung.index.toString().padStart(4, '0')} calls missing subroutine '${out.targetRoutineName}'. Create the subroutine or retarget JSR.",
                                    rungIndices = listOf(rung.index),
                                    tag = out.targetRoutineName,
                                    routineId = routine.id
                                )
                            } else {
                                callGraph.getOrPut(routine.id) { mutableListOf() }
                                    .add(Triple(resolvedTarget, rung.index, out.targetRoutineName))
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Duplicate edge storage bit check
        edgeStorageOccurrences.forEach { (storageTag, occList) ->
            if (occList.size > 1) {
                val mainRungs = occList.map { it.second }.distinct().sorted()
                issues += LadderValidationIssue(
                    id = "duplicate_osr_$storageTag",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.DUPLICATE_OSR_STORAGE,
                    title = "Duplicate Edge Storage Bit ($storageTag)",
                    message = "Multiple OSR/OSF/ONS instructions share storage tag '$storageTag'. Use a unique storage bit per one-shot.",
                    rungIndices = mainRungs,
                    tag = storageTag,
                    routineId = occList.first().first
                )
            }
        }

        // Double Coil & Mixed OTE/Latch checks
        oteOccurrences.forEach { (tag, occList) ->
            if (occList.size > 1) {
                val firstRoutine = occList.first().first
                val uniqueRungs = occList.filter { it.first == firstRoutine }.map { it.second }.distinct().sorted()
                val rungDesc = occList.joinToString(", ") { (rId, idx) ->
                    val prefix = if (rId == LadderProgram.MAIN_ROUTINE_ID) "" else "$rId:"
                    "${prefix}R${idx.toString().padStart(4, '0')}"
                }
                issues += LadderValidationIssue(
                    id = "double_coil_$tag",
                    severity = ValidationSeverity.ERROR,
                    code = ValidationCode.DOUBLE_COIL,
                    title = "Double Coil on $tag",
                    message = "Multiple OTE coils write to '$tag' ($rungDesc). In a PLC scan, the last OTE overwrites earlier rungs—combine conditions with a parallel OR branch into one OTE.",
                    rungIndices = uniqueRungs,
                    tag = tag,
                    routineId = firstRoutine
                )
            }
            if (tag in latchTags) {
                val combined = (occList + (latchOccurrences[tag] ?: emptyList())).map { it.second }.distinct().sorted()
                issues += LadderValidationIssue(
                    id = "mixed_ote_latch_$tag",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.MIXED_OTE_AND_LATCH,
                    title = "OTE Mixed With OTL/OTU on $tag",
                    message = "'$tag' uses both non-retentive OTE and retentive OTL/OTU. Every scan where the OTE rung is false will force '$tag' back to 0.",
                    rungIndices = combined,
                    tag = tag,
                    routineId = occList.first().first
                )
            }
        }

        // JSR cycle detection (DFS)
        val visited = mutableSetOf<String>()
        val stack = mutableSetOf<String>()
        val reportedCycles = mutableSetOf<String>()
        fun dfsCycle(routineId: String) {
            visited += routineId
            stack += routineId
            callGraph[routineId].orEmpty().forEach { (targetId, rungIdx, targetName) ->
                if (targetId in stack) {
                    val key = "$routineId->$targetId"
                    if (reportedCycles.add(key)) {
                        issues += LadderValidationIssue(
                            id = "jsr_cycle_${routineId}_$targetId",
                            severity = ValidationSeverity.ERROR,
                            code = ValidationCode.RECURSIVE_JSR_CYCLE,
                            title = "Recursive JSR Cycle ($targetName)",
                            message = "Subroutine call on R${rungIdx.toString().padStart(4, '0')} forms a recursive JSR loop into '$targetName', which can overflow the call stack.",
                            rungIndices = listOf(rungIdx),
                            tag = targetName,
                            routineId = routineId
                        )
                    }
                } else if (targetId !in visited) {
                    dfsCycle(targetId)
                }
            }
            stack -= routineId
        }
        routines.forEach { routine ->
            if (routine.id !in visited) dfsCycle(routine.id)
        }

        // Per-routine structural & JMP/LBL checks
        routines.forEach { routine ->
            val labelRungs = linkedMapOf<String, MutableList<Int>>()
            routine.rungs.forEach { rung ->
                rung.outputs.filterIsInstance<LblNode>().forEach { lbl ->
                    labelRungs.getOrPut(lbl.labelName) { mutableListOf() }.add(rung.index)
                }
            }

            labelRungs.forEach { (lblName, idxList) ->
                if (idxList.size > 1) {
                    issues += LadderValidationIssue(
                        id = "dup_lbl_${routine.id}_$lblName",
                        severity = ValidationSeverity.ERROR,
                        code = ValidationCode.DUPLICATE_LABEL,
                        title = "Duplicate Label ($lblName)",
                        message = "Label '$lblName' is declared ${idxList.size} times in ${routine.name}. Every LBL within a routine must be unique.",
                        rungIndices = idxList.distinct().sorted(),
                        tag = lblName,
                        routineId = routine.id
                    )
                }
            }

            routine.rungs.forEach { rung ->
                val danglingBranches = findDanglingBranches(rung.inputs)
                if (danglingBranches.isNotEmpty()) {
                    issues += LadderValidationIssue(
                        id = "dangling_branch_${routine.id}_${rung.index}",
                        severity = ValidationSeverity.ERROR,
                        code = ValidationCode.DANGLING_BRANCH,
                        title = "Dangling Parallel Branch",
                        message = "Rung ${rung.index.toString().padStart(4, '0')} has an incomplete OR branch (fewer than 2 active paths or an empty leg). Add an instruction to both branch paths or remove the branch.",
                        rungIndices = listOf(rung.index),
                        routineId = routine.id
                    )
                }

                val hasFlowMarkerOnly = rung.outputs.all { it is SbrNode || it is LblNode }
                if (rung.inputs.isEmpty() && !hasFlowMarkerOnly) {
                    issues += LadderValidationIssue(
                        id = "empty_input_${routine.id}_${rung.index}",
                        severity = ValidationSeverity.WARNING,
                        code = ValidationCode.EMPTY_INPUT_RUNG,
                        title = "Unconditional Rung (No Contacts)",
                        message = "Rung ${rung.index.toString().padStart(4, '0')} has no input conditions, so power flows straight from L1 to the output every scan.",
                        rungIndices = listOf(rung.index),
                        routineId = routine.id
                    )
                }

                val topXicTags = rung.inputs.filterIsInstance<XicNode>().map { it.tag }.toSet()
                val topXioTags = rung.inputs.filterIsInstance<XioNode>().map { it.tag }.toSet()
                val conflicting = (topXicTags intersect topXioTags).sorted()
                conflicting.forEach { tag ->
                    issues += LadderValidationIssue(
                        id = "contradictory_${routine.id}_${rung.index}_$tag",
                        severity = ValidationSeverity.WARNING,
                        code = ValidationCode.CONTRADICTORY_SERIES_CONTACTS,
                        title = "Contradictory Series Contacts ($tag)",
                        message = "Rung ${rung.index.toString().padStart(4, '0')} has both XIC($tag) and XIO($tag) in series—a single tag cannot be 1 and 0 simultaneously.",
                        rungIndices = listOf(rung.index),
                        tag = tag,
                        routineId = routine.id
                    )
                }

                rung.outputs.filterIsInstance<ResNode>().forEach { res ->
                    if (res.tag !in resettableTags) {
                        issues += LadderValidationIssue(
                            id = "orphan_res_${routine.id}_${rung.index}_${res.tag}",
                            severity = ValidationSeverity.WARNING,
                            code = ValidationCode.ORPHAN_RESET,
                            title = "Orphan Reset on ${res.tag}",
                            message = "RES(${res.tag}) on Rung ${rung.index.toString().padStart(4, '0')} does not match any Timer, Counter, BSL, SQO, FIFO, or PID instruction.",
                            rungIndices = listOf(rung.index),
                            tag = res.tag,
                            routineId = routine.id
                        )
                    }
                }

                rung.outputs.filterIsInstance<JmpNode>().forEach { jmp ->
                    if (jmp.targetLabel !in labelRungs) {
                        issues += LadderValidationIssue(
                            id = "orphan_jmp_${routine.id}_${rung.index}_${jmp.targetLabel}",
                            severity = ValidationSeverity.ERROR,
                            code = ValidationCode.ORPHAN_JMP_TARGET,
                            title = "Missing JMP Label (${jmp.targetLabel})",
                            message = "JMP(${jmp.targetLabel}) in ${routine.name} R${rung.index.toString().padStart(4, '0')} has no matching LBL(${jmp.targetLabel}) in the same routine.",
                            rungIndices = listOf(rung.index),
                            tag = jmp.targetLabel,
                            routineId = routine.id
                        )
                    }
                }

                rung.outputs.filterIsInstance<MathNode>().forEach { math ->
                    if (math.op == MathOp.DIV && math.sourceBTag == null && math.sourceBLiteral == 0) {
                        issues += LadderValidationIssue(
                            id = "div_zero_${routine.id}_${rung.index}_${math.id}",
                            severity = ValidationSeverity.ERROR,
                            code = ValidationCode.DIVIDE_BY_ZERO_RISK,
                            title = "Divide by Zero (${math.destTag})",
                            message = "DIV on Rung ${rung.index.toString().padStart(4, '0')} has a constant divisor of 0. Set Source B to a non-zero scale factor or guarded tag.",
                            rungIndices = listOf(rung.index),
                            tag = math.destTag,
                            routineId = routine.id
                        )
                    }
                }
            }
        }

        return issues
    }

    private fun findDanglingBranches(nodes: List<LadderNode>): List<ParallelBranchNode> {
        val found = mutableListOf<ParallelBranchNode>()
        fun walk(list: List<LadderNode>) {
            list.forEach { node ->
                if (node is ParallelBranchNode) {
                    val isDangling = node.branches.size < 2 || node.branches.any { it.isEmpty() }
                    if (isDangling) {
                        found += node
                    }
                    node.branches.forEach(::walk)
                }
            }
        }
        walk(nodes)
        return found
    }
}
