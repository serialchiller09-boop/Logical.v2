package com.logicalladder.plc

import java.util.Locale

enum class MachineScenario(val label: String, val subtitle: String) {
    AUTO("Auto", "Auto-matches machine to tags"),
    CONVEYOR("Conveyor", "Belt & fault jam gate"),
    SORTING_DIVERTER("Diverter", "Splits crates Lane A / Lane B"),
    BOTTLING_LINE("Bottling", "Fill nozzle & overflow alarm"),
    TRAFFIC_SIGNAL("Traffic", "Red / Amber / Green intersection"),
    PALLETIZER("Palletizer", "Counts crates onto pallet"),
    TIMED_PRESS("Press", "Retentive press & charge bar"),
    TANK_FILL("Tank PID", "Closed-loop level PV / SP / CV"),
    CNC_STATION("CNC Mill", "Spindle, coolant & tool turret")
}

enum class MachineVisualMode {
    CONVEYOR_LINE,
    SORTING_DIVERTER,
    BOTTLING_LINE,
    TRAFFIC_SIGNAL,
    TIMER_STATION,
    PALLETIZER,
    TANK_FILL,
    CNC_STATION
}

data class MachineVisualState(
    val mode: MachineVisualMode,
    val scenarioUsed: MachineScenario,
    val machineTitle: String,
    val statusHeadline: String,
    val isRunning: Boolean,
    val isDone: Boolean,
    val hasFault: Boolean,
    val faultReason: String? = null,
    val progressFraction: Float,
    val counterCurrent: Int = 0,
    val counterPreset: Int = 0,
    val timerAccMs: Long = 0L,
    val timerPresetMs: Long = 0L,
    val timerTiming: Boolean = false,
    val timerRetentive: Boolean = false,
    val diverterToLaneB: Boolean = false,
    val trafficGreen: Boolean = false,
    val trafficAmber: Boolean = false,
    val trafficRed: Boolean = true,
    val speedPercent: Int = 60,
    val activeOutputTags: List<String> = emptyList(),
    val processValue: Float = 0f,
    val setpointValue: Float = 50f,
    val controlOutput: Float = 0f,
    val currentToolSlot: Int = 1,
    val spindleRunning: Boolean = false,
    val coolantActive: Boolean = false
)

object MachineVisualizerMapper {

    private val faultTagNames = setOf(
        "Fault_Lamp",
        "Alarm_Lamp",
        "Alarm_Beacon",
        "Service_Due",
        "Fault_Latched",
        "LED_A1",
        "LED_A2",
        "Overload_Trip",
        "Fault"
    )

    private val diverterGateTags = setOf(
        "Diverter_Gate",
        "Lane_B",
        "Divert_Cmd",
        "Override_Sw",
        "Valve_Open",
        "LED_G2",
        "LED_G3"
    )

    private val preferredRunTagOrder = listOf(
        "Motor_Run",
        "Conveyor_Run",
        "Pump_Run",
        "Press_Enable",
        "Press_Clamp",
        "Cool_Fan",
        "Fan_Run",
        "Valve_Open",
        "Pilot_Lamp",
        "Conveyor_Ready",
        "Pump_Enable",
        "Press_Solenoid",
        "Jog_Motor",
        "Cycle_Active",
        "Cycle_Complete",
        "Pallet_Full",
        "Batch_Done",
        "LED_G1",
        "LED_G2",
        "LED_G3",
        "LED_G4",
        "LED_G5",
        "LED_G6"
    )

