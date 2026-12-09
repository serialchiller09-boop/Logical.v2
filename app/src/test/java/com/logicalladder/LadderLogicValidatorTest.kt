package com.logicalladder

import com.logicalladder.data.curriculum.CurriculumCatalog
import com.logicalladder.data.curriculum.KnowledgeTemplateCatalog
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.LadderLogicValidator
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MathOp
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.ResNode
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.ValidationCode
import com.logicalladder.plc.ValidationSeverity
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LadderLogicValidatorTest {

    @Test
    fun `detects double coil across multiple rungs`() {
        val rungs = listOf(
            LadderRung(0, "First", listOf(XicNode("x1", "Start_PB")), listOf(OteNode("o1", "Motor_Run"))),
            LadderRung(1, "Second", listOf(XicNode("x2", "Aux_Switch")), listOf(OteNode("o2", "Motor_Run")))
        )

        val issues = LadderLogicValidator.validate(rungs)
        val doubleCoil = issues.firstOrNull { it.code == ValidationCode.DOUBLE_COIL }
        assertTrue(doubleCoil != null)
        assertEquals(ValidationSeverity.ERROR, doubleCoil?.severity)
        assertEquals("Motor_Run", doubleCoil?.tag)
        assertEquals(listOf(0, 1), doubleCoil?.rungIndices)
    }

    @Test
    fun `detects dangling parallel branch with single leg or empty leg`() {
        val singleLeg = listOf(
            LadderRung(
                index = 0,
                comment = "Single leg branch",
                inputs = listOf(
                    ParallelBranchNode(
                        id = "br_1",
                        branches = listOf(
                            listOf(XicNode("x1", "Start_PB"))
                        )
                    )
                ),
                outputs = listOf(OteNode("o1", "LED_G1"))
            )
        )
        val emptyLeg = listOf(
            LadderRung(
                index = 0,
                comment = "Empty leg branch",
                inputs = listOf(
                    ParallelBranchNode(
                        id = "br_2",
                        branches = listOf(
                            listOf(XicNode("x1", "Start_PB")),
                            emptyList()
                        )
                    )
                ),
                outputs = listOf(OteNode("o1", "LED_G1"))
            )
        )

        assertTrue(LadderLogicValidator.validate(singleLeg).any { it.code == ValidationCode.DANGLING_BRANCH })
        assertTrue(LadderLogicValidator.validate(emptyLeg).any { it.code == ValidationCode.DANGLING_BRANCH })
    }

    @Test
    fun `detects empty input rung, contradictory contacts, mixed OTE latch, and orphan RES`() {
        val rungs = listOf(
            LadderRung(0, "Unconditional", emptyList(), listOf(OteNode("o1", "Motor_Run"))),
            LadderRung(
                index = 1,
                comment = "Contradictory + mixed + orphan RES",
                inputs = listOf(XicNode("x1", "Fault"), XioNode("x2", "Fault")),
                outputs = listOf(OtlNode("o2", "Motor_Run"), ResNode("r1", "Missing_Tmr"))
            )
        )

        val codes = LadderLogicValidator.validate(rungs).map { it.code }.toSet()
        assertTrue(ValidationCode.EMPTY_INPUT_RUNG in codes)
        assertTrue(ValidationCode.CONTRADICTORY_SERIES_CONTACTS in codes)
        assertTrue(ValidationCode.MIXED_OTE_AND_LATCH in codes)
        assertTrue(ValidationCode.ORPHAN_RESET in codes)
    }

    @Test
    fun `detects duplicate OSR storage bit and recognizes RTO and CTD as valid RES targets`() {
        val rungs = listOf(
            LadderRung(
                index = 0,
                comment = "RTO with RES",
                inputs = listOf(XicNode("a1", "Go"), OsrNode("osr1", "Shared_SB", "Pulse_1")),
                outputs = listOf(RtoNode("rto1", "Run_Tmr", 1000L))
            ),
            LadderRung(
                index = 1,
                comment = "CTD with shared storage bit",
                inputs = listOf(XicNode("a2", "Down"), OsrNode("osr2", "Shared_SB", "Pulse_2")),
                outputs = listOf(CtdNode("ctd1", "Parts_Cnt", 5))
            ),
            LadderRung(
                index = 2,
                comment = "Reset both",
                inputs = listOf(XicNode("a3", "Reset_PB")),
                outputs = listOf(ResNode("res1", "Run_Tmr"), ResNode("res2", "Parts_Cnt"))
            )
        )

        val issues = LadderLogicValidator.validate(rungs)
        assertTrue(issues.any { it.code == ValidationCode.DUPLICATE_OSR_STORAGE })
        assertFalse(issues.any { it.code == ValidationCode.ORPHAN_RESET })
    }

    @Test
    fun `detects static divide-by-zero on math DIV instruction`() {
        val rungs = listOf(
            LadderRung(
                index = 0,
                comment = "Unsafe DIV by literal 0",
                inputs = listOf(XicNode("x1", "Enable")),
                outputs = listOf(
                    MathNode(
                        id = "m1",
                        op = MathOp.DIV,
                        sourceATag = "Raw_Val",
                        sourceALiteral = 0,
                        sourceBTag = null,
                        sourceBLiteral = 0,
                        destTag = "Scaled_Val"
                    )
                )
            )
        )

        val issues = LadderLogicValidator.validate(rungs)
        val divIssue = issues.firstOrNull { it.code == ValidationCode.DIVIDE_BY_ZERO_RISK }
        assertTrue(divIssue != null)
        assertEquals(ValidationSeverity.ERROR, divIssue?.severity)
        assertEquals("Scaled_Val", divIssue?.tag)
        assertEquals(listOf(0), divIssue?.rungIndices)
    }

    @Test
    fun `all Knowledge Bank templates validate with zero issues and include core and advanced circuits`() {
        val titles = KnowledgeTemplateCatalog.templates.map { it.title }
        assertTrue("Start-Stop-Seal" in titles)
        assertTrue("Timer-On-Delay" in titles)
        assertTrue("Counter-Up" in titles)
        assertTrue("Retentive Runtime Timer (RTO)" in titles)
        assertTrue("Up/Down Part Counter (CTU/CTD)" in titles)
        assertTrue("One-Shot Edge Trigger (OSR)" in titles)
        assertTrue("LIM Operating Window" in titles)
        assertTrue("EQU / MOV Step Sequencer" in titles)
        assertTrue("Math Analog Scaler (MUL/ADD)" in titles)
        assertTrue("Parallel Output Branches" in titles)

        KnowledgeTemplateCatalog.templates.forEach { template ->
            val issues = LadderLogicValidator.validateProgram(template.program)
            assertTrue(
                "Expected zero validation issues for ${template.title} but found: $issues",
                issues.isEmpty()
            )
        }

        // Verify all ConceptReferences point to valid Test Bench templates
        val benchIds = CurriculumCatalog.benchTemplates.map { it.id }.toSet()
        CurriculumCatalog.conceptReferences.forEach { concept ->
            assertTrue(
                "Concept ${concept.id} references missing benchTemplateId ${concept.benchTemplateId}",
                concept.benchTemplateId in benchIds
            )
        }
    }
}
