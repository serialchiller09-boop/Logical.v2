package com.logicalladder.data.curriculum

object TroubleshootingCatalog {
    val challenges: List<TroubleshootingChallenge> =
        TroubleshootingChallengesBasic.challenges + TroubleshootingChallengesAdvanced.challenges

    fun findChallenge(id: String): TroubleshootingChallenge? = challenges.firstOrNull { it.id == id }
}
