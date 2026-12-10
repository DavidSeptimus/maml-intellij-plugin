package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle

/**
 * Commas that a line break makes unnecessary, and trailing commas. The inspection and the formatter's
 * "Remove commas" option share one rule (MamlSpacingUtil.isUnnecessaryComma).
 */
class MamlUnnecessaryCommaInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlUnnecessaryCommaInspection())
    }

    /** Configures [marked], where `^,` is a comma that must be reported, and checks the reported offsets. */
    private fun assertReported(marked: String) {
        val expected = mutableListOf<Int>()
        val text = StringBuilder()
        var i = 0
        while (i < marked.length) {
            if (marked.startsWith("^,", i)) {
                expected += text.length
                i++
            } else {
                text.append(marked[i])
                i++
            }
        }
        configure(text.toString())
        val reported = myFixture.doHighlighting().filter { it.inspectionToolId == "MamlUnnecessaryComma" }
        assertEquals(expected, reported.map { it.startOffset })
        assertTrue(reported.all { it.text == "," })
    }

    fun testCommasFollowedByALineBreakAreReported() {
        assertReported("{\n  a: 1^,\n  b: 2, c: 3^,\n  d: [1, 2^,]^,\n  e: 4\n}")
    }

    fun testCommaBeforeACommentAndLineBreakIsReported() {
        assertReported("{\n  a: 1^, # note\n  b: 2\n}")
    }

    fun testCommaAtTheStartOfALineIsReported() {
        assertReported("[\n  1\n  ^, 2\n]")
    }

    fun testCommasBetweenEntriesOnOneLineAreNotReported() {
        assertReported("{ a: 1, b: [1, 2, 3], c: { d: 4, e: 5 } }")
    }

    fun testTrailingCommasAreReported() {
        assertReported("{ a: [1^,], b: {c: 1^,}^, }")
    }

    fun testTrailingCommasAreNotReportedWhenTheCodeStyleKeepsThem() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEEP_TRAILING_COMMA = true
        assertReported("{\n  a: [1,]^,\n  b: 2^,\n  c: 3,\n}")
    }

    // In an array still being typed, the next item may follow the comma.
    fun testCommaAtTheEndOfAnUnclosedArrayIsNotReported() {
        assertReported("{\n  list: [1, 2,\n}")
    }

    // Commas next to a syntax error are left to the parser's error.
    fun testCommasNextToErrorsAreNotReported() {
        assertReported("{\n  a: [1,,\n  2]\n  b:,\n  c: 3\n}")
    }

    // A stray bracket is not the container's own, so the comma before it is not a trailing comma.
    fun testCommaBeforeAStrayBracketIsNotReported() {
        assertReported("{ a: 1, ] }")
        assertReported("[1, }, 2]")
    }

    fun testMessageAndHighlighting() {
        configure("[1,\n2]")
        val problem = myFixture.doHighlighting().single { it.inspectionToolId == "MamlUnnecessaryComma" }
        assertEquals(message("inspection.unnecessary.comma.message"), problem.description)
    }

    fun testQuickFixRemovesTheComma() {
        configure("{\n  a: 1<caret>, # note\n  b: 2\n}")
        launch("inspection.unnecessary.comma.quickfix")
        myFixture.checkResult("{\n  a: 1 # note\n  b: 2\n}")
    }

    fun testQuickFixRemovesACommaOnItsOwnLine() {
        configure("{\n  a: 1\n  <caret>,\n  b: 2\n}")
        launch("inspection.unnecessary.comma.quickfix")
        myFixture.checkResult("{\n  a: 1\n  b: 2\n}")
    }

    fun testQuickFixRemovesATrailingComma() {
        configure("[1, 2<caret>, ]")
        launch("inspection.unnecessary.comma.quickfix")
        myFixture.checkResult("[1, 2 ]")
    }
}
