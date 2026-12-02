package com.example.data.curriculum

object CurriculumCatalog {

    val pathways: List<Pathway> =
        CurriculumPathwaysPart1.pathways + CurriculumPathwaysPart2.pathways

    val allNodes: List<LessonNode> = pathways.flatMap { it.nodes }

    val conceptReferences: List<ConceptReference> = CurriculumPathwaysPart2.conceptReferences

    val benchTemplates: List<BenchTemplate> = CurriculumPathwaysPart2.benchTemplates

    val allQuizzes: List<RecallQuizStep> =
        allNodes.flatMap { it.steps }.filterIsInstance<RecallQuizStep>()

    fun findNode(nodeId: String): LessonNode? = allNodes.firstOrNull { it.id == nodeId }

    fun findNextNode(currentNodeId: String): LessonNode? {
        val idx = allNodes.indexOfFirst { it.id == currentNodeId }
        return if (idx >= 0 && idx + 1 < allNodes.size) allNodes[idx + 1] else null
    }

    fun findConcept(conceptId: String): ConceptReference? =
        conceptReferences.firstOrNull { it.id == conceptId }

    fun findBenchTemplate(templateId: String): BenchTemplate =
        benchTemplates.firstOrNull { it.id == templateId } ?: benchTemplates.first()

    fun objectiveCheckerFor(objectiveId: String): LabObjectiveChecker = when (objectiveId) {
        "obj_pilot_lamp_on" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Pilot_Lamp"] == true
        }
        "obj_conveyor_ready" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Conveyor_Ready"] == true
        }
        "obj_pump_enable" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Pump_Enable"] == true
        }
        "obj_press_solenoid" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Press_Solenoid"] == true
        }
        "obj_jog_motor" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Jog_Motor"] == true
        }
        "obj_seal_in_hold" -> LabObjectiveChecker { snap, history ->
            history.sealedWhileInputReleased ||
                (snap.boolTags["Motor_Run"] == true && snap.boolTags["Start_PB"] == false)
        }
        "obj_otl_then_otu" -> LabObjectiveChecker { snap, history ->
            "Cycle_Active" in history.tagsEverTrue &&
                "Cycle_Active" in history.tagsEverFalseAfterTrue &&
                snap.boolTags["Cycle_Active"] == false
        }
        "obj_otu_dominates" -> LabObjectiveChecker { snap, history ->
            "Valve_Open" in history.tagsEverTrue &&
                snap.boolTags["Set_Cmd"] == true &&
                snap.boolTags["Abort_Cmd"] == true &&
                snap.boolTags["Valve_Open"] == false
        }
        "obj_fault_trap_reset" -> LabObjectiveChecker { snap, history ->
            "Fault_Latched" in history.tagsEverTrue &&
                "Fault_Latched" in history.tagsEverFalseAfterTrue &&
                snap.boolTags["Fault_Latched"] == false
        }
        "obj_ton_done" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Conveyor_Run"] == true && snap.timers["Startup_Tmr"]?.dn == true
        }
        "obj_tof_cooldown" -> LabObjectiveChecker { snap, history ->
            val peaked = (history.peakTimerAccMs["Cooldown_Tmr"] ?: 0L) >= 500L
            "Cool_Fan" in history.tagsEverTrue && peaked && snap.boolTags["Heater_Cmd"] == false
        }
        "obj_flasher_pulse" -> LabObjectiveChecker { _, history ->
            "Alarm_Beacon" in history.tagsEverTrue
        }
        "obj_ctu_three" -> LabObjectiveChecker { snap, _ ->
            (snap.counters["Case_Cnt"]?.acc ?: 0) >= 3 && snap.boolTags["Pallet_Full"] == true
        }
        "obj_ctu_reset" -> LabObjectiveChecker { snap, history ->
            (history.peakCounterAcc["Bottle_Cnt"] ?: 0) >= 2 &&
                (snap.counters["Bottle_Cnt"]?.acc ?: 0) == 0 &&
                snap.boolTags["Batch_Done"] == false
        }
        "obj_capstone_batch" -> LabObjectiveChecker { snap, _ ->
            (snap.counters["Mix_Batches"]?.acc ?: 0) >= 1
        }
        else -> LabObjectiveChecker { _, _ -> true }
    }
}
