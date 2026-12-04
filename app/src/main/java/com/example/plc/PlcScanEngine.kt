package com.example.plc

/**
 * Core PLC ladder logic scan engine implementing the 3-phase Rockwell-style scan cycle:
 * 1. Input Scan: Latch physical input pin states (and any active I/O forces) into the Input Image Table.
 * 2. Logic Scan: Evaluate rungs left-to-right, top-to-bottom (XIC, XIO, OSR, GRT, LES, branches)
 *    and execute output instructions (OTE, OTL, OTU, TON, TOF, RTO, CTU, CTD, RES).
 * 3. Output Scan: Apply output forces and drive physical output pin statuses from the Output Image Table.
 */
class PlcScanEngine(
    private val program: LadderProgram,
    ioControls: List<IoControlSpec>
) {
    private val physicalInputs = mutableMapOf<String, Boolean>()
    private val boolTags = mutableMapOf<String, Boolean>()
    private val forcedBoolTags = mutableMapOf<String, Boolean>()
    private val osrStorageBits = mutableMapOf<String, Boolean>()
    private val timers = mutableMapOf<String, TimerData>()
    private val counters = mutableMapOf<String, CounterData>()
    private val analogTags = mutableMapOf<String, Int>()
    private val intTags = mutableMapOf<String, Int>()

    private val inputPinAddresses = linkedMapOf<String, String>()
    private val outputPinAddresses = linkedMapOf<String, String>()
    private val outputPinDrivers = mutableMapOf<String, String>()

    private var scanCount: Long = 0L
    private var peakTotalScanNanos: Long = 0L

    init {
        reset(ioControls)
    }

    fun reset(ioControls: List<IoControlSpec>) {
        physicalInputs.clear()
        boolTags.clear()
        forcedBoolTags.clear()
        osrStorageBits.clear()
        timers.clear()
        counters.clear()
        analogTags.clear()
        intTags.clear()
        inputPinAddresses.clear()
        outputPinAddresses.clear()
        outputPinDrivers.clear()
        scanCount = 0L
        peakTotalScanNanos = 0L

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

        // Register output pins for discrete outputs in initialBoolTags and ladder rungs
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

        program.rungs.forEach { rung ->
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
                    is ResNode -> Unit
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
                }
            }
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
        analogTags[tag] = percent.coerceIn(0, 100)
    }

    fun setIntTag(tag: String, value: Int) {
        intTags[tag] = value
    }

    fun readNumericTag(tag: String): Int {
        if (tag.contains('.')) {
            val parts = tag.split('.', limit = 2)
            val base = parts[0]
            val member = parts[1]
            if (member == "ACC") {
                timers[base]?.let { return it.accMs.toInt() }
                counters[base]?.let { return it.acc }
            } else if (member == "PRE") {
                timers[base]?.let { return it.presetMs.toInt() }
                counters[base]?.let { return it.preset }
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
        }
        return boolTags[tag] ?: false
    }

    /**
     * XIC (Examine If Closed): True when the addressed bit is 1 (closed/active).
     */
    fun evaluateXic(tag: String): Boolean = readBoolTag(tag)

    /**
     * XIO (Examine If Open): True when the addressed bit is 0 (open/inactive).
     */
    fun evaluateXio(tag: String): Boolean = !readBoolTag(tag)

    /**
     * OTE (Output Energize): Non-retentive coil that drives the output bit/pin HIGH when rung
     * continuity is true and actively clears it LOW when rung continuity is false.
     */
    private fun executeOte(tag: String, rungIn: Boolean) {
        boolTags[tag] = rungIn
        outputPinDrivers[tag] = "OTE"
    }

    fun stepScan(deltaMs: Long): PlcSnapshot {
        // Phase 1: Input Scan — latch field input pins & forced inputs into Input Image Table
        val inputStart = System.nanoTime()
        latchInputPinsToImageTable()
        val inputNanos = (System.nanoTime() - inputStart).coerceAtLeast(1L)

        val trueInstructions = mutableSetOf<String>()
        val energizedNodes = mutableSetOf<String>()
        val energizedRungs = mutableSetOf<Int>()
        val rungMetrics = linkedMapOf<Int, RungScanMetric>()

        // Phase 2: Logic Scan — evaluate each rung and update Output Image Table
        val logicStart = System.nanoTime()
        for (rung in program.rungs) {
            val rungStart = System.nanoTime()
            val rungPower = evaluateSequence(
                nodes = rung.inputs,
                incomingPower = true,
                trueInstructions = trueInstructions,
                energizedNodes = energizedNodes
            )

            if (rungPower) {
                energizedRungs.add(rung.index)
            }

            for (output in rung.outputs) {
                if (rungPower) {
                    energizedNodes.add(output.id)
                    trueInstructions.add(output.id)
                }
                executeOutput(output, rungPower, deltaMs)
            }
            val rungNanos = (System.nanoTime() - rungStart).coerceAtLeast(1L)
            rungMetrics[rung.index] = RungScanMetric(
                rungIndex = rung.index,
                durationNanos = rungNanos,
                instructionCount = countInstructions(rung.inputs) + rung.outputs.size,
                isEnergized = rungPower
            )
        }
        val logicNanos = (System.nanoTime() - logicStart).coerceAtLeast(1L)

        // Phase 3: Output Scan — apply output forces & drive physical I/O pin status map
        val outputStart = System.nanoTime()
        applyOutputForces()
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
            )
        )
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
                        // Rockwell circular wrap-around Limit Test when Low > High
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
            is OteNode -> {
                executeOte(output.tag, rungIn)
            }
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
                    // Retentive timer preserves ACC and DN when rung drops false; cleared only by RES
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
                        timers[output.tag] = TimerData(
                            presetMs = t.presetMs,
                            isRetentive = t.isRetentive
                        )
                    }
                    counters[output.tag]?.let { c ->
                        counters[output.tag] = c.copy(
                            acc = 0,
                            cu = false,
                            cd = false,
                            dn = false
                        )
                    }
                }
            }
            is MovNode -> {
                if (rungIn) {
                    val valueToMove = output.sourceTag?.let(::readNumericTag) ?: output.sourceLiteral
                    if (analogTags.containsKey(output.destTag) && !intTags.containsKey(output.destTag)) {
                        analogTags[output.destTag] = valueToMove.coerceIn(0, 100)
                    } else {
                        intTags[output.destTag] = valueToMove
                    }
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
                        if (analogTags.containsKey(output.destTag) && !intTags.containsKey(output.destTag)) {
                            analogTags[output.destTag] = result.coerceIn(0, 100)
                        } else {
                            intTags[output.destTag] = result
                        }
                    }
                }
            }
        }
    }
}
