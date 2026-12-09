package com.logicalladder.plc

internal fun PlcScanEngine.evaluateSequence(
    nodes: List<LadderNode>,
    incomingPower: Boolean,
    trueInstructions: MutableSet<String>,
    energizedNodes: MutableSet<String>
): Boolean {
    var currentPower = incomingPower
    for (node in nodes) {
        currentPower = when (node) {
            is XicNode -> {
                val instructionTrue = evaluateXic(node.tag)
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is XioNode -> {
                val instructionTrue = evaluateXio(node.tag)
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is GrtNode -> {
                val actual = readNumericTag(node.tag)
                val instructionTrue = actual > node.threshold
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is LesNode -> {
                val actual = readNumericTag(node.tag)
                val instructionTrue = actual < node.threshold
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is EquNode -> {
                val actual = readNumericTag(node.tag)
                val instructionTrue = actual == node.compareValue
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is LimNode -> {
                val actual = readNumericTag(node.tag)
                val instructionTrue = if (node.lowLimit <= node.highLimit) {
                    actual in node.lowLimit..node.highLimit
                } else {
                    actual >= node.lowLimit || actual <= node.highLimit
                }
                if (instructionTrue) trueInstructions.add(node.id)
                val out = currentPower && instructionTrue
                if (out) energizedNodes.add(node.id)
                out
            }
            is OsrNode -> {
                val prevStorage = osrStorageBits[node.storageTag] ?: false
                val risingEdge = currentPower && !prevStorage
                osrStorageBits[node.storageTag] = currentPower
                boolTags[node.storageTag] = currentPower
                boolTags[node.outputBitTag] = risingEdge
                if (risingEdge) {
                    trueInstructions.add(node.id)
                    energizedNodes.add(node.id)
                }
                risingEdge
            }
            is OsfNode -> {
                val prevStorage = osfStorageBits[node.storageTag] ?: false
                val fallingEdge = !currentPower && prevStorage
                osfStorageBits[node.storageTag] = currentPower
                boolTags[node.storageTag] = currentPower
                boolTags[node.outputBitTag] = fallingEdge
                if (fallingEdge) {
                    trueInstructions.add(node.id)
                    energizedNodes.add(node.id)
                }
                fallingEdge
            }
            is OnsNode -> {
                val prevStorage = onsStorageBits[node.tag] ?: false
                val risingEdge = currentPower && !prevStorage
                onsStorageBits[node.tag] = currentPower
                boolTags[node.tag] = risingEdge
                if (risingEdge) {
                    trueInstructions.add(node.id)
                    energizedNodes.add(node.id)
                }
                risingEdge
            }
            is ParallelBranchNode -> {
                var anyBranchTrue = false
                for (branch in node.branches) {
                    val branchResult = evaluateSequence(
                        nodes = branch,
                        incomingPower = currentPower,
                        trueInstructions = trueInstructions,
                        energizedNodes = energizedNodes
                    )
                    if (branchResult) {
                        anyBranchTrue = true
                    }
                }
                if (anyBranchTrue) {
                    trueInstructions.add(node.id)
                    energizedNodes.add(node.id)
                }
                anyBranchTrue
            }
            is OutputInstruction -> currentPower
        }
    }
    return currentPower
}
