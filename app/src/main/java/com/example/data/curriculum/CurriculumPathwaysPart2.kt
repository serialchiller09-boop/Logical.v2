package com.example.data.curriculum

import com.example.plc.CtuNode
import com.example.plc.EquNode
import com.example.plc.GrtNode
import com.example.plc.IoControlSpec
import com.example.plc.IoControlType
import com.example.plc.LadderProgram
import com.example.plc.LadderRung
import com.example.plc.LesNode
import com.example.plc.LimNode
import com.example.plc.MathNode
import com.example.plc.MathOp
import com.example.plc.MovNode
import com.example.plc.OteNode
import com.example.plc.OtlNode
import com.example.plc.OtuNode
import com.example.plc.ParallelBranchNode
import com.example.plc.ResNode
import com.example.plc.TofNode
import com.example.plc.TonNode
import com.example.plc.XicNode
import com.example.plc.XioNode

internal object CurriculumPathwaysPart2 {

    val pathways: List<Pathway> = listOf(
        Pathway(
            id = "pw_timers",
            order = 4,
            title = "Timers (TON & TOF)",
            subtitle = "Master .EN, .TT, .DN status bits, presets, and cascaded flashers.",
            theme = PathwayTheme.CYAN,
            nodes = listOf(
                LessonNode(
                    id = "node_4_1",
                    pathwayId = "pw_timers",
                    order = 1,
                    title = "TON — Timer On Delay",
                    summary = "Delay an output using .PRE, .ACC, .TT, and .DN bits.",
                    durationMinutes = 4,
                    xpReward = 85,
                    conceptIds = listOf("ton"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "4_1_c1",
                            title = "Anatomy of an Allen-Bradley TON",
                            mnemonicBadge = "TON",
                            body = "TON (Timer On Delay) increments ACC toward PRE while rung-in is true. Three status bits tell the story: .EN (Enabled = rung true), .TT (Timer Timing = true while ACC < PRE), and .DN (Done = true once ACC reaches PRE).",
                            tipTitle = "What Resets a TON?",
                            tipBody = "Unlike a retentive timer (RTO), a TON immediately resets ACC = 0 and clears .EN, .TT, and .DN the moment its rung goes false."
                        ),
                        InteractiveLabStep(
                            id = "4_1_lab1",
                            title = "Pre-Start Horn & Conveyor Delay",
                            instructionPrompt = "Turn ON Start_Switch. Watch Horn_Beacon energize from Startup_Tmr.TT for 2.0 seconds, then Conveyor_Run energize from Startup_Tmr.DN!",
                            program = LadderProgram(
                                title = "2-Second Pre-Start Warning",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Start 2000ms on-delay timer",
                                        inputs = listOf(XicNode("n1", "Start_Switch")),
                                        outputs = listOf(TonNode("t1", "Startup_Tmr", 2000L))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Sound horn ONLY while timing (.TT)",
                                        inputs = listOf(XicNode("n2", "Startup_Tmr.TT")),
                                        outputs = listOf(OteNode("o1", "Horn_Beacon"))
                                    ),
                                    LadderRung(
                                        index = 2,
                                        comment = "Run conveyor once timer is done (.DN)",
                                        inputs = listOf(XicNode("n3", "Startup_Tmr.DN")),
                                        outputs = listOf(OteNode("o2", "Conveyor_Run"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Start_Switch", "Start_Switch", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Let Startup_Tmr reach 2000ms so Conveyor_Run energizes",
                            objectiveId = "obj_ton_done"
                        ),
                        RecallQuizStep(
                            id = "4_1_q1",
                            title = "Timing Bit Behavior",
                            question = "Once Startup_Tmr reaches PRE = 2000ms while Start_Switch stays ON, which bits are 1 (True)?",
                            options = listOf(
                                ".EN = 1, .TT = 0, .DN = 1",
                                ".EN = 1, .TT = 1, .DN = 1",
                                ".EN = 0, .TT = 0, .DN = 1"
                            ),
                            correctIndex = 0,
                            explanation = "Once ACC equals PRE, the timer is done (.DN = 1) and still enabled (.EN = 1), but it is no longer actively timing (.TT = 0).",
                            conceptId = "ton"
                        )
                    )
                ),
                LessonNode(
                    id = "node_4_2",
                    pathwayId = "pw_timers",
                    order = 2,
                    title = "TOF — Timer Off Delay",
                    summary = "Keep cooling fans or conveyors running after a stop command.",
                    durationMinutes = 4,
                    xpReward = 90,
                    conceptIds = listOf("tof"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "4_2_c1",
                            title = "Delaying Turn-Off After Rung Drops",
                            mnemonicBadge = "TOF",
                            body = "TOF (Timer Off Delay) turns .DN ON immediately when the rung goes true! Only AFTER the rung transitions from true to false does ACC count up to PRE, holding .DN true for the cooldown period.",
                            tipTitle = "Classic Fan Cooldown",
                            tipBody = "Industrial ovens and compressors use TOF so the exhaust fan keeps spinning for a few seconds after the main heater turns off."
                        ),
                        InteractiveLabStep(
                            id = "4_2_lab1",
                            title = "Heater Cooldown Fan",
                            instructionPrompt = "1) Turn ON Heater_Cmd (Cool_Fan turns ON immediately). 2) Turn OFF Heater_Cmd and watch Cool_Fan stay ON for 2.5 seconds during cooldown!",
                            program = LadderProgram(
                                title = "Off-Delay Cooldown Fan",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "TOF holds .DN true for 2500ms after Heater_Cmd drops",
                                        inputs = listOf(XicNode("n1", "Heater_Cmd")),
                                        outputs = listOf(TofNode("t1", "Cooldown_Tmr", 2500L))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Run fan while Cooldown_Tmr.DN is 1",
                                        inputs = listOf(XicNode("n2", "Cooldown_Tmr.DN")),
                                        outputs = listOf(OteNode("o1", "Cool_Fan"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Heater_Cmd", "Heater_Cmd", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Turn Heater_Cmd ON then OFF to observe TOF post-run delay",
                            objectiveId = "obj_tof_cooldown"
                        ),
                        RecallQuizStep(
                            id = "4_2_q1",
                            title = "TOF Accumulator Timing",
                            question = "When does a TOF timer's ACC value actually increment toward PRE?",
                            options = listOf(
                                "While the rung-in condition is FALSE (after having been true)",
                                "While the rung-in condition is TRUE",
                                "Only when a RES instruction executes"
                            ),
                            correctIndex = 0,
                            explanation = "TOF measures how long the rung has been OFF. While the rung is true, ACC stays at 0 and .DN stays 1.",
                            conceptId = "tof"
                        )
                    )
                ),
                LessonNode(
                    id = "node_4_3",
                    pathwayId = "pw_timers",
                    order = 3,
                    title = "Cascaded Flasher Circuit",
                    summary = "Chain two TON timers to blink an alarm beacon at 1 Hz.",
                    durationMinutes = 5,
                    xpReward = 95,
                    conceptIds = listOf("ton", "xio"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "4_3_c1",
                            title = "Self-Resetting Timer Loops",
                            mnemonicBadge = "FLASHER",
                            body = "By placing XIO(Tmr_Off.DN) ahead of Tmr_On, and driving Tmr_Off from Tmr_On.DN, the pair forms an oscillator! When Tmr_Off finishes, it breaks Tmr_On for one scan, resetting both timers cleanly.",
                            tipTitle = "Why Two Timers?",
                            tipBody = "Two TONs give you independent control over OFF duration (Tmr_On.PRE) and ON duration (Tmr_Off.PRE) for a crisp 50% duty cycle."
                        ),
                        InteractiveLabStep(
                            id = "4_3_lab1",
                            title = "Run the 1 Hz Alarm Oscillator",
                            instructionPrompt = "Close Alarm_Active and observe Alarm_Beacon cycling ON and OFF automatically using Tmr_Off and Tmr_On.",
                            program = LadderProgram(
                                title = "Dual-Timer Beacon Flasher",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "OFF-phase timer (800ms)",
                                        inputs = listOf(
                                            XicNode("n1", "Alarm_Active"),
                                            XioNode("n2", "Tmr_Off.DN")
                                        ),
                                        outputs = listOf(TonNode("t1", "Tmr_On", 800L))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "ON-phase timer (800ms)",
                                        inputs = listOf(XicNode("n3", "Tmr_On.DN")),
                                        outputs = listOf(TonNode("t2", "Tmr_Off", 800L))
                                    ),
                                    LadderRung(
                                        index = 2,
                                        comment = "Drive beacon during ON-phase",
                                        inputs = listOf(XicNode("n4", "Tmr_On.DN")),
                                        outputs = listOf(OteNode("o1", "Alarm_Beacon"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Alarm_Active", "Alarm_Active", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Activate Alarm_Active and let Alarm_Beacon pulse ON",
                            objectiveId = "obj_flasher_pulse"
                        ),
                        RecallQuizStep(
                            id = "4_3_q1",
                            title = "Flasher Duty Cycle",
                            question = "In the 3-rung flasher, which timer controls how long Alarm_Beacon stays LIT?",
                            options = listOf(
                                "Tmr_Off — because Alarm_Beacon is on while Tmr_On.DN is 1 and Tmr_Off is timing",
                                "Tmr_On — because its name contains On",
                                "Neither — OTE controls the flash speed"
                            ),
                            correctIndex = 0,
                            explanation = "While Tmr_On.DN is 1, Alarm_Beacon is energized and Tmr_Off is counting. The moment Tmr_Off reaches PRE, XIO(Tmr_Off.DN) resets everything.",
                            conceptId = "ton"
                        )
                    )
                )
            )
        ),
        Pathway(
            id = "pw_counters_capstone",
            order = 5,
            title = "Counters & Diagnostics",
            subtitle = "Count parts on rising edges, reset batches, and debug full sequences.",
            theme = PathwayTheme.EMERALD,
            nodes = listOf(
                LessonNode(
                    id = "node_5_1",
                    pathwayId = "pw_counters_capstone",
                    order = 1,
                    title = "CTU — Rising-Edge Counting",
                    summary = "Count discrete false-to-true transitions without double-counting.",
                    durationMinutes = 4,
                    xpReward = 85,
                    conceptIds = listOf("ctu"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "5_1_c1",
                            title = "One Count Per False-to-True Transition",
                            mnemonicBadge = "CTU",
                            body = "Even though a PLC scans hundreds of times per second, CTU (Count Up) only increments ACC by 1 on a rising edge—the single scan where the rung switches from false to true. Holding the sensor on won't keep counting!",
                            tipTitle = "Retentive .ACC",
                            tipBody = "Unlike TON, when a CTU rung goes false, ACC keeps its accumulated count. You need a RES instruction to zero it out."
                        ),
                        InteractiveLabStep(
                            id = "5_1_lab1",
                            title = "Count 3 Cases Into a Pallet",
                            instructionPrompt = "Pulse Case_PE three separate times until Case_Cnt.ACC reaches PRE (3) and Pallet_Full turns ON.",
                            program = LadderProgram(
                                title = "Case Pallet Counter",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Increment once per box edge",
                                        inputs = listOf(XicNode("n1", "Case_PE")),
                                        outputs = listOf(CtuNode("c1", "Case_Cnt", 3))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Signal pallet full when .DN is 1",
                                        inputs = listOf(XicNode("n2", "Case_Cnt.DN")),
                                        outputs = listOf(OteNode("o1", "Pallet_Full"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Case_PE", "Case_PE", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Trigger 3 rising edges on Case_PE to set Pallet_Full",
                            objectiveId = "obj_ctu_three"
                        ),
                        RecallQuizStep(
                            id = "5_1_q1",
                            title = "Blocked Photo-Eye",
                            question = "Suppose a box stops in front of Case_PE and stays there for 100 PLC scans. How much does Case_Cnt.ACC increase?",
                            options = listOf(
                                "+1 total (only on the initial false-to-true transition)",
                                "+100 (once per scan)",
                                "0 (CTU ignores stationary boxes)"
                            ),
                            correctIndex = 0,
                            explanation = "CTU stores its previous scan state in .CU. It only adds 1 when rung-in changes from 0 to 1.",
                            conceptId = "ctu"
                        )
                    )
                ),
                LessonNode(
                    id = "node_5_2",
                    pathwayId = "pw_counters_capstone",
                    order = 2,
                    title = "RES — Resetting Counters & Timers",
                    summary = "Zero out .ACC and clear .DN bits for repeatable batch cycles.",
                    durationMinutes = 4,
                    xpReward = 90,
                    conceptIds = listOf("res", "ctu"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "5_2_c1",
                            title = "Clearing .ACC and .DN With (RES)",
                            mnemonicBadge = "RES",
                            body = "The Reset (RES) instruction targets a Timer or Counter tag by name. Whenever its rung goes true, RES zeroes .ACC and resets .DN, .TT, and .CU back to 0 so the next batch can begin.",
                            tipTitle = "Watch Out for Stuck Inputs",
                            tipBody = "If Part_Sensor is still true on the scan after RES runs, CTU won't count again until Part_Sensor goes false and back to true."
                        ),
                        InteractiveLabStep(
                            id = "5_2_lab1",
                            title = "Fill Batch & Reset Line",
                            instructionPrompt = "1) Pulse Bottle_Sensor twice to set Batch_Done. 2) Pulse Batch_Reset_PB to fire (RES) and return Bottle_Cnt.ACC to 0.",
                            program = LadderProgram(
                                title = "Batch Counter + Reset",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Count 2 bottles per pack",
                                        inputs = listOf(XicNode("n1", "Bottle_Sensor")),
                                        outputs = listOf(CtuNode("c1", "Bottle_Cnt", 2))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Batch complete light",
                                        inputs = listOf(XicNode("n2", "Bottle_Cnt.DN")),
                                        outputs = listOf(OteNode("o1", "Batch_Done"))
                                    ),
                                    LadderRung(
                                        index = 2,
                                        comment = "Operator resets counter",
                                        inputs = listOf(XicNode("n3", "Batch_Reset_PB")),
                                        outputs = listOf(ResNode("r1", "Bottle_Cnt"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Bottle_Sensor", "Bottle_Sensor", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Batch_Reset_PB", "Batch_Reset_PB", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Reach Batch_Done (ACC = 2), then clear it via RES",
                            objectiveId = "obj_ctu_reset"
                        ),
                        RecallQuizStep(
                            id = "5_2_q1",
                            title = "Resetting While Counting",
                            question = "If Batch_Reset_PB is held ON continuously, what happens when Bottle_Sensor pulses?",
                            options = listOf(
                                "Rung 2 RES zeroes Bottle_Cnt on every scan, preventing Batch_Done from staying on",
                                "RES only runs once per button press",
                                "Bottle_Cnt counts past PRE anyway"
                            ),
                            correctIndex = 0,
                            explanation = "Unlike CTU, RES is level-triggered (executes on every scan while true), holding ACC at 0 as long as Batch_Reset_PB is pressed.",
                            conceptId = "res"
                        )
                    )
                ),
                LessonNode(
                    id = "node_5_3",
                    pathwayId = "pw_counters_capstone",
                    order = 3,
                    title = "Automated Mixer Capstone",
                    summary = "Combine a 3-wire seal-in, timed mix cycle, and batch counter.",
                    durationMinutes = 5,
                    xpReward = 120,
                    conceptIds = listOf("seal_in", "ton", "ctu", "res"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "5_3_c1",
                            title = "Full Multi-Rung Machine Sequence",
                            mnemonicBadge = "CAPSTONE",
                            body = "Real Allen-Bradley routines connect rungs together via internal status bits. Here, a 3-wire seal-in starts Mixer_Run, Mixer_Run feeds a 1.5s Mix_Timer, and Mix_Timer.DN automatically unlatches the cycle while incrementing Mix_Batches!",
                            tipTitle = "Read Top-to-Bottom",
                            tipBody = "Trace how Mix_Timer.DN on Rung 0 breaks the seal-in as soon as mixing completes—auto-stopping the mixer safely!"
                        ),
                        InteractiveLabStep(
                            id = "5_3_lab1",
                            title = "Run & Complete a Timed Mix Batch",
                            instructionPrompt = "Ensure Stop_NC is healthy (1), pulse Start_Mix_PB, and let Mixer_Run seal in for 1.5s until Mix_Batches increments to 1!",
                            program = LadderProgram(
                                title = "Auto-Timed Batch Mixer",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Seal-in until Stop_NC opens or Mix_Tmr finishes",
                                        inputs = listOf(
                                            ParallelBranchNode(
                                                id = "mix_br",
                                                branches = listOf(
                                                    listOf(XicNode("m1", "Start_Mix_PB")),
                                                    listOf(XicNode("m2", "Mixer_Run"))
                                                )
                                            ),
                                            XicNode("m3", "Stop_NC"),
                                            XioNode("m4", "Mix_Tmr.DN")
                                        ),
                                        outputs = listOf(OteNode("mo1", "Mixer_Run"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Time 1500ms while Mixer_Run is active",
                                        inputs = listOf(XicNode("t_in", "Mixer_Run")),
                                        outputs = listOf(TonNode("t_out", "Mix_Tmr", 1500L))
                                    ),
                                    LadderRung(
                                        index = 2,
                                        comment = "Count completed batches",
                                        inputs = listOf(XicNode("c_in", "Mix_Tmr.DN")),
                                        outputs = listOf(CtuNode("c_out", "Mix_Batches", 3))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Start_Mix_PB", "Start_Mix_PB", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Stop_NC", "Stop_NC", IoControlType.MOMENTARY_NC, true)
                            ),
                            objectiveSummary = "Complete 1 timed mix batch (Mix_Batches.ACC >= 1)",
                            objectiveId = "obj_capstone_batch"
                        ),
                        RecallQuizStep(
                            id = "5_3_q1",
                            title = "Capstone Scan Diagnostic",
                            question = "Why does Mixer_Run stop automatically after 1.5 seconds without touching Stop_NC?",
                            options = listOf(
                                "Mix_Tmr.DN becomes 1, making XIO(Mix_Tmr.DN) on Rung 0 false and breaking the seal-in",
                                "TON automatically shuts down the PLC after PRE is reached",
                                "CTU forces Mixer_Run to 0"
                            ),
                            correctIndex = 0,
                            explanation = "When Mix_Tmr.DN switches to 1, Rung 2 counts +1 on the rising edge and Rung 0's XIO(Mix_Tmr.DN) drops Mixer_Run to 0 on the next scan.",
                            conceptId = "seal_in"
                        )
                    )
                )
            )
        )
    )

    val conceptReferences: List<ConceptReference> = listOf(
        ConceptReference(
            id = "scan_cycle",
            mnemonic = "SCAN",
            fullName = "PLC Scan Cycle",
            category = ConceptCategory.ARCHITECTURE,
            symbolDiagram = "Input Scan → Logic Scan (L→R, T→B) → Output Scan",
            summary = "Continuous deterministic execution loop running every few milliseconds inside Rockwell Logix controllers.",
            scanBehavior = "Reads all input tags first, evaluates rungs sequentially from Rung 0 downward, then writes physical outputs.",
            commonPitfall = "Assuming ladder rungs execute simultaneously like hardwired relays—rung order determines which coil wins.",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "xic",
            mnemonic = "XIC",
            fullName = "Examine If Closed",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──] [──",
            summary = "Passes logic continuity when its referenced boolean tag equals 1 (True).",
            scanBehavior = "Non-destructive read; checks tag value in controller memory during the rung evaluation.",
            commonPitfall = "Using XIO instead of XIC for a physically Normally-Closed Stop pushbutton.",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "xio",
            mnemonic = "XIO",
            fullName = "Examine If Open",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──]/[──",
            summary = "Passes logic continuity when its referenced boolean tag equals 0 (False).",
            scanBehavior = "Evaluates true when the bit is 0; commonly used for fault clears, interlocks, and .DN resets.",
            commonPitfall = "Double-negating NC field wiring with XIO, which makes the machine run ONLY when the Stop button is held!",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "ote",
            mnemonic = "OTE",
            fullName = "Output Energize",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──( )──",
            summary = "Non-retentive output coil that writes 1 when rung-in is true and 0 when rung-in is false.",
            scanBehavior = "Actively writes on every scan; clears to 0 on PLC power cycle or prescan.",
            commonPitfall = "Controlling the same tag with two separate OTE rungs—the last OTE overwrites the first.",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "branch",
            mnemonic = "OR",
            fullName = "Parallel Rung Branch",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──┬─] [─┬──\n  └─] [─┘",
            summary = "Creates alternative parallel continuity paths (logical OR) around instructions.",
            scanBehavior = "Evaluates true if at least one branch path conducts power from left to right.",
            commonPitfall = "Placing Stop_PB inside the Start branch instead of in series outside the seal-in loop.",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "seal_in",
            mnemonic = "SEAL",
            fullName = "3-Wire Seal-In Circuit",
            category = ConceptCategory.ARCHITECTURE,
            symbolDiagram = "(Start OR Motor) AND Stop → OTE(Motor)",
            summary = "Standard non-retentive latching pattern using an XIC of the output coil around a momentary Start button.",
            scanBehavior = "Drops out safely if Stop opens or plant power cycles, requiring an operator restart.",
            commonPitfall = "Forgetting to verify NC Stop polarity before commissioning.",
            benchTemplateId = "bench_seal_in"
        ),
        ConceptReference(
            id = "otl_otu",
            mnemonic = "OTL / OTU",
            fullName = "Output Latch & Unlatch",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──(L)──  /  ──(U)──",
            summary = "Retentive set/reset instructions that only write 1 (OTL) or 0 (OTU) when their rung is true.",
            scanBehavior = "Retains bit state when rung returns false and across power cycles; last rung wins if both are true.",
            commonPitfall = "Using OTL for hazardous motion without a power-loss clear routine.",
            benchTemplateId = "bench_fault_trap"
        ),
        ConceptReference(
            id = "ton",
            mnemonic = "TON",
            fullName = "Timer On Delay",
            category = ConceptCategory.TIMERS,
            symbolDiagram = "[TON PRE / ACC]",
            summary = "Counts up toward PRE while rung-in is true; sets .DN when ACC reaches PRE.",
            scanBehavior = ".EN = rung true; .TT = rung true & ACC < PRE; .DN = ACC >= PRE. Resets immediately when false.",
            commonPitfall = "Expecting TON to remember elapsed time when the rung momentarily flickers false.",
            benchTemplateId = "bench_flasher"
        ),
        ConceptReference(
            id = "tof",
            mnemonic = "TOF",
            fullName = "Timer Off Delay",
            category = ConceptCategory.TIMERS,
            symbolDiagram = "[TOF PRE / ACC]",
            summary = "Sets .DN immediately when rung goes true, then delays turning .DN off for PRE ms after rung drops false.",
            scanBehavior = "Counts ACC toward PRE only while rung is false after being energized.",
            commonPitfall = "Confusing .TT on TOF: .TT is true during the off-delay countdown while the rung is false!",
            benchTemplateId = "bench_tof"
        ),
        ConceptReference(
            id = "rto",
            mnemonic = "RTO",
            fullName = "Retentive Timer On",
            category = ConceptCategory.TIMERS,
            symbolDiagram = "[RTO PRE / ACC]",
            summary = "Accumulates elapsed time while rung-in is true and retains .ACC and .DN when the rung drops false.",
            scanBehavior = "Pauses .ACC when rung goes false; resumes when true again. Only a RES instruction clears .ACC and .DN.",
            commonPitfall = "Forgetting to program a RES rung—leaving .DN permanently latched once runtime hits PRE.",
            benchTemplateId = "bench_ton_delay"
        ),
        ConceptReference(
            id = "ctu",
            mnemonic = "CTU",
            fullName = "Count Up Counter",
            category = ConceptCategory.COUNTERS,
            symbolDiagram = "[CTU PRE / ACC]",
            summary = "Increments ACC by 1 on each false-to-true rising edge of rung continuity.",
            scanBehavior = "Sets .DN when ACC >= PRE. Retains ACC even when rung goes false.",
            commonPitfall = "Forgetting a RES rung to clear ACC when a batch completes.",
            benchTemplateId = "bench_counter"
        ),
        ConceptReference(
            id = "ctd",
            mnemonic = "CTD",
            fullName = "Count Down Counter",
            category = ConceptCategory.COUNTERS,
            symbolDiagram = "[CTD PRE / ACC]",
            summary = "Decrements ACC by 1 on each false-to-true rising edge, commonly paired with a CTU sharing the same Counter tag.",
            scanBehavior = "Tracks rising edges in .CD; sets .DN = (ACC >= PRE). Retains ACC across false scans.",
            commonPitfall = "Assigning a separate Counter tag name instead of sharing one tag between CTU and CTD.",
            benchTemplateId = "bench_counter"
        ),
        ConceptReference(
            id = "osr",
            mnemonic = "OSR",
            fullName = "One-Shot Rising",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──[OSR]──",
            summary = "Passes power flow for exactly ONE PLC scan on a false-to-true transition of incoming logic.",
            scanBehavior = "Compares rung-in with Storage Bit (SB) and pulses Output Bit (OB) = 1 for a single scan.",
            commonPitfall = "Sharing the same Storage Bit tag across multiple OSR instructions, causing missed pulses.",
            benchTemplateId = "bench_fault_trap"
        ),
        ConceptReference(
            id = "res",
            mnemonic = "RES",
            fullName = "Reset Timer / Counter",
            category = ConceptCategory.COUNTERS,
            symbolDiagram = "──(RES)──",
            summary = "Clears ACC to 0 and resets .DN, .TT, .CU, and .CD bits of the targeted Timer or Counter.",
            scanBehavior = "Executes continuously on every scan while its rung-in condition is true.",
            commonPitfall = "Leaving a selector switch on RES, which pins ACC at 0 and blocks counting.",
            benchTemplateId = "bench_counter"
        ),
        ConceptReference(
            id = "parallel_outputs",
            mnemonic = "OUT BR",
            fullName = "Parallel Output Branches",
            category = ConceptCategory.BIT_LOGIC,
            symbolDiagram = "──┬──( OTE )──\n  ├──( TON )──\n  └──[ MOV ]──",
            summary = "Drives multiple output coils, timers, moves, or math blocks in parallel from a single evaluated rung condition.",
            scanBehavior = "Evaluates left-hand input logic once, then executes every stacked output branch top-to-bottom on the same scan.",
            commonPitfall = "Creating duplicate rungs with identical input conditions when parallel output branches belong on one rung.",
            benchTemplateId = "bench_parallel_outputs"
        ),
        ConceptReference(
            id = "grt_les",
            mnemonic = "GRT / LES",
            fullName = "Greater Than & Less Than",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[GRT Tag > Threshold]── / ──[LES Tag < Threshold]──",
            summary = "Compares live integer, timer/counter .ACC, or analog tags against a setpoint threshold.",
            scanBehavior = "Passes rung continuity when the relational check holds true; acts as an input condition on the left of the rung.",
            commonPitfall = "Leaving overlapping thresholds without deadband or forgetting separate coils for high vs safe bands.",
            benchTemplateId = "bench_analog_alarm"
        ),
        ConceptReference(
            id = "equ",
            mnemonic = "EQU",
            fullName = "Equal To Comparison",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[EQU Source A == Source B]──",
            summary = "Conducts power only when the tested integer or .ACC tag exactly matches the target value—ideal for state sequencers.",
            scanBehavior = "Reads the live integer/ACC value during rung evaluation; paired with MOV to advance machine steps cleanly.",
            commonPitfall = "Using EQU on fast-changing analog percentages instead of LIM windows.",
            benchTemplateId = "bench_step_sequencer"
        ),
        ConceptReference(
            id = "lim",
            mnemonic = "LIM",
            fullName = "Limit Test Window",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[LIM Low <= Test <= High]──",
            summary = "Checks whether an analog or integer value falls inside (Low <= High) or outside (Low > High) a bounded range.",
            scanBehavior = "Inclusive boundary test: true when Test is between Low and High inclusive when Low <= High.",
            commonPitfall = "Swapping Low and High values unintentionally—when Low > High, Studio 5000 inverts LIM to pass OUTSIDE the band!",
            benchTemplateId = "bench_lim_deadband"
        ),
        ConceptReference(
            id = "mov",
            mnemonic = "MOV",
            fullName = "Move Integer Value",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[MOV Source -> Dest]──",
            summary = "Copies a constant or tag integer value into a destination register whenever rung-in continuity is true.",
            scanBehavior = "Non-destructive copy on true scans; retains Dest value when the rung goes false.",
            commonPitfall = "Triggering state-advance MOV rungs without OSR or an input step condition, causing rapid step skipping.",
            benchTemplateId = "bench_step_sequencer"
        ),
        ConceptReference(
            id = "math_ops",
            mnemonic = "ADD / MUL / DIV",
            fullName = "Math Scaling Instructions",
            category = ConceptCategory.DATA_MATH,
            symbolDiagram = "──[ADD/SUB/MUL/DIV (A op B) -> Dest]──",
            summary = "Performs integer arithmetic on analog inputs, setpoints, and counters to compute physical engineering units (RPM, PSI, °C).",
            scanBehavior = "Executes every scan while rung-in is true. DIV safely skips division if Source B evaluates to 0.",
            commonPitfall = "Dividing by an uninitialized register or literal 0, or forgetting that integer DIV truncates remainders.",
            benchTemplateId = "bench_math_scaling"
        )
    )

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
