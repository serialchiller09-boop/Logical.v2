package com.example.plc

import java.util.Locale

enum class MachineScenario(val label: String, val subtitle: String) {
    AUTO("Auto", "Auto-matches machine to tags"),
    CONVEYOR("Conveyor", "Belt & fault jam gate"),
    SORTING_DIVERTER("Diverter", "Splits crates Lane A / Lane B"),
    BOTTLING_LINE("Bottling", "Fill nozzle & overflow alarm"),
    TRAFFIC_SIGNAL("Traffic", "Red / Amber / Green intersection"),
    PALLETIZER("Palletizer", "Counts crates onto pallet"),
    TIMED_PRESS("Press", "Retentive press & charge bar")
}

enum class MachineVisualMode {
    CONVEYOR_LINE,
    SORTING_DIVERTER,
    BOTTLING_LINE,
    TRAFFIC_SIGNAL,
    TIMER_STATION,
    PALLETIZER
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
    val activeOutputTags: List<String> = emptyList()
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

        val allKnownTags = (programTags + snapshot.boolTags.keys + snapshot.timers.keys + snapshot.counters.keys).distinct()

        val resolvedScenario = if (scenario != MachineScenario.AUTO) {
            scenario
        } else {
            detectScenario(allKnownTags, primaryCounter != null, primaryTimer != null)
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
        hasTimer: Boolean
    ): MachineScenario {
        val joined = tags.joinToString("|").lowercase(Locale.US)
        return when {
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
}