    fun map(
        snapshot: PlcSnapshot,
        programTags: List<String> = emptyList(),
        hasValidationErrors: Boolean = false,
        scenario: MachineScenario = MachineScenario.AUTO
    ): MachineVisualState {
        val outputTags = snapshot.ioPins.values
            .filter { it.direction == IoPinDirection.OUTPUT && it.isHigh }
            .map { it.tag }

        val activePreferred = preferredRunTagOrder.filter { snapshot.boolTags[it] == true }
        val activeOutputs = (outputTags + activePreferred)
            .distinct()
            .filterNot { it in faultTagNames }

        val activeFaultTags = faultTagNames.filter { snapshot.boolTags[it] == true }
        val eStopOpen = snapshot.boolTags["Stop_NC"] == false || snapshot.boolTags["Guard_Closed"] == false
        val hasFault = hasValidationErrors || activeFaultTags.isNotEmpty()

        val faultReason = when {
            hasValidationErrors -> "LOGIC ERROR ON RUNG"
            activeFaultTags.isNotEmpty() -> "${activeFaultTags.first().uppercase(Locale.US)} ACTIVE"
            else -> null
        }

        val analogSpeed = snapshot.analogTags["AO_Pot_1"]
            ?: snapshot.analogTags.values.firstOrNull()
            ?: 60

        val primaryCounter = snapshot.counters.entries.firstOrNull()
        val primaryTimer = snapshot.timers.entries.firstOrNull()

        val allKnownTags = (
            programTags +
                snapshot.boolTags.keys +
                snapshot.timers.keys +
                snapshot.counters.keys +
                snapshot.intTags.keys +
                snapshot.pidLoops.keys
            ).distinct()

        val resolvedScenario = if (scenario != MachineScenario.AUTO) {
            scenario
        } else {
            detectScenario(
                tags = allKnownTags,
                hasCounter = primaryCounter != null,
                hasTimer = primaryTimer != null,
                hasPid = snapshot.pidLoops.isNotEmpty()
            )
        }

        return when (resolvedScenario) {
            MachineScenario.SORTING_DIVERTER -> buildDiverterState(
                snapshot = snapshot,
                activeOutputs = activeOutputs,
                hasFault = hasFault,
                faultReason = faultReason,
                eStopOpen = eStopOpen,
                analogSpeed = analogSpeed
            )

            MachineScenario.BOTTLING_LINE -> buildBottlingState(
                snapshot = snapshot,
                activeOutputs = activeOutputs,
                primaryTimer = primaryTimer,
                primaryCounter = primaryCounter,
                hasFault = hasFault,
                faultReason = faultReason,
                analogSpeed = analogSpeed
            )

            MachineScenario.TRAFFIC_SIGNAL -> buildTrafficState(
                snapshot = snapshot,
                activeOutputs = activeOutputs,
                primaryTimer = primaryTimer,
                hasFault = hasFault,
                faultReason = faultReason,
                eStopOpen = eStopOpen,
                analogSpeed = analogSpeed
            )

            MachineScenario.PALLETIZER -> buildPalletizerState(
                activeOutputs = activeOutputs,
                primaryCounter = primaryCounter,
                hasFault = hasFault,
                faultReason = faultReason,
                analogSpeed = analogSpeed
            )

            MachineScenario.TIMED_PRESS -> buildTimerStationState(
                activeOutputs = activeOutputs,
                primaryTimer = primaryTimer,
                hasFault = hasFault,
                faultReason = faultReason,
                analogSpeed = analogSpeed
            )

            MachineScenario.TANK_FILL -> buildTankFillState(
                snapshot = snapshot,
                activeOutputs = activeOutputs,
                hasFault = hasFault,
                faultReason = faultReason,
                eStopOpen = eStopOpen,
                analogSpeed = analogSpeed
            )

            MachineScenario.CNC_STATION -> buildCncStationState(
                snapshot = snapshot,
                activeOutputs = activeOutputs,
                hasFault = hasFault,
                faultReason = faultReason,
                eStopOpen = eStopOpen,
                analogSpeed = analogSpeed
            )

            MachineScenario.CONVEYOR, MachineScenario.AUTO -> buildConveyorState(
                snapshot = snapshot,
                programTags = programTags,
                activeOutputs = activeOutputs,
                hasFault = hasFault,
                faultReason = faultReason,
                eStopOpen = eStopOpen,
                analogSpeed = analogSpeed
            )
        }
    }

