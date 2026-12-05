package com.example.plc

import kotlin.math.roundToInt

/**
 * Core PLC ladder logic scan engine implementing the 3-phase Rockwell-style scan cycle:
 * 1. Input Scan: Latch physical input pin states (and any active I/O forces) into the Input Image Table.
 * 2. Logic Scan: Evaluate routines (MainRoutine + JSR subroutines, JMP/LBL, OSR/OSF/ONS,
 *    compare/limit, timers, counters, MOV/Math, BSL, SQO, FFL/FFU, PID) with scan watchdog bounds.
 * 3. Output Scan: Apply output forces, drive physical output pin statuses, and step coupled plant physics.
 */
class PlcScanEngine(
    private val program: LadderProgram,
    ioControls: List<IoControlSpec>
) {
    private val physicalInputs = mutableMapOf<String, Boolean>()
    private val boolTags = mutableMapOf<String, Boolean>()
    private val forcedBoolTags = mutableMapOf<String, Boolean>()
    private val osrStorageBits = mutableMapOf<String, Boolean>()
    private val osfStorageBits = mutableMapOf<String, Boolean>()
    private val onsStorageBits = mutableMapOf<String, Boolean>()
    private val timers = mutableMapOf<String, TimerData>()
    private val counters = mutableMapOf<String, CounterData>()
    private val analogTags = mutableMapOf<String, Int>()
    private val intTags = mutableMapOf<String, Int>()
    private val shiftRegisters = mutableMapOf<String, ShiftRegisterData>()
    private val sequencers = mutableMapOf<String, SequencerData>()
    private val fifos = mutableMapOf<String, FifoData>()
    private val pidLoops = mutableMapOf<String, PidData>()
    private val pidTuningOverrides = mutableMapOf<String, Triple<Float, Float, Float>>()

    private val inputPinAddresses = linkedMapOf<String, String>()
    private val outputPinAddresses = linkedMapOf<String, String>()
    private val outputPinDrivers = mutableMapOf<String, String>()

    private var scanCount: Long = 0L
    private var peakTotalScanNanos: Long = 0L
    private var watchdogFault: PlcWatchdogFault? = null
    private var tankLevelExact: Float = 25f

    init {
        reset(ioControls)
    }

    fun reset(ioControls: List<IoControlSpec>) {
        physicalInputs.clear()
        boolTags.clear()
        forcedBoolTags.clear()
        osrStorageBits.clear()
        osfStorageBits.clear()
        onsStorageBits.clear()
        timers.clear()
        counters.clear()
        analogTags.clear()
        intTags.clear()
        shiftRegisters.clear()
        sequencers.clear()
        fifos.clear()
        pidLoops.clear()
        pidTuningOverrides.clear()
        inputPinAddresses.clear()
        outputPinAddresses.clear()
        outputPinDrivers.clear()
        scanCount = 0L
        peakTotalScanNanos = 0L
        watchdogFault = null

        program.initialBoolTags.forEach { (tag, value) -> boolTags[tag] = value }

        ioControls.forEachIndexed { idx, control ->
            physicalInputs[control.tag] = control.initialState
            boolTags[control.tag] = control.initialState
            inputPinAddresses[control.tag] = "I:0/$idx"
        }

        program.initialTimers.forEach { (tag, pre) ->
            timers[tag] = TimerData(presetMs = pre)
        }
        program.initialCounters.forEach { (tag, pre) ->
            counters[tag] = CounterData(preset = pre)
        }
        program.initialAnalogTags.forEach { (tag, pct) ->
            analogTags[tag] = pct.coerceIn(0, 100)
        }
        program.initialIntTags.forEach { (tag, value) ->
            intTags[tag] = value
        }

        tankLevelExact = (intTags["Tank_Level_PV"]
            ?: analogTags["Tank_Level_PV"]
            ?: analogTags["Tank_Level"]
            ?: intTags["Tank_Level"]
            ?: 25).toFloat()

        var nextOutputIndex = 0
        program.initialBoolTags.keys.forEach { tag ->
            if (!inputPinAddresses.containsKey(tag) && !outputPinAddresses.containsKey(tag)) {
                outputPinAddresses[tag] = "O:0/${nextOutputIndex++}"
            }
        }

        fun registerInputNodes(nodes: List<LadderNode>) {
            nodes.forEach { node ->
                when (node) {
                    is OsrNode -> {
                        osrStorageBits.putIfAbsent(node.storageTag, false)
                        boolTags.putIfAbsent(node.storageTag, false)
                        boolTags.putIfAbsent(node.outputBitTag, false)
                    }
                    is OsfNode -> {
                        osfStorageBits.putIfAbsent(node.storageTag, false)
                        boolTags.putIfAbsent(node.storageTag, false)
                        boolTags.putIfAbsent(node.outputBitTag, false)
                    }
                    is OnsNode -> {
                        onsStorageBits.putIfAbsent(node.tag, false)
                        boolTags.putIfAbsent(node.tag, false)
                    }
                    is EquNode, is LimNode -> {
                        val refTag = (node as InputInstruction).tag
                        if (!analogTags.containsKey(refTag) && !refTag.contains('.')) {
                            intTags.putIfAbsent(refTag, 0)
                        }
                    }
                    is ParallelBranchNode -> node.branches.forEach(::registerInputNodes)
                    else -> Unit
                }
            }
        }

        program.allRoutines().forEach { routine ->
            routine.rungs.forEach { rung ->
                registerInputNodes(rung.inputs)
                rung.outputs.forEach { output ->
                    when (output) {
                        is OteNode, is OtlNode, is OtuNode -> {
                            if (!outputPinAddresses.containsKey(output.tag) && !inputPinAddresses.containsKey(output.tag)) {
                                outputPinAddresses[output.tag] = "O:0/${nextOutputIndex++}"
                            }
                            boolTags.putIfAbsent(output.tag, false)
                        }
                        is TonNode -> timers.putIfAbsent(output.tag, TimerData(presetMs = output.presetMs))
                        is TofNode -> timers.putIfAbsent(output.tag, TimerData(presetMs = output.presetMs))
                        is RtoNode -> timers[output.tag] = TimerData(presetMs = output.presetMs, isRetentive = true)
                        is CtuNode -> counters.putIfAbsent(output.tag, CounterData(preset = output.presetCount))
                        is CtdNode -> counters.putIfAbsent(output.tag, CounterData(preset = output.presetCount))
                        is ResNode, is JsrNode, is SbrNode, is LblNode, is JmpNode -> Unit
                        is MovNode -> {
                            if (!analogTags.containsKey(output.destTag) && !output.destTag.contains('.')) {
                                intTags.putIfAbsent(output.destTag, 0)
                            }
                            val src = output.sourceTag
                            if (src != null && !analogTags.containsKey(src) && !src.contains('.')) {
                                intTags.putIfAbsent(src, 0)
                            }
                        }
                        is MathNode -> {
                            if (!analogTags.containsKey(output.destTag) && !output.destTag.contains('.')) {
                                intTags.putIfAbsent(output.destTag, 0)
                            }
                            listOfNotNull(output.sourceATag, output.sourceBTag).forEach { src ->
                                if (!analogTags.containsKey(src) && !src.contains('.')) {
                                    intTags.putIfAbsent(src, 0)
                                }
                            }
                        }
                        is BslNode -> {
                            val len = output.length.coerceIn(1, 16)
                            shiftRegisters.putIfAbsent(
                                output.arrayTag,
                                ShiftRegisterData(bits = List(len) { false }, length = len)
                            )
                            intTags.putIfAbsent(output.arrayTag, 0)
                            boolTags.putIfAbsent("${output.arrayTag}.UL", false)
                        }
                        is SqoNode -> {
                            val safeSteps = output.steps.ifEmpty { listOf(1, 2, 4, 8) }
                            sequencers.putIfAbsent(
                                output.sequencerTag,
                                SequencerData(length = safeSteps.size, pos = 0, mask = output.mask, steps = safeSteps)
                            )
                            intTags.putIfAbsent(output.destTag, 0)
                        }
                        is FflNode -> {
                            fifos.putIfAbsent(output.fifoTag, FifoData(capacity = output.capacity.coerceIn(1, 16)))
                            if (!analogTags.containsKey(output.sourceTag) && !output.sourceTag.contains('.')) {
                                intTags.putIfAbsent(output.sourceTag, 0)
                            }
                        }
                        is FfuNode -> {
                            fifos.putIfAbsent(output.fifoTag, FifoData(capacity = output.capacity.coerceIn(1, 16)))
                            if (!analogTags.containsKey(output.destTag) && !output.destTag.contains('.')) {
                                intTags.putIfAbsent(output.destTag, 0)
                            }
                        }
                        is PidNode -> {
                            pidLoops.putIfAbsent(
                                output.loopTag,
                                PidData(
                                    pv = readNumericTag(output.pvTag).toFloat(),
                                    sp = readNumericTag(output.spTag).toFloat(),
                                    kp = output.kp,
                                    ki = output.ki,
                                    kd = output.kd
                                )
                            )
                            if (!analogTags.containsKey(output.pvTag) && !output.pvTag.contains('.')) {
                                intTags.putIfAbsent(output.pvTag, 0)
                            }
                            if (!analogTags.containsKey(output.spTag) && !output.spTag.contains('.')) {
                                intTags.putIfAbsent(output.spTag, 50)
                            }
                            if (!analogTags.containsKey(output.cvTag) && !output.cvTag.contains('.')) {
                                intTags.putIfAbsent(output.cvTag, 0)
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearWatchdogFault() {
        watchdogFault = null
    }

    fun updatePidTuning(loopTag: String, kp: Float, ki: Float, kd: Float) {
        val safeKp = kp.coerceIn(0f, 10f)
        val safeKi = ki.coerceIn(0f, 5f)
        val safeKd = kd.coerceIn(0f, 5f)
        pidTuningOverrides[loopTag] = Triple(safeKp, safeKi, safeKd)
        pidLoops[loopTag]?.let { current ->
            pidLoops[loopTag] = current.copy(kp = safeKp, ki = safeKi, kd = safeKd)
        }
    }

    fun setInputTag(tag: String, value: Boolean) {
        if (!outputPinAddresses.containsKey(tag)) {
            physicalInputs[tag] = value
            if (!inputPinAddresses.containsKey(tag)) {
                inputPinAddresses[tag] = "I:0/${inputPinAddresses.size}"
            }
        }
        boolTags[tag] = forcedBoolTags[tag] ?: value
    }

    fun setAnalogTag(tag: String, percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        analogTags[tag] = clamped
        if (tag == "Tank_Level" || tag == "Tank_Level_PV") {
            tankLevelExact = clamped.toFloat()
        }
    }

    fun setIntTag(tag: String, value: Int) {
        intTags[tag] = value
        if (tag == "Tank_Level" || tag == "Tank_Level_PV") {
            tankLevelExact = value.coerceIn(0, 100).toFloat()
        }
    }

    fun readNumericTag(tag: String): Int {
        if (tag.contains('.')) {
            val parts = tag.split('.', limit = 2)
            val base = parts[0]
            val member = parts[1]
            when (member) {
                "ACC" -> {
                    timers[base]?.let { return it.accMs.toInt() }
                    counters[base]?.let { return it.acc }
                }
                "PRE" -> {
                    timers[base]?.let { return it.presetMs.toInt() }
                    counters[base]?.let { return it.preset }
                }
                "POS" -> {
                    sequencers[base]?.let { return it.pos }
                    fifos[base]?.let { return it.items.size }
                }
                "COUNT" -> {
                    fifos[base]?.let { return it.items.size }
                }
                "OUT" -> {
                    fifos[base]?.let { return it.lastUnloaded }
                }
                "VAL" -> {
                    sequencers[base]?.let { return it.currentWord }
                }
                "LEN" -> {
                    shiftRegisters[base]?.let { return it.length }
                    sequencers[base]?.let { return it.length }
                }
                "PV" -> pidLoops[base]?.let { return it.pv.roundToInt() }
                "SP" -> pidLoops[base]?.let { return it.sp.roundToInt() }
                "CV" -> pidLoops[base]?.let { return it.cv.roundToInt() }
                "ERR" -> pidLoops[base]?.let { return it.error.roundToInt() }
            }
        }
        return intTags[tag] ?: analogTags[tag] ?: 0
    }

    fun setForce(tag: String, value: Boolean?) {
        if (value == null) {
            forcedBoolTags.remove(tag)
            physicalInputs[tag]?.let { boolTags[tag] = it }
        } else {
            forcedBoolTags[tag] = value
            boolTags[tag] = value
        }
    }

    fun clearAllForces() {
        val previouslyForced = forcedBoolTags.keys.toList()
        forcedBoolTags.clear()
        previouslyForced.forEach { tag ->
            physicalInputs[tag]?.let { boolTags[tag] = it }
        }
    }

    fun readBoolTag(tag: String): Boolean {
        if (tag.contains('.')) {
            val parts = tag.split('.', limit = 2)
            val base = parts[0]
            val member = parts[1]
            timers[base]?.let { t ->
                return when (member) {
                    "EN" -> t.en
                    "TT" -> t.tt
                    "DN" -> t.dn
                    else -> false
                }
            }
            counters[base]?.let { c ->
                return when (member) {
                    "CU" -> c.cu
                    "CD" -> c.cd
                    "DN" -> c.dn
                    else -> false
                }
            }
            shiftRegisters[base]?.let { sr ->
                if (member == "UL") return sr.unloadedBit
                val bitIdx = member.toIntOrNull()
                if (bitIdx != null && bitIdx in sr.bits.indices) return sr.bits[bitIdx]
            }
            sequencers[base]?.let { sq ->
                if (member == "DN") return sq.dn
            }
            fifos[base]?.let { q ->
                return when (member) {
                    "EM" -> q.em
                    "DN" -> q.dn
                    else -> false
                }
            }
        }
        return boolTags[tag] ?: false
    }

    fun evaluateXic(tag: String): Boolean = readBoolTag(tag)

    fun evaluateXio(tag: String): Boolean = !readBoolTag(tag)

    private fun executeOte(tag: String, rungIn: Boolean) {
        boolTags[tag] = rungIn
        outputPinDrivers[tag] = "OTE"
    }

    fun stepScan(deltaMs: Long): PlcSnapshot {
        val inputStart = System.nanoTime()
        latchInputPinsToImageTable()
        val inputNanos = (System.nanoTime() - inputStart).coerceAtLeast(1L)

        val trueInstructions = mutableSetOf<String>()
        val energizedNodes = mutableSetOf<String>()
        val energizedRungs = mutableSetOf<Int>()
        val energizedSubNodes = mutableMapOf<String, MutableSet<String>>()
        val energizedSubRungs = mutableMapOf<String, MutableSet<Int>>()
        val executedRoutines = linkedSetOf(LadderProgram.MAIN_ROUTINE_ID)
        val rungMetrics = linkedMapOf<Int, RungScanMetric>()

        val logicStart = System.nanoTime()
        if (watchdogFault == null) {
            val subroutinesById = program.subroutines.associateBy { it.id }
            val subroutinesByName = program.subroutines.associateBy { it.name }
            val jumpCountHolder = intArrayOf(0)

            executeRoutine(
                routineId = LadderProgram.MAIN_ROUTINE_ID,
                rungs = program.rungs,
                subroutinesById = subroutinesById,
                subroutinesByName = subroutinesByName,
                callStack = mutableSetOf(LadderProgram.MAIN_ROUTINE_ID),
                callDepth = 0,
                jumpCountHolder = jumpCountHolder,
                deltaMs = deltaMs,
                trueInstructions = trueInstructions,
                mainEnergizedNodes = energizedNodes,
                mainEnergizedRungs = energizedRungs,
                subEnergizedNodes = energizedSubNodes,
                subEnergizedRungs = energizedSubRungs,
                executedRoutines = executedRoutines,
                mainRungMetrics = rungMetrics
            )
        }
        val logicNanos = (System.nanoTime() - logicStart).coerceAtLeast(1L)

        val outputStart = System.nanoTime()
        applyOutputForces()
        if (watchdogFault == null && deltaMs > 0L) {
            stepPlantPhysics(deltaMs)
        }
        val pinStatuses = buildIoPinSnapshot()
        val outputNanos = (System.nanoTime() - outputStart).coerceAtLeast(1L)

        val totalNanos = inputNanos + logicNanos + outputNanos
        if (totalNanos > peakTotalScanNanos) {
            peakTotalScanNanos = totalNanos
        }

        scanCount += 1L
        return PlcSnapshot(
            boolTags = boolTags.toMap(),
            timers = timers.toMap(),
            counters = counters.toMap(),
            analogTags = analogTags.toMap(),
            intTags = intTags.toMap(),
            ioPins = pinStatuses,
            forcedBoolTags = forcedBoolTags.toMap(),
            trueInstructionIds = trueInstructions,
            energizedNodeIds = energizedNodes,
            energizedRungIndices = energizedRungs,
            scanCount = scanCount,
            diagnostics = PlcScanDiagnostics(
                inputScanNanos = inputNanos,
                logicScanNanos = logicNanos,
                outputScanNanos = outputNanos,
                totalScanNanos = totalNanos,
                peakTotalScanNanos = peakTotalScanNanos,
                scanPeriodMs = if (deltaMs > 0L) deltaMs else 50L,
                rungMetrics = rungMetrics
            ),
            shiftRegisters = shiftRegisters.toMap(),
            sequencers = sequencers.toMap(),
            fifos = fifos.toMap(),
            pidLoops = pidLoops.toMap(),
            watchdogFault = watchdogFault,
            executedRoutineIds = executedRoutines,
            energizedSubroutineNodes = energizedSubNodes.mapValues { it.value.toSet() },
            energizedSubroutineRungs = energizedSubRungs.mapValues { it.value.toSet() }
        )
    }

    private fun executeRoutine(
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
                                if (callDepth >= MAX_JSR_DEPTH || targetRoutine.id in callStack) {
                                    watchdogFault = PlcWatchdogFault(
                                        code = "JSR_STACK_OVERFLOW",
                                        message = "Subroutine call to '${targetRoutine.name}' exceeded safe nesting/recursion depth ($MAX_JSR_DEPTH).",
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
                                if (jumpCountHolder[0] > MAX_JUMPS_PER_SCAN) {
                                    watchdogFault = PlcWatchdogFault(
                                        code = "WATCHDOG_JUMP_LOOP",
                                        message = "Scan watchdog tripped: JMP '${output.targetLabel}' looped more than $MAX_JUMPS_PER_SCAN times in one scan.",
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

    private fun stepPlantPhysics(deltaMs: Long) {
        when (program.processModel) {
            ProcessPlantModel.TANK_FILL -> {
                val dt = (deltaMs.coerceAtLeast(1L) / 1000f)
                val cvPercent = when {
                    "Fill_Valve_CV" in intTags || "Fill_Valve_CV" in analogTags ->
                        readNumericTag("Fill_Valve_CV").coerceIn(0, 100)
                    "Valve_CV" in intTags || "Valve_CV" in analogTags ->
                        readNumericTag("Valve_CV").coerceIn(0, 100)
                    pidLoops.isNotEmpty() ->
                        (pidLoops.values.firstOrNull()?.cv ?: 0f).roundToInt().coerceIn(0, 100)
                    boolTags["Fill_Valve"] == true -> 80
                    else -> 0
                }
                val inflowRate = cvPercent * 0.45f
                val drainExtra = if (boolTags["Drain_Valve"] == true) 32f else 0f
                val outflowRate = 14f + drainExtra
                tankLevelExact = (tankLevelExact + (inflowRate - outflowRate) * dt).coerceIn(0f, 100f)
                val rounded = tankLevelExact.roundToInt().coerceIn(0, 100)
                analogTags["Tank_Level"] = rounded
                if ("Tank_Level" in intTags) {
                    intTags["Tank_Level"] = rounded
                }
                if ("Tank_Level_PV" in intTags || pidLoops.isNotEmpty()) {
                    intTags["Tank_Level_PV"] = rounded
                }
                if ("Tank_Level_PV" in analogTags) {
                    analogTags["Tank_Level_PV"] = rounded
                }
            }
            ProcessPlantModel.CNC_AXIS -> {
                val targetSpeed = if (boolTags["Spindle_Run"] == true) {
                    (analogTags["AO_Pot_1"] ?: 60).coerceIn(0, 100)
                } else {
                    0
                }
                val current = intTags["Spindle_RPM"] ?: 0
                val desiredRpm = targetSpeed * 30
                val delta = ((desiredRpm - current) * 0.25f).roundToInt()
                intTags["Spindle_RPM"] = if (delta == 0 && current != desiredRpm) {
                    desiredRpm
                } else {
                    (current + delta).coerceIn(0, 3000)
                }
            }
            ProcessPlantModel.NONE -> Unit
        }
    }

    private fun countInstructions(nodes: List<LadderNode>): Int =
        nodes.sumOf { node ->
            when (node) {
                is ParallelBranchNode -> node.branches.sumOf { countInstructions(it) }
                else -> 1
            }
        }

    private fun latchInputPinsToImageTable() {
        physicalInputs.forEach { (tag, signal) ->
            boolTags[tag] = signal
        }
        forcedBoolTags.forEach { (tag, forcedSignal) ->
            if (!outputPinAddresses.containsKey(tag)) {
                boolTags[tag] = forcedSignal
            }
        }
        outputPinDrivers.clear()
    }

    private fun applyOutputForces() {
        forcedBoolTags.forEach { (tag, forcedSignal) ->
            if (outputPinAddresses.containsKey(tag) || !physicalInputs.containsKey(tag)) {
                boolTags[tag] = forcedSignal
                if (outputPinAddresses.containsKey(tag)) {
                    outputPinDrivers[tag] = "FRC"
                }
            }
        }
    }

    private fun buildIoPinSnapshot(): Map<String, IoPinStatus> {
        val pins = linkedMapOf<String, IoPinStatus>()
        inputPinAddresses.forEach { (tag, address) ->
            val forced = tag in forcedBoolTags
            pins[tag] = IoPinStatus(
                address = address,
                tag = tag,
                direction = IoPinDirection.INPUT,
                isHigh = boolTags[tag] == true,
                drivenBy = if (forced) "FRC" else "FIELD",
                isForced = forced
            )
        }
        outputPinAddresses.forEach { (tag, address) ->
            val forced = tag in forcedBoolTags
            pins[tag] = IoPinStatus(
                address = address,
                tag = tag,
                direction = IoPinDirection.OUTPUT,
                isHigh = boolTags[tag] == true,
                drivenBy = outputPinDrivers[tag],
                isForced = forced
            )
        }
        return pins
    }

    private fun evaluateSequence(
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

    private fun executeOutput(
        output: OutputInstruction,
        rungIn: Boolean,
        deltaMs: Long
    ) {
        when (output) {
            is OteNode -> executeOte(output.tag, rungIn)
            is OtlNode -> {
                if (rungIn) {
                    boolTags[output.tag] = true
                    outputPinDrivers[output.tag] = "OTL"
                }
            }
            is OtuNode -> {
                if (rungIn) {
                    boolTags[output.tag] = false
                    outputPinDrivers[output.tag] = "OTU"
                }
            }
            is TonNode -> {
                val current = timers[output.tag] ?: TimerData(presetMs = output.presetMs)
                val updated = if (rungIn) {
                    val nextAcc = (current.accMs + deltaMs).coerceAtMost(output.presetMs)
                    val done = nextAcc >= output.presetMs
                    TimerData(
                        presetMs = output.presetMs,
                        accMs = nextAcc,
                        en = true,
                        tt = !done,
                        dn = done,
                        isRetentive = false
                    )
                } else {
                    TimerData(
                        presetMs = output.presetMs,
                        accMs = 0L,
                        en = false,
                        tt = false,
                        dn = false,
                        isRetentive = false
                    )
                }
                timers[output.tag] = updated
            }
            is TofNode -> {
                val current = timers[output.tag] ?: TimerData(presetMs = output.presetMs)
                val updated = if (rungIn) {
                    TimerData(
                        presetMs = output.presetMs,
                        accMs = 0L,
                        en = true,
                        tt = false,
                        dn = true,
                        isRetentive = false
                    )
                } else {
                    if (current.en || current.tt) {
                        val nextAcc = (current.accMs + deltaMs).coerceAtMost(output.presetMs)
                        val done = nextAcc < output.presetMs
                        TimerData(
                            presetMs = output.presetMs,
                            accMs = nextAcc,
                            en = false,
                            tt = done,
                            dn = done,
                            isRetentive = false
                        )
                    } else {
                        TimerData(
                            presetMs = output.presetMs,
                            accMs = current.accMs,
                            en = false,
                            tt = false,
                            dn = false,
                            isRetentive = false
                        )
                    }
                }
                timers[output.tag] = updated
            }
            is RtoNode -> {
                val current = timers[output.tag] ?: TimerData(presetMs = output.presetMs, isRetentive = true)
                val updated = if (rungIn) {
                    val nextAcc = (current.accMs + deltaMs).coerceAtMost(output.presetMs)
                    val done = nextAcc >= output.presetMs
                    TimerData(
                        presetMs = output.presetMs,
                        accMs = nextAcc,
                        en = true,
                        tt = !done,
                        dn = done,
                        isRetentive = true
                    )
                } else {
                    val done = current.accMs >= output.presetMs
                    TimerData(
                        presetMs = output.presetMs,
                        accMs = current.accMs,
                        en = false,
                        tt = false,
                        dn = done,
                        isRetentive = true
                    )
                }
                timers[output.tag] = updated
            }
            is CtuNode -> {
                val current = counters[output.tag] ?: CounterData(preset = output.presetCount)
                val risingEdge = rungIn && !current.prevRungIn
                val nextAcc = if (risingEdge) current.acc + 1 else current.acc
                counters[output.tag] = current.copy(
                    preset = output.presetCount,
                    acc = nextAcc,
                    cu = rungIn,
                    dn = nextAcc >= output.presetCount,
                    prevRungIn = rungIn
                )
            }
            is CtdNode -> {
                val current = counters[output.tag] ?: CounterData(preset = output.presetCount)
                val risingEdge = rungIn && !current.prevCountDownIn
                val nextAcc = if (risingEdge) current.acc - 1 else current.acc
                counters[output.tag] = current.copy(
                    preset = output.presetCount,
                    acc = nextAcc,
                    cd = rungIn,
                    dn = nextAcc >= output.presetCount,
                    prevCountDownIn = rungIn
                )
            }
            is ResNode -> {
                if (rungIn) {
                    timers[output.tag]?.let { t ->
                        timers[output.tag] = TimerData(presetMs = t.presetMs, isRetentive = t.isRetentive)
                    }
                    counters[output.tag]?.let { c ->
                        counters[output.tag] = c.copy(acc = 0, cu = false, cd = false, dn = false)
                    }
                    shiftRegisters[output.tag]?.let { sr ->
                        shiftRegisters[output.tag] = sr.copy(
                            bits = List(sr.length) { false },
                            unloadedBit = false
                        )
                        intTags[output.tag] = 0
                        boolTags["${output.tag}.UL"] = false
                    }
                    sequencers[output.tag]?.let { sq ->
                        sequencers[output.tag] = sq.copy(pos = 0, currentWord = 0, dn = false)
                    }
                    fifos[output.tag]?.let { q ->
                        fifos[output.tag] = q.copy(items = emptyList(), lastUnloaded = 0, em = true, dn = false)
                    }
                    pidLoops[output.tag]?.let { p ->
                        pidLoops[output.tag] = p.copy(cv = 0f, error = 0f, integral = 0f, derivative = 0f)
                    }
                }
            }
            is MovNode -> {
                if (rungIn) {
                    val valueToMove = output.sourceTag?.let(::readNumericTag) ?: output.sourceLiteral
                    writeNumericTag(output.destTag, valueToMove)
                }
            }
            is MathNode -> {
                if (rungIn) {
                    val a = output.sourceATag?.let(::readNumericTag) ?: output.sourceALiteral
                    val b = output.sourceBTag?.let(::readNumericTag) ?: output.sourceBLiteral
                    val result: Int? = when (output.op) {
                        MathOp.ADD -> a + b
                        MathOp.SUB -> a - b
                        MathOp.MUL -> a * b
                        MathOp.DIV -> if (b != 0) a / b else null
                    }
                    if (result != null) {
                        writeNumericTag(output.destTag, result)
                    }
                }
            }
            is BslNode -> {
                val len = output.length.coerceIn(1, 16)
                val current = shiftRegisters[output.arrayTag]
                    ?: ShiftRegisterData(bits = List(len) { false }, length = len)
                val risingEdge = rungIn && !current.prevRungIn
                if (risingEdge) {
                    val normalizedBits = if (current.bits.size == len) current.bits else List(len) { idx ->
                        current.bits.getOrElse(idx) { false }
                    }
                    val unloaded = normalizedBits.lastOrNull() ?: false
                    val newBit = readBoolTag(output.bitTag)
                    val nextBits = listOf(newBit) + normalizedBits.dropLast(1)
                    var packed = 0
                    nextBits.forEachIndexed { idx, isSet ->
                        if (isSet) packed = packed or (1 shl idx)
                    }
                    shiftRegisters[output.arrayTag] = current.copy(
                        bits = nextBits,
                        length = len,
                        unloadedBit = unloaded,
                        prevRungIn = true
                    )
                    intTags[output.arrayTag] = packed
                    boolTags["${output.arrayTag}.UL"] = unloaded
                } else {
                    shiftRegisters[output.arrayTag] = current.copy(prevRungIn = rungIn)
                }
            }
            is SqoNode -> {
                val safeSteps = output.steps.ifEmpty { listOf(1, 2, 4, 8) }
                val current = sequencers[output.sequencerTag]
                    ?: SequencerData(length = safeSteps.size, pos = 0, mask = output.mask, steps = safeSteps)
                val risingEdge = rungIn && !current.prevRungIn
                if (risingEdge) {
                    val nextPos = if (current.pos <= 0 || current.pos >= safeSteps.size) 1 else current.pos + 1
                    val word = (safeSteps[nextPos - 1]) and output.mask
                    val done = nextPos >= safeSteps.size
                    sequencers[output.sequencerTag] = current.copy(
                        length = safeSteps.size,
                        pos = nextPos,
                        mask = output.mask,
                        steps = safeSteps,
                        currentWord = word,
                        dn = done,
                        prevRungIn = true
                    )
                    writeNumericTag(output.destTag, word)
                } else {
                    sequencers[output.sequencerTag] = current.copy(
                        length = safeSteps.size,
                        mask = output.mask,
                        steps = safeSteps,
                        prevRungIn = rungIn
                    )
                }
            }
            is FflNode -> {
                val cap = output.capacity.coerceIn(1, 16)
                val current = fifos[output.fifoTag] ?: FifoData(capacity = cap)
                val risingEdge = rungIn && !current.prevLoadIn
                val nextItems = if (risingEdge && current.items.size < cap) {
                    current.items + readNumericTag(output.sourceTag)
                } else {
                    current.items
                }
                fifos[output.fifoTag] = current.copy(
                    capacity = cap,
                    items = nextItems,
                    em = nextItems.isEmpty(),
                    dn = nextItems.size >= cap,
                    prevLoadIn = rungIn
                )
            }
            is FfuNode -> {
                val cap = output.capacity.coerceIn(1, 16)
                val current = fifos[output.fifoTag] ?: FifoData(capacity = cap)
                val risingEdge = rungIn && !current.prevUnloadIn
                if (risingEdge && current.items.isNotEmpty()) {
                    val popped = current.items.first()
                    val nextItems = current.items.drop(1)
                    writeNumericTag(output.destTag, popped)
                    fifos[output.fifoTag] = current.copy(
                        capacity = cap,
                        items = nextItems,
                        lastUnloaded = popped,
                        em = nextItems.isEmpty(),
                        dn = nextItems.size >= cap,
                        prevUnloadIn = true
                    )
                } else {
                    fifos[output.fifoTag] = current.copy(
                        capacity = cap,
                        em = current.items.isEmpty(),
                        dn = current.items.size >= cap,
                        prevUnloadIn = rungIn
                    )
                }
            }
            is PidNode -> {
                val prev = pidLoops[output.loopTag] ?: PidData(kp = output.kp, ki = output.ki, kd = output.kd)
                val (kp, ki, kd) = pidTuningOverrides[output.loopTag] ?: Triple(output.kp, output.ki, output.kd)
                val pv = readNumericTag(output.pvTag).toFloat()
                val sp = readNumericTag(output.spTag).toFloat()
                val dt = (deltaMs.coerceAtLeast(1L) / 1000f)

                if (rungIn) {
                    val error = sp - pv
                    val deriv = if (scanCount > 0L) (error - prev.error) / dt else 0f
                    val candidateIntegral = prev.integral + error * dt
                    val rawOutput = kp * error + ki * candidateIntegral + kd * deriv
                    // Anti-windup: only integrate when output is not saturated in error's direction
                    val saturatedHigh = rawOutput > 100f && error > 0f
                    val saturatedLow = rawOutput < 0f && error < 0f
                    val nextIntegral = if (saturatedHigh || saturatedLow) {
                        prev.integral
                    } else {
                        candidateIntegral.coerceIn(-250f, 250f)
                    }
                    val cv = (kp * error + ki * nextIntegral + kd * deriv).coerceIn(0f, 100f)
                    writeNumericTag(output.cvTag, cv.roundToInt())
                    pidLoops[output.loopTag] = PidData(
                        pv = pv,
                        sp = sp,
                        cv = cv,
                        error = error,
                        integral = nextIntegral,
                        derivative = deriv,
                        kp = kp,
                        ki = ki,
                        kd = kd
                    )
                } else {
                    writeNumericTag(output.cvTag, 0)
                    pidLoops[output.loopTag] = prev.copy(
                        pv = pv,
                        sp = sp,
                        cv = 0f,
                        error = sp - pv,
                        integral = 0f,
                        derivative = 0f,
                        kp = kp,
                        ki = ki,
                        kd = kd
                    )
                }
            }
            is JsrNode, is SbrNode, is LblNode, is JmpNode -> Unit
        }
    }

    private fun writeNumericTag(tag: String, value: Int) {
        if (analogTags.containsKey(tag) && !intTags.containsKey(tag)) {
            analogTags[tag] = value.coerceIn(0, 100)
        } else {
            intTags[tag] = value
            if (analogTags.containsKey(tag)) {
                analogTags[tag] = value.coerceIn(0, 100)
            }
        }
        if (tag == "Tank_Level" || tag == "Tank_Level_PV") {
            tankLevelExact = value.coerceIn(0, 100).toFloat()
        }
    }

    companion object {
        const val MAX_JSR_DEPTH = 8
        const val MAX_JUMPS_PER_SCAN = 64
    }
}
