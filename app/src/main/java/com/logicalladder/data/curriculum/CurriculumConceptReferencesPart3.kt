package com.logicalladder.data.curriculum

internal object CurriculumConceptReferencesPart3 {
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

}
