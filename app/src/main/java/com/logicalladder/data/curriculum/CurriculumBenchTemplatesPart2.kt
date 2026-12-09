package com.logicalladder.data.curriculum

import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode

internal object CurriculumBenchTemplatesPart2 {
    val benchTemplates: List<BenchTemplate> = listOf(
        BenchTemplate(
            id = "bench_seal_in",
            title = "3-Wire Motor Starter",
            subtitle = "Momentary Start, NC Stop, and OTE seal-in branch",
            program = LadderProgram(
                title = "3-Wire Motor Starter",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Latch Motor_Run around Start_PB",
                        inputs = listOf(
                            ParallelBranchNode(
                                id = "b_seal",
                                branches = listOf(
                                    listOf(XicNode("b_s1", "Start_PB")),
                                    listOf(XicNode("b_s2", "Motor_Run"))
                                )
                            ),
                            XicNode("b_stop", "Stop_NC")
                        ),
                        outputs = listOf(OteNode("b_m", "Motor_Run"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
            )
        ),
        BenchTemplate(
            id = "bench_flasher",
            title = "1 Hz Cascaded Flasher",
            subtitle = "Dual TON oscillator driving an alarm beacon",
            program = LadderProgram(
                title = "Dual TON Flasher",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "OFF duration timer",
                        inputs = listOf(
                            XicNode("f1", "Enable_Flash"),
                            XioNode("f2", "Tmr_Off.DN")
                        ),
                        outputs = listOf(TonNode("ft1", "Tmr_On", 800L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "ON duration timer",
                        inputs = listOf(XicNode("f3", "Tmr_On.DN")),
                        outputs = listOf(TonNode("ft2", "Tmr_Off", 800L))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Beacon output",
                        inputs = listOf(XicNode("f4", "Tmr_On.DN")),
                        outputs = listOf(OteNode("fo1", "Beacon_Out"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Enable_Flash", "Enable_Flash", IoControlType.SELECTOR_SWITCH, true)
            )
        ),
        BenchTemplate(
            id = "bench_tof",
            title = "TOF Cooldown Fan",
            subtitle = "Off-delay fan overrun after heater stops",
            program = LadderProgram(
                title = "TOF Cooldown",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Hold .DN for 2500ms after Heater_On drops",
                        inputs = listOf(XicNode("tof1", "Heater_On")),
                        outputs = listOf(TofNode("tof_t", "Cool_Tmr", 2500L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Drive Cool_Fan",
                        inputs = listOf(XicNode("tof2", "Cool_Tmr.DN")),
                        outputs = listOf(OteNode("tof_o", "Cool_Fan"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Heater_On", "Heater_On", IoControlType.SELECTOR_SWITCH, false)
            )
        ),
        BenchTemplate(
            id = "bench_counter",
            title = "Batch Counter + Reset",
            subtitle = "CTU rising-edge part counter with manual RES",
            program = LadderProgram(
                title = "Batch Counter + RES",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Count parts up to 4",
                        inputs = listOf(XicNode("c1", "Part_Sensor")),
                        outputs = listOf(CtuNode("ctu1", "Batch_Cnt", 4))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Batch complete",
                        inputs = listOf(XicNode("c2", "Batch_Cnt.DN")),
                        outputs = listOf(OteNode("co1", "Batch_Ready"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Reset batch",
                        inputs = listOf(XicNode("c3", "Reset_PB")),
                        outputs = listOf(ResNode("cres", "Batch_Cnt"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Part_Sensor", "Part_Sensor", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_PB", "Reset_PB", IoControlType.MOMENTARY_NO, false)
            )
        ),
        BenchTemplate(
            id = "bench_fault_trap",
            title = "Fault Trap (OTL/OTU)",
            subtitle = "Retentive alarm trap with interlocked reset",
            program = LadderProgram(
                title = "Fault Trap Circuit",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Latch fault on spike",
                        inputs = listOf(XicNode("ft_1", "Overload_Trip")),
                        outputs = listOf(OtlNode("ft_o1", "Fault_Lamp"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Unlatch only when trip cleared",
                        inputs = listOf(
                            XicNode("ft_2", "Reset_Fault_PB"),
                            XioNode("ft_3", "Overload_Trip")
                        ),
                        outputs = listOf(OtuNode("ft_o2", "Fault_Lamp"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Overload_Trip", "Overload_Trip", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_Fault_PB", "Reset_Fault_PB", IoControlType.MOMENTARY_NO, false)
            )
        ),
        BenchTemplate(
            id = "bench_ton_delay",
            title = "Timer-On-Delay (TON)",
            subtitle = "Pre-start warning horn (.TT) then conveyor start (.DN)",
            program = LadderProgram(
                title = "Timer-On-Delay (TON)",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Start 2000ms on-delay timer",
                        inputs = listOf(XicNode("bt1", "Start_Switch")),
                        outputs = listOf(TonNode("bt_t1", "Startup_Tmr", 2000L))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Warning horn while timing (.TT)",
                        inputs = listOf(XicNode("bt2", "Startup_Tmr.TT")),
                        outputs = listOf(OteNode("bt_o1", "Horn_Beacon"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Conveyor run when done (.DN)",
                        inputs = listOf(XicNode("bt3", "Startup_Tmr.DN")),
                        outputs = listOf(OteNode("bt_o2", "Conveyor_Run"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_Switch", "Start_Switch", IoControlType.SELECTOR_SWITCH, false)
            )
        ),
        BenchTemplate(
            id = "bench_analog_alarm",
            title = "Analog Threshold Monitor",
            subtitle = "Compare AO_Pot_1 against safe and high-limit bands",
            program = LadderProgram(
                title = "Analog Threshold Monitor",
                initialAnalogTags = mapOf("AO_Pot_1" to 40),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Safe band: AO_Pot_1 < 75%",
                        inputs = listOf(LesNode("ba_1", "AO_Pot_1", 75)),
                        outputs = listOf(OteNode("ba_o1", "Safe_LED"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "High alarm: AO_Pot_1 > 74%",
                        inputs = listOf(GrtNode("ba_2", "AO_Pot_1", 74)),
                        outputs = listOf(OteNode("ba_o2", "High_Alarm"))
                    )
                )
            ),
            ioControls = emptyList()
        ),
        BenchTemplate(
            id = "bench_lim_deadband",
            title = "LIM Safe Operating Window",
            subtitle = "Keep AO_Pot_1 inside 30%..70% optimal pressure band",
            program = LadderProgram(
                title = "LIM Deadband Window",
                initialAnalogTags = mapOf("AO_Pot_1" to 50),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "In-spec window: 30% <= AO_Pot_1 <= 70%",
                        inputs = listOf(LimNode("blim_1", "AO_Pot_1", 30, 70)),
                        outputs = listOf(OteNode("blim_o1", "In_Band_OK"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Out-of-band trip: inverted LIM (71..29)",
                        inputs = listOf(LimNode("blim_2", "AO_Pot_1", 71, 29)),
                        outputs = listOf(OteNode("blim_o2", "Out_Of_Band_Fault"))
                    )
                )
            ),
            ioControls = emptyList()
        ),
        BenchTemplate(
            id = "bench_step_sequencer",
            title = "EQU / MOV Step Sequencer",
            subtitle = "Advance Step_No 0 -> 1 -> 2 and decode active phase",
            program = LadderProgram(
                title = "EQU / MOV Step Sequencer",
                initialIntTags = mapOf("Step_No" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Advance Step_No to 1 when Step_No == 0 and Advance_PB pressed",
                        inputs = listOf(
                            EquNode("bseq_e0", "Step_No", 0),
                            XicNode("bseq_x0", "Advance_PB")
                        ),
                        outputs = listOf(MovNode("bseq_m1", sourceTag = null, sourceLiteral = 1, destTag = "Step_No"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Show Step 1 Ready lamp when Step_No == 1",
                        inputs = listOf(EquNode("bseq_e1", "Step_No", 1)),
                        outputs = listOf(OteNode("bseq_o1", "Step1_Running"))
                    ),
                    LadderRung(
                        index = 2,
                        comment = "Reset Step_No back to 0 when Reset_PB pressed",
                        inputs = listOf(XicNode("bseq_xr", "Reset_PB")),
                        outputs = listOf(MovNode("bseq_mr", sourceTag = null, sourceLiteral = 0, destTag = "Step_No"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Advance_PB", "Advance_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Reset_PB", "Reset_PB", IoControlType.MOMENTARY_NO, false)
            )
        ),
        BenchTemplate(
            id = "bench_math_scaling",
            title = "Analog RPM Math Scaler",
            subtitle = "Compute Scaled_RPM = AO_Pot_1 * 18 and check overspeed",
            program = LadderProgram(
                title = "Analog RPM Math Scaler",
                initialAnalogTags = mapOf("AO_Pot_1" to 50),
                initialIntTags = mapOf("Scaled_RPM" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Scale AO_Pot_1 (0-100%) x 18 -> Scaled_RPM (0-1800 RPM)",
                        inputs = listOf(XicNode("bmath_en", "Drive_Enable")),
                        outputs = listOf(
                            MathNode(
                                id = "bmath_mul",
                                op = MathOp.MUL,
                                sourceATag = "AO_Pot_1",
                                sourceALiteral = 0,
                                sourceBTag = null,
                                sourceBLiteral = 18,
                                destTag = "Scaled_RPM"
                            )
                        )
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Overspeed warning when Scaled_RPM > 1400",
                        inputs = listOf(GrtNode("bmath_grt", "Scaled_RPM", 1400)),
                        outputs = listOf(OteNode("bmath_alm", "Overspeed_Alarm"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Drive_Enable", "Drive_Enable", IoControlType.SELECTOR_SWITCH, true)
            )
        ),
        BenchTemplate(
            id = "bench_parallel_outputs",
            title = "Parallel Output Branches",
            subtitle = "One input condition drives Motor_Run, Beacon, and TON simultaneously",
            program = LadderProgram(
                title = "Parallel Output Branches",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Start_Switch drives 3 parallel output branches at once",
                        inputs = listOf(
                            XicNode("bpo_in1", "Start_Switch"),
                            XicNode("bpo_in2", "Guard_NC")
                        ),
                        outputs = listOf(
                            OteNode("bpo_o1", "Motor_Run"),
                            OteNode("bpo_o2", "Run_Beacon"),
                            TonNode("bpo_t1", "Run_Tmr", 2000L)
                        )
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Ready lamp energizes after 2s timer completes",
                        inputs = listOf(XicNode("bpo_in3", "Run_Tmr.DN")),
                        outputs = listOf(OteNode("bpo_o3", "Up_To_Speed"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Start_Switch", "Start_Switch", IoControlType.SELECTOR_SWITCH, false),
                IoControlSpec("Guard_NC", "Guard_NC", IoControlType.MOMENTARY_NC, true)
            )
        )
    )
}
