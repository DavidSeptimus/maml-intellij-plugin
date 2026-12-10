package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

/**
 * Unquoted keys must be spec identifiers. The grammar accepts any NUMBER as a key (PAR-2), so the
 * inspection reports numbers with `.` or `+` (Q10).
 */
class MamlInvalidKeyInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlInvalidKeyInspection())
    }

    private fun reportedKeys(): List<String> =
        myFixture.doHighlighting().filter { it.inspectionToolId == "MamlInvalidKey" }.map { it.text }

    fun testIdentifierKeysAreNotReported() {
        configure("{ plain: 1, with-dash: 2, under_score: 3, 0lead: 4, 200: 5, -5: 6, 1e3: 7, true: 8, null: 9, \"1.5\": 10 }")
        assertEmpty(reportedKeys())
    }

    fun testNumberKeysThatAreNotIdentifiersAreReported() {
        configure("{ 1.5: 1, 1e+5: 2, -2.5: 3, ok: 4 }")
        assertEquals(listOf("1.5", "1e+5", "-2.5"), reportedKeys())
    }

    // Recovery skips the tail of a broken value, so its numbers never become keys.
    fun testPieceOfBrokenValueIsNotReported() {
        configure("{ v: 1.2.3.4, host: 10.0.0.1:8080, t: 12:30:45 }")
        assertEmpty(reportedKeys())
    }

    // Without a colon a number is a stray value with a parser error, not a key to quote (PAR-5).
    fun testNumberWithoutColonIsNotReported() {
        configure("{ 1.5 }")
        assertEmpty(reportedKeys())
    }

    fun testMessage() {
        configure("{ 1.5: 1 }")
        val problem = myFixture.doHighlighting().single { it.inspectionToolId == "MamlInvalidKey" }
        assertEquals(message("inspection.invalid.key.not.identifier", "1.5"), problem.description)
        assertTrue(problem.description.startsWith("Key '1.5' must be quoted"))
    }

    fun testQuickFixQuotesTheKey() {
        configure("{ <caret>1e+5: 1 }")
        launch("inspection.invalid.key.quickfix")
        myFixture.checkResult("{ \"1e+5\": 1 }")
    }
}
