package com.logicalladder.data.curriculum

internal object CurriculumConceptReferencesPart2 {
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

}
