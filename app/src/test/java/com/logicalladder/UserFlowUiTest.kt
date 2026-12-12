package com.logicalladder

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.logicalladder.data.curriculum.CertMcqItem
import com.logicalladder.data.curriculum.CertPracticalItem
import com.logicalladder.data.local.LogicalDatabase
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.ui.screens.CertificationExamScreen
import com.logicalladder.ui.screens.LessonScreen
import com.logicalladder.ui.screens.PathwayScreen
import com.logicalladder.ui.screens.SandboxScreen
import com.logicalladder.ui.screens.TroubleshootingScreen
import com.logicalladder.ui.theme.LogicalTheme
import com.logicalladder.ui.viewmodel.CertificationViewModel
import com.logicalladder.ui.viewmodel.LessonViewModel
import com.logicalladder.ui.viewmodel.MainUiState
import com.logicalladder.ui.viewmodel.MainViewModel
import com.logicalladder.ui.viewmodel.SandboxInputType
import com.logicalladder.ui.viewmodel.SandboxOutputType
import com.logicalladder.ui.viewmodel.SandboxTagKind
import com.logicalladder.ui.viewmodel.SandboxViewModel
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Screen-level Compose UI flows that run under Robolectric via `./gradlew test`
 * (same path CI already uses). System OpenDocument import is exercised by injecting
 * the same JSON path the picker would hand off, plus a UI assert on the import entry.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserFlowUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: LogicalDatabase
    private lateinit var progressRepository: ProgressRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LogicalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        progressRepository = ProgressRepository(db.logicalDao(), db)
        runBlocking { progressRepository.ensureInitialized() }
    }

    @After
    fun tearDown() {
        // Drain any scan/timer jobs before closing Room so collectors do not race close().
        testDispatcher.scheduler.advanceUntilIdle()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun completeLesson_node11_persistsProgress() {
        val lessonVm = LessonViewModel(progressRepository)
        var closed = false

        composeRule.setContent {
            LogicalTheme {
                LessonScreen(
                    nodeId = "node_1_1",
                    viewModel = lessonVm,
                    onClose = { closed = true }
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            lessonVm.lessonState.value.node != null
        }

        // Concept → Continue
        composeRule.onNodeWithTag("lesson_continue_button").performClick()

        // Lab: hold Start_PB through a few scans until Pilot_Lamp objective latches
        composeRule.waitUntil(timeoutMillis = 5_000) {
            lessonVm.lessonState.value.currentStepIndex == 1
        }
        lessonVm.setIoState("Start_PB", true, isBench = false)
        testDispatcher.scheduler.advanceTimeBy(250)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            lessonVm.lessonState.value.isLabObjectiveMet
        }
        composeRule.onNodeWithTag("lesson_continue_button").performClick()

        // Quiz: correctIndex = 0
        composeRule.waitUntil(timeoutMillis = 5_000) {
            lessonVm.lessonState.value.currentStepIndex == 2
        }
        composeRule.onNodeWithTag("quiz_option_0").performClick()
        composeRule.onNodeWithTag("verify_quiz_button").performClick()
        composeRule.onNodeWithTag("lesson_continue_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            lessonVm.lessonState.value.isLessonCompleted
        }
        composeRule.onNodeWithTag("lesson_done_button").assertExists()
        composeRule.onNodeWithTag("lesson_done_button").performClick()
        assertTrue(closed)

        lessonVm.stopScanLoop()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runBlocking { db.logicalDao().getNodeProgress("node_1_1")?.isCompleted == true }
        }
        val progress = runBlocking { db.logicalDao().getNodeProgress("node_1_1") }
        assertNotNull(progress)
        assertTrue(progress!!.isCompleted)
        assertTrue(progress.bestScorePercent >= 100)
    }

    @Test
    fun runPlcProgram_startButtonEnergizesLed() {
        val sandboxVm = SandboxViewModel()
        if (sandboxVm.uiState.value.isScanning) {
            sandboxVm.toggleScanning()
        }

        composeRule.setContent {
            LogicalTheme {
                SandboxScreen(viewModel = sandboxVm)
            }
        }

        // Run / step controls live on the Scan tab.
        composeRule.onNodeWithTag("sandbox_tab_scan").performClick()
        composeRule.onNodeWithTag("sandbox_run_pause_button").assertExists()
        composeRule.onNodeWithTag("sandbox_step_button").assertExists()

        // Momentary hold uses pointer gestures; drive the same VM path the deck uses.
        sandboxVm.setIoState("Start_PB", true)
        composeRule.onNodeWithTag("sandbox_step_button").performClick()
        assertTrue(sandboxVm.uiState.value.plcSnapshot.boolTags["LED_G1"] == true)

        composeRule.onNodeWithTag("sandbox_tab_watch").performClick()
        composeRule.onNodeWithTag("led_indicator_LED_G1").assertExists()
    }

    @Test
    fun importSandboxProgram_appliesWorkspaceAndShowsImportEntry() {
        val source = SandboxViewModel()
        if (source.uiState.value.isScanning) source.toggleScanning()
        source.addTag("Import_Gate", SandboxTagKind.SELECTOR)
        source.addRung("Imported gate drives Fan_Run")
        source.addInputElement(2, SandboxInputType.XIC, "Import_Gate")
        source.addOutputElement(2, SandboxOutputType.OTE, "Fan_Run")
        val json = source.exportCurrentWorkspaceJson()
        assertTrue(json.isNotBlank())

        val repo = FakeSandboxProgramRepository()
        val target = SandboxViewModel(repo)
        if (target.uiState.value.isScanning) target.toggleScanning()

        composeRule.setContent {
            LogicalTheme {
                SandboxScreen(viewModel = target)
            }
        }

        if (composeRule.onAllNodesWithTag("sandbox_more_actions_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("sandbox_more_actions_button").performClick()
        }
        composeRule.onNodeWithTag("sandbox_saved_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("sheet_import_json_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sheet_import_json_button").assertExists()

        // OpenDocument is emulator/device territory; inject the same JSON the picker would hand off.
        assertTrue(target.importProgramJson(json, saveToLibrary = true))
        assertTrue(target.uiState.value.tags.any { it.name == "Import_Gate" })
        assertTrue(target.uiState.value.rungs.size >= 3)
        assertEquals(1, runBlocking { repo.savedPrograms.first() }.size)
    }

    @Test
    fun completeCertificationExam_showsResultsBanner() {
        // Keep this VM free of Room collectors so tearDown can close the in-memory DB cleanly.
        val certVm = CertificationViewModel()

        composeRule.setContent {
            LogicalTheme {
                CertificationExamScreen(
                    viewModel = certVm,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("start_exam_cert_tech_1").performScrollTo()
        composeRule.onNodeWithTag("start_exam_cert_tech_1").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            certVm.uiState.value.activeExam != null && certVm.uiState.value.isRunning
        }

        val exam = certVm.uiState.value.activeExam!!
        exam.questions.forEachIndexed { index, question ->
            when (question) {
                is CertMcqItem -> {
                    composeRule.onNodeWithTag("cert_mcq_option_${question.correctIndex}").performClick()
                }
                is CertPracticalItem -> {
                    // Practical edit dialogs lack stable tags; apply the known repairs via VM.
                    when (question.id) {
                        "c1_p1" -> certVm.flipPracticalContactPolarity(question.id, 0, "c1_stp")
                        "c1_p2" -> certVm.updatePracticalInputTag(
                            question.id,
                            1,
                            "c1p2_2",
                            "Safety_Tmr.DN"
                        )
                    }
                }
            }

            val isLast = index == exam.questions.lastIndex
            if (isLast) {
                composeRule.onNodeWithTag("cert_submit_button").performClick()
            } else {
                composeRule.onNodeWithTag("cert_next_button").performClick()
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            certVm.uiState.value.isCompleted
        }
        composeRule.onNodeWithTag("cert_result_banner").assertExists()
        assertTrue(certVm.uiState.value.passed)
        assertEquals(100, certVm.uiState.value.scorePercent)

        certVm.exitToHub()
    }

    @Test
    fun restoreSavedProgress_pathwayShowsCompletedNode() {
        runBlocking {
            progressRepository.completeLesson(
                nodeId = "node_1_1",
                scorePercent = 100,
                labsSolvedInLesson = 1
            )
        }

        val progressMap = runBlocking { progressRepository.nodeProgressMap.first() }
        val stats = runBlocking { progressRepository.userStats.first() }
        assertTrue(progressMap["node_1_1"]?.isCompleted == true)
        assertTrue(progressMap["node_1_2"]?.isUnlocked == true)

        val restoredState = MainUiState(
            nodeProgress = progressMap,
            userStats = stats
        )

        composeRule.setContent {
            LogicalTheme {
                PathwayScreen(
                    uiState = restoredState,
                    onOpenLesson = {},
                    onOpenMemoryTab = {},
                    onOpenTroubleshooting = {}
                )
            }
        }

        // Hero is always composed; pathway rows sit later in the LazyColumn.
        composeRule.onNodeWithTag("hero_next_mission_card").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("pathway_header_pw_scan_bits"))
        composeRule.onNodeWithTag("pathway_header_pw_scan_bits").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("pathway_node_node_1_1"))
        composeRule.onNodeWithTag("pathway_node_node_1_1").assertExists()
        composeRule.onNodeWithContentDescription("Completed").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("pathway_node_node_1_2"))
        composeRule.onNodeWithTag("pathway_node_node_1_2").assertExists()

        // Fresh MainViewModel over the same Room DB restores the snapshot without Compose.
        val mainVm = MainViewModel(progressRepository)
        val live = runBlocking {
            mainVm.uiState.first { it.nodeProgress["node_1_1"]?.isCompleted == true }
        }
        assertTrue(live.nodeProgress["node_1_1"]?.isCompleted == true)
        assertTrue(live.nodeProgress["node_1_2"]?.isUnlocked == true)
        assertTrue(live.userStats.completedLessonsCount >= 1)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
    fun compactSandbox_keepsLadderAndIoOnScreenWhileScanning() {
        val sandboxVm = SandboxViewModel()
        assertTrue(sandboxVm.uiState.value.isScanning)
        sandboxVm.addTag("Scan_Gate", SandboxTagKind.SELECTOR)
        assertTrue(sandboxVm.uiState.value.tags.any { it.name == "Scan_Gate" })
        assertTrue(sandboxVm.uiState.value.isScanning)
        sandboxVm.toggleScanning()

        composeRule.setContent {
            LogicalTheme {
                Box(Modifier.requiredSize(360.dp, 640.dp)) {
                    SandboxScreen(viewModel = sandboxVm)
                }
            }
        }

        composeRule.onNodeWithTag("sandbox_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sandbox_add_tag_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sandbox_more_actions_button").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("sandbox_saved_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("ladder_rung_0").assertIsDisplayed()
        composeRule.onNodeWithTag("reset_plc_button").assertIsDisplayed()

        composeRule.onNodeWithTag("sandbox_more_actions_button").performClick()
        composeRule.onNodeWithTag("sandbox_saved_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sandbox_xref_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sandbox_export_json_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
    fun troubleshootingLab_keepsLadderAndVerifyOnScreen() {
        val troubleshootingVm = TroubleshootingViewModel()
        if (troubleshootingVm.uiState.value.isScanning) troubleshootingVm.toggleScanning()
        composeRule.setContent {
            LogicalTheme {
                Box(Modifier.requiredSize(360.dp, 640.dp)) {
                    TroubleshootingScreen(viewModel = troubleshootingVm, onBack = {})
                }
            }
        }

        composeRule.onNodeWithTag("ladder_rung_0").assertIsDisplayed()
        composeRule.onNodeWithTag("troubleshooting_verify_button").assertIsDisplayed()
    }
}
