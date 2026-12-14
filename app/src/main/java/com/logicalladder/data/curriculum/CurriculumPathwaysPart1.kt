package com.logicalladder.data.curriculum

import com.logicalladder.plc.IoControlSpec
import com.logicalladder.plc.IoControlType
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode

internal object CurriculumPathwaysPart1 {

    val pathways: List<Pathway> = listOf(
        Pathway(
            id = "pw_scan_bits",
            order = 1,
            title = "Scan Cycle & Bit Basics",
            subtitle = "How a PLC reads inputs, solves rungs, and writes outputs.",
            theme = PathwayTheme.EMERALD,
            nodes = listOf(
                LessonNode(
                    id = "node_1_1",
                    pathwayId = "pw_scan_bits",
                    order = 1,
                    title = "The PLC Scan Cycle",
                    summary = "How a PLC reads inputs, solves rungs, and writes outputs.",
                    durationMinutes = 3,
                    xpReward = 50,
                    conceptIds = listOf("scan_cycle", "ote"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "1_1_c1",
                            title = "How a PLC scan works",
                            mnemonicBadge = "Scan",
                            body = "A PLC repeats three steps over and over: (1) Read the inputs, (2) Solve the ladder rungs top to bottom, (3) Write the outputs. That loop usually finishes in a few milliseconds.",
                            tipTitle = "Left and right rails",
                            tipBody = "Power starts at the left rail. An output turns on only when a true path reaches it from the left."
                        ),
                        InteractiveLabStep(
                            id = "1_1_lab1",
                            title = "Turn on your first rung",
                            instructionPrompt = "Press and hold Start (or tap Pulse) to turn on the pilot lamp.",
                            program = LadderProgram(
                                title = "First rung",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "",
                                        inputs = listOf(XicNode("n1", "Start_PB")),
                                        outputs = listOf(OteNode("o1", "Pilot_Lamp"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec(
                                    tag = "Start_PB",
                                    label = "Start",
                                    controlType = IoControlType.MOMENTARY_NO,
                                    initialState = false,
                                    description = "Start pushbutton"
                                )
                            ),
                            objectiveSummary = "Turn on the pilot lamp",
                            objectiveId = "obj_pilot_lamp_on"
                        ),
                        RecallQuizStep(
                            id = "1_1_q1",
                            title = "What happens when Start opens?",
                            question = "When Start turns off on the next scan, what happens to the pilot lamp controlled by an OTE?",
                            ladderSnippet = "──] [ Start_PB ────────( ) Pilot_Lamp ──",
                            options = listOf(
                                "The pilot lamp turns off on that scan",
                                "The pilot lamp stays on until a separate reset",
                                "The PLC stops scanning until Start closes again"
                            ),
                            correctIndex = 0,
                            explanation = "An OTE turns the output off as soon as the rung is false. It does not stay on by itself.",
                            conceptId = "ote"
                        )
                    )
                ),
                LessonNode(
                    id = "node_1_2",
                    pathwayId = "pw_scan_bits",
                    order = 2,
                    title = "XIC (] [) — Examine If Closed",
                    summary = "Evaluating digital 1 states and checking bit memory tags.",
                    durationMinutes = 3,
                    xpReward = 60,
                    conceptIds = listOf("xic"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "1_2_c1",
                            title = "Looking For a Logic 1",
                            mnemonicBadge = "XIC ] [",
                            body = "Examine If Closed (XIC) checks a boolean tag in controller memory. If the tag equals 1 (True), XIC passes power to the right. If the tag equals 0 (False), XIC blocks continuity.",
                            tipTitle = "Memory Bit, Not Always Hardware",
                            tipBody = "XIC can inspect a physical input tag like Guard_Closed OR an internal tag driven by another rung's coil."
                        ),
                        InteractiveLabStep(
                            id = "1_2_lab1",
                            title = "Safety Guard Readiness",
                            instructionPrompt = "Close the Safety_Door selector switch so both Guard_Closed and Key_Switch allow Conveyor_Ready to energize.",
                            program = LadderProgram(
                                title = "Machine Permissive Rung",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Conveyor ready requires guard closed and selector active",
                                        inputs = listOf(
                                            XicNode("n1", "Guard_Closed"),
                                            XicNode("n2", "Key_Switch")
                                        ),
                                        outputs = listOf(OteNode("o1", "Conveyor_Ready"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Guard_Closed", "Guard_Closed", IoControlType.SELECTOR_SWITCH, false),
                                IoControlSpec("Key_Switch", "Key_Switch", IoControlType.SELECTOR_SWITCH, true)
                            ),
                            objectiveSummary = "Satisfy both XIC contacts to energize Conveyor_Ready",
                            objectiveId = "obj_conveyor_ready"
                        ),
                        RecallQuizStep(
                            id = "1_2_q1",
                            title = "XIC Evaluation",
                            question = "If Guard_Closed is 0 and Key_Switch is 1, what is the state of Conveyor_Ready?",
                            ladderSnippet = "──] [ Guard_Closed ──] [ Key_Switch ──( ) Conveyor_Ready──",
                            options = listOf(
                                "0 (False) — series XICs require ALL tags to be 1",
                                "1 (True) — Key_Switch supplies enough power",
                                "Faulted — XIC cannot follow another XIC"
                            ),
                            correctIndex = 0,
                            explanation = "Contacts in series form an AND gate. Every instruction in the series path must evaluate true for the OTE to energize.",
                            conceptId = "xic"
                        )
                    )
                ),
                LessonNode(
                    id = "node_1_3",
                    pathwayId = "pw_scan_bits",
                    order = 3,
                    title = "XIO (]/[) — Examine If Open",
                    summary = "Inverting logic and wiring fail-safe Stop pushbuttons correctly.",
                    durationMinutes = 4,
                    xpReward = 70,
                    conceptIds = listOf("xio"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "1_3_c1",
                            title = "True When the Tag Is Zero",
                            mnemonicBadge = "XIO ]/[",
                            body = "Examine If Open (XIO) is the exact opposite of XIC: it passes power when its tag is 0 (False) and opens when its tag is 1 (True). Think of it as asking: 'Is this fault or stop condition inactive?'",
                            tipTitle = "Real-World Stop Button Trap",
                            tipBody = "A real Stop pushbutton is wired Normally Closed (NC) so it sends 24VDC (1) when untouched. In ladder logic, you use XIC on a physical NC Stop_PB, and XIO on an internal Fault_Active bit!"
                        ),
                        InteractiveLabStep(
                            id = "1_3_lab1",
                            title = "Clear the Fault Interlock",
                            instructionPrompt = "Turn OFF Overtemp_Fault so the XIO instruction evaluates true and enables Pump_Enable.",
                            program = LadderProgram(
                                title = "Fault Interlock Check",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Pump runs only when System_Run=1 AND Overtemp_Fault=0",
                                        inputs = listOf(
                                            XicNode("n1", "System_Run"),
                                            XioNode("n2", "Overtemp_Fault")
                                        ),
                                        outputs = listOf(OteNode("o1", "Pump_Enable"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("System_Run", "System_Run", IoControlType.SELECTOR_SWITCH, true),
                                IoControlSpec("Overtemp_Fault", "Overtemp_Fault", IoControlType.SELECTOR_SWITCH, true)
                            ),
                            objectiveSummary = "Clear Overtemp_Fault (0) so XIO passes power to Pump_Enable",
                            objectiveId = "obj_pump_enable"
                        ),
                        RecallQuizStep(
                            id = "1_3_q1",
                            title = "Fail-Safe Hardware Wiring",
                            question = "A physical Stop pushbutton is wired Normally Closed (24V = tag is 1 at rest, 0 when pressed or wire breaks). Which instruction allows the motor to run at rest and stop safely if a wire breaks?",
                            ladderSnippet = "──] [ Stop_PB(NC) ────────( ) Motor_Run ──",
                            options = listOf(
                                "XIC (] [) — true while healthy 24V (1) is present",
                                "XIO (]/[) — true while 0V is present",
                                "OTL — latches Stop permanently"
                            ),
                            correctIndex = 0,
                            explanation = "Because a healthy NC Stop button sends 1 into the PLC input card, XIC evaluates true during normal operation and immediately drops to false if pressed or if the wire snaps!",
                            conceptId = "xio"
                        )
                    )
                )
            )
        ),
        Pathway(
            id = "pw_branches_seal",
            order = 2,
            title = "Branches & Seal-In Latches",
            subtitle = "Build AND/OR networks and the classic 3-wire motor starter.",
            theme = PathwayTheme.CYAN,
            nodes = listOf(
                LessonNode(
                    id = "node_2_1",
                    pathwayId = "pw_branches_seal",
                    order = 1,
                    title = "Series AND Interlocks",
                    summary = "Combine multiple safety and permissive checks on one rung.",
                    durationMinutes = 3,
                    xpReward = 65,
                    conceptIds = listOf("xic", "xio"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "2_1_c1",
                            title = "Chaining Conditions in Series",
                            mnemonicBadge = "AND",
                            body = "Placing instructions side-by-side on the same horizontal rung creates logical AND behavior. Every single contact in the chain must pass power for the output coil to turn on.",
                            tipTitle = "Troubleshooting Tip",
                            tipBody = "In Studio 5000, green highlights appear ONLY on instructions currently evaluating true—even if the full rung doesn't reach the coil yet."
                        ),
                        InteractiveLabStep(
                            id = "2_1_lab1",
                            title = "Press Cycle Permissive",
                            instructionPrompt = "Verify EStop_OK (NC healthy = 1), clear Jam_Sensor (0), and press TwoHand_PB to energize Press_Solenoid.",
                            program = LadderProgram(
                                title = "Hydraulic Press Interlock",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "All three interlocks must pass",
                                        inputs = listOf(
                                            XicNode("n1", "EStop_OK"),
                                            XioNode("n2", "Jam_Sensor"),
                                            XicNode("n3", "TwoHand_PB")
                                        ),
                                        outputs = listOf(OteNode("o1", "Press_Solenoid"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("EStop_OK", "EStop_OK (NC)", IoControlType.MOMENTARY_NC, true),
                                IoControlSpec("Jam_Sensor", "Jam_Sensor", IoControlType.SELECTOR_SWITCH, true),
                                IoControlSpec("TwoHand_PB", "TwoHand_PB", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Energize Press_Solenoid with all three interlocks satisfied",
                            objectiveId = "obj_press_solenoid"
                        ),
                        RecallQuizStep(
                            id = "2_1_q1",
                            title = "Diagnosing a Dead Coil",
                            question = "In the rung above, EStop_OK is green, Jam_Sensor is NOT green, and TwoHand_PB is green. Why is Press_Solenoid off?",
                            ladderSnippet = "──] [ EStop_OK ──]/[ Jam_Sensor ──] [ TwoHand_PB ──( ) Press_Solenoid──",
                            options = listOf(
                                "Jam_Sensor tag is 1, making XIO(Jam_Sensor) false and breaking the series path",
                                "TwoHand_PB must come before Jam_Sensor",
                                "EStop_OK cannot share a rung with XIO"
                            ),
                            correctIndex = 0,
                            explanation = "If Jam_Sensor is 1 (part jammed), XIO(Jam_Sensor) evaluates false (not green) and blocks continuity to Press_Solenoid.",
                            conceptId = "xio"
                        )
                    )
                ),
                LessonNode(
                    id = "node_2_2",
                    pathwayId = "pw_branches_seal",
                    order = 2,
                    title = "Parallel Branches (OR Logic)",
                    summary = "Route alternate power paths around contacts using rung branches.",
                    durationMinutes = 4,
                    xpReward = 75,
                    conceptIds = listOf("branch"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "2_2_c1",
                            title = "Alternate Paths Around a Contact",
                            mnemonicBadge = "OR BRANCH",
                            body = "A parallel branch splits the rung into two or more horizontal paths that rejoin. Power flows through the branch structure if ANY single path evaluates true.",
                            tipTitle = "Dual Operator Stations",
                            tipBody = "Branches are ideal when either an operator HMI button OR a local field pushbutton should trigger the same machine mode."
                        ),
                        InteractiveLabStep(
                            id = "2_2_lab1",
                            title = "Dual-Station Conveyor Jog",
                            instructionPrompt = "Close Master_Enable and activate either Local_Jog OR Remote_HMI_Jog to run Jog_Motor.",
                            program = LadderProgram(
                                title = "Parallel Jog Branch",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Master_Enable AND (Local_Jog OR Remote_HMI_Jog)",
                                        inputs = listOf(
                                            XicNode("n1", "Master_Enable"),
                                            ParallelBranchNode(
                                                id = "br1",
                                                branches = listOf(
                                                    listOf(XicNode("b1_n1", "Local_Jog")),
                                                    listOf(XicNode("b2_n1", "Remote_HMI_Jog"))
                                                )
                                            )
                                        ),
                                        outputs = listOf(OteNode("o1", "Jog_Motor"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Master_Enable", "Master_Enable", IoControlType.SELECTOR_SWITCH, false),
                                IoControlSpec("Local_Jog", "Local_Jog", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Remote_HMI_Jog", "Remote_HMI_Jog", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Energize Jog_Motor using Master_Enable plus either branch",
                            objectiveId = "obj_jog_motor"
                        ),
                        RecallQuizStep(
                            id = "2_2_q1",
                            title = "Branch Continuity",
                            question = "If Master_Enable is 0, Local_Jog is 1, and Remote_HMI_Jog is 1, will Jog_Motor turn on?",
                            ladderSnippet = "──] [ Master_Enable ─┬─] [ Local_Jog ───────┬──( ) Jog_Motor──\n                    └─] [ Remote_HMI_Jog ──┘",
                            options = listOf(
                                "No — Master_Enable is in series before the branch and blocks power",
                                "Yes — two true branches override Master_Enable",
                                "Yes — Remote_HMI_Jog bypasses the left rail"
                            ),
                            correctIndex = 0,
                            explanation = "Master_Enable sits in series ahead of the parallel branch. If it is false, zero continuity enters either branch.",
                            conceptId = "branch"
                        )
                    )
                ),
                LessonNode(
                    id = "node_2_3",
                    pathwayId = "pw_branches_seal",
                    order = 3,
                    title = "The 3-Wire Seal-In Latch",
                    summary = "Keep a motor running after a momentary Start button is released.",
                    durationMinutes = 5,
                    xpReward = 90,
                    conceptIds = listOf("seal_in", "branch"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "2_3_c1",
                            title = "Self-Holding Memory With OTE",
                            mnemonicBadge = "SEAL-IN",
                            body = "How do you keep a motor running after releasing a momentary Start pushbutton? Place an XIC of the output coil (Motor_Run) in a parallel branch around Start_PB, followed by Stop_PB in series!",
                            tipTitle = "Why Stop Comes After (or Before) the Branch",
                            tipBody = "Stop_PB MUST be outside the parallel seal-in loop in series. If Stop_PB were only on the Start branch, pressing Stop would never break the seal-in!"
                        ),
                        InteractiveLabStep(
                            id = "2_3_lab1",
                            title = "Latch & Release Start_PB",
                            instructionPrompt = "1) Ensure Stop_PB_NC is healthy (1). 2) Tap or hold Start_PB to energize Motor_Run. 3) Release Start_PB and watch Motor_Run stay sealed ON!",
                            program = LadderProgram(
                                title = "Standard 3-Wire Motor Seal-In",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "(Start_PB OR Motor_Run) AND Stop_PB_NC -> Motor_Run",
                                        inputs = listOf(
                                            ParallelBranchNode(
                                                id = "seal_br",
                                                branches = listOf(
                                                    listOf(XicNode("s1", "Start_PB")),
                                                    listOf(XicNode("s2", "Motor_Run"))
                                                )
                                            ),
                                            XicNode("stop1", "Stop_PB_NC")
                                        ),
                                        outputs = listOf(OteNode("m1", "Motor_Run"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Start_PB", "Start_PB", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Stop_PB_NC", "Stop_PB (NC)", IoControlType.MOMENTARY_NC, true)
                            ),
                            objectiveSummary = "Latch Motor_Run ON and release Start_PB while Motor_Run stays ON",
                            objectiveId = "obj_seal_in_hold"
                        ),
                        RecallQuizStep(
                            id = "2_3_q1",
                            title = "Power Loss Safety",
                            question = "Why do industrial machines often prefer an OTE seal-in circuit over an OTL latch for dangerous motors?",
                            ladderSnippet = "──] [ Start_PB ─┬─] [ Motor_Run ──┐\n               │                 ├─]/[ Stop_PB ──( ) Motor_Run──\n               └─────────────────┘",
                            options = listOf(
                                "Because OTE resets on PLC power-up/stop, preventing unexpected restart",
                                "Because OTE uses half as much PLC scan memory",
                                "Because OTL cannot be controlled by Stop buttons"
                            ),
                            correctIndex = 0,
                            explanation = "If plant power drops and returns, an OTE seal-in stays off until an operator presses Start again. An OTL retains its 1 state across power cycles!",
                            conceptId = "seal_in"
                        )
                    )
                )
            )
        ),
        Pathway(
            id = "pw_latch_unlatch",
            order = 3,
            title = "Retentive Coils (OTL / OTU)",
            subtitle = "Persist bit states across scans, manage conflicts, and trap faults.",
            theme = PathwayTheme.AMBER,
            nodes = listOf(
                LessonNode(
                    id = "node_3_1",
                    pathwayId = "pw_latch_unlatch",
                    order = 1,
                    title = "Output Latch (OTL) & Unlatch (OTU)",
                    summary = "Set and reset retentive bits on independent rungs.",
                    durationMinutes = 4,
                    xpReward = 75,
                    conceptIds = listOf("otl_otu"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "3_1_c1",
                            title = "One-Way Set, One-Way Reset",
                            mnemonicBadge = "OTL / OTU",
                            body = "Unlike OTE, OTL (Output Latch) ONLY writes a 1 when its rung is true—it does nothing when false. OTU (Output Unlatch) ONLY writes a 0 when its rung is true. They almost always work in pairs.",
                            tipTitle = "Retentive Across Power Cycles",
                            tipBody = "In Rockwell ControlLogix, OTL/OTU tags retain their value through a power cycle or mode change unless cleared by program logic or prescan."
                        ),
                        InteractiveLabStep(
                            id = "3_1_lab1",
                            title = "Latch Then Unlatch Cycle_Active",
                            instructionPrompt = "Pulse Latch_PB to set Cycle_Active to 1, release it, then pulse Reset_PB to unlatch Cycle_Active back to 0.",
                            program = LadderProgram(
                                title = "OTL / OTU Pair",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Set Cycle_Active on Latch_PB",
                                        inputs = listOf(XicNode("n1", "Latch_PB")),
                                        outputs = listOf(OtlNode("o1", "Cycle_Active"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Clear Cycle_Active on Reset_PB",
                                        inputs = listOf(XicNode("n2", "Reset_PB")),
                                        outputs = listOf(OtuNode("o2", "Cycle_Active"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Latch_PB", "Latch_PB", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Reset_PB", "Reset_PB", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Latch Cycle_Active ON, then unlatch it back OFF",
                            objectiveId = "obj_otl_then_otu"
                        ),
                        RecallQuizStep(
                            id = "3_1_q1",
                            title = "OTL False-Rung Behavior",
                            question = "When Latch_PB returns to 0 on the rung with OTL(Cycle_Active), what does OTL write to Cycle_Active?",
                            ladderSnippet = "──] [ Latch_PB ────────(L) Cycle_Active ──",
                            options = listOf(
                                "Nothing — OTL leaves the tag untouched when the rung is false",
                                "0 — OTL acts just like OTE",
                                "It toggles Cycle_Active on every scan"
                            ),
                            correctIndex = 0,
                            explanation = "When false, OTL does nothing at all. Only a true OTU (or another write) turns Cycle_Active back to 0.",
                            conceptId = "otl_otu"
                        )
                    )
                ),
                LessonNode(
                    id = "node_3_2",
                    pathwayId = "pw_latch_unlatch",
                    order = 2,
                    title = "Last-Rung-Wins Scan Priority",
                    summary = "Predict what happens when OTL and OTU are both true in one scan.",
                    durationMinutes = 4,
                    xpReward = 85,
                    conceptIds = listOf("scan_cycle", "otl_otu"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "3_2_c1",
                            title = "Top-to-Bottom Wins the Output Scan",
                            mnemonicBadge = "PRIORITY",
                            body = "Suppose Rung 0 runs OTL(Valve_Open) and Rung 1 runs OTU(Valve_Open), and BOTH rungs are true on the same scan. Because physical outputs update after the logic scan completes, the LAST rung wins!",
                            tipTitle = "Safety Standard: Unlatch Last",
                            tipBody = "Always place OTU (Stop / Abort / Safe state) BELOW OTL so if Start and Stop are pressed simultaneously, Stop dominates."
                        ),
                        InteractiveLabStep(
                            id = "3_2_lab1",
                            title = "Test Stop Dominance",
                            instructionPrompt = "Turn ON Set_Cmd (Rung 0 latches Valve_Open), then ALSO turn ON Abort_Cmd (Rung 1 unlatches Valve_Open) while Set_Cmd remains ON.",
                            program = LadderProgram(
                                title = "Stop-Dominant Priority",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Rung 0: Latch Valve_Open",
                                        inputs = listOf(XicNode("n1", "Set_Cmd")),
                                        outputs = listOf(OtlNode("o1", "Valve_Open"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Rung 1: Unlatch dominates at end of scan",
                                        inputs = listOf(XicNode("n2", "Abort_Cmd")),
                                        outputs = listOf(OtuNode("o2", "Valve_Open"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Set_Cmd", "Set_Cmd", IoControlType.SELECTOR_SWITCH, false),
                                IoControlSpec("Abort_Cmd", "Abort_Cmd", IoControlType.SELECTOR_SWITCH, false)
                            ),
                            objectiveSummary = "Prove Rung 1 OTU dominates while Set_Cmd is still ON",
                            objectiveId = "obj_otu_dominates"
                        ),
                        RecallQuizStep(
                            id = "3_2_q1",
                            title = "Duplicate Destructive Bits",
                            question = "Why is placing TWO OTE coils for the same tag (Valve_Open) on Rung 0 and Rung 1 considered bad practice?",
                            ladderSnippet = "R0: ──] [ Cond_A ──( ) Valve_Open\nR1: ──] [ Cond_B ──( ) Valve_Open",
                            options = listOf(
                                "Rung 1 unconditionally overwrites Rung 0 on every scan, even when Rung 1 is false",
                                "Studio 5000 refuses to compile two OTEs",
                                "Both rungs short-circuit the power rail"
                            ),
                            correctIndex = 0,
                            explanation = "Unlike OTL/OTU, a false OTE actively writes 0! So a second OTE on Rung 1 will wipe out whatever Rung 0 computed.",
                            conceptId = "ote"
                        )
                    )
                ),
                LessonNode(
                    id = "node_3_3",
                    pathwayId = "pw_latch_unlatch",
                    order = 3,
                    title = "Transient Fault Trap",
                    summary = "Capture split-second sensor spikes so maintenance sees what tripped.",
                    durationMinutes = 4,
                    xpReward = 85,
                    conceptIds = listOf("otl_otu"),
                    steps = listOf(
                        ConceptCardStep(
                            id = "3_3_c1",
                            title = "Catching Blink-and-You-Miss-It Faults",
                            mnemonicBadge = "FAULT TRAP",
                            body = "A momentary pressure spike might last only 40ms—too fast for an operator to see, yet enough to stop a line. Latching Fault_Latched with OTL preserves the alarm until the technician presses Ack_Reset_PB.",
                            tipTitle = "Clear Only When Safe",
                            tipBody = "Notice how Rung 1 uses XIO(Pressure_High) in series with Ack_Reset_PB so you cannot clear the alarm while the fault still exists."
                        ),
                        InteractiveLabStep(
                            id = "3_3_lab1",
                            title = "Trap & Acknowledge Pressure Spike",
                            instructionPrompt = "Pulse Pressure_High to trap Fault_Latched (1). Notice it stays latched! Then pulse Ack_Reset_PB to clear it.",
                            program = LadderProgram(
                                title = "Fault Trap & Safe Reset",
                                rungs = listOf(
                                    LadderRung(
                                        index = 0,
                                        comment = "Trap momentary pressure spike",
                                        inputs = listOf(XicNode("n1", "Pressure_High")),
                                        outputs = listOf(OtlNode("o1", "Fault_Latched"))
                                    ),
                                    LadderRung(
                                        index = 1,
                                        comment = "Reset allowed only when pressure is normal",
                                        inputs = listOf(
                                            XicNode("n2", "Ack_Reset_PB"),
                                            XioNode("n3", "Pressure_High")
                                        ),
                                        outputs = listOf(OtuNode("o2", "Fault_Latched"))
                                    )
                                )
                            ),
                            ioControls = listOf(
                                IoControlSpec("Pressure_High", "Pressure_High", IoControlType.MOMENTARY_NO, false),
                                IoControlSpec("Ack_Reset_PB", "Ack_Reset_PB", IoControlType.MOMENTARY_NO, false)
                            ),
                            objectiveSummary = "Trap Fault_Latched with Pressure_High, then clear with Ack_Reset_PB",
                            objectiveId = "obj_fault_trap_reset"
                        ),
                        RecallQuizStep(
                            id = "3_3_q1",
                            title = "Interlocked Reset Logic",
                            question = "What happens if Pressure_High is stuck ON (1) and the operator presses Ack_Reset_PB?",
                            ladderSnippet = "R0: ──] [ Pressure_High ──(L) Fault_Latched\nR1: ──] [ Ack_Reset_PB ──]/[ Pressure_High ──(U) Fault_Latched",
                            options = listOf(
                                "Fault_Latched remains 1 because XIO(Pressure_High) blocks the reset rung",
                                "Fault_Latched turns 0 immediately",
                                "The PLC ignores Pressure_High permanently"
                            ),
                            correctIndex = 0,
                            explanation = "XIO(Pressure_High) is false while Pressure_High is 1, blocking Rung 1's OTU until the root fault clears.",
                            conceptId = "otl_otu"
                        )
                    )
                )
            )
        )
    )
}
