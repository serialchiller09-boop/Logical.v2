package com.example.plc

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
    DIVIDE_BY_ZERO_RISK
}

data class LadderValidationIssue(
    val id: String,
    val severity: ValidationSeverity,
    val code: ValidationCode,
    val title: String,
    val message: String,
    val rungIndices: List<Int>,
    val tag: String? = null
)

object LadderLogicValidator {

    fun validate(rungs: List<LadderRung>): List<LadderValidationIssue> {
        if (rungs.isEmpty()) return emptyList()

        val issues = mutableListOf<LadderValidationIssue>()

        // 1. Double Coil: same tag written by multiple OTE instructions
        val oteRungsByTag = linkedMapOf<String, MutableList<Int>>()
        val latchTags = mutableSetOf<String>()
        val latchRungsByTag = linkedMapOf<String, MutableList<Int>>()
        val timerCounterTags = mutableSetOf<String>()
        val osrStorageRungs = linkedMapOf<String, MutableList<Int>>()

        fun collectOsrTags(nodes: List<LadderNode>, rungIndex: Int) {
            nodes.forEach { node ->
                when (node) {
                    is OsrNode -> osrStorageRungs.getOrPut(node.storageTag) { mutableListOf() }.add(rungIndex)
                    is ParallelBranchNode -> node.branches.forEach { collectOsrTags(it, rungIndex) }
                    else -> Unit
                }
            }
        }

        rungs.forEach { rung ->
            collectOsrTags(rung.inputs, rung.index)
            rung.outputs.forEach { out ->
                when (out) {
                    is OteNode -> oteRungsByTag.getOrPut(out.tag) { mutableListOf() }.add(rung.index)
                    is OtlNode -> {
                        latchTags += out.tag
                        latchRungsByTag.getOrPut(out.tag) { mutableListOf() }.add(rung.index)
                    }
                    is OtuNode -> {
                        latchTags += out.tag
                        latchRungsByTag.getOrPut(out.tag) { mutableListOf() }.add(rung.index)
                    }
                    is TonNode -> timerCounterTags += out.tag
                    is TofNode -> timerCounterTags += out.tag
                    is RtoNode -> timerCounterTags += out.tag
                    is CtuNode -> timerCounterTags += out.tag
                    is CtdNode -> timerCounterTags += out.tag
                    is ResNode, is MovNode, is MathNode -> Unit
                }
            }
        }

        osrStorageRungs.forEach { (storageTag, rungList) ->
            if (rungList.size > 1) {
                val uniqueRungs = rungList.distinct().sorted()
                issues += LadderValidationIssue(
                    id = "duplicate_osr_$storageTag",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.DUPLICATE_OSR_STORAGE,
                    title = "Duplicate OSR Storage Bit ($storageTag)",
                    message = "Multiple OSR instructions share storage tag '$storageTag'. Each OSR needs a unique storage bit so edge memory isn't corrupted.",
                    rungIndices = uniqueRungs,
                    tag = storageTag
                )
            }
        }

        oteRungsByTag.forEach { (tag, rungList) ->
            if (rungList.size > 1) {
                val uniqueRungs = rungList.distinct().sorted()
                val rungDesc = uniqueRungs.joinToString(", ") { "R${it.toString().padStart(4, '0')}" }
                issues += LadderValidationIssue(
                    id = "double_coil_$tag",
                    severity = ValidationSeverity.ERROR,
                    code = ValidationCode.DOUBLE_COIL,
                    title = "Double Coil on $tag",
                    message = "Multiple OTE coils write to '$tag' ($rungDesc). In a PLC scan, the last OTE overwrites earlier rungs—combine conditions with a parallel OR branch into one OTE.",
                    rungIndices = uniqueRungs,
                    tag = tag
                )
            }
            if (tag in latchTags) {
                val combined = (rungList + (latchRungsByTag[tag] ?: emptyList())).distinct().sorted()
                issues += LadderValidationIssue(
                    id = "mixed_ote_latch_$tag",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.MIXED_OTE_AND_LATCH,
                    title = "OTE Mixed With OTL/OTU on $tag",
                    message = "'$tag' uses both non-retentive OTE and retentive OTL/OTU. Every scan where the OTE rung is false will force '$tag' back to 0.",
                    rungIndices = combined,
                    tag = tag
                )
            }
        }

        // 2. Per-rung structural checks: Dangling Branches, Empty Inputs, Contradictory Series, Orphan RES
        rungs.forEach { rung ->
            // Dangling / incomplete parallel branches
            val danglingBranches = findDanglingBranches(rung.inputs)
            if (danglingBranches.isNotEmpty()) {
                issues += LadderValidationIssue(
                    id = "dangling_branch_${rung.index}",
                    severity = ValidationSeverity.ERROR,
                    code = ValidationCode.DANGLING_BRANCH,
                    title = "Dangling Parallel Branch",
                    message = "Rung ${rung.index.toString().padStart(4, '0')} has an incomplete OR branch (fewer than 2 active paths or an empty leg). Add an instruction to both branch paths or remove the branch.",
                    rungIndices = listOf(rung.index)
                )
            }

            // Empty input rung (unconditional coil)
            if (rung.inputs.isEmpty()) {
                issues += LadderValidationIssue(
                    id = "empty_input_${rung.index}",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.EMPTY_INPUT_RUNG,
                    title = "Unconditional Rung (No Contacts)",
                    message = "Rung ${rung.index.toString().padStart(4, '0')} has no input conditions, so power flows straight from L1 to the output every scan.",
                    rungIndices = listOf(rung.index)
                )
            }

            // Contradictory XIC + XIO on the same tag in top-level series
            val topXicTags = rung.inputs.filterIsInstance<XicNode>().map { it.tag }.toSet()
            val topXioTags = rung.inputs.filterIsInstance<XioNode>().map { it.tag }.toSet()
            val conflicting = (topXicTags intersect topXioTags).sorted()
            conflicting.forEach { tag ->
                issues += LadderValidationIssue(
                    id = "contradictory_${rung.index}_$tag",
                    severity = ValidationSeverity.WARNING,
                    code = ValidationCode.CONTRADICTORY_SERIES_CONTACTS,
                    title = "Contradictory Series Contacts ($tag)",
                    message = "Rung ${rung.index.toString().padStart(4, '0')} has both XIC($tag) and XIO($tag) in series—a single tag cannot be 1 and 0 simultaneously.",
                    rungIndices = listOf(rung.index),
                    tag = tag
                )
            }

            // Orphan RES targeting a tag with no TON/TOF/CTU
            rung.outputs.filterIsInstance<ResNode>().forEach { res ->
                if (res.tag !in timerCounterTags) {
                    issues += LadderValidationIssue(
                        id = "orphan_res_${rung.index}_${res.tag}",
                        severity = ValidationSeverity.WARNING,
                        code = ValidationCode.ORPHAN_RESET,
                        title = "Orphan Reset on ${res.tag}",
                        message = "RES(${res.tag}) on Rung ${rung.index.toString().padStart(4, '0')} does not match any TON, TOF, or CTU instruction in the program.",
                        rungIndices = listOf(rung.index),
                        tag = res.tag
                    )
                }
            }

            // Static divide-by-zero check on Math DIV with literal divisor 0
            rung.outputs.filterIsInstance<MathNode>().forEach { math ->
                if (math.op == MathOp.DIV && math.sourceBTag == null && math.sourceBLiteral == 0) {
                    issues += LadderValidationIssue(
                        id = "div_zero_${rung.index}_${math.id}",
                        severity = ValidationSeverity.ERROR,
                        code = ValidationCode.DIVIDE_BY_ZERO_RISK,
                        title = "Divide by Zero (${math.destTag})",
                        message = "DIV on Rung ${rung.index.toString().padStart(4, '0')} has a constant divisor of 0. Set Source B to a non-zero scale factor or guarded tag.",
                        rungIndices = listOf(rung.index),
                        tag = math.destTag
                    )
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
