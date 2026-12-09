package com.logicalladder.plc

import kotlin.math.roundToInt

/**
 * Core PLC ladder logic scan engine implementing the 3-phase Rockwell-style scan cycle:
 * 1. Input Scan: Latch physical input pin states (and any active I/O forces) into the Input Image Table.
 * 2. Logic Scan: Evaluate routines (MainRoutine + JSR subroutines, JMP/LBL, OSR/OSF/ONS,
 *    compare/limit, timers, counters, MOV/Math, BSL, SQO, FFL/FFU, PID) with scan watchdog bounds.
 * 3. Output Scan: Apply output forces, drive physical output pin statuses, and step coupled plant physics.
 */
class PlcScanEngine(
    internal val program: LadderProgram,
    ioControls: List<IoControlSpec>
) {
    internal val physicalInputs = mutableMapOf<String, Boolean>()
    internal val boolTags = mutableMapOf<String, Boolean>()
    internal val forcedBoolTags = mutableMapOf<String, Boolean>()
    internal val osrStorageBits = mutableMapOf<String, Boolean>()
    internal val osfStorageBits = mutableMapOf<String, Boolean>()
    internal val onsStorageBits = mutableMapOf<String, Boolean>()
    internal val timers = mutableMapOf<String, TimerData>()
    internal val counters = mutableMapOf<String, CounterData>()
    internal val analogTags = mutableMapOf<String, Int>()
    internal val intTags = mutableMapOf<String, Int>()
    internal val shiftRegisters = mutableMapOf<String, ShiftRegisterData>()
    internal val sequencers = mutableMapOf<String, SequencerData>()
    internal val fifos = mutableMapOf<String, FifoData>()
    internal val pidLoops = mutableMapOf<String, PidData>()
    internal val pidTuningOverrides = mutableMapOf<String, Triple<Float, Float, Float>>()

    internal val inputPinAddresses = linkedMapOf<String, String>()
    internal val outputPinAddresses = linkedMapOf<String, String>()
    internal val outputPinDrivers = mutableMapOf<String, String>()

    internal var scanCount: Long = 0L
    internal var peakTotalScanNanos: Long = 0L
    internal var watchdogFault: PlcWatchdogFault? = null
    internal var tankLevelExact: Float = 25f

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

    companion object {
        const val MAX_JSR_DEPTH = 8
        const val MAX_JUMPS_PER_SCAN = 64
    }
}
