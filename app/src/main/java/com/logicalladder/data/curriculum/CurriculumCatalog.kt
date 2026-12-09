package com.logicalladder.data.curriculum

object CurriculumCatalog {

    val pathways: List<Pathway> =
        CurriculumPathwaysPart1.pathways +
            CurriculumPathwaysPart2.pathways +
            CurriculumPathwaysPart3.pathways

    val allNodes: List<LessonNode> = pathways.flatMap { it.nodes }

    val conceptReferences: List<ConceptReference> =
        CurriculumConceptReferencesPart2.conceptReferences + CurriculumConceptReferencesPart3.conceptReferences

    val benchTemplates: List<BenchTemplate> =
        CurriculumBenchTemplatesPart2.benchTemplates + CurriculumBenchTemplatesPart3.benchTemplates

    val allQuizzes: List<RecallQuizStep> =
        allNodes.flatMap { it.steps }.filterIsInstance<RecallQuizStep>()

    fun findNode(nodeId: String): LessonNode? = allNodes.firstOrNull { it.id == nodeId }

    fun findNextNode(currentNodeId: String): LessonNode? {
        val idx = allNodes.indexOfFirst { it.id == currentNodeId }
        return if (idx >= 0 && idx + 1 < allNodes.size) allNodes[idx + 1] else null
    }

    fun findConcept(conceptId: String): ConceptReference? =
        conceptReferences.firstOrNull { it.id == conceptId }

    /** First lesson node that teaches the concept, used for miss revisit deep-links. */
    fun findLessonForConcept(conceptId: String): LessonNode? =
        allNodes.firstOrNull { conceptId in it.conceptIds }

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
        "obj_analog_high_trip" -> LabObjectiveChecker { snap, history ->
            snap.boolTags["High_Temp_Alarm"] == true && "Safe_Band_OK" in history.tagsEverTrue
        }
        "obj_lim_band" -> LabObjectiveChecker { _, history ->
            "Band_Healthy" in history.tagsEverTrue && "Out_Of_Band" in history.tagsEverTrue
        }
        "obj_osf_pulse" -> LabObjectiveChecker { snap, _ ->
            snap.boolTags["Part_Cleared"] == true
        }
        "obj_math_scale" -> LabObjectiveChecker { snap, _ ->
            (snap.intTags["Scaled_RPM"] ?: 0) >= 1200 && snap.boolTags["High_Speed_OK"] == true
        }
        "obj_sqo_step" -> LabObjectiveChecker { snap, _ ->
            snap.sequencers["Seq_Ctrl"]?.dn == true && snap.boolTags["Cycle_Done"] == true
        }
        "obj_fifo_cycle" -> LabObjectiveChecker { snap, _ ->
            (snap.intTags["Active_Job"] ?: 0) == 42 &&
                (snap.fifos["Part_Queue"]?.items?.size ?: 0) >= 1
        }
        "obj_jsr_subroutine" -> LabObjectiveChecker { snap, _ ->
            "SafetyCheck" in snap.executedRoutineIds && snap.boolTags["Machine_Ready"] == true
        }
        "obj_pid_settle" -> LabObjectiveChecker { snap, _ ->
            (snap.intTags["Tank_Level_PV"] ?: 0) >= 45 && snap.boolTags["Level_Reached"] == true
        }
        else -> LabObjectiveChecker { _, _ -> true }
    }
}
