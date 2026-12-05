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

internal object CurriculumPathwaysPart3 {

    val pathways: List<Pathway> = listOf(
        Pathway(
            id = "pw_analog_compare",
            order = 6,
            title = "Analog & Comparators",
            subtitle = "Threshold alarms, LIM deadbands, and OSF/ONS edge triggers.",
            theme = PathwayTheme.CYAN,
            nodes = listOf(
                LessonNode(
                    id = "node_6_1",
                    pathwayId = "pw_analog_compare",
                    order = 1,
                    title = "GRT / LES — Analog Thresholds",
                    summary = "Compare live 0–100% analog channels against alarm and safe setpoints.",
                    durationMinutes = 4,
                    xpReward = 110,
                    conceptIds = listOf("grt_les"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "6_1_c1",
                            title = "Analog Signals & Relational Contacts",
                            mnemonicBadge = "GRT / LES",
                            body = "Field pressure, level, and speed transducers wire into Analog Input words (0–100%). Relational instructions such as GRT (Greater Than) and LES (Less Than) sit on the input side of a rung and pass continuity whenever their numeric test holds true.",
                            tipTitle = "Avoid Double-Coiling Bands",
                            tipBody = "Use distinct coil tags (Safe_Band_OK vs High_Temp_Alarm) or separate rungs with clean threshold splits so last-rung-wins conflicts never mask alarms."
                        ),
                        InteractiveLabStep(
                            id = "6_1_lab1",
                            title = "High Temperature Threshold Alarm",
                            instructionPrompt = "Sweep AO_Pot_1 up to 75% or higher using the analog slider below so High_Temp_Alarm energizes cleanly.",
                            program = LadderProgram(
                                title = "Analog Threshold Monitor",
                                initialAnalogTags = mapOf("AO_Pot_1" to 40),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Safe operating band below 75%",
                                        inputs = listOf(LesNode("6_1_les", "AO_Pot_1", 75)),
                                        outputs = listOf(OteNode("6_1_o1", "Safe_Band_OK"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "High temperature alarm at 75% or above",
                                        inputs = listOf(GrtNode("6_1_grt", "AO_Pot_1", 74)),
                                        outputs = listOf(OteNode("6_1_o2", "High_Temp_Alarm"))
                                    )
                                )
                            ),
                            ioControls = emptyList(),
                            objectiveSummary = "Drive AO_Pot_1 >= 75% to trip High_Temp_Alarm",
                            objectiveId = "obj_analog_high_trip"
                        ),
                        RecallQuizStep(
                            id = "6_1_q1",
                            title = "Threshold Boundary Check",
                            question = "When AO_Pot_1 reads exactly 75%, which relational instruction passes rung continuity?",
                            options = listOf(
                                "GRT(AO_Pot_1 > 74) passes while LES(AO_Pot_1 < 75) is false",
                                "Both GRT(AO_Pot_1 > 74) and LES(AO_Pot_1 < 75) pass",
                                "Neither instruction passes at 75%"
                            ),
                            correctIndex = 0,
                            explanation = "GRT is strictly greater than (75 > 74 is true) and LES is strictly less than (75 < 75 is false), creating a clean boundary handoff.",
                            conceptId = "grt_les"
                        )
                    )
                ),
                LessonNode(
                    id = "node_6_2",
                    pathwayId = "pw_analog_compare",
                    order = 2,
                    title = "LIM — Safe Operating Window",
                    summary = "Detect inside-band vs wrapped outside-band process faults.",
                    durationMinutes = 4,
                    xpReward = 115,
                    conceptIds = listOf("lim"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "6_2_c1",
                            title = "Inclusive vs Wrapped Limit Tests",
                            mnemonicBadge = "LIM",
                            body = "LIM tests a value against Low Limit and High Limit. When Low <= High (e.g., 30..70), LIM is true INSIDE [30, 70] inclusive. When Low > High (e.g., 71..29), Studio 5000 wraps the window so LIM is true ONLY OUTSIDE the safe band (<= 29 or >= 71).",
                            tipTitle = "One Block Replaces Two",
                            tipBody = "A single LIM(71..29) instruction monitors both under-pressure and over-pressure faults without needing parallel LES + GRT branches."
                        ),
                        InteractiveLabStep(
                            id = "6_2_lab1",
                            title = "Windowed Pressure Monitor",
                            instructionPrompt = "Sweep AO_Pot_1 inside 30–70% to light Band_Healthy, then drag outside (>= 71% or <= 29%) to trip Out_Of_Band!",
                            program = LadderProgram(
                                title = "LIM Window Test",
                                initialAnalogTags = mapOf("AO_Pot_1" to 50),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Healthy window 30%..70%",
                                        inputs = listOf(LimNode("6_2_lim1", "AO_Pot_1", 30, 70)),
                                        outputs = listOf(OteNode("6_2_o1", "Band_Healthy"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Wrapped fault band <=29% or >=71%",
                                        inputs = listOf(LimNode("6_2_lim2", "AO_Pot_1", 71, 29)),
                                        outputs = listOf(OteNode("6_2_o2", "Out_Of_Band"))
                                    )
                                )
                            ),
                            ioControls = emptyList(),
                            objectiveSummary = "Test inside 30–70% then push AO_Pot_1 out of band",
                            objectiveId = "obj_lim_band"
                        ),
                        RecallQuizStep(
                            id = "6_2_q1",
                            title = "Wrapped LIM Behavior",
                            question = "With LIM configured as Low = 80 and High = 20, when does the instruction pass power?",
                            options = listOf(
                                "When the tested tag is <= 20 or >= 80",
                                "Never, because Low is greater than High",
                                "Only when the tag equals 50"
                            ),
                            correctIndex = 0,
                            explanation = "In Studio 5000 / Logix, setting Low > High wraps the circular limit test so it conducts outside the gap (Test <= High OR Test >= Low).",
                            conceptId = "lim"
                        )
                    )
                ),
                LessonNode(
                    id = "node_6_3",
                    pathwayId = "pw_analog_compare",
                    order = 3,
                    title = "OSF & ONS — Falling & Inline Edges",
                    summary = "Trigger one-scan actions on release edges and inline logic.",
                    durationMinutes = 4,
                    xpReward = 120,
                    conceptIds = listOf("osf_ons", "osr"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "6_3_c1",
                            title = "Catching Falling Transitions & Series Pulses",
                            mnemonicBadge = "OSF / ONS",
                            body = "While OSR pulses on a 0 -> 1 rising transition, OSF (One-Shot Falling) emits a single-scan Output Bit pulse when incoming logic drops 1 -> 0! ONS (One-Shot) acts inline on the rung itself: it needs only one storage bit tag and lets series power through for a single rising scan.",
                            tipTitle = "Part-Exit Detection",
                            tipBody = "Photo-eyes often count parts cleanly on OSF (the instant the trailing edge clears the beam) rather than when the box first enters."
                        ),
                        InteractiveLabStep(
                            id = "6_3_lab1",
                            title = "Trailing-Edge Box Release",
                            instructionPrompt = "Turn Photo_Eye ON to sense an arriving box, then turn Photo_Eye OFF to fire OSF and latch Part_Cleared!",
                            program = LadderProgram(
                                title = "OSF Falling-Edge Capture",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Emit Exit_Pulse for 1 scan when Photo_Eye turns OFF",
                                        inputs = listOf(
                                            XicNode("6_3_x1", "Photo_Eye"),
                                            OsfNode("6_3_osf", storageTag = "Exit_SB", outputBitTag = "Exit_Pulse")
                                        ),
                                        outputs = listOf(OteNode("6_3_o1", "Exit_Seen"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Capture single-scan falling pulse on Part_Cleared",
                                        inputs = listOf(XicNode("6_3_x2", "Exit_Pulse")),
                                        outputs = listOf(OtlNode("6_3_o2", "Part_Cleared"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Photo_Eye", "Photo_Eye", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Toggle Photo_Eye ON then OFF to latch Part_Cleared",
                            objectiveId = "obj_osf_pulse"
                        ),
                        RecallQuizStep(
                            id = "6_3_q1",
                            title = "When OSF Fires",
                            question = "When does an OSF instruction set its Output Bit (OB) to 1 for one scan?",
                            options = listOf(
                                "On a true-to-false (1 -> 0) transition of its rung-in condition",
                                "Continuously while the rung-in condition stays false",
                                "On a false-to-true (0 -> 1) transition"
                            ),
                            correctIndex = 0,
                            explanation = "OSF (One-Shot Falling) remembers the previous scan's true state in its Storage Bit and pulses its Output Bit for one scan when rung-in drops from 1 to 0.",
                            conceptId = "osf_ons"
                        )
                    )
                )
            )
        ),
        Pathway(
            id = "pw_sequencers_math",
            order = 7,
            title = "Sequencers & Scaling",
            subtitle = "Math scaling, BSL bit shifts, SQO drum steps, and FIFO queues.",
            theme = PathwayTheme.AMBER,
            nodes = listOf(
                LessonNode(
                    id = "node_7_1",
                    pathwayId = "pw_sequencers_math",
                    order = 1,
                    title = "MUL / ADD — Engineering Scaling",
                    summary = "Transform raw analog percentages into RPM, PSI, and flow units.",
                    durationMinutes = 4,
                    xpReward = 125,
                    conceptIds = listOf("math_ops"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "7_1_c1",
                            title = "Linear Scaling in Ladder Math",
                            mnemonicBadge = "MUL / ADD",
                            body = "Industrial HMIs display RPM, PSI, or gallons/min rather than raw 0–100% analog counts. Chaining MUL (gain) and ADD (offset) top-to-bottom computes real engineering units every scan while DIV safely skips divide-by-zero conditions.",
                            tipTitle = "Mind Rung Order",
                            tipBody = "Place the MUL rung ABOVE the ADD or GRT rung that reads its destination register—top-to-bottom scan guarantees zero 1-scan lag."
                        ),
                        InteractiveLabStep(
                            id = "7_1_lab1",
                            title = "Conveyor Speed RPM Scaler",
                            instructionPrompt = "With Drive_Enable ON, raise AO_Pot_1 until Scaled_RPM reaches at least 1200 RPM (60% x 20).",
                            program = LadderProgram(
                                title = "Analog RPM Scaler",
                                initialAnalogTags = mapOf("AO_Pot_1" to 30),
                                initialIntTags = mapOf("Scaled_RPM" to 0),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Scaled_RPM = AO_Pot_1 x 20",
                                        inputs = listOf(XicNode("7_1_x1", "Drive_Enable")),
                                        outputs = listOf(
                                            MathNode(
                                                id = "7_1_mul",
                                                op = MathOp.MUL,
                                                sourceATag = "AO_Pot_1",
                                                sourceALiteral = 0,
                                                sourceBTag = null,
                                                sourceBLiteral = 20,
                                                destTag = "Scaled_RPM"
                                            )
                                        )
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "High speed ready when Scaled_RPM >= 1200",
                                        inputs = listOf(GrtNode("7_1_grt", "Scaled_RPM", 1199)),
                                        outputs = listOf(OteNode("7_1_o1", "High_Speed_OK"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Drive_Enable", "Drive_Enable", IoControlType.SELECTOR_SWITCH, true)
                            ),
                            objectiveSummary = "Scale AO_Pot_1 so Scaled_RPM >= 1200",
                            objectiveId = "obj_math_scale"
                        ),
                        RecallQuizStep(
                            id = "7_1_q1",
                            title = "Scan Order in Math Chains",
                            question = "If Rung 1 compares Scaled_RPM > 1000 and Rung 0 multiplies AO_Pot_1 x 20 into Scaled_RPM, when does Rung 1 see the updated value?",
                            options = listOf(
                                "On the exact same scan, because Rung 0 executes before Rung 1",
                                "Only after toggling Drive_Enable off and on",
                                "Two scans later after Output Image Update"
                            ),
                            correctIndex = 0,
                            explanation = "PLC logic executes left-to-right, top-to-bottom within a single scan, so Rung 1 immediately sees the value written by Rung 0.",
                            conceptId = "math_ops"
                        )
                    )
                ),
                LessonNode(
                    id = "node_7_2",
                    pathwayId = "pw_sequencers_math",
                    order = 2,
                    title = "BSL & SQO — Shift & Drum Sequencer",
                    summary = "Track moving rejects bit-by-bit and drive masked output patterns.",
                    durationMinutes = 5,
                    xpReward = 135,
                    conceptIds = listOf("bsl_sqo"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "7_2_c1",
                            title = "Edge-Triggered Shift Registers & Drum Tables",
                            mnemonicBadge = "BSL / SQO",
                            body = "BSL (Bit Shift Left) shifts an array of bits one station per rising edge, loading a Bit Address into bit 0 and capturing the last bit in .UL. SQO (Sequencer Output) advances .POS on each false-to-true pulse, masks a step word with AND Mask, and writes the output pattern to a destination register.",
                            tipTitle = "Pulse Once Per Part",
                            tipBody = "Both BSL and SQO advance on every false-to-true transition. Always pair them with an encoder pulse or one-shot so a held button doesn't race through every step."
                        ),
                        InteractiveLabStep(
                            id = "7_2_lab1",
                            title = "4-Stage Indexed SQO Drum",
                            instructionPrompt = "Cycle Step_Pulse ON and OFF 4 times to walk Seq_Ctrl through all 4 steps and trigger Seq_Ctrl.DN!",
                            program = LadderProgram(
                                title = "4-Stage SQO Machine Cycle",
                                initialIntTags = mapOf("Valve_Word" to 0),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Advance SQO step word on each rising edge",
                                        inputs = listOf(XicNode("7_2_x1", "Step_Pulse")),
                                        outputs = listOf(
                                            SqoNode(
                                                id = "7_2_sqo",
                                                sequencerTag = "Seq_Ctrl",
                                                destTag = "Valve_Word",
                                                mask = 0x0F,
                                                steps = listOf(1, 2, 4, 8)
                                            )
                                        )
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Indicate cycle completion when Seq_Ctrl.DN = 1",
                                        inputs = listOf(XicNode("7_2_x2", "Seq_Ctrl.DN")),
                                        outputs = listOf(OteNode("7_2_o1", "Cycle_Done"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Step_Pulse", "Step_Pulse", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Pulse Step_Pulse 4 times until Seq_Ctrl.DN latches",
                            objectiveId = "obj_sqo_step"
                        ),
                        RecallQuizStep(
                            id = "7_2_q1",
                            title = "SQO Bit Mask Purpose",
                            question = "What does the Mask word (e.g., 0x0F) do inside an SQO instruction?",
                            options = listOf(
                                "Performs a bitwise AND so only enabled output bits reach the destination word",
                                "Sets how many milliseconds each step stays energized",
                                "Clears all shift register bits on power-up"
                            ),
                            correctIndex = 0,
                            explanation = "SQO computes (Step_Word AND Mask) before writing to Dest, allowing selected output bits to be controlled without disturbing masked-off bits.",
                            conceptId = "bsl_sqo"
                        )
                    )
                ),
                LessonNode(
                    id = "node_7_3",
                    pathwayId = "pw_sequencers_math",
                    order = 3,
                    title = "FFL / FFU — FIFO Part Queue",
                    summary = "Buffer incoming inspection IDs and dispatch them First-In-First-Out.",
                    durationMinutes = 5,
                    xpReward = 140,
                    conceptIds = listOf("fifo_queue"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "7_3_c1",
                            title = "First-In First-Out Queuing",
                            mnemonicBadge = "FFL / FFU",
                            body = "FFL (FIFO Load) pushes a source integer into the back of a shared queue on each rising edge, incrementing .LEN. FFU (FIFO Unload) pops the oldest entry from slot 0 into Dest and shifts remaining items forward, updating .EM (Empty) and .DN (Full).",
                            tipTitle = "Same Queue Tag",
                            tipBody = "Both FFL and FFU must reference the exact same queue structure tag (for example Part_Queue) so load/unload pointers stay synchronized."
                        ),
                        InteractiveLabStep(
                            id = "7_3_lab1",
                            title = "Load & Dispatch Part Queue",
                            instructionPrompt = "Pulse Load_PB twice to queue 2 parts (Part_Queue.LEN = 2), then pulse Unload_PB once to pop the first ID into Active_Job!",
                            program = LadderProgram(
                                title = "FIFO Dispatch Buffer",
                                initialIntTags = mapOf("Next_Job_ID" to 42, "Active_Job" to 0),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Load Next_Job_ID into Part_Queue",
                                        inputs = listOf(XicNode("7_3_x1", "Load_PB")),
                                        outputs = listOf(FflNode("7_3_ffl", fifoTag = "Part_Queue", sourceTag = "Next_Job_ID", capacity = 6))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Unload oldest queued ID into Active_Job",
                                        inputs = listOf(XicNode("7_3_x2", "Unload_PB")),
                                        outputs = listOf(FfuNode("7_3_ffu", fifoTag = "Part_Queue", destTag = "Active_Job", capacity = 6))
                                    ),
                                    LadderRung(
                                        index = 2,
                                        comment = "Queue empty indicator (.EM)",
                                        inputs = listOf(XicNode("7_3_x3", "Part_Queue.EM")),
                                        outputs = listOf(OteNode("7_3_o1", "Queue_Empty"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Load_PB", "Load_PB", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Unload_PB", "Unload_PB", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Load 2 parts via Load_PB and unload 1 with Unload_PB",
                            objectiveId = "obj_fifo_cycle"
                        ),
                        RecallQuizStep(
                            id = "7_3_q1",
                            title = "FIFO Empty Flag",
                            question = "When the last item is unloaded from Part_Queue via FFU, which control bit turns TRUE (1)?",
                            options = listOf(
                                "Part_Queue.EM (Empty)",
                                "Part_Queue.DN (Done / Full)",
                                "Part_Queue.UL (Unloaded Bit)"
                            ),
                            correctIndex = 0,
                            explanation = "When queue length drops to 0, .EM transitions to 1 so downstream dispatch rungs know no buffered items remain.",
                            conceptId = "fifo_queue"
                        )
                    )
                )
            )
        ),
        Pathway(
            id = "pw_subroutines_pid",
            order = 8,
            title = "Subroutines & Closed-Loop Control",
            subtitle = "Modular JSR/SBR execution flow and PID closed-loop tank tuning.",
            theme = PathwayTheme.EMERALD,
            nodes = listOf(
                LessonNode(
                    id = "node_8_1",
                    pathwayId = "pw_subroutines_pid",
                    order = 1,
                    title = "JSR / SBR & JMP / LBL — Scan Flow",
                    summary = "Organize reusable safety subroutines and guard against scan watchdogs.",
                    durationMinutes = 5,
                    xpReward = 150,
                    conceptIds = listOf("jsr_jmp"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "8_1_c1",
                            title = "Subroutines, Jumps & Watchdog Faults",
                            mnemonicBadge = "JSR / JMP",
                            body = "JSR transfers scan execution from MainRoutine into a named SBR subroutine whenever its rung is true, then returns cleanly to the next rung. JMP skips forward (or backward) to a matching LBL within the routine. Excessive backward jumps or recursive JSR loops trip a recoverable PLC Watchdog Fault!",
                            tipTitle = "Last State Retained",
                            tipBody = "If a JSR stops being called because its rung goes false, OTE coils inside that subroutine stop scanning and retain their last state!"
                        ),
                        InteractiveLabStep(
                            id = "8_1_lab1",
                            title = "Modular Safety Check Call",
                            instructionPrompt = "Turn ON Enable_Sub while Guard_OK is closed to execute JSR -> SafetyCheck and energize Machine_Ready.",
                            program = LadderProgram(
                                title = "JSR Safety Subroutine",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Call SafetyCheck subroutine when Enable_Sub is ON",
                                        inputs = listOf(XicNode("8_1_x1", "Enable_Sub")),
                                        outputs = listOf(JsrNode("8_1_jsr", targetRoutineId = "SafetyCheck", targetRoutineName = "SafetyCheck"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Drive Machine_Ready once Sub_Permit is set",
                                        inputs = listOf(
                                            XicNode("8_1_x2", "Enable_Sub"),
                                            XicNode("8_1_x3", "Sub_Permit")
                                        ),
                                        outputs = listOf(OteNode("8_1_o1", "Machine_Ready"))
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
                                                comment = "Subroutine entry verifies guard switch",
                                                inputs = listOf(XicNode("8_1_sx1", "Guard_OK")),
                                                outputs = listOf(
                                                    SbrNode("8_1_sbr", "SafetyCheck"),
                                                    OteNode("8_1_so1", "Sub_Permit")
                                                )
                                            )
                                        )
                                    )
                                ),
                                processModel = ProcessPlantModel.CNC_AXIS
                            ),
                            ioControls = listOf(
                                IoControlSpec("Enable_Sub", "Enable_Sub", IoControlType.SELECTOR_SWITCH, false),
                                IoControlSpec("Guard_OK", "Guard_OK", IoControlType.MOMENTARY_NC, true)
                            ),
                            objectiveSummary = "Execute SafetyCheck via JSR and turn Machine_Ready ON",
                            objectiveId = "obj_jsr_subroutine"
                        ),
                        RecallQuizStep(
                            id = "8_1_q1",
                            title = "Unscanned Subroutine Coils",
                            question = "If Sub_Permit was turned ON inside SafetyCheck via OTE, and then Enable_Sub drops to 0 so MainRoutine stops calling JSR(SafetyCheck), what happens to Sub_Permit?",
                            options = listOf(
                                "Sub_Permit stays ON (retains its last state) because the subroutine is no longer scanned",
                                "The PLC immediately clears Sub_Permit to 0",
                                "The PLC faults with a divide-by-zero error"
                            ),
                            correctIndex = 0,
                            explanation = "OTE instructions only write 0 when their rung is scanned as false; skipping a subroutine freezes its outputs at their last value.",
                            conceptId = "jsr_jmp"
                        )
                    )
                ),
                LessonNode(
                    id = "node_8_2",
                    pathwayId = "pw_subroutines_pid",
                    order = 2,
                    title = "PID — Closed-Loop Analog Control",
                    summary = "Balance Proportional, Integral, and Derivative gain with anti-windup.",
                    durationMinutes = 5,
                    xpReward = 165,
                    conceptIds = listOf("pid_loop"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "8_2_c1",
                            title = "Closing the Loop on PV, SP & CV",
                            mnemonicBadge = "PID",
                            body = "A PID controller compares Process Variable (PV, e.g. Tank_Level_PV) against Setpoint (SP = AO_Pot_1) and computes a 0–100% Control Variable (CV = Valve_CV) every scan: P reacts to present error, I eliminates steady-state droop, and D damps overshoot while anti-windup clamps integral saturation.",
                            tipTitle = "Anti-Windup Protection",
                            tipBody = "Whenever CV hits 0% or 100%, anti-windup stops integrating error in the saturated direction so the valve doesn't overshoot wildly once setpoint is reached."
                        ),
                        InteractiveLabStep(
                            id = "8_2_lab1",
                            title = "Closed-Loop Tank Level PID",
                            instructionPrompt = "Turn Loop_Auto ON and adjust AO_Pot_1 (65% default) to watch PID modulate Valve_CV and fill Tank_Level_PV smoothly!",
                            program = LadderProgram(
                                title = "Closed-Loop PID Tank Fill",
                                initialAnalogTags = mapOf("AO_Pot_1" to 65),
                                initialIntTags = mapOf("Tank_Level_PV" to 15, "Valve_CV" to 0),
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Closed-loop PID fills Tank_Level_PV toward AO_Pot_1",
                                        inputs = listOf(XicNode("8_2_x1", "Loop_Auto")),
                                        outputs = listOf(
                                            PidNode(
                                                id = "8_2_pid",
                                                loopTag = "Tank_PID",
                                                pvTag = "Tank_Level_PV",
                                                spTag = "AO_Pot_1",
                                                cvTag = "Valve_CV",
                                                kp = 1.8f,
                                                ki = 0.4f,
                                                kd = 0.12f
                                            )
                                        )
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "At-level status lamp when Tank_Level_PV >= 45%",
                                        inputs = listOf(GrtNode("8_2_grt", "Tank_Level_PV", 44)),
                                        outputs = listOf(OteNode("8_2_o1", "Level_Reached"))
                                    )
                                ),
                                processModel = ProcessPlantModel.TANK_FILL
                            ),
                            ioControls = listOf(
                                IoControlSpec("Loop_Auto", "Loop_Auto", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Enable Loop_Auto and drive Tank_Level_PV >= 45%",
                            objectiveId = "obj_pid_settle"
                        ),
                        RecallQuizStep(
                            id = "8_2_q1",
                            title = "Integral Windup Mitigation",
                            question = "Why is anti-windup integral clamping critical on a 0–100% fill valve PID loop?",
                            options = listOf(
                                "It prevents integral buildup when the valve is already pegged at 100%, avoiding huge overshoot",
                                "It disables proportional gain below 50% level",
                                "It forces the tank drain valve shut permanently"
                            ),
                            correctIndex = 0,
                            explanation = "Without anti-windup, sustained error while CV is saturated at 100% inflates the integral term, causing massive level overshoot before draining.",
                            conceptId = "pid_loop"
                        )
                    )
                )
            )
        )
    )

    val conceptReferences: List<ConceptReference> = listOf(
        ConceptReference(
            id = "osf_ons",
            mnemonic = "OSF / ONS",
            fullName = "One-Shot Falling & Inline Edge",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──[ONS]── / ──[OSF]──",
            summary = "Detects single-scan transitions: ONS passes inline power on rising edges; OSF pulses an Output Bit for one scan on falling (1 -> 0) transitions.",
            scanBehavior = "Stores previous scan rung-in state in a dedicated storage bit so only a single scan emits true.",
            commonPitfall = "Reusing the same storage bit across two different one-shots, causing one to suppress the other.",
            benchTemplateId = "bench_osf_falling"
        ),
        ConceptReference(
            id = "bsl_sqo",
            mnemonic = "BSL / SQO",
            fullName = "Bit Shift Left & Sequencer Output",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[BSL]── / ──[SQO]──",
            summary = "BSL shifts tracking bits down an array per part pulse; SQO cycles a masked step table to drive repeatable machine phases.",
            scanBehavior = "Triggered on false-to-true rung edges; updates .UL (unloaded bit) or .POS/.DN control members.",
            commonPitfall = "Feeding a sustained switch instead of an encoder/one-shot pulse, shifting every 50ms scan.",
            benchTemplateId = "bench_sqo_sequencer"
        ),
        ConceptReference(
            id = "fifo_queue",
            mnemonic = "FFL / FFU",
            fullName = "FIFO Load & Unload Queue",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[FFL]── / ──[FFU]──",
            summary = "Buffers integer part/job IDs in arrival order and pops the oldest entry into a downstream station register.",
            scanBehavior = "Rising-edge triggered load/unload updates queue .LEN, .EM (empty), and .DN (full) bits.",
            commonPitfall = "Triggering FFL after .DN is already true or omitting matching queue names between FFL and FFU.",
            benchTemplateId = "bench_fifo_queue"
        ),
        ConceptReference(
            id = "jsr_jmp",
            mnemonic = "JSR / JMP",
            fullName = "Subroutine Call & Label Jump",
            category = ConceptCategory.ARCHITECTURE,
            symbolDiagram = "──[JSR Sub]── / ──[JMP Lbl]──",
            summary = "JSR executes modular SBR subroutines when true; JMP transfers execution within a routine to a matching LBL rung.",
            scanBehavior = "Protected by scan depth (max 8 calls) and backward jump limits (max 64) to prevent watchdog scan timeouts.",
            commonPitfall = "Calling a subroutine conditionally without resetting its OTE coils, leaving outputs frozen ON.",
            benchTemplateId = "bench_jsr_subroutine"
        ),
        ConceptReference(
            id = "pid_loop",
            mnemonic = "PID",
            fullName = "Closed-Loop PID Controller",
            category = ConceptCategory.ARCHITECTURE,
            symbolDiagram = "──[PID PV, SP -> CV]──",
            summary = "Modulates a 0–100% Control Variable continuously using Proportional, Integral, and Derivative error feedback.",
            scanBehavior = "Integrates error scaled by dt with anti-windup clamping between 0% and 100% while rung-in is true.",
            commonPitfall = "Setting Ki too high without anti-windup or forgetting to verify valve polarity relative to PV direction.",
            benchTemplateId = "bench_pid_tank"
        )
    )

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
