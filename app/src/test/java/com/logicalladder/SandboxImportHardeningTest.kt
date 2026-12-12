package com.logicalladder

import com.logicalladder.plc.SandboxDecodeFailure
import com.logicalladder.plc.SandboxDecodeResult
import com.logicalladder.plc.SandboxSerializer
import com.logicalladder.plc.XicNode
import com.logicalladder.ui.viewmodel.SandboxTagKind
import com.logicalladder.ui.viewmodel.SandboxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Issue #14: bad/damaged program data must not crash; parser returns controlled results
 * and the sandbox surfaces a useful import error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SandboxImportHardeningTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty payloads return EMPTY without throwing`() {
        listOf("", "   ", "\n\t").forEach { payload ->
            val result = SandboxSerializer.evaluateImport(payload)
            assertTrue(result is SandboxDecodeResult.Failure)
            assertEquals(
                SandboxDecodeFailure.EMPTY,
                (result as SandboxDecodeResult.Failure).reason
            )
            assertEquals(null, SandboxSerializer.decode(payload))
        }
    }

    @Test
    fun `truncated JSON returns TRUNCATED`() {
        val truncated = listOf(
            """{"programTitle":"Cut","tags":[""",
            """{"programTitle":"Cut","tags":[{"name":"Start_PB","kind":"INPUT_NO"}""",
            """{"version":3,"programTitle":"Half","tags":[{"name":"A","kind":"INPUT_NO"}],"rungs":[{"index":0,"comment":"x","inputs":[{"type":"XIC","id":"i1","tag":"A"}"""
        )
        truncated.forEach { payload ->
            val result = SandboxSerializer.tryDecode(payload)
            assertTrue("Expected failure for: $payload", result is SandboxDecodeResult.Failure)
            assertEquals(
                SandboxDecodeFailure.TRUNCATED,
                (result as SandboxDecodeResult.Failure).reason
            )
            assertEquals("Import failed: truncated JSON", result.reason.userMessage)
        }
    }

    @Test
    fun `damaged JSON returns DAMAGED or INVALID_STRUCTURE`() {
        val damaged = listOf(
            "{not-json",
            """{"programTitle": "broken", "tags": [,}""",
            "null",
            "42",
            "[1,2,3]"
        )
        damaged.forEach { payload ->
            val result = SandboxSerializer.tryDecode(payload)
            assertTrue("Expected failure for: $payload", result is SandboxDecodeResult.Failure)
            val reason = (result as SandboxDecodeResult.Failure).reason
            assertTrue(
                "Expected DAMAGED or INVALID_STRUCTURE for: $payload, got $reason",
                reason == SandboxDecodeFailure.DAMAGED ||
                    reason == SandboxDecodeFailure.INVALID_STRUCTURE
            )
            assertTrue(reason.userMessage.startsWith("Import failed:"))
        }
    }

    @Test
    fun `invalid structure and instruction-less payloads are rejected`() {
        val notCircuit = """{"hello":"world","count":3}"""
        val notCircuitResult = SandboxSerializer.evaluateImport(notCircuit)
        assertEquals(
            SandboxDecodeFailure.INVALID_STRUCTURE,
            (notCircuitResult as SandboxDecodeResult.Failure).reason
        )

        val tagsOnly = """{"programTitle":"Tags only","tags":[{"name":"Start_PB","kind":"INPUT_NO"}]}"""
        assertEquals(
            SandboxDecodeFailure.NO_CIRCUIT,
            (SandboxSerializer.evaluateImport(tagsOnly) as SandboxDecodeResult.Failure).reason
        )

        val emptyArrays = """{"version":3,"programTitle":"Empty","tags":[],"rungs":[],"analogValues":{},"inputStates":{}}"""
        assertEquals(
            SandboxDecodeFailure.NO_CIRCUIT,
            (SandboxSerializer.evaluateImport(emptyArrays) as SandboxDecodeResult.Failure).reason
        )

        val unknownNodes = """
            {
              "programTitle":"Unknown nodes",
              "tags":[{"name":"Start_PB","kind":"INPUT_NO"}],
              "rungs":[{
                "index":0,
                "comment":"x",
                "inputs":[{"type":"NOT_A_REAL_NODE","id":"z"}],
                "outputs":[]
              }],
              "analogValues":{},
              "inputStates":{}
            }
        """.trimIndent()
        assertEquals(
            SandboxDecodeFailure.NO_CIRCUIT,
            (SandboxSerializer.evaluateImport(unknownNodes) as SandboxDecodeResult.Failure).reason
        )
    }

    @Test
    fun `viewModel surfaces classified import errors and keeps workspace intact`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        vm.addTag("Keep_Me", SandboxTagKind.SELECTOR)
        vm.setAnalogValue("AO_Pot_1", 44)
        val title = vm.uiState.value.programTitle
        val rungCount = vm.uiState.value.rungs.size

        val cases = listOf(
            "" to "empty file",
            """{"programTitle":"Cut","tags":[""" to "truncated JSON",
            "{not-json" to "damaged JSON",
            """{"hello":"world"}""" to "not a PLC circuit",
            """{"programTitle":"Empty","tags":[],"rungs":[]}""" to "no usable tags or rungs"
        )

        cases.forEach { (payload, expectedFragment) ->
            assertFalse(vm.importProgramJson(payload, saveToLibrary = true))
            val message = vm.uiState.value.statusMessage.orEmpty()
            assertTrue(
                "Expected '$expectedFragment' in '$message' for payload: $payload",
                message.contains(expectedFragment, ignoreCase = true)
            )
            assertEquals(title, vm.uiState.value.programTitle)
            assertEquals(rungCount, vm.uiState.value.rungs.size)
            assertEquals(44, vm.uiState.value.analogValues["AO_Pot_1"])
            assertTrue(vm.uiState.value.tags.any { it.name == "Keep_Me" })
            assertTrue(vm.uiState.value.savedPrograms.isEmpty())
        }
    }

    @Test
    fun `valid circuit still imports through controlled result path`() = runTest {
        val repo = FakeSandboxProgramRepository()
        val vm = SandboxViewModel(repo)
        if (vm.uiState.value.isScanning) vm.toggleScanning()

        val valid = """
            {
              "version": 1,
              "programTitle": "Safe Import",
              "tags": [
                {"name": "Start_PB", "kind": "INPUT_NO"},
                {"name": "LED_G1", "kind": "LED_GREEN"}
              ],
              "rungs": [{
                "index": 0,
                "comment": "kept",
                "inputs": [{"type": "XIC", "id": "i1", "tag": "Start_PB"}],
                "outputs": [{"type": "OTE", "id": "o1", "tag": "LED_G1"}]
              }],
              "analogValues": {"AO_Pot_1": 12},
              "inputStates": {"Start_PB": true}
            }
        """.trimIndent()

        val parsed = SandboxSerializer.evaluateImport(valid)
        assertTrue(parsed is SandboxDecodeResult.Success)
        assertTrue(vm.importProgramJson(valid, saveToLibrary = false))
        assertEquals("Safe Import", vm.uiState.value.programTitle)
        assertTrue(vm.uiState.value.rungs[0].inputs.any { it is XicNode })
        assertTrue(vm.uiState.value.statusMessage.orEmpty().contains("Imported"))
    }

    @Test
    fun `oversized JSON returns TOO_LARGE`() {
        val payload = "x".repeat(SandboxSerializer.MAX_IMPORT_CHARS + 1)
        val result = SandboxSerializer.tryDecode(payload)
        assertTrue(result is SandboxDecodeResult.Failure)
        assertEquals(
            SandboxDecodeFailure.TOO_LARGE,
            (result as SandboxDecodeResult.Failure).reason
        )
    }

    @Test
    fun `deeply nested JSON returns TOO_LARGE`() {
        val payload = buildString {
            append('{')
            repeat(40) { append("\"a\":{") }
            append("\"a\":1")
            repeat(41) { append('}') }
        }
        val result = SandboxSerializer.tryDecode(payload)
        assertTrue(result is SandboxDecodeResult.Failure)
        assertEquals(
            SandboxDecodeFailure.TOO_LARGE,
            (result as SandboxDecodeResult.Failure).reason
        )
    }
}