    private fun detectScenario(
        tags: List<String>,
        hasCounter: Boolean,
        hasTimer: Boolean,
        hasPid: Boolean
    ): MachineScenario {
        val joined = tags.joinToString("|").lowercase(Locale.US)
        return when {
            hasPid || "tank_" in joined || "pid_" in joined || "level_pv" in joined -> MachineScenario.TANK_FILL
            "cnc" in joined || "spindle" in joined || "tool_cmd" in joined || "turret" in joined -> MachineScenario.CNC_STATION
            "bottle" in joined || "fill_" in joined || "valve" in joined -> MachineScenario.BOTTLING_LINE
            "traffic" in joined || "green_tmr" in joined || "intersection" in joined -> MachineScenario.TRAFFIC_SIGNAL
            "divert" in joined || "lane_b" in joined || "override_sw" in joined -> MachineScenario.SORTING_DIVERTER
            hasCounter -> MachineScenario.PALLETIZER
            hasTimer -> MachineScenario.TIMED_PRESS
            else -> MachineScenario.CONVEYOR
        }
    }

    private fun buildConveyorState(
        snapshot: PlcSnapshot,
        programTags: List<String>,
        activeOutputs: List<String>,
        hasFault: Boolean,
        faultReason: String?,
        eStopOpen: Boolean,
        analogSpeed: Int
    ): MachineVisualState {
        val anyProgramOutput = programTags.any {
            it !in faultTagNames &&
                snapshot.boolTags[it] == true &&
                snapshot.ioPins[it]?.direction != IoPinDirection.INPUT
        }
        val driveActive = activeOutputs.isNotEmpty() || anyProgramOutput
        val moving = driveActive && !hasFault
        val headline = when {
            hasFault -> "Jam Gate Closed • ${faultReason ?: "Check Alarm"}"
            eStopOpen && !driveActive -> "Safety Open (Stop_NC = 0) • Belt Halted"
            moving -> "${activeOutputs.firstOrNull() ?: "Drive"} Running • Belt Active"
            else -> "Standby — Press Start or toggle input"
        }
        return MachineVisualState(
            mode = MachineVisualMode.CONVEYOR_LINE,
            scenarioUsed = MachineScenario.CONVEYOR,
            machineTitle = "PLANT CONVEYOR",
            statusHeadline = headline,
            isRunning = moving,
            isDone = moving,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = if (moving) 1f else 0f,
            speedPercent = analogSpeed.coerceIn(15, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildDiverterState(
        snapshot: PlcSnapshot,
        activeOutputs: List<String>,
        hasFault: Boolean,
        faultReason: String?,
        eStopOpen: Boolean,
        analogSpeed: Int
    ): MachineVisualState {
        val beltOn = activeOutputs.isNotEmpty() || snapshot.boolTags["Auto_Run"] == true
        val divertOn = diverterGateTags.any { snapshot.boolTags[it] == true } ||
            activeOutputs.size >= 2 ||
            (snapshot.analogTags["AO_Pot_1"] ?: 0) > 50
        val moving = beltOn && !hasFault
        val headline = when {
            hasFault -> "Diverter Stalled • ${faultReason ?: "Fault Active"}"
            eStopOpen && !beltOn -> "E-Stop Open • Diverter Halted"
            moving && divertOn -> "Routing Crates -> Lane B (Divert ON)"
            moving -> "Routing Crates -> Lane A (Straight)"
            divertOn -> "Gate Set to Lane B • Waiting for Belt"
            else -> "Standby — Energize belt or toggle diverter"
        }
        return MachineVisualState(
            mode = MachineVisualMode.SORTING_DIVERTER,
            scenarioUsed = MachineScenario.SORTING_DIVERTER,
            machineTitle = "SORTING DIVERTER",
            statusHeadline = headline,
            isRunning = moving,
            isDone = moving && divertOn,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = if (divertOn) 1f else 0f,
            diverterToLaneB = divertOn,
            speedPercent = analogSpeed.coerceIn(15, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildBottlingState(
        snapshot: PlcSnapshot,
        activeOutputs: List<String>,
        primaryTimer: Map.Entry<String, TimerData>?,
        primaryCounter: Map.Entry<String, CounterData>?,
        hasFault: Boolean,
        faultReason: String?,
        analogSpeed: Int
    ): MachineVisualState {
        val tmr = primaryTimer?.value
        val cnt = primaryCounter?.value
        val timerFrac = tmr?.let {
            (it.accMs.toFloat() / it.presetMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        }
        val potFrac = (snapshot.analogTags["AO_Pot_1"] ?: 0).coerceIn(0, 100) / 100f
        val fillFrac = when {
            timerFrac != null && (tmr.tt || tmr.dn || tmr.accMs > 0L) -> timerFrac
            activeOutputs.isNotEmpty() -> 0.85f
            potFrac > 0.05f -> potFrac
            else -> 0f
        }
        val isFilling = (tmr?.tt == true) || activeOutputs.isNotEmpty()
        val isDone = (tmr?.dn == true) || (cnt?.dn == true)
        val countText = cnt?.let { " • Batch ${it.acc}/${it.preset}" }.orEmpty()
        val headline = when {
            hasFault -> "Fill Valve Fault • ${faultReason ?: "Overflow Alarm"}"
            cnt?.dn == true -> "Batch Full (${cnt.acc}/${cnt.preset}) • Ready to Reset"
            tmr?.dn == true -> "Bottle Filled 100%$countText"
            tmr?.tt == true -> "Filling Bottle ${(fillFrac * 100).toInt()}%$countText"
            activeOutputs.isNotEmpty() -> "Nozzle Open • Line Active$countText"
            else -> "Waiting at Fill Nozzle$countText"
        }
        return MachineVisualState(
            mode = MachineVisualMode.BOTTLING_LINE,
            scenarioUsed = MachineScenario.BOTTLING_LINE,
            machineTitle = "BOTTLING LINE",
            statusHeadline = headline,
            isRunning = isFilling && !hasFault,
            isDone = isDone,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = fillFrac,
            counterCurrent = cnt?.acc ?: 0,
            counterPreset = cnt?.preset ?: 0,
            timerAccMs = tmr?.accMs ?: 0L,
            timerPresetMs = tmr?.presetMs ?: 0L,
            timerTiming = tmr?.tt == true,
            speedPercent = analogSpeed.coerceIn(15, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildTrafficState(
        snapshot: PlcSnapshot,
        activeOutputs: List<String>,
        primaryTimer: Map.Entry<String, TimerData>?,
        hasFault: Boolean,
        faultReason: String?,
        eStopOpen: Boolean,
        analogSpeed: Int
    ): MachineVisualState {
        val amberSignal = hasFault ||
            snapshot.boolTags["LED_A1"] == true ||
            snapshot.boolTags["LED_A2"] == true ||
            snapshot.boolTags["Warn_Lamp"] == true ||
            (primaryTimer?.value?.tt == true && activeOutputs.isEmpty())

        val greenSignal = !hasFault && !eStopOpen && (
            snapshot.boolTags["LED_G1"] == true ||
                snapshot.boolTags["LED_G2"] == true ||
                snapshot.boolTags["Green_Light"] == true ||
                snapshot.boolTags["Motor_Run"] == true ||
                snapshot.boolTags["Conveyor_Run"] == true ||
                (primaryTimer?.value?.dn == true && !amberSignal) ||
                (activeOutputs.isNotEmpty() && !amberSignal)
            )

        val redSignal = !greenSignal && !amberSignal

        val headline = when {
            hasFault -> "Caution Flash • ${faultReason ?: "Signal Fault"}"
            greenSignal -> "GREEN GO • Traffic Flowing Smoothly"
            amberSignal -> "AMBER CAUTION • Clearing Intersection"
            eStopOpen -> "ALL-RED HOLD • Stop_NC Open"
            else -> "RED STOP • Energize Green Output to Go"
        }

        return MachineVisualState(
            mode = MachineVisualMode.TRAFFIC_SIGNAL,
            scenarioUsed = MachineScenario.TRAFFIC_SIGNAL,
            machineTitle = "INTERSECTION SIGNAL",
            statusHeadline = headline,
            isRunning = greenSignal,
            isDone = greenSignal,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = if (greenSignal) 1f else if (amberSignal) 0.5f else 0f,
            trafficGreen = greenSignal,
            trafficAmber = amberSignal,
            trafficRed = redSignal,
            timerTiming = primaryTimer?.value?.tt == true,
            speedPercent = analogSpeed.coerceIn(15, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildPalletizerState(
        activeOutputs: List<String>,
        primaryCounter: Map.Entry<String, CounterData>?,
        hasFault: Boolean,
        faultReason: String?,
        analogSpeed: Int
    ): MachineVisualState {
        val cntTag = primaryCounter?.key ?: "Batch_Cnt"
        val cnt = primaryCounter?.value ?: CounterData(preset = 4, acc = 0)
        val preset = cnt.preset.coerceAtLeast(1)
        val clamped = cnt.acc.coerceIn(0, preset)
        val fraction = clamped.toFloat() / preset.toFloat()
        val isRunning = (cnt.cu || cnt.cd || activeOutputs.isNotEmpty()) && !hasFault
        val headline = when {
            hasFault -> "Palletizer Fault • ${faultReason ?: "Check Rungs"}"
            cnt.dn -> "$cntTag Ready ($clamped/$preset) • Batch Complete"
            cnt.cu || cnt.cd -> "Indexing crate ($clamped/$preset)"
            clamped > 0 -> "Pallet $clamped of $preset staged"
            else -> "Waiting for parts ($cntTag 0/$preset)"
        }
        return MachineVisualState(
            mode = MachineVisualMode.PALLETIZER,
            scenarioUsed = MachineScenario.PALLETIZER,
            machineTitle = "PALLETIZER STATION",
            statusHeadline = headline,
            isRunning = isRunning,
            isDone = cnt.dn,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = fraction.coerceIn(0f, 1f),
            counterCurrent = clamped,
            counterPreset = preset,
            speedPercent = analogSpeed.coerceIn(10, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildTimerStationState(
        activeOutputs: List<String>,
        primaryTimer: Map.Entry<String, TimerData>?,
        hasFault: Boolean,
        faultReason: String?,
        analogSpeed: Int
    ): MachineVisualState {
        val tmrTag = primaryTimer?.key ?: "Cycle_Tmr"
        val tmr = primaryTimer?.value ?: TimerData(presetMs = 1500L)
        val preset = tmr.presetMs.coerceAtLeast(1L)
        val acc = tmr.accMs.coerceIn(0L, preset)
        val fraction = acc.toFloat() / preset.toFloat()
        val isRunning = (tmr.tt || tmr.dn || activeOutputs.isNotEmpty()) && !hasFault
        val accSec = String.format(Locale.US, "%.1fs", acc / 1000f)
        val preSec = String.format(Locale.US, "%.1fs", preset / 1000f)
        val headline = when {
            hasFault -> "Press Interlock Fault • ${faultReason ?: "Check Rungs"}"
            tmr.dn -> "$tmrTag Done ($preSec) • Output Active"
            tmr.tt -> "${if (tmr.isRetentive) "Retaining" else "Charging"} $accSec / $preSec"
            tmr.isRetentive && acc > 0L -> "Held at $accSec / $preSec (Retentive)"
            activeOutputs.isNotEmpty() -> "${activeOutputs.first()} Active"
            else -> "Standby — Energize $tmrTag"
        }
        return MachineVisualState(
            mode = MachineVisualMode.TIMER_STATION,
            scenarioUsed = MachineScenario.TIMED_PRESS,
            machineTitle = if (tmr.isRetentive) "RETENTIVE PRESS" else "TIMED DRIVE UNIT",
            statusHeadline = headline,
            isRunning = isRunning,
            isDone = tmr.dn,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = fraction.coerceIn(0f, 1f),
            timerAccMs = acc,
            timerPresetMs = preset,
            timerTiming = tmr.tt,
            timerRetentive = tmr.isRetentive,
            speedPercent = analogSpeed.coerceIn(10, 100),
            activeOutputTags = activeOutputs.take(3)
        )
    }

    private fun buildTankFillState(
        snapshot: PlcSnapshot,
        activeOutputs: List<String>,
        hasFault: Boolean,
        faultReason: String?,
        eStopOpen: Boolean,
        analogSpeed: Int
    ): MachineVisualState {
        val pid = snapshot.pidLoops.values.firstOrNull()
        val pv = pid?.pv ?: (snapshot.intTags["Tank_Level_PV"] ?: snapshot.analogTags["Tank_Level_PV"] ?: 0).toFloat()
        val sp = pid?.sp ?: (snapshot.analogTags["Tank_SP"] ?: snapshot.analogTags["AO_Pot_1"] ?: 60).toFloat()
        val cv = pid?.cv ?: (snapshot.intTags["Valve_CV"] ?: if (activeOutputs.isNotEmpty()) 75 else 0).toFloat()
        val valveOpen = cv > 2f || snapshot.boolTags["LED_G1"] == true || snapshot.boolTags["Fill_Valve"] == true
        val atSetpoint = kotlin.math.abs(pv - sp) <= 3f && sp > 0f
        val highAlarm = pv >= 92f || hasFault
        val headline = when {
            highAlarm && hasFault -> "Tank Alarm • ${faultReason ?: "High Level"}"
            eStopOpen && !valveOpen -> "E-Stop Open • Valve Closed (PV ${pv.toInt()}%)"
            atSetpoint -> "PID Locked • PV ${pv.toInt()}% ≈ SP ${sp.toInt()}% (CV ${cv.toInt()}%)"
            valveOpen -> "Filling PV ${pv.toInt()}% → SP ${sp.toInt()}% (Valve ${cv.toInt()}%)"
            else -> "Standby • PV ${pv.toInt()}% / SP ${sp.toInt()}%"
        }
        return MachineVisualState(
            mode = MachineVisualMode.TANK_FILL,
            scenarioUsed = MachineScenario.TANK_FILL,
            machineTitle = "PID TANK FILL",
            statusHeadline = headline,
            isRunning = valveOpen && !hasFault,
            isDone = atSetpoint,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = (pv / 100f).coerceIn(0f, 1f),
            speedPercent = cv.toInt().coerceIn(15, 100).takeIf { valveOpen } ?: analogSpeed.coerceIn(15, 100),
            activeOutputTags = activeOutputs.take(3),
            processValue = pv.coerceIn(0f, 100f),
            setpointValue = sp.coerceIn(0f, 100f),
            controlOutput = cv.coerceIn(0f, 100f)
        )
    }

    private fun buildCncStationState(
        snapshot: PlcSnapshot,
        activeOutputs: List<String>,
        hasFault: Boolean,
        faultReason: String?,
        eStopOpen: Boolean,
        analogSpeed: Int
    ): MachineVisualState {
        val rawTool = snapshot.intTags["Tool_Cmd"]
            ?: snapshot.sequencers.values.firstOrNull()?.currentWord
            ?: 1
        val toolSlot = rawTool.coerceIn(1, 8)
        val spindle = snapshot.boolTags["Spindle_Run"] == true ||
            snapshot.boolTags["LED_G1"] == true ||
            snapshot.boolTags["Cycle_Active"] == true
        val coolant = snapshot.boolTags["Coolant_On"] == true ||
            snapshot.boolTags["LED_G2"] == true
        val running = (spindle || coolant || activeOutputs.isNotEmpty()) && !hasFault
        val headline = when {
            hasFault -> "CNC Interlock Fault • ${faultReason ?: "Check Spindle/Guard"}"
            eStopOpen && !spindle -> "Guard / E-Stop Open • Spindle Inhibited"
            spindle && coolant -> "Machining Tool #$toolSlot • Spindle + Coolant ON"
            spindle -> "Machining Tool #$toolSlot • Spindle Running"
            else -> "Tool #$toolSlot Indexed • Press Start Cycle"
        }
        return MachineVisualState(
            mode = MachineVisualMode.CNC_STATION,
            scenarioUsed = MachineScenario.CNC_STATION,
            machineTitle = "CNC MILL STATION",
            statusHeadline = headline,
            isRunning = running,
            isDone = spindle && !hasFault,
            hasFault = hasFault,
            faultReason = faultReason,
            progressFraction = (toolSlot / 8f).coerceIn(0f, 1f),
            speedPercent = analogSpeed.coerceIn(25, 100),
            activeOutputTags = activeOutputs.take(3),
            currentToolSlot = toolSlot,
            spindleRunning = spindle && !hasFault,
            coolantActive = coolant && !hasFault
        )
    }
}
