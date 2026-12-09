package com.example.data.curriculum

import com.example.plc.IoControlSpec
import com.example.plc.LadderProgram
import com.example.plc.LadderRung

data class VerificationCheckItem(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class TroubleshootingVerificationResult(
    val passed: Boolean,
    val summary: String,
    val checks: List<VerificationCheckItem>
)

data class TroubleshootingChallenge(
    val id: String,
    val title: String,
    val difficulty: String,
    val xpReward: Int,
    val category: String,
    val symptom: String,
    val expectedBehavior: String,
    val hint: String,
    val availableTags: List<String>,
    val faultyProgram: LadderProgram,
    val ioControls: List<IoControlSpec>,
    val analogValues: Map<String, Int> = emptyMap(),
    val verifyFix: (List<LadderRung>, List<IoControlSpec>) -> TroubleshootingVerificationResult,
    val verifyProgram: ((LadderProgram, List<IoControlSpec>) -> TroubleshootingVerificationResult)? = null
)
