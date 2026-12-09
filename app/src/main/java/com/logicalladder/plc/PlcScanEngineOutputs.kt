package com.logicalladder.plc

import kotlin.math.roundToInt

internal fun PlcScanEngine.executeOutput(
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

internal fun PlcScanEngine.writeNumericTag(tag: String, value: Int) {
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

internal fun PlcScanEngine.executeOte(tag: String, rungIn: Boolean) {
    boolTags[tag] = rungIn
    outputPinDrivers[tag] = "OTE"
}

