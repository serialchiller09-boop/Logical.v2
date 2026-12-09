package com.logicalladder.data.curriculum

import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcRoutine
import com.logicalladder.plc.ProcessPlantModel
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RoutineKind
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SbrNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.viewmodel.SandboxTagKind

enum class KnowledgeTemplateCategory(val label: String) {
    ALL("All"),
    MOTOR_CONTROL("Motor Control"),
    TIMERS("Timers"),
    COUNTERS("Counters"),
    DATA_MATH("Data & Math"),
    SAFETY_ANALOG("Safety & Analog")
}

data class KnowledgeTemplateTagInfo(
    val tag: String,
    val role: String,
    val kind: SandboxTagKind
)

data class KnowledgeTemplate(
    val id: String,
    val title: String,
    val shortCode: String,
    val category: KnowledgeTemplateCategory,
    val difficulty: String,
    val summary: String,
    val benchTemplateId: String,
    val program: LadderProgram,
    val ioControls: List<IoControlSpec>,
    val analogValues: Map<String, Int> = emptyMap(),
    val tagGuide: List<KnowledgeTemplateTagInfo>,
    val studyWalkthrough: List<String>,
    val commonMistake: String
)

object KnowledgeTemplateCatalog {

    val templates: List<KnowledgeTemplate> = listOf(
        KnowledgeTemplate(
            id = "kb_start_stop_seal",
            title = "Start-Stop-Seal",
            shortCode = "3-WIRE",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Foundational",
            summary = "Standard Allen-Bradley 3-wire holding circuit: momentary Start_PB latches Motor_Run around itself until Stop_NC opens.",
            benchTemplateId = "bench_seal_in",
            program = LadderProgram(
                title = "Start-Stop-Seal (3-Wire)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Seal Motor_Run around Start_PB; Stop_NC breaks latch",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = "kb_sss_br",
                                branches = listOf(
                                    listOf(XicNode("kb_sss_1", "Start_PB")),
                                    listOf(XicNode("kb_sss_2", "Motor_Run"))
                                )
                            ),
                            XicNode("kb_sss_3", "Stop_NC")
                        ),
                        outputs = listOf(OteNode("kb_sss_o1", "Motor_Run"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Pilot LED_G1 mirrors Motor_Run status",
                        inputs = listOf(XicNode("kb_sss_4", "Motor_Run")),
                        outputs = listOf(OteNode("kb_sss_o2", "LED_G1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Start_PB", "Momentary NO Start pushbutton", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Stop_NC", "Fail-safe NC Stop pushbutton (1 when healthy)", SandboxTagKind.INPUT_NC),
                KnowledgeTemplateTagInfo("Motor_Run", "Internal holding coil & motor starter bit", SandboxTagKind.COIL_BOOL),
                KnowledgeTemplateTagInfo("LED_G1", "Green run status pilot light", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "At idle, Stop_NC is 1 (closed), Start_PB is 0, and Motor_Run is 0, so both parallel legs are open.",
                "Pressing Start_PB completes the upper branch to Stop_NC and energizes OTE(Motor_Run) = 1.",
                "On the next scan, XIC(Motor_Run) in the lower branch seals power around Start_PB even after release.",
                "Pressing Stop_NC drops Stop_NC to 0, breaking continuity after the branch and dropping Motor_Run safely."
            ),
            commonMistake = "Using XIO instead of XIC on a physically Normally-Closed Stop pushbutton, or placing Stop inside the Start branch instead of in series outside it."
        ),
        KnowledgeTemplate(
            id = "kb_timer_on_delay",
            title = "Timer-On-Delay",
            shortCode = "TON",
            category = KnowledgeTemplateCategory.TIMERS,
            difficulty = "Core",
            summary = "Pre-start conveyor delay using TON status bits: .TT sounds a warning horn while timing, then .DN starts the conveyor.",
            benchTemplateId = "bench_ton_delay",
            program = LadderProgram(
                title = "Timer-On-Delay (TON)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Charge 2000ms On-Delay timer while Aux_Switch is ON",
                        inputs = listOf(XicNode("kb_ton_1", "Aux_Switch")),
                        outputs = listOf(TonNode("kb_ton_t1", "Startup_Tmr", 2000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Sound amber pre-start beacon while timing (.TT = 1)",
                        inputs = listOf(XicNode("kb_ton_2", "Startup_Tmr.TT")),
                        outputs = listOf(OteNode("kb_ton_o1", "LED_A1"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Energize green conveyor run LED once done (.DN = 1)",
                        inputs = listOf(XicNode("kb_ton_3", "Startup_Tmr.DN")),
                        outputs = listOf(OteNode("kb_ton_o2", "LED_G2"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Aux_Switch", "Maintained start selector switch", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("LED_A1", "Amber pre-start warning horn (.TT)", SandboxTagKind.LED_AMBER),
                KnowledgeTemplateTagInfo("LED_G2", "Green conveyor run output (.DN)", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "Turn Aux_Switch ON: Startup_Tmr.EN becomes 1 immediately and ACC begins counting toward PRE = 2000ms.",
                "While ACC < 2000ms, Startup_Tmr.TT is 1, lighting Amber LED_A1 as a pre-start warning.",
                "When ACC reaches 2000ms, .TT drops to 0 and .DN latches to 1—silencing LED_A1 and energizing Green LED_G2.",
                "Turning Aux_Switch OFF immediately resets ACC to 0 and clears .EN, .TT, and .DN because TON is non-retentive."
            ),
            commonMistake = "Expecting a TON to retain its elapsed .ACC value if the enable rung flickers false for a single scan."
        ),
        KnowledgeTemplate(
            id = "kb_counter_up",
            title = "Counter-Up",
            shortCode = "CTU",
            category = KnowledgeTemplateCategory.COUNTERS,
            difficulty = "Core",
            summary = "Rising-edge batch counter with CTU (PRE = 4), .DN batch-complete indicator, and level-triggered RES instruction.",
            benchTemplateId = "bench_counter",
            program = LadderProgram(
                title = "Counter-Up (CTU + RES)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Count rising edges on Part_Sensor up to PRE = 4",
                        inputs = listOf(XicNode("kb_ctu_1", "Part_Sensor")),
                        outputs = listOf(CtuNode("kb_ctu_c1", "Batch_Cnt", 4))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Light LED_G3 when Batch_Cnt.DN is true (ACC >= 4)",
                        inputs = listOf(XicNode("kb_ctu_2", "Batch_Cnt.DN")),
                        outputs = listOf(OteNode("kb_ctu_o1", "LED_G3"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Clear Batch_Cnt.ACC and .DN when Reset_PB closes",
                        inputs = listOf(XicNode("kb_ctu_3", "Reset_PB")),
                        outputs = listOf(ResNode("kb_ctu_r1", "Batch_Cnt"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Part_Sensor", "Part_Sensor", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_PB", "Reset_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Part_Sensor", "Photo-eye pulse input (rising-edge counted)", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Reset_PB", "Batch reset pushbutton firing RES", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("LED_G3", "Green pallet-full indicator (.DN)", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "CTU inspects its previous-scan bit (.CU) and adds +1 to ACC only when Part_Sensor transitions from 0 to 1.",
                "Even if a part blocks Part_Sensor for many scans, ACC increments only once per arrival.",
                "After 4 pulses, ACC >= PRE (4), setting Batch_Cnt.DN = 1 and energizing Green LED_G3.",
                "Pressing Reset_PB runs RES(Batch_Cnt), zeroing ACC and clearing .DN for the next batch."
            ),
            commonMistake = "Leaving a maintained selector ON for the RES rung, which zeroes ACC every scan and blocks all counting."
        ),
        KnowledgeTemplate(
            id = "kb_timer_off_delay",
            title = "Timer-Off-Delay",
            shortCode = "TOF",
            category = KnowledgeTemplateCategory.TIMERS,
            difficulty = "Core",
            summary = "Post-run cooling fan overrun: TOF energizes .DN immediately when active and holds it ON for 2.5s after turn-off.",
            benchTemplateId = "bench_tof",
            program = LadderProgram(
                title = "Timer-Off-Delay (TOF)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Hold Cool_Tmr.DN for 2500ms after Heater_On drops",
                        inputs = listOf(XicNode("kb_tof_1", "Heater_On")),
                        outputs = listOf(TofNode("kb_tof_t1", "Cool_Tmr", 2500L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Run green Cool_Fan LED_G4 while Cool_Tmr.DN is 1",
                        inputs = listOf(XicNode("kb_tof_2", "Cool_Tmr.DN")),
                        outputs = listOf(OteNode("kb_tof_o1", "LED_G4"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Heater_On", "Heater_On", IoControlType.SELECTOR_SWITCH, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Heater_On", "Heater enable selector switch", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("LED_G4", "Green cooling fan status (.DN)", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "Flip Heater_On ON: Cool_Tmr.EN and Cool_Tmr.DN both go to 1 immediately while ACC stays 0.",
                "Green LED_G4 turns ON right away so the cooling fan runs alongside the heater.",
                "Flip Heater_On OFF: .EN drops to 0, .TT becomes 1, and ACC counts up toward 2500ms while keeping .DN = 1.",
                "Once ACC reaches 2500ms, .TT and .DN drop to 0 and the cooling fan stops."
            ),
            commonMistake = "Assuming TOF .TT is true while the input is ON—on a TOF, .TT is true during the off-delay countdown when the rung is FALSE."
        ),
        KnowledgeTemplate(
            id = "kb_latch_unlatch",
            title = "Fault Trap (OTL / OTU)",
            shortCode = "OTL/U",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Core",
            summary = "Retentive OTL/OTU alarm trap that captures brief overload spikes and prevents reset until the fault clears.",
            benchTemplateId = "bench_fault_trap",
            program = LadderProgram(
                title = "Retentive Fault Trap (OTL/OTU)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Latch Fault_Lamp ON on momentary Overload_Trip",
                        inputs = listOf(XicNode("kb_lt_1", "Overload_Trip")),
                        outputs = listOf(OtlNode("kb_lt_o1", "Fault_Lamp"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Unlatch Fault_Lamp only when Overload_Trip is clear (0)",
                        inputs = listOf(
                            XicNode("kb_lt_2", "Reset_Fault_PB"),
                            XioNode("kb_lt_3", "Overload_Trip")
                        ),
                        outputs = listOf(OtuNode("kb_lt_o2", "Fault_Lamp"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Drive Amber fault beacon LED_A2 from Fault_Lamp",
                        inputs = listOf(XicNode("kb_lt_4", "Fault_Lamp")),
                        outputs = listOf(OteNode("kb_lt_o3", "LED_A2"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Overload_Trip", "Overload_Trip", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_Fault_PB", "Reset_Fault_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Overload_Trip", "Momentary trip input spike", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Reset_Fault_PB", "Operator fault-reset pushbutton", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Fault_Lamp", "Retentive fault memory bit", SandboxTagKind.COIL_BOOL),
                KnowledgeTemplateTagInfo("LED_A2", "Amber fault beacon indicator", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "A brief pulse on Overload_Trip executes OTL(Fault_Lamp), writing 1 into Fault_Lamp.",
                "When Overload_Trip drops back to 0, OTL does nothing—Fault_Lamp stays 1 and LED_A2 stays lit.",
                "Pressing Reset_Fault_PB fires OTU(Fault_Lamp) to clear it to 0, interlocked with XIO(Overload_Trip) so active faults cannot be bypassed."
            ),
            commonMistake = "Using OTL/OTU for hazardous motion coils instead of a non-retentive 3-wire OTE seal-in circuit."
        ),
        KnowledgeTemplate(
            id = "kb_cascaded_flasher",
            title = "Cascaded TON Flasher",
            shortCode = "OSC",
            category = KnowledgeTemplateCategory.TIMERS,
            difficulty = "Intermediate",
            summary = "Self-resetting dual-TON oscillator that toggles an alarm beacon at a steady 50% duty cycle.",
            benchTemplateId = "bench_flasher",
            program = LadderProgram(
                title = "Cascaded Dual-TON Flasher",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "OFF-phase timer (800ms); XIO(Tmr_Off.DN) auto-resets loop",
                        inputs = listOf(
                            XicNode("kb_fl_1", "Enable_Flash"),
                            XioNode("kb_fl_2", "Tmr_Off.DN")
                        ),
                        outputs = listOf(TonNode("kb_fl_t1", "Tmr_On", 800L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "ON-phase timer (800ms) starts when Tmr_On finishes",
                        inputs = listOf(XicNode("kb_fl_3", "Tmr_On.DN")),
                        outputs = listOf(TonNode("kb_fl_t2", "Tmr_Off", 800L))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Light Amber LED_A1 during ON-phase",
                        inputs = listOf(XicNode("kb_fl_4", "Tmr_On.DN")),
                        outputs = listOf(OteNode("kb_fl_o1", "LED_A1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Enable_Flash", "Enable_Flash", IoControlType.SELECTOR_SWITCH, true)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Enable_Flash", "Master oscillator enable switch", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("LED_A1", "Amber flashing alarm beacon", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "When Enable_Flash is 1 and Tmr_Off.DN is 0, Tmr_On times 800ms (beacon OFF phase).",
                "When Tmr_On.DN becomes 1, Rung 2 lights LED_A1 and Rung 1 starts Tmr_Off (800ms ON phase).",
                "The instant Tmr_Off finishes, Tmr_Off.DN = 1 makes XIO(Tmr_Off.DN) false on the next scan, resetting both timers cleanly."
            ),
            commonMistake = "Driving the beacon off Tmr_Off.DN instead of Tmr_On.DN—Tmr_Off.DN is only true for a single scan!"
        ),
        KnowledgeTemplate(
            id = "kb_analog_high_limit",
            title = "Analog Threshold Monitor",
            shortCode = "GRT/LES",
            category = KnowledgeTemplateCategory.SAFETY_ANALOG,
            difficulty = "Intermediate",
            summary = "Dual comparator monitoring an Analog Out Potentiometer: LES drives safe green LED, GRT trips high-limit amber alarm.",
            benchTemplateId = "bench_analog_alarm",
            program = LadderProgram(
                title = "Analog Threshold Monitor",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Safe operating band: AO_Pot_1 < 75% lights LED_G5",
                        inputs = listOf(LesNode("kb_an_1", "AO_Pot_1", 75)),
                        outputs = listOf(OteNode("kb_an_o1", "LED_G5"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "High-limit warning: AO_Pot_1 > 74% trips LED_A2",
                        inputs = listOf(GrtNode("kb_an_2", "AO_Pot_1", 74)),
                        outputs = listOf(OteNode("kb_an_o2", "LED_A2"))
                    )
                )
            ),
            ioControls = emptyList(),
            analogValues = mapOf("AO_Pot_1" to 40, "AO_Pot_2" to 0),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("AO_Pot_1", "Analog Out potentiometer (0–100% / 0–10V)", SandboxTagKind.ANALOG_POT),
                KnowledgeTemplateTagInfo("LED_G5", "Green normal-band indicator (< 75%)", SandboxTagKind.LED_GREEN),
                KnowledgeTemplateTagInfo("LED_A2", "Amber high-limit alarm (> 74%)", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "Compare instructions (GRT and LES) read live integer/percentage tags during the logic scan.",
                "Below 75%, LES(AO_Pot_1 < 75) conducts power to energize Green LED_G5.",
                "Sweep AO_Pot_1 to 75% or above: LES opens, GRT(AO_Pot_1 > 74) closes, and Amber LED_A2 trips cleanly without double-coiling."
            ),
            commonMistake = "Driving the same LED tag with two separate OTE rungs for normal vs fault bands instead of assigning separate outputs or combining branches."
        ),
        KnowledgeTemplate(
            id = "kb_rto_runtime",
            title = "Retentive Runtime Timer (RTO)",
            shortCode = "RTO",
            category = KnowledgeTemplateCategory.TIMERS,
            difficulty = "Intermediate",
            summary = "Accumulates cumulative pump run hours across start/stop cycles without losing .ACC—only RES clears a retentive timer.",
            benchTemplateId = "bench_ton_delay",
            program = LadderProgram(
                title = "Retentive Runtime Timer (RTO)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Accumulate runtime up to 3000ms even if Pump_Run stops",
                        inputs = listOf(XicNode("kb_rto_1", "Pump_Run")),
                        outputs = listOf(RtoNode("kb_rto_t1", "Runtime_Tmr", 3000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Light Amber LED_A1 when maintenance interval (.DN) is due",
                        inputs = listOf(XicNode("kb_rto_2", "Runtime_Tmr.DN")),
                        outputs = listOf(OteNode("kb_rto_o1", "LED_A1"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Technician presses Maint_Reset_PB to clear RTO .ACC & .DN",
                        inputs = listOf(XicNode("kb_rto_3", "Maint_Reset_PB")),
                        outputs = listOf(ResNode("kb_rto_r1", "Runtime_Tmr"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Pump_Run", "Pump_Run", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Maint_Reset_PB", "Maint_Reset_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Pump_Run", "Maintained pump run selector switch", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("Maint_Reset_PB", "Technician maintenance reset pushbutton", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("LED_A1", "Amber service-due alert (.DN)", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "Turn Pump_Run ON for 1 second, then OFF: notice Runtime_Tmr.ACC freezes at ~1000ms instead of dropping to 0.",
                "Turn Pump_Run back ON: ACC resumes climbing from 1000ms toward PRE = 3000ms.",
                "Once ACC hits 3000ms, Runtime_Tmr.DN latches to 1 and stays 1 even after Pump_Run turns OFF.",
                "Pulse Maint_Reset_PB to execute RES(Runtime_Tmr), zeroing ACC and clearing the maintenance alert."
            ),
            commonMistake = "Adding an RTO without a dedicated RES rung—unlike TON, an RTO will stay Done forever once PRE is reached."
        ),
        KnowledgeTemplate(
            id = "kb_up_down_counter",
            title = "Up/Down Part Counter (CTU/CTD)",
            shortCode = "CTU/CTD",
            category = KnowledgeTemplateCategory.COUNTERS,
            difficulty = "Intermediate",
            summary = "Bi-directional zone tracker sharing one Counter tag: Entry_Sensor counts +1 via CTU, Exit_Sensor counts -1 via CTD.",
            benchTemplateId = "bench_counter",
            program = LadderProgram(
                title = "Up/Down Zone Counter (CTU + CTD)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Entry_Sensor increments shared Zone_Cnt (PRE = 3)",
                        inputs = listOf(XicNode("kb_ud_1", "Entry_Sensor")),
                        outputs = listOf(CtuNode("kb_ud_c1", "Zone_Cnt", 3))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Exit_Sensor decrements shared Zone_Cnt by 1",
                        inputs = listOf(XicNode("kb_ud_2", "Exit_Sensor")),
                        outputs = listOf(CtdNode("kb_ud_c2", "Zone_Cnt", 3))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Light LED_G3 when zone hits capacity (.DN = 1)",
                        inputs = listOf(XicNode("kb_ud_3", "Zone_Cnt.DN")),
                        outputs = listOf(OteNode("kb_ud_o1", "LED_G3"))
                    ),
                    LadderRung(
                        index = 3,
                        comment = "Zero shared Zone_Cnt via RES",
                        inputs = listOf(XicNode("kb_ud_4", "Reset_Zone_PB")),
                        outputs = listOf(ResNode("kb_ud_r1", "Zone_Cnt"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Entry_Sensor", "Entry_Sensor", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Exit_Sensor", "Exit_Sensor", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_Zone_PB", "Reset_Zone_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Entry_Sensor", "Part-in sensor (CTU +1)", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Exit_Sensor", "Part-out sensor (CTD -1)", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Reset_Zone_PB", "Zone clear pushbutton (RES)", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("LED_G3", "Green zone-at-capacity lamp (.DN)", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "Both CTU and CTD address the exact same Zone_Cnt counter structure in controller memory.",
                "Pulse Entry_Sensor 3 times: ACC climbs 0 -> 1 -> 2 -> 3, setting Zone_Cnt.DN = 1 and lighting LED_G3.",
                "Pulse Exit_Sensor once: CTD subtracts 1 (ACC = 2), automatically dropping Zone_Cnt.DN back to 0!",
                "Check the Watch Table to observe .CU, .CD, and .DN bits updating independently on each rising edge."
            ),
            commonMistake = "Giving CTU and CTD different counter tag names instead of sharing the same Counter structure."
        ),
        KnowledgeTemplate(
            id = "kb_one_shot_rising",
            title = "One-Shot Edge Trigger (OSR)",
            shortCode = "OSR",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Intermediate",
            summary = "Converts a sustained input into a clean single-scan pulse using OSR, firing an OTL alarm without blocking manual reset.",
            benchTemplateId = "bench_fault_trap",
            program = LadderProgram(
                title = "One-Shot Rising Edge (OSR)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "OSR pulses OneShot_Pulse for 1 scan when Aux_Switch closes",
                        inputs = listOf(
                            XicNode("kb_osr_1", "Aux_Switch"),
                            OsrNode("kb_osr_n1", storageTag = "Edge_SB", outputBitTag = "OneShot_Pulse")
                        ),
                        outputs = listOf(OtlNode("kb_osr_o1", "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Acknowledge_PB can unlatch LED_G1 even while Aux_Switch stays ON",
                        inputs = listOf(XicNode("kb_osr_2", "Acknowledge_PB")),
                        outputs = listOf(OtuNode("kb_osr_o2", "LED_G1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Acknowledge_PB", "Acknowledge_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Aux_Switch", "Maintained alarm condition selector", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("Acknowledge_PB", "Operator silence/reset pushbutton", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("OneShot_Pulse", "1-scan OSR output bit (OB)", SandboxTagKind.COIL_BOOL),
                KnowledgeTemplateTagInfo("LED_G1", "Latched notification indicator", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "Turn Aux_Switch ON: OSR detects the 0 -> 1 edge, sets OneShot_Pulse = 1 for exactly ONE scan, and latches LED_G1.",
                "On the very next scan, Edge_SB remembers Aux_Switch was already true, so OSR drops OneShot_Pulse back to 0.",
                "Press Acknowledge_PB while Aux_Switch is STILL ON: OTU clears LED_G1 and it stays off because OSR won't re-trigger until Aux_Switch cycles OFF then ON again!"
            ),
            commonMistake = "Reusing the same OSR Storage Bit across two different rungs—each OSR needs its own unique Storage Bit."
        ),
        KnowledgeTemplate(
            id = "kb_lim_deadband",
            title = "LIM Operating Window",
            shortCode = "LIM",
            category = KnowledgeTemplateCategory.SAFETY_ANALOG,
            difficulty = "Intermediate",
            summary = "Uses LIM (30..70) to confirm AO_Pot_1 is inside the healthy operating window while an inverted LIM (71..29) flags out-of-range faults.",
            benchTemplateId = "bench_lim_deadband",
            program = LadderProgram(
                title = "LIM Operating Window",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "In-band OK: 30% <= AO_Pot_1 <= 70% lights LED_G1",
                        inputs = listOf(LimNode("kb_lim_1", "AO_Pot_1", 30, 70)),
                        outputs = listOf(OteNode("kb_lim_o1", "LED_G1"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Out-of-range fault: inverted LIM (Low 71 > High 29) lights LED_A1",
                        inputs = listOf(LimNode("kb_lim_2", "AO_Pot_1", 71, 29)),
                        outputs = listOf(OteNode("kb_lim_o2", "LED_A1"))
                    )
                )
            ),
            ioControls = emptyList(),
            analogValues = mapOf("AO_Pot_1" to 50, "AO_Pot_2" to 0),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("AO_Pot_1", "Process pressure/temperature analog input (0–100%)", SandboxTagKind.ANALOG_POT),
                KnowledgeTemplateTagInfo("LED_G1", "Green in-band optimal indicator", SandboxTagKind.LED_GREEN),
                KnowledgeTemplateTagInfo("LED_A1", "Amber out-of-spec fault alarm", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "When Low (30) <= High (70), LIM passes continuity whenever AO_Pot_1 is inside [30, 70] inclusive.",
                "When Low (71) > High (29), Studio 5000 inverts LIM behavior: it conducts ONLY outside the band (< 30 or > 70)!",
                "Sweep AO_Pot_1 on the Watch & I/O tab to watch LED_G1 and LED_A1 hand off cleanly at 30% and 70%."
            ),
            commonMistake = "Accidentally setting Low > High on a standard window check, which inverts the alarm logic completely."
        ),
        KnowledgeTemplate(
            id = "kb_step_sequencer",
            title = "EQU / MOV Step Sequencer",
            shortCode = "EQU/MOV",
            category = KnowledgeTemplateCategory.DATA_MATH,
            difficulty = "Intermediate",
            summary = "Deterministic 3-step integer state machine using EQU to decode Step_No and MOV (with OSR edge protection) to advance cleanly.",
            benchTemplateId = "bench_step_sequencer",
            program = LadderProgram(
                title = "EQU / MOV Step Sequencer",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Step 0 -> Step 1 on rising edge of Start_PB",
                        inputs = listOf(
                            EquNode("kb_sq_e0", "Step_No", 0),
                            XicNode("kb_sq_s0", "Start_PB"),
                            OsrNode("kb_sq_osr0", "Step0_SB", "Step0_Pulse")
                        ),
                        outputs = listOf(MovNode("kb_sq_m1", sourceTag = null, sourceLiteral = 1, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Step 1 -> Step 2 on rising edge of Aux_Switch",
                        inputs = listOf(
                            EquNode("kb_sq_e1", "Step_No", 1),
                            XicNode("kb_sq_s1", "Aux_Switch"),
                            OsrNode("kb_sq_osr1", "Step1_SB", "Step1_Pulse")
                        ),
                        outputs = listOf(MovNode("kb_sq_m2", sourceTag = null, sourceLiteral = 2, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Step 1 lights LED_G1",
                        inputs = listOf(EquNode("kb_sq_d1", "Step_No", 1)),
                        outputs = listOf(OteNode("kb_sq_o1", "LED_G1"))
                    ),
                    LadderRung(
                        index = 3,
                        comment = "Step 2 lights LED_G2",
                        inputs = listOf(EquNode("kb_sq_d2", "Step_No", 2)),
                        outputs = listOf(OteNode("kb_sq_o2", "LED_G2"))
                    ),
                    LadderRung(
                        index = 4,
                        comment = "Release Stop_NC (0) to reset Step_No back to 0",
                        inputs = listOf(XioNode("kb_sq_rst", "Stop_NC")),
                        outputs = listOf(MovNode("kb_sq_mr", sourceTag = null, sourceLiteral = 0, destTag = "Step_No"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true),
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Step_No", "Integer state register (0 = Idle, 1 = Fill, 2 = Run)", SandboxTagKind.INT_REG),
                KnowledgeTemplateTagInfo("Start_PB", "Advances Step 0 -> Step 1", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Aux_Switch", "Advances Step 1 -> Step 2", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("Stop_NC", "Press to open NC contact and reset Step_No -> 0", SandboxTagKind.INPUT_NC)
            ),
            studyWalkthrough = listOf(
                "At idle Step_No = 0. Pressing Start_PB pulses OSR for one scan and executes MOV(1 -> Step_No).",
                "Notice OSR prevents a single held button or same-scan cascade from jumping straight through multiple steps!",
                "Flipping Aux_Switch advances Step_No to 2, lighting LED_G2 while turning LED_G1 cleanly off.",
                "Opening Stop_NC runs XIO(Stop_NC) to execute MOV(0 -> Step_No) and home the sequencer."
            ),
            commonMistake = "Omitting OSR on sequential state transitions that share a button—causing Step_No to skip from 0 to 2 in a single scan."
        ),
        KnowledgeTemplate(
            id = "kb_math_scaling",
            title = "Math Analog Scaler (MUL/ADD)",
            shortCode = "MUL/ADD",
            category = KnowledgeTemplateCategory.DATA_MATH,
            difficulty = "Advanced",
            summary = "Scales raw analog potentiometer percentage (0–100%) into engineering RPM using MUL and ADD, then checks overspeed with GRT.",
            benchTemplateId = "bench_math_scaling",
            program = LadderProgram(
                title = "Analog Math Scaler (MUL + ADD)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Scale AO_Pot_1 (0-100%) x 15 -> Base_RPM (0-1500)",
                        inputs = listOf(XicNode("kb_ms_1", "Aux_Switch")),
                        outputs = listOf(
                            MathNode(
                                id = "kb_ms_mul",
                                op = MathOp.MUL,
                                sourceATag = "AO_Pot_1",
                                sourceALiteral = 0,
                                sourceBTag = null,
                                sourceBLiteral = 15,
                                destTag = "Base_RPM"
                            )
                        )
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Add 300 RPM idle offset -> Target_RPM",
                        inputs = listOf(XicNode("kb_ms_2", "Aux_Switch")),
                        outputs = listOf(
                            MathNode(
                                id = "kb_ms_add",
                                op = MathOp.ADD,
                                sourceATag = "Base_RPM",
                                sourceALiteral = 0,
                                sourceBTag = null,
                                sourceBLiteral = 300,
                                destTag = "Target_RPM"
                            )
                        )
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Overspeed warning LED_A1 when Target_RPM > 1500",
                        inputs = listOf(GrtNode("kb_ms_grt", "Target_RPM", 1500)),
                        outputs = listOf(OteNode("kb_ms_o1", "LED_A1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, true)
            ),
            analogValues = mapOf("AO_Pot_1" to 45, "AO_Pot_2" to 0),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("AO_Pot_1", "Speed command pot (0–100%)", SandboxTagKind.ANALOG_POT),
                KnowledgeTemplateTagInfo("Base_RPM", "Intermediate scaled integer register", SandboxTagKind.INT_REG),
                KnowledgeTemplateTagInfo("Target_RPM", "Final motor RPM = (AO_Pot_1 * 15) + 300", SandboxTagKind.INT_REG),
                KnowledgeTemplateTagInfo("LED_A1", "Amber overspeed alarm (> 1500 RPM)", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "Rung 0 multiplies AO_Pot_1 by 15 every scan while Aux_Switch is ON and stores the product in Base_RPM.",
                "Rung 1 reads Base_RPM from the previous rung (top-to-bottom scan!) and adds 300 RPM idle offset into Target_RPM.",
                "Rung 2 compares Target_RPM > 1500 (reached above 80% pot) to trip Amber LED_A1."
            ),
            commonMistake = "Ordering the ADD rung before the MUL rung—reading stale Base_RPM from the previous scan instead of the current scan."
        ),
        KnowledgeTemplate(
            id = "kb_parallel_outputs",
            title = "Parallel Output Branches",
            shortCode = "OUT-BR",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Core",
            summary = "Traditional downward-branching Studio 5000 rung driving a motor coil, warning light, and on-delay timer from one rung condition.",
            benchTemplateId = "bench_parallel_outputs",
            program = LadderProgram(
                title = "Parallel Output Branches",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Single rung powers LED_G1, LED_A1, and Run_Tmr in parallel",
                        inputs = listOf(
                            XicNode("kb_po_1", "Aux_Switch"),
                            XicNode("kb_po_2", "Stop_NC")
                        ),
                        outputs = listOf(
                            OteNode("kb_po_o1", "LED_G1"),
                            OteNode("kb_po_o2", "LED_A1"),
                            TonNode("kb_po_t1", "Run_Tmr", 2000L)
                        )
                    ),
                    LadderRung(
                        index = 1,
                        comment = "LED_G2 indicates full speed once Run_Tmr.DN is 1",
                        inputs = listOf(XicNode("kb_po_3", "Run_Tmr.DN")),
                        outputs = listOf(OteNode("kb_po_o3", "LED_G2"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Aux_Switch", "Machine run selector switch", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("Stop_NC", "Safety guard NC stop switch", SandboxTagKind.INPUT_NC),
                KnowledgeTemplateTagInfo("LED_G1", "Motor contactor coil", SandboxTagKind.LED_GREEN),
                KnowledgeTemplateTagInfo("LED_A1", "Cabinet run beacon", SandboxTagKind.LED_AMBER),
                KnowledgeTemplateTagInfo("LED_G2", "Up-to-speed lamp after 2s timer", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "All three outputs on Rung 0 share identical left-side continuity (Aux_Switch AND Stop_NC).",
                "The ladder canvas draws downward parallel branches on the right rail just like RSLogix / Studio 5000.",
                "Flip Aux_Switch ON: LED_G1 and LED_A1 energize immediately while Run_Tmr counts 2.0s to light LED_G2."
            ),
            commonMistake = "Duplicating identical input rungs three separate times, wasting scan time and making future edits error-prone."
        ),
        KnowledgeTemplate(
            id = "kb_bsl_conveyor",
            title = "BSL Reject Bit Shift",
            shortCode = "BSL",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Intermediate",
            summary = "Shifts reject flags down an 8-station conveyor on every Index_Pulse rising edge and diverts parts at station bit 3.",
            benchTemplateId = "bench_bsl_conveyor",
            program = LadderProgram(
                title = "BSL Conveyor Reject Shift",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Load Bad_Part into bit 0 and shift left on Index_Pulse",
                        inputs = listOf(XicNode("kb_bsl_1", "Start_PB")),
                        outputs = listOf(BslNode("kb_bsl_blk", arrayTag = "Reject_SR", bitTag = "Aux_Switch", length = 8))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Energize diverter LED_A1 when Reject_SR.3 = 1",
                        inputs = listOf(XicNode("kb_bsl_2", "Reject_SR.3")),
                        outputs = listOf(OteNode("kb_bsl_o1", "LED_A1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Start_PB", "Encoder index pulse (rising edge shifts BSL)", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Aux_Switch", "Bad-part camera inspect bit loaded into bit 0", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("LED_A1", "Diverter solenoid active at station 3", SandboxTagKind.LED_AMBER)
            ),
            studyWalkthrough = listOf(
                "Turn Aux_Switch ON (bad part) and pulse Start_PB once: Reject_SR bit 0 captures 1.",
                "Turn Aux_Switch OFF and pulse Start_PB 3 more times so the bad-part bit marches 0 -> 1 -> 2 -> 3.",
                "When Reject_SR.3 turns true, Amber LED_A1 fires the reject diverter."
            ),
            commonMistake = "Driving BSL with a sustained sensor instead of a 1-scan edge or encoder pulse."
        ),
        KnowledgeTemplate(
            id = "kb_sqo_sequencer",
            title = "SQO Drum Sequencer",
            shortCode = "SQO",
            category = KnowledgeTemplateCategory.DATA_MATH,
            difficulty = "Advanced",
            summary = "Steps through a 4-word output table with AND mask 0x0F on each rising pulse, setting .DN after completing step 4.",
            benchTemplateId = "bench_sqo_sequencer",
            program = LadderProgram(
                title = "SQO 4-Step Drum Sequencer",
                initialIntTags = mapOf("Drum_Word" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Advance Drum_Seq through 4 steps on Start_PB edge",
                        inputs = listOf(XicNode("kb_sqo_1", "Start_PB")),
                        outputs = listOf(SqoNode("kb_sqo_blk", "Drum_Seq", "Drum_Word", mask = 0x0F, steps = listOf(1, 2, 4, 8)))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Light LED_G1 on Drum_Seq.DN",
                        inputs = listOf(XicNode("kb_sqo_2", "Drum_Seq.DN")),
                        outputs = listOf(OteNode("kb_sqo_o1", "LED_G1"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Start_PB", "Step advance pushbutton", SandboxTagKind.INPUT_NO),
                KnowledgeTemplateTagInfo("Drum_Word", "Masked output integer pattern (1, 2, 4, 8)", SandboxTagKind.INT_REG),
                KnowledgeTemplateTagInfo("LED_G1", "Sequence Done lamp (.DN)", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "Each rising pulse on Start_PB increments Drum_Seq.POS from 1 to 4.",
                "Drum_Word receives (steps[pos] AND 0x0F) on each advance.",
                "On step 4, Drum_Seq.DN turns ON to signal cycle completion."
            ),
            commonMistake = "Setting Mask = 0x00, which zeros every output bit written to Dest."
        ),
        KnowledgeTemplate(
            id = "kb_pid_tank_loop",
            title = "PID Closed-Loop Tank",
            shortCode = "PID",
            category = KnowledgeTemplateCategory.SAFETY_ANALOG,
            difficulty = "Advanced",
            summary = "Closed-loop PID tank fill controller tracking AO_Pot_1 setpoint with anti-windup Valve_CV clamping (0–100%).",
            benchTemplateId = "bench_pid_tank",
            program = LadderProgram(
                title = "PID Tank Level Controller",
                initialAnalogTags = mapOf("AO_Pot_1" to 65),
                initialIntTags = mapOf("Tank_Level_PV" to 20, "Valve_CV" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "PID fills Tank_Level_PV toward AO_Pot_1",
                        inputs = listOf(XicNode("kb_pid_1", "Aux_Switch")),
                        outputs = listOf(PidNode("kb_pid_blk", "Tank_PID", "Tank_Level_PV", "AO_Pot_1", "Valve_CV", kp = 1.6f, ki = 0.35f, kd = 0.12f))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "High level warning above 85%",
                        inputs = listOf(GrtNode("kb_pid_grt", "Tank_Level_PV", 85)),
                        outputs = listOf(OteNode("kb_pid_o1", "LED_A1"))
                    )
                ),
                processModel = ProcessPlantModel.TANK_FILL
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, true)
            ),
            analogValues = mapOf("AO_Pot_1" to 65, "AO_Pot_2" to 0),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("AO_Pot_1", "Target level Setpoint (SP 0–100%)", SandboxTagKind.ANALOG_POT),
                KnowledgeTemplateTagInfo("Tank_Level_PV", "Measured tank level Process Variable (%)", SandboxTagKind.INT_REG),
                KnowledgeTemplateTagInfo("Valve_CV", "PID Control Variable fill valve command (0–100%)", SandboxTagKind.INT_REG)
            ),
            studyWalkthrough = listOf(
                "With Aux_Switch ON, PID computes Error = SP - PV every 50ms scan.",
                "Valve_CV modulates from 0 to 100%, raising Tank_Level_PV smoothly in the Process Plant.",
                "Open the Trend & PID tab in Sandbox to tune Kp, Ki, and Kd live on the chart."
            ),
            commonMistake = "Leaving Ki aggressive without derivative damping, causing level oscillation around setpoint."
        ),
        KnowledgeTemplate(
            id = "kb_jsr_subroutine",
            title = "JSR Modular Subroutine",
            shortCode = "JSR/SBR",
            category = KnowledgeTemplateCategory.MOTOR_CONTROL,
            difficulty = "Advanced",
            summary = "Calls a dedicated SafetyCheck subroutine via JSR from MainRoutine and gates LED_G1 on the returned permit bit.",
            benchTemplateId = "bench_jsr_subroutine",
            program = LadderProgram(
                title = "JSR Modular Subroutine",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Call SafetyCheck subroutine when Aux_Switch is ON",
                        inputs = listOf(XicNode("kb_jsr_1", "Aux_Switch")),
                        outputs = listOf(JsrNode("kb_jsr_call", "SafetyCheck", "SafetyCheck"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Run LED_G1 when Sub_Permit returned TRUE",
                        inputs = listOf(
                            XicNode("kb_jsr_2", "Aux_Switch"),
                            XicNode("kb_jsr_3", "Sub_Permit")
                        ),
                        outputs = listOf(OteNode("kb_jsr_o1", "LED_G1"))
                    )
                ),
                subroutines = listOf(
                    PlcRoutine(
                        id = "SafetyCheck",
                        name = "SafetyCheck",
                        kind = RoutineKind.SUBROUTINE,
                        rungs = listOf(
                            LadderRung(
                                index = 0,
                                comment = "Set Sub_Permit while Stop_NC is closed",
                                inputs = listOf(XicNode("kb_jsr_s1", "Stop_NC")),
                                outputs = listOf(
                                    SbrNode("kb_jsr_sbr", "SafetyCheck"),
                                    OteNode("kb_jsr_so", "Sub_Permit")
                                )
                            )
                        )
                    )
                ),
                processModel = ProcessPlantModel.CNC_AXIS
            ),
            ioControls = listOf(
                IoControlSpec("Aux_Switch", "Aux_Switch", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            ),
            tagGuide = listOf(
                KnowledgeTemplateTagInfo("Aux_Switch", "JSR execution enable", SandboxTagKind.SELECTOR),
                KnowledgeTemplateTagInfo("Stop_NC", "Interlock inside SafetyCheck subroutine", SandboxTagKind.INPUT_NC),
                KnowledgeTemplateTagInfo("Sub_Permit", "Coil written by SafetyCheck SBR", SandboxTagKind.COIL_BOOL),
                KnowledgeTemplateTagInfo("LED_G1", "Spindle ready output in MainRoutine", SandboxTagKind.LED_GREEN)
            ),
            studyWalkthrough = listOf(
                "MainRoutine scans Rung 0 and executes JSR(SafetyCheck) whenever Aux_Switch is true.",
                "Execution jumps to SafetyCheck, checks Stop_NC, updates Sub_Permit, and returns to MainRoutine Rung 1.",
                "Check the routine tabs in Sandbox to edit MainRoutine and SafetyCheck independently."
            ),
            commonMistake = "Calling a subroutine conditionally without considering that unscanned OTE coils freeze in their last state."
        )
    )

    fun findTemplate(id: String): KnowledgeTemplate? = templates.firstOrNull { it.id == id }
}
