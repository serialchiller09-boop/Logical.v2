package com.logicalladder.plc

data class TechnicianRank(
    val title: String,
    val levelNumber: Int,
    val minXp: Int,
    val nextRankXp: Int?,
    val nextRankTitle: String?
) {
    val progressToNext: Float
        get() {
            val target = nextRankXp ?: return 1f
            val span = (target - minXp).coerceAtLeast(1)
            return ((currentXp - minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

    // Helper property populated by factory below
    var currentXp: Int = minXp
}

object TechnicianRankCatalog {
    private data class Tier(val title: String, val level: Int, val minXp: Int)

    private val tiers = listOf(
        Tier("Rookie Apprentice", 1, 0),
        Tier("Panel Wireman", 2, 200),
        Tier("Shift Technician", 3, 500),
        Tier("Controls Lead", 4, 1000),
        Tier("Automation Ace", 5, 1800)
    )

    fun rankForXp(xp: Int): TechnicianRank {
        val safeXp = xp.coerceAtLeast(0)
        val idx = tiers.indexOfLast { safeXp >= it.minXp }.coerceAtLeast(0)
        val current = tiers[idx]
        val next = tiers.getOrNull(idx + 1)
        return TechnicianRank(
            title = current.title,
            levelNumber = current.level,
            minXp = current.minXp,
            nextRankXp = next?.minXp,
            nextRankTitle = next?.title
        ).apply {
            currentXp = safeXp
        }
    }
}

data class SandboxMiniGoal(
    val id: String,
    val title: String,
    val objective: String,
    val isComplete: (List<LadderRung>, PlcSnapshot, List<LadderValidationIssue>) -> Boolean
)

object SandboxGoalCatalog {
    val goals: List<SandboxMiniGoal> = listOf(
        SandboxMiniGoal(
            id = "goal_energize",
            title = "1. Power an Output",
            objective = "Turn ON any green LED or coil on the plant floor without logic errors.",
            isComplete = { _, snap, issues ->
                val noErrors = issues.none { it.severity == ValidationSeverity.ERROR }
                val anyGreenOn = (1..6).any { snap.boolTags["LED_G$it"] == true } ||
                    snap.ioPins.values.any { it.direction == IoPinDirection.OUTPUT && it.isHigh }
                noErrors && anyGreenOn
            }
        ),
        SandboxMiniGoal(
            id = "goal_timer",
            title = "2. Complete a Timer",
            objective = "Add a TON, TOF, or RTO timer and let it reach .DN = 1.",
            isComplete = { _, snap, _ ->
                snap.timers.values.any { it.dn }
            }
        ),
        SandboxMiniGoal(
            id = "goal_pallet",
            title = "3. Fill a Batch Counter",
            objective = "Pulse a CTU/CTD counter until its .DN bit turns green.",
            isComplete = { _, snap, _ ->
                snap.counters.values.any { it.dn }
            }
        ),
        SandboxMiniGoal(
            id = "goal_two_rungs",
            title = "4. Multi-Rung Scan",
            objective = "Build at least 2 active rungs with both energized simultaneously.",
            isComplete = { rungs, snap, issues ->
                val noErrors = issues.none { it.severity == ValidationSeverity.ERROR }
                noErrors && rungs.size >= 2 && snap.energizedRungIndices.size >= 2
            }
        )
    )
}

enum class GuidedBuildAction {
    ADD_RUNG,
    SELECT_RUNG,
    ADD_BRANCH,
    ADD_CONTACT,
    ADD_OUTPUT,
    TEST_IO,
    FIX_ERROR
}

data class GuidedStepHint(
    val action: GuidedBuildAction,
    val targetRungIndex: Int,
    val prompt: String,
    val recommendedInputMnemonic: String? = null,
    val recommendedOutputMnemonic: String? = null,
    val recommendedTag: String? = null,
    val recommendedThreshold: Int? = null,
    val recommendedPreset: Long? = null,
    val recommendedBranchTags: Pair<String, String>? = null,
    val recommendedHighLimit: Int? = null
)

data class GuidedRungProgress(
    val rungIndex: Int,
    val title: String,
    val xpReward: Int,
    val passed: Boolean,
    val completedSteps: Int,
    val totalSteps: Int
)

data class GuidedMissionEvaluation(
    val mission: GuidedSandboxMission,
    val rungResults: List<GuidedRungProgress>,
    val nextHint: GuidedStepHint?,
    val isMissionComplete: Boolean,
    val totalXpPossible: Int,
    val earnedXpPossible: Int
)

data class GuidedSandboxMission(
    val id: String,
    val shortTitle: String,
    val title: String,
    val scenario: MachineScenario,
    val starterComment: String,
    val totalXp: Int,
    val evaluate: (
        rungs: List<LadderRung>,
        snap: PlcSnapshot,
        issues: List<LadderValidationIssue>,
        selectedRungIndex: Int
    ) -> GuidedMissionEvaluation
)

object GuidedSandboxMissionCatalog {

    val missions: List<GuidedSandboxMission> by lazy {
        listOf(
            sealInMission(),
            tonSequenceMission(),
            palletBatchMission(),
            trafficSignalMission(),
            stepSequencerMission(),
            limWindowAlarmMission(),
            mathScalingMission()
        )
    }

    fun findMission(id: String): GuidedSandboxMission =
        missions.firstOrNull { it.id == id } ?: missions.first()

    private fun sealInMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_seal_in",
            shortTitle = "1. Seal-In",
            title = "3-Wire Motor Seal-In",
            scenario = MachineScenario.CONVEYOR,
            starterComment = "Rung 0: Start_PB || LED_G1 + Stop_NC -> LED_G1",
            totalXp = 60,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val r0Inputs = r0?.inputs.orEmpty()
                val r0Outputs = r0?.outputs.orEmpty()

                val hasSealBranch = r0Inputs.any { node ->
                    node is ParallelBranchNode &&
                        node.branches.size >= 2 &&
                        node.branches.any { br -> br.any { it is XicNode && it.tag == "Start_PB" } } &&
                        node.branches.any { br -> br.any { it is XicNode && it.tag == "LED_G1" } }
                }
                val hasStopSeries = r0Inputs.any { it is XicNode && it.tag == "Stop_NC" }
                val hasLedG1Coil = r0Outputs.any { it is OteNode && it.tag == "LED_G1" }
                val r0Latched = snap.boolTags["LED_G1"] == true && snap.boolTags["Stop_NC"] == true
                val r0StructDone = hasSealBranch && hasStopSeries && hasLedG1Coil && !hasError
                val r0Passed = r0StructDone && r0Latched
                val r0StepsDone = listOf(hasSealBranch, hasStopSeries, hasLedG1Coil, r0Passed).count { it }

                val r1 = rungs.getOrNull(1)
                val r1Inputs = r1?.inputs.orEmpty()
                val r1Outputs = r1?.outputs.orEmpty()
                val hasR1 = r1 != null
                val hasGrtPot = r1Inputs.any { it is GrtNode && it.tag == "AO_Pot_1" }
                val hasLedA1Coil = r1Outputs.any { it is OteNode && it.tag == "LED_A1" }
                val r1Passed = hasR1 && hasGrtPot && hasLedA1Coil && !hasError
                val r1StepsDone = listOf(hasR1, hasGrtPot, hasLedA1Coil).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix logic error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0StructDone -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(
                            action = GuidedBuildAction.SELECT_RUNG,
                            targetRungIndex = 0,
                            prompt = "Select Rung 0000 to finish the seal-in circuit"
                        )
                        !hasSealBranch -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_BRANCH,
                            targetRungIndex = 0,
                            prompt = "Tap OR Branch -> Start_PB || LED_G1",
                            recommendedBranchTags = "Start_PB" to "LED_G1"
                        )
                        !hasStopSeries -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 0,
                            prompt = "Tap Contact -> XIC(Stop_NC)",
                            recommendedInputMnemonic = "XIC",
                            recommendedTag = "Stop_NC"
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 0,
                            prompt = "Tap Output -> OTE(LED_G1)",
                            recommendedOutputMnemonic = "OTE",
                            recommendedTag = "LED_G1"
                        )
                    }
                    !r0Latched -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Pulse Start_PB below to latch LED_G1 (+30 XP)",
                        recommendedTag = "Start_PB"
                    )
                    !r1Passed -> when {
                        !hasR1 -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_RUNG,
                            targetRungIndex = 1,
                            prompt = "Rung 0000 passed! Tap + Rung for Jam Alarm"
                        )
                        selectedRungIndex != 1 -> GuidedStepHint(
                            action = GuidedBuildAction.SELECT_RUNG,
                            targetRungIndex = 1,
                            prompt = "Tap Rung 0001 chip to edit it"
                        )
                        !hasGrtPot -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 1,
                            prompt = "Tap Contact -> GRT(AO_Pot_1 > 75%)",
                            recommendedInputMnemonic = "GRT",
                            recommendedTag = "AO_Pot_1",
                            recommendedThreshold = 75
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 1,
                            prompt = "Tap Output -> OTE(LED_A1)",
                            recommendedOutputMnemonic = "OTE",
                            recommendedTag = "LED_A1"
                        )
                    }
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: Seal-In", 30, r0Passed, r0StepsDone, 4),
                    GuidedRungProgress(1, "R1: Jam Alarm", 30, r1Passed, r1StepsDone, 3)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun tonSequenceMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_ton_sequence",
            shortTitle = "2. TON Seq",
            title = "Timed Conveyor Startup",
            scenario = MachineScenario.TIMED_PRESS,
            starterComment = "Rung 0: Start_PB + Stop_NC -> TON(Timer_1)",
            totalXp = 65,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val r0Inputs = r0?.inputs.orEmpty()
                val r0Outputs = r0?.outputs.orEmpty()

                val hasStart = r0Inputs.any { it is XicNode && it.tag == "Start_PB" }
                val hasStop = r0Inputs.any { it is XicNode && it.tag == "Stop_NC" }
                val timerNode = r0Outputs.filterIsInstance<TonNode>().firstOrNull()
                val hasTimer = timerNode != null
                val timerDone = timerNode != null && snap.timers[timerNode.tag]?.dn == true
                val r0StructDone = hasStart && hasStop && hasTimer && !hasError
                val r0Passed = r0StructDone && timerDone
                val r0StepsDone = listOf(hasStart, hasStop, hasTimer, r0Passed).count { it }

                val timerTag = timerNode?.tag ?: "Timer_1"
                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val hasDnContact = r1?.inputs.orEmpty().any { it is XicNode && it.tag == "$timerTag.DN" }
                val hasLedCoil = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G1" }
                val r1Passed = hasR1 && hasDnContact && hasLedCoil && !hasError
                val r1StepsDone = listOf(hasR1, hasDnContact, hasLedCoil).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix logic error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0StructDone -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(
                            action = GuidedBuildAction.SELECT_RUNG,
                            targetRungIndex = 0,
                            prompt = "Select Rung 0000 to build timer rung"
                        )
                        !hasStart -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 0,
                            prompt = "Tap Contact -> XIC(Start_PB)",
                            recommendedInputMnemonic = "XIC",
                            recommendedTag = "Start_PB"
                        )
                        !hasStop -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 0,
                            prompt = "Tap Contact -> XIC(Stop_NC)",
                            recommendedInputMnemonic = "XIC",
                            recommendedTag = "Stop_NC"
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 0,
                            prompt = "Tap Output -> TON(Timer_1, 1000ms)",
                            recommendedOutputMnemonic = "TON",
                            recommendedTag = "Timer_1",
                            recommendedPreset = 1000L
                        )
                    }
                    !timerDone -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Hold Start_PB until $timerTag.DN = 1 (+30 XP)",
                        recommendedTag = "Start_PB"
                    )
                    !r1Passed -> when {
                        !hasR1 -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_RUNG,
                            targetRungIndex = 1,
                            prompt = "Rung 0000 passed! Tap + Rung for Rung 0001"
                        )
                        selectedRungIndex != 1 -> GuidedStepHint(
                            action = GuidedBuildAction.SELECT_RUNG,
                            targetRungIndex = 1,
                            prompt = "Tap Rung 0001 chip to edit it"
                        )
                        !hasDnContact -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 1,
                            prompt = "Tap Contact -> XIC($timerTag.DN)",
                            recommendedInputMnemonic = "XIC",
                            recommendedTag = "$timerTag.DN"
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 1,
                            prompt = "Tap Output -> OTE(LED_G1)",
                            recommendedOutputMnemonic = "OTE",
                            recommendedTag = "LED_G1"
                        )
                    }
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: TON Delay", 30, r0Passed, r0StepsDone, 4),
                    GuidedRungProgress(1, "R1: .DN Lamp", 35, r1Passed, r1StepsDone, 3)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun palletBatchMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_pallet_batch",
            shortTitle = "3. Batch",
            title = "Pallet Counter & Reset",
            scenario = MachineScenario.PALLETIZER,
            starterComment = "Rung 0: Start_PB -> CTU(Counter_1, PRE 3)",
            totalXp = 75,
            evaluate = { rungs, _, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val hasStart = r0?.inputs.orEmpty().any { it is XicNode && it.tag == "Start_PB" }
                val ctuNode = r0?.outputs.orEmpty().filterIsInstance<CtuNode>().firstOrNull()
                val r0Passed = hasStart && ctuNode != null && !hasError
                val r0Steps = listOf(hasStart, ctuNode != null).count { it }

                val counterTag = ctuNode?.tag ?: "Counter_1"
                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val hasDn = r1?.inputs.orEmpty().any { it is XicNode && it.tag == "$counterTag.DN" }
                val hasLed = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G1" }
                val r1Passed = hasR1 && hasDn && hasLed && !hasError
                val r1Steps = listOf(hasR1, hasDn, hasLed).count { it }

                val r2 = rungs.getOrNull(2)
                val hasR2 = r2 != null
                val hasAux = r2?.inputs.orEmpty().any { it is XicNode && it.tag == "Aux_Switch" }
                val hasRes = r2?.outputs.orEmpty().any { it is ResNode && it.tag == counterTag }
                val r2Passed = hasR2 && hasAux && hasRes && !hasError
                val r2Steps = listOf(hasR2, hasAux, hasRes).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0Passed -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 0, "Select Rung 0000")
                        !hasStart -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 0, "Tap Contact -> XIC(Start_PB)", "XIC", recommendedTag = "Start_PB")
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 0, "Tap Output -> CTU(Counter_1, PRE 3)", recommendedOutputMnemonic = "CTU", recommendedTag = "Counter_1", recommendedPreset = 3L)
                    }
                    !r1Passed -> when {
                        !hasR1 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 1, "Rung 0 passed (+25 XP)! Tap + Rung")
                        selectedRungIndex != 1 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 1, "Select Rung 0001")
                        !hasDn -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 1, "Tap Contact -> XIC($counterTag.DN)", "XIC", recommendedTag = "$counterTag.DN")
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 1, "Tap Output -> OTE(LED_G1)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_G1")
                    }
                    !r2Passed -> when {
                        !hasR2 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 2, "Rung 1 passed (+25 XP)! Tap + Rung for Reset")
                        selectedRungIndex != 2 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 2, "Select Rung 0002")
                        !hasAux -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 2, "Tap Contact -> XIC(Aux_Switch)", "XIC", recommendedTag = "Aux_Switch")
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 2, "Tap Output -> RES($counterTag)", recommendedOutputMnemonic = "RES", recommendedTag = counterTag)
                    }
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: Count", 25, r0Passed, r0Steps, 2),
                    GuidedRungProgress(1, "R1: Full", 25, r1Passed, r1Steps, 3),
                    GuidedRungProgress(2, "R2: Reset", 25, r2Passed, r2Steps, 3)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun trafficSignalMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_traffic_signal",
            shortTitle = "4. Traffic",
            title = "Intersection Signal",
            scenario = MachineScenario.TRAFFIC_SIGNAL,
            starterComment = "Rung 0: Aux_Switch + Stop_NC -> LED_G1",
            totalXp = 65,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val hasAux = r0?.inputs.orEmpty().any { it is XicNode && it.tag == "Aux_Switch" }
                val hasStop = r0?.inputs.orEmpty().any { it is XicNode && it.tag == "Stop_NC" }
                val hasGreen = r0?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G1" }
                val greenLive = snap.boolTags["LED_G1"] == true && snap.boolTags["Stop_NC"] == true
                val r0StructDone = hasAux && hasStop && hasGreen && !hasError
                val r0Passed = r0StructDone && greenLive
                val r0Steps = listOf(hasAux, hasStop, hasGreen, r0Passed).count { it }

                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val hasStart = r1?.inputs.orEmpty().any { it is XicNode && it.tag == "Start_PB" }
                val hasAmber = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_A1" }
                val r1Passed = hasR1 && hasStart && hasAmber && !hasError
                val r1Steps = listOf(hasR1, hasStart, hasAmber).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0StructDone -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 0, "Select Rung 0000")
                        !hasAux -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 0, "Tap Contact -> XIC(Aux_Switch)", "XIC", recommendedTag = "Aux_Switch")
                        !hasStop -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 0, "Tap Contact -> XIC(Stop_NC)", "XIC", recommendedTag = "Stop_NC")
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 0, "Tap Output -> OTE(LED_G1)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_G1")
                    }
                    !greenLive -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Flip Aux_Switch ON to turn signal Green (+30 XP)",
                        recommendedTag = "Aux_Switch"
                    )
                    !r1Passed -> when {
                        !hasR1 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 1, "Green phase passed! Tap + Rung for Caution")
                        selectedRungIndex != 1 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 1, "Select Rung 0001")
                        !hasStart -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 1, "Tap Contact -> XIC(Start_PB)", "XIC", recommendedTag = "Start_PB")
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 1, "Tap Output -> OTE(LED_A1)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_A1")
                    }
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: Green", 30, r0Passed, r0Steps, 4),
                    GuidedRungProgress(1, "R1: Caution", 35, r1Passed, r1Steps, 3)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun stepSequencerMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_step_sequencer",
            shortTitle = "5. Sequencer",
            title = "State Machine (EQU / MOV)",
            scenario = MachineScenario.BOTTLING_LINE,
            starterComment = "Rung 0: Start_PB + EQU(Step_No==0) -> MOV(10 -> Step_No)",
            totalXp = 100,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val stepNo = snap.intTags["Step_No"] ?: 0

                val r0 = rungs.getOrNull(0)
                val r0Inputs = r0?.inputs.orEmpty()
                val r0Outputs = r0?.outputs.orEmpty()
                val r0Start = r0Inputs.any { it is XicNode && it.tag == "Start_PB" }
                val r0Equ0 = r0Inputs.any { it is EquNode && it.tag == "Step_No" && it.compareValue == 0 }
                val r0Mov10 = r0Outputs.any { it is MovNode && it.destTag == "Step_No" && it.sourceTag == null && it.sourceLiteral == 10 }
                val r0Struct = r0Start && r0Equ0 && r0Mov10 && !hasError
                val r0Passed = r0Struct && stepNo >= 10
                val r0Steps = listOf(r0Start, r0Equ0, r0Mov10, r0Passed).count { it }

                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val r1Equ10 = r1?.inputs.orEmpty().any { it is EquNode && it.tag == "Step_No" && it.compareValue == 10 }
                val r1Led1 = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G1" }
                val r1Passed = hasR1 && r1Equ10 && r1Led1 && !hasError
                val r1Steps = listOf(hasR1, r1Equ10, r1Led1).count { it }

                val r2 = rungs.getOrNull(2)
                val hasR2 = r2 != null
                val r2Inputs = r2?.inputs.orEmpty()
                val r2Outputs = r2?.outputs.orEmpty()
                val r2Aux = r2Inputs.any { it is XicNode && it.tag == "Aux_Switch" }
                val r2Equ10 = r2Inputs.any { it is EquNode && it.tag == "Step_No" && it.compareValue == 10 }
                val r2Mov20 = r2Outputs.any { it is MovNode && it.destTag == "Step_No" && it.sourceTag == null && it.sourceLiteral == 20 }
                val r2Struct = hasR2 && r2Aux && r2Equ10 && r2Mov20 && !hasError
                val r2Passed = r2Struct && stepNo == 20
                val r2Steps = listOf(hasR2, r2Aux, r2Equ10, r2Mov20, r2Passed).count { it }

                val r3 = rungs.getOrNull(3)
                val hasR3 = r3 != null
                val r3Equ20 = r3?.inputs.orEmpty().any { it is EquNode && it.tag == "Step_No" && it.compareValue == 20 }
                val r3Led2 = r3?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G2" }
                val r3Passed = hasR3 && r3Equ20 && r3Led2 && !hasError
                val r3Steps = listOf(hasR3, r3Equ20, r3Led2).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix logic error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0Struct -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 0, "Select Rung 0000")
                        !r0Start -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 0, "Tap Contact -> XIC(Start_PB)", "XIC", recommendedTag = "Start_PB")
                        !r0Equ0 -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 0, "Tap Contact -> EQU(Step_No == 0)", "EQU", recommendedTag = "Step_No", recommendedThreshold = 0)
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 0, "Tap Output -> MOV(10 -> Step_No)", recommendedOutputMnemonic = "MOV", recommendedTag = "Step_No", recommendedPreset = 10L)
                    }
                    !r0Passed -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Press Start_PB to jump Step_No to 10 (+25 XP)",
                        recommendedTag = "Start_PB"
                    )
                    !r1Passed -> when {
                        !hasR1 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 1, "Step 10 active! Tap + Rung for Stage 1 lamp")
                        selectedRungIndex != 1 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 1, "Tap Rung 0001 chip")
                        !r1Equ10 -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 1, "Tap Contact -> EQU(Step_No == 10)", "EQU", recommendedTag = "Step_No", recommendedThreshold = 10)
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 1, "Tap Output -> OTE(LED_G1)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_G1")
                    }
                    !r2Struct -> when {
                        !hasR2 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 2, "Stage 1 wired! Tap + Rung for Step 20 jump")
                        selectedRungIndex != 2 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 2, "Tap Rung 0002 chip")
                        !r2Aux -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 2, "Tap Contact -> XIC(Aux_Switch)", "XIC", recommendedTag = "Aux_Switch")
                        !r2Equ10 -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 2, "Tap Contact -> EQU(Step_No == 10)", "EQU", recommendedTag = "Step_No", recommendedThreshold = 10)
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 2, "Tap Output -> MOV(20 -> Step_No)", recommendedOutputMnemonic = "MOV", recommendedTag = "Step_No", recommendedPreset = 20L)
                    }
                    !r2Passed -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 2,
                        prompt = "Turn Aux_Switch ON to advance Step_No to 20 (+25 XP)",
                        recommendedTag = "Aux_Switch"
                    )
                    !r3Passed -> when {
                        !hasR3 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 3, "Step 20 active! Tap + Rung for Stage 2 lamp")
                        selectedRungIndex != 3 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 3, "Tap Rung 0003 chip")
                        !r3Equ20 -> GuidedStepHint(GuidedBuildAction.ADD_CONTACT, 3, "Tap Contact -> EQU(Step_No == 20)", "EQU", recommendedTag = "Step_No", recommendedThreshold = 20)
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 3, "Tap Output -> OTE(LED_G2)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_G2")
                    }
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: Step 10", 25, r0Passed, r0Steps, 4),
                    GuidedRungProgress(1, "R1: Stage 1", 25, r1Passed, r1Steps, 3),
                    GuidedRungProgress(2, "R2: Step 20", 25, r2Passed, r2Steps, 5),
                    GuidedRungProgress(3, "R3: Stage 2", 25, r3Passed, r3Steps, 3)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun limWindowAlarmMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_lim_window",
            shortTitle = "6. Band Alarm",
            title = "Deadband Window (LIM)",
            scenario = MachineScenario.CONVEYOR,
            starterComment = "Rung 0: LIM(30..70, AO_Pot_1) -> OTE(LED_G4)",
            totalXp = 65,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val r0Lim = r0?.inputs.orEmpty().any {
                    it is LimNode && it.tag == "AO_Pot_1" && it.lowLimit <= it.highLimit &&
                        it.lowLimit in 20..40 && it.highLimit in 60..80
                }
                val r0Led = r0?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G4" }
                val r0Struct = r0Lim && r0Led && !hasError
                val r0Live = snap.boolTags["LED_G4"] == true

                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val r1LimWrap = r1?.inputs.orEmpty().any {
                    it is LimNode && it.tag == "AO_Pot_1" && it.lowLimit > it.highLimit
                }
                val r1Led = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_A1" }
                val r1Struct = hasR1 && r1LimWrap && r1Led && !hasError
                val r1Live = snap.boolTags["LED_A1"] == true
                val r1Passed = r1Struct && r1Live
                val r1Steps = listOf(hasR1, r1LimWrap, r1Led, r1Passed).count { it }

                val r0Passed = r0Struct && (r0Live || r1Struct)
                val r0Steps = listOf(r0Lim, r0Led, r0Passed).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0Struct -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 0, "Select Rung 0000")
                        !r0Lim -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 0,
                            prompt = "Tap Contact -> LIM(30..70, AO_Pot_1)",
                            recommendedInputMnemonic = "LIM",
                            recommendedTag = "AO_Pot_1",
                            recommendedThreshold = 30,
                            recommendedHighLimit = 70
                        )
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 0, "Tap Output -> OTE(LED_G4)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_G4")
                    }
                    !r0Live -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Slide AO_Pot_1 between 30–70% to pass safe band (+30 XP)",
                        recommendedTag = "AO_Pot_1"
                    )
                    !r1Struct -> when {
                        !hasR1 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 1, "Safe band passed! Tap + Rung for Out-of-Band Alarm")
                        selectedRungIndex != 1 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 1, "Tap Rung 0001 chip")
                        !r1LimWrap -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 1,
                            prompt = "Tap Contact -> Wrap LIM(71..29, AO_Pot_1)",
                            recommendedInputMnemonic = "LIM",
                            recommendedTag = "AO_Pot_1",
                            recommendedThreshold = 71,
                            recommendedHighLimit = 29
                        )
                        else -> GuidedStepHint(GuidedBuildAction.ADD_OUTPUT, 1, "Tap Output -> OTE(LED_A1)", recommendedOutputMnemonic = "OTE", recommendedTag = "LED_A1")
                    }
                    !r1Live -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 1,
                        prompt = "Slide AO_Pot_1 outside 30–70% to trip LED_A1 (+35 XP)",
                        recommendedTag = "AO_Pot_1"
                    )
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: Safe Band", 30, r0Passed, r0Steps, 3),
                    GuidedRungProgress(1, "R1: Wrap Alarm", 35, r1Passed, r1Steps, 4)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }

    private fun mathScalingMission(): GuidedSandboxMission {
        lateinit var missionRef: GuidedSandboxMission
        missionRef = GuidedSandboxMission(
            id = "gm_math_scaling",
            shortTitle = "7. Math Scale",
            title = "Math Scaling & Parallel Out",
            scenario = MachineScenario.CONVEYOR,
            starterComment = "Rung 0: XIC(Aux_Switch) -> MUL(AO_Pot_1 × 2 -> Scaled_Val)",
            totalXp = 90,
            evaluate = { rungs, snap, issues, selectedRungIndex ->
                val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
                val r0 = rungs.getOrNull(0)
                val r0Aux = r0?.inputs.orEmpty().any { it is XicNode && it.tag == "Aux_Switch" }
                val r0Mul = r0?.outputs.orEmpty().any {
                    it is MathNode && it.op == MathOp.MUL && it.destTag == "Scaled_Val" &&
                        it.sourceATag == "AO_Pot_1"
                }
                val potVal = snap.analogTags["AO_Pot_1"] ?: 0
                val scaledVal = snap.intTags["Scaled_Val"] ?: 0
                val r0Struct = r0Aux && r0Mul && !hasError
                val r0Live = snap.boolTags["Aux_Switch"] == true && potVal > 0 && scaledVal > potVal

                val r1 = rungs.getOrNull(1)
                val hasR1 = r1 != null
                val r1Grt = r1?.inputs.orEmpty().any { it is GrtNode && it.tag == "Scaled_Val" }
                val r1LedG1 = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_G1" }
                val r1LedA1 = r1?.outputs.orEmpty().any { it is OteNode && it.tag == "LED_A1" }
                val r1Struct = hasR1 && r1Grt && r1LedG1 && r1LedA1 && !hasError
                val r1Live = snap.boolTags["LED_G1"] == true && snap.boolTags["LED_A1"] == true
                val r1Passed = r1Struct && r1Live

                val r0Passed = r0Struct && (r0Live || r1Struct)
                val r0Steps = listOf(r0Aux, r0Mul, r0Passed).count { it }
                val r1Steps = listOf(hasR1, r1Grt, r1LedG1, r1LedA1, r1Passed).count { it }

                val hint: GuidedStepHint? = when {
                    hasError -> GuidedStepHint(
                        action = GuidedBuildAction.FIX_ERROR,
                        targetRungIndex = issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.rungIndices?.firstOrNull() ?: 0,
                        prompt = "Fix error: ${issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.title ?: "Check rung"}"
                    )
                    !r0Struct -> when {
                        selectedRungIndex != 0 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 0, "Select Rung 0000")
                        !r0Aux -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 0,
                            prompt = "Tap Contact -> XIC(Aux_Switch)",
                            recommendedInputMnemonic = "XIC",
                            recommendedTag = "Aux_Switch"
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 0,
                            prompt = "Tap Output -> MUL(AO_Pot_1 × 2 -> Scaled_Val)",
                            recommendedOutputMnemonic = "MUL",
                            recommendedTag = "Scaled_Val",
                            recommendedPreset = 2L
                        )
                    }
                    !r0Live && !r1Struct -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 0,
                        prompt = "Flip Aux_Switch ON & raise AO_Pot_1 > 0% (+30 XP)",
                        recommendedTag = "Aux_Switch"
                    )
                    !r1Struct -> when {
                        !hasR1 -> GuidedStepHint(GuidedBuildAction.ADD_RUNG, 1, "Scaling works! Tap + Rung for Parallel Outputs")
                        selectedRungIndex != 1 -> GuidedStepHint(GuidedBuildAction.SELECT_RUNG, 1, "Tap Rung 0001 chip")
                        !r1Grt -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_CONTACT,
                            targetRungIndex = 1,
                            prompt = "Tap Contact -> GRT(Scaled_Val > 80)",
                            recommendedInputMnemonic = "GRT",
                            recommendedTag = "Scaled_Val",
                            recommendedThreshold = 80
                        )
                        !r1LedG1 -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 1,
                            prompt = "Tap Output -> OTE(LED_G1)",
                            recommendedOutputMnemonic = "OTE",
                            recommendedTag = "LED_G1"
                        )
                        else -> GuidedStepHint(
                            action = GuidedBuildAction.ADD_OUTPUT,
                            targetRungIndex = 1,
                            prompt = "Tap + Out Br -> Parallel OTE(LED_A1)",
                            recommendedOutputMnemonic = "OTE",
                            recommendedTag = "LED_A1"
                        )
                    }
                    !r1Live -> GuidedStepHint(
                        action = GuidedBuildAction.TEST_IO,
                        targetRungIndex = 1,
                        prompt = "Slide AO_Pot_1 > 40% with Aux_Switch ON to drive both branches (+60 XP)",
                        recommendedTag = "AO_Pot_1"
                    )
                    else -> null
                }

                val results = listOf(
                    GuidedRungProgress(0, "R0: MUL Scale", 30, r0Passed, r0Steps, 3),
                    GuidedRungProgress(1, "R1: Parallel Out", 60, r1Passed, r1Steps, 5)
                )
                GuidedMissionEvaluation(
                    mission = missionRef,
                    rungResults = results,
                    nextHint = hint,
                    isMissionComplete = results.all { it.passed },
                    totalXpPossible = results.sumOf { it.xpReward },
                    earnedXpPossible = results.filter { it.passed }.sumOf { it.xpReward }
                )
            }
        )
        return missionRef
    }
}

