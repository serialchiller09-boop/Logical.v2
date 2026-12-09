package com.logicalladder.data.curriculum

/**
 * Maps exam topics and troubleshooting challenges onto curriculum concept IDs
 * so missed work can reopen the matching lesson or Memory Shield drill.
 */
object ReviewConceptLinks {

    fun conceptsForExamTopic(topic: String): List<String> {
        val normalized = topic.lowercase()
        return when {
            "scan" in normalized || "coil" in normalized -> listOf("scan_cycle", "ote")
            "seal" in normalized || "starter" in normalized -> listOf("seal_in", "xic", "xio")
            "timer status" in normalized || "ton" in normalized || "tof" in normalized ||
                "timer delay" in normalized || "non-retentive" in normalized -> listOf("ton", "tof")
            // Prefer taught concepts (rto has a reference card but no dedicated lesson yet).
            "retentive" in normalized || "rto" in normalized -> listOf("res", "ton")
            "lim" in normalized || "wrap" in normalized || "compare" in normalized ||
                "limit" in normalized -> listOf("lim", "grt_les")
            "falling" in normalized || "osf" in normalized || "edge" in normalized ||
                "one-shot" in normalized || "ons" in normalized -> listOf("osf_ons", "osr")
            "analog" in normalized || "scaling" in normalized || "math" in normalized ||
                "mul" in normalized -> listOf("math_ops")
            "sqo" in normalized || "sequencer" in normalized || "drum" in normalized ||
                "bsl" in normalized || "shift" in normalized -> listOf("bsl_sqo")
            "fifo" in normalized || "queue" in normalized -> listOf("fifo_queue")
            "jsr" in normalized || "subroutine" in normalized || "watchdog" in normalized ||
                "interlock" in normalized && "pid" !in normalized -> listOf("jsr_jmp")
            "pid" in normalized || "derivative" in normalized || "closed-loop" in normalized ->
                listOf("pid_loop")
            "fail-safe" in normalized || "nc stop" in normalized || "stop" in normalized ->
                listOf("xio", "seal_in")
            else -> emptyList()
        }.distinct()
    }

    fun conceptsForChallenge(challengeId: String): List<String> = when (challengeId) {
        "tr_double_coil" -> listOf("scan_cycle", "ote")
        "tr_inverted_nc_stop" -> listOf("xio", "seal_in")
        "tr_broken_seal_in" -> listOf("seal_in", "xic")
        "tr_contradictory_interlock" -> listOf("xic", "xio", "seal_in")
        "tr_missing_rto_reset" -> listOf("res", "ton")
        "tr_non_retentive_timer" -> listOf("ton", "tof")
        "tr_stuck_step_sequencer" -> listOf("bsl_sqo")
        "tr_inverted_lim_alarm" -> listOf("lim", "grt_les")
        "tr_math_scaling_bug" -> listOf("math_ops")
        "tr_tank_pid_interlock" -> listOf("pid_loop")
        "tr_cnc_subroutine_call" -> listOf("jsr_jmp")
        "tr_bsl_reject_pulse" -> listOf("bsl_sqo", "osf_ons")
        else -> emptyList()
    }

    fun conceptsForChallengeCategory(category: String): List<String> {
        val normalized = category.lowercase()
        return when {
            "scan" in normalized || "coil" in normalized -> listOf("scan_cycle", "ote")
            "fail-safe" in normalized || "wiring" in normalized -> listOf("xio", "seal_in")
            "seal-in" in normalized || "motor" in normalized -> listOf("seal_in")
            "interlock" in normalized && "pid" !in normalized -> listOf("xic", "xio")
            "retentive" in normalized -> listOf("res", "ton")
            "timer" in normalized -> listOf("ton", "tof")
            "sequencer" in normalized || "mov" in normalized -> listOf("bsl_sqo")
            "compare" in normalized || "limit" in normalized -> listOf("lim", "grt_les")
            "math" in normalized || "scaling" in normalized -> listOf("math_ops")
            "pid" in normalized -> listOf("pid_loop")
            "subroutine" in normalized || "jsr" in normalized -> listOf("jsr_jmp")
            "shift" in normalized || "edge" in normalized -> listOf("bsl_sqo", "osf_ons")
            else -> emptyList()
        }.distinct()
    }

    fun resolveChallengeConcepts(challenge: TroubleshootingChallenge): List<String> {
        val linked = conceptsForChallenge(challenge.id)
        if (linked.isNotEmpty()) return linked
        return conceptsForChallengeCategory(challenge.category)
    }

    fun resolveExamConcepts(question: CertificationQuestionItem): List<String> =
        conceptsForExamTopic(question.topic)
}
