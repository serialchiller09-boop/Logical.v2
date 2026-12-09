package com.logicalladder.plc

import kotlin.math.roundToInt

internal fun PlcScanEngine.stepPlantPhysics(deltaMs: Long) {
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

internal fun PlcScanEngine.countInstructions(nodes: List<LadderNode>): Int =
    nodes.sumOf { node ->
        when (node) {
            is ParallelBranchNode -> node.branches.sumOf { countInstructions(it) }
            else -> 1
        }
    }

internal fun PlcScanEngine.latchInputPinsToImageTable() {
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

internal fun PlcScanEngine.applyOutputForces() {
    forcedBoolTags.forEach { (tag, forcedSignal) ->
        if (outputPinAddresses.containsKey(tag) || !physicalInputs.containsKey(tag)) {
            boolTags[tag] = forcedSignal
            if (outputPinAddresses.containsKey(tag)) {
                outputPinDrivers[tag] = "FRC"
            }
        }
    }
}

internal fun PlcScanEngine.buildIoPinSnapshot(): Map<String, IoPinStatus> {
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
