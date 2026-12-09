package com.example.data.curriculum

import com.example.plc.BslNode
import com.example.plc.EquNode
import com.example.plc.FflNode
import com.example.plc.FfuNode
import com.example.plc.GrtNode
import com.example.plc.IoControlSpec
import com.example.plc.IoControlType
import com.example.plc.JsrNode
import com.example.plc.LadderProgram
import com.example.plc.LadderRung
import com.example.plc.LesNode
import com.example.plc.LimNode
import com.example.plc.MathNode
import com.example.plc.MathOp
import com.example.plc.OsfNode
import com.example.plc.OteNode
import com.example.plc.OtlNode
import com.example.plc.PidNode
import com.example.plc.PlcRoutine
import com.example.plc.ProcessPlantModel
import com.example.plc.RoutineKind
import com.example.plc.SbrNode
import com.example.plc.SqoNode
import com.example.plc.XicNode
import com.example.plc.XioNode

internal object CurriculumBenchTemplatesPart3 {
    val benchTemplates: List<BenchTemplate> = listOf(
        BenchTemplate(
            id = "bench_osf_falling",
            title = "OSF Trailing-Edge Counter",
            subtitle = "Pulse once on 1 -> 0 release transition of Photo_Eye",
            program = LadderProgram(
                title = "OSF Trailing-Edge",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Pulse Exit_Pulse when Photo_Eye turns OFF",
                        inputs = listOf(
                            XicNode("bosf_1", "Photo_Eye"),
                            OsfNode("bosf_n", storageTag = "Exit_SB", outputBitTag = "Exit_Pulse")
                        ),
                        outputs = listOf(OteNode("bosf_o1", "Exit_Pulse_Lamp"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Latch Exit_Latched on falling pulse",
                        inputs = listOf(XicNode("bosf_2", "Exit_Pulse")),
                        outputs = listOf(OtlNode("bosf_o2", "Exit_Latched"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Photo_Eye", "Photo_Eye", IoControlType.SELECTOR_SWITCH, false)
            )
        ),
        BenchTemplate(
            id = "bench_bsl_conveyor",
            title = "BSL Conveyor Reject Shift",
            subtitle = "Track Bad_Part flags through 8 stations",
            program = LadderProgram(
                title = "BSL Reject Tracking",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Shift Bad_Part bit into Reject_SR on Index_Pulse",
                        inputs = listOf(XicNode("bbsl_1", "Index_Pulse")),
                        outputs = listOf(BslNode("bbsl_blk", arrayTag = "Reject_SR", bitTag = "Bad_Part", length = 8))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Fire Diverter_Sol when station 3 holds a bad part",
                        inputs = listOf(XicNode("bbsl_2", "Reject_SR.3")),
                        outputs = listOf(OteNode("bbsl_o1", "Diverter_Sol"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Index_Pulse", "Index_Pulse", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Bad_Part", "Bad_Part", IoControlType.SELECTOR_SWITCH, false)
            )
        ),
        BenchTemplate(
            id = "bench_sqo_sequencer",
            title = "SQO 4-Step Drum Sequencer",
            subtitle = "Walk 0x0F masked output patterns with Step_Pulse",
            program = LadderProgram(
                title = "SQO 4-Step Drum",
                initialIntTags = mapOf("Drum_Word" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Advance Drum_Seq on each rising edge",
                        inputs = listOf(XicNode("bsqo_1", "Step_Pulse")),
                        outputs = listOf(SqoNode("bsqo_blk", "Drum_Seq", "Drum_Word", mask = 0x0F, steps = listOf(1, 2, 4, 8)))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Cycle complete lamp on .DN",
                        inputs = listOf(XicNode("bsqo_2", "Drum_Seq.DN")),
                        outputs = listOf(OteNode("bsqo_o1", "Cycle_Done"))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Step_Pulse", "Step_Pulse", IoControlType.MOMENTARY_NO, false)
            )
        ),
        BenchTemplate(
            id = "bench_fifo_queue",
            title = "FFL / FFU Part Buffer",
            subtitle = "Load incoming part IDs and unload oldest job",
            program = LadderProgram(
                title = "FIFO Part Queue",
                initialIntTags = mapOf("Next_ID" to 101, "Active_ID" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Push Next_ID into Job_Queue",
                        inputs = listOf(XicNode("bfifo_1", "Load_PB")),
                        outputs = listOf(FflNode("bfifo_l", fifoTag = "Job_Queue", sourceTag = "Next_ID", capacity = 6))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Pop oldest job into Active_ID",
                        inputs = listOf(XicNode("bfifo_2", "Unload_PB")),
                        outputs = listOf(FfuNode("bfifo_u", fifoTag = "Job_Queue", destTag = "Active_ID", capacity = 6))
                    )
                )
            ),
            ioControls = listOf(
                IoControlSpec("Load_PB", "Load_PB", IoControlType.MOMENTARY_NO, false),
                IoControlSpec("Unload_PB", "Unload_PB", IoControlType.MOMENTARY_NO, false)
            )
        ),
        BenchTemplate(
            id = "bench_jsr_subroutine",
            title = "JSR Modular Subroutine",
            subtitle = "Call SafetyCheck subroutine when Auto_Mode = 1",
            program = LadderProgram(
                title = "JSR Modular Safety",
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Call SafetyCheck subroutine",
                        inputs = listOf(XicNode("bjsr_1", "Auto_Mode")),
                        outputs = listOf(JsrNode("bjsr_call", "SafetyCheck", "SafetyCheck"))
                    ),
                    LadderRung(
                        index = 1,
                        comment = "Enable Spindle_OK when Sub_Permit = 1",
                        inputs = listOf(
                            XicNode("bjsr_2", "Auto_Mode"),
                            XicNode("bjsr_3", "Sub_Permit")
                        ),
                        outputs = listOf(OteNode("bjsr_o1", "Spindle_OK"))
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
                                comment = "Set Sub_Permit when Guard_NC is closed",
                                inputs = listOf(XicNode("bjsr_s1", "Guard_NC")),
                                outputs = listOf(
                                    SbrNode("bjsr_sbr", "SafetyCheck"),
                                    OteNode("bjsr_so", "Sub_Permit")
                                )
                            )
                        )
                    )
                ),
                processModel = ProcessPlantModel.CNC_AXIS
            ),
            ioControls = listOf(
                IoControlSpec("Auto_Mode", "Auto_Mode", IoControlType.SELECTOR_SWITCH, true),
                IoControlSpec("Guard_NC", "Guard_NC", IoControlType.MOMENTARY_NC, true)
            )
        ),
        BenchTemplate(
            id = "bench_pid_tank",
            title = "PID Tank Level Controller",
            subtitle = "Closed-loop level control targeting AO_Pot_1 setpoint",
            program = LadderProgram(
                title = "PID Tank Level Loop",
                initialAnalogTags = mapOf("AO_Pot_1" to 60),
                initialIntTags = mapOf("Tank_Level_PV" to 20, "Valve_CV" to 0),
                rungs = listOf(
                    LadderRung(
                        index = 0,
                        comment = "Closed-loop PID control",
                        inputs = listOf(XicNode("bpid_1", "Loop_Enable")),
                        outputs = listOf(
                            PidNode(
                                id = "bpid_blk",
                                loopTag = "Tank_PID",
                                pvTag = "Tank_Level_PV",
                                spTag = "AO_Pot_1",
                                cvTag = "Valve_CV",
                                kp = 1.6f,
                                ki = 0.35f,
                                kd = 0.12f
                            )
                        )
                    )
                ),
                processModel = ProcessPlantModel.TANK_FILL
            ),
            ioControls = listOf(
                IoControlSpec("Loop_Enable", "Loop_Enable", IoControlType.SELECTOR_SWITCH, true)
            )
        )
    )
}
