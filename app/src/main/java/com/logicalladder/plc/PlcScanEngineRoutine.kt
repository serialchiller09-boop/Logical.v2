package com.logicalladder.plc

internal fun PlcScanEngine.executeRoutine(
    routineId: String,
    rungs: List<LadderRung>,
    subroutinesById: Map<String, PlcRoutine>,
    subroutinesByName: Map<String, PlcRoutine>,
    callStack: MutableSet<String>,
    callDepth: Int,
    jumpCountHolder: IntArray,
    deltaMs: Long,
    trueInstructions: MutableSet<String>,
    mainEnergizedNodes: MutableSet<String>,
    mainEnergizedRungs: MutableSet<Int>,
    subEnergizedNodes: MutableMap<String, MutableSet<String>>,
    subEnergizedRungs: MutableMap<String, MutableSet<Int>>,
    executedRoutines: MutableSet<String>,
    mainRungMetrics: MutableMap<Int, RungScanMetric>
) {
    if (watchdogFault != null || rungs.isEmpty()) return

    val labelToPos = mutableMapOf<String, Int>()
    rungs.forEachIndexed { pos, rung ->
        rung.outputs.filterIsInstance<LblNode>().forEach { lbl ->
            labelToPos.putIfAbsent(lbl.labelName, pos)
        }
    }

    val routineEnergizedNodes = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
        mainEnergizedNodes
    } else {
        subEnergizedNodes.getOrPut(routineId) { mutableSetOf() }
    }
    val routineEnergizedRungs = if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
        mainEnergizedRungs
    } else {
        subEnergizedRungs.getOrPut(routineId) { mutableSetOf() }
    }

    var cursor = 0
    while (cursor < rungs.size && watchdogFault == null) {
        val rung = rungs[cursor]
        val rungStart = System.nanoTime()
        val rungPower = evaluateSequence(
            nodes = rung.inputs,
            incomingPower = true,
            trueInstructions = trueInstructions,
            energizedNodes = routineEnergizedNodes
        )

        if (rungPower) {
            routineEnergizedRungs.add(rung.index)
        }

        var jumpedToPos: Int? = null
        for (output in rung.outputs) {
            if (watchdogFault != null) break
            if (rungPower) {
                routineEnergizedNodes.add(output.id)
                trueInstructions.add(output.id)
            }
            when (output) {
                is JsrNode -> {
                    if (rungPower) {
                        val targetRoutine = subroutinesById[output.targetRoutineId]
                            ?: subroutinesByName[output.targetRoutineName]
                            ?: subroutinesByName[output.targetRoutineId]
                        if (targetRoutine != null) {
                            if (callDepth >= PlcScanEngine.MAX_JSR_DEPTH || targetRoutine.id in callStack) {
                                watchdogFault = PlcWatchdogFault(
                                    code = "JSR_STACK_OVERFLOW",
                                    message = "Subroutine call to '${targetRoutine.name}' exceeded safe nesting/recursion depth (${PlcScanEngine.MAX_JSR_DEPTH}).",
                                    routineId = routineId,
                                    rungIndex = rung.index
                                )
                                break
                            }
                            executedRoutines.add(targetRoutine.id)
                            callStack.add(targetRoutine.id)
                            executeRoutine(
                                routineId = targetRoutine.id,
                                rungs = targetRoutine.rungs,
                                subroutinesById = subroutinesById,
                                subroutinesByName = subroutinesByName,
                                callStack = callStack,
                                callDepth = callDepth + 1,
                                jumpCountHolder = jumpCountHolder,
                                deltaMs = deltaMs,
                                trueInstructions = trueInstructions,
                                mainEnergizedNodes = mainEnergizedNodes,
                                mainEnergizedRungs = mainEnergizedRungs,
                                subEnergizedNodes = subEnergizedNodes,
                                subEnergizedRungs = subEnergizedRungs,
                                executedRoutines = executedRoutines,
                                mainRungMetrics = mainRungMetrics
                            )
                            callStack.remove(targetRoutine.id)
                        }
                    }
                }
                is JmpNode -> {
                    if (rungPower) {
                        val targetPos = labelToPos[output.targetLabel]
                        if (targetPos != null) {
                            jumpCountHolder[0]++
                            if (jumpCountHolder[0] > PlcScanEngine.MAX_JUMPS_PER_SCAN) {
                                watchdogFault = PlcWatchdogFault(
                                    code = "WATCHDOG_JUMP_LOOP",
                                    message = "Scan watchdog tripped: JMP '${output.targetLabel}' looped more than ${PlcScanEngine.MAX_JUMPS_PER_SCAN} times in one scan.",
                                    routineId = routineId,
                                    rungIndex = rung.index
                                )
                                break
                            }
                            jumpedToPos = targetPos
                            break
                        }
                    }
                }
                is SbrNode, is LblNode -> Unit
                else -> executeOutput(output, rungPower, deltaMs)
            }
        }

        if (routineId == LadderProgram.MAIN_ROUTINE_ID) {
            val rungNanos = (System.nanoTime() - rungStart).coerceAtLeast(1L)
            mainRungMetrics[rung.index] = RungScanMetric(
                rungIndex = rung.index,
                durationNanos = rungNanos,
                instructionCount = countInstructions(rung.inputs) + rung.outputs.size,
                isEnergized = rungPower
            )
        }

        if (jumpedToPos != null) {
            cursor = jumpedToPos
        } else {
            cursor++
        }
    }
}
