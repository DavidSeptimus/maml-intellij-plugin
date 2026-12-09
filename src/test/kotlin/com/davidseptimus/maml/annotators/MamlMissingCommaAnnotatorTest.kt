package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity

class MamlMissingCommaAnnotatorTest : MamlCodeInsightTestCase() {

    // Array tests
    fun testArraySameLineWithoutComma() {
        myFixture.configureByText(
            "test.maml",
            "[1<error descr=\"Missing comma between items on same line\"> </error>2]"
        )
        myFixture.checkHighlighting()
    }

    fun testArraySameLineMultipleItemsWithoutCommas() {
        myFixture.configureByText(
            "test.maml",
            "[1<error descr=\"Missing comma between items on same line\"> </error>2<error descr=\"Missing comma between items on same line\"> </error>3]"
        )
        myFixture.checkHighlighting()
    }

    fun testArraySameLineWithCommaNoError() {
        myFixture.configureByText("test.maml", "[1, 2, 3]")
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors when commas present", commaErrors.isEmpty())
    }

    fun testArrayDifferentLinesWithoutCommaNoError() {
        myFixture.configureByText(
            "test.maml", """
            [
              1
              2
              3
            ]
        """.trimIndent()
        )
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors when items on different lines", commaErrors.isEmpty())
    }

    fun testArrayDifferentLinesWithCommaNoError() {
        myFixture.configureByText(
            "test.maml", """
            [
              1,
              2,
              3
            ]
        """.trimIndent()
        )
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors", commaErrors.isEmpty())
    }

    // Object tests
    fun testObjectSameLineWithoutComma() {
        myFixture.configureByText(
            "test.maml",
            "{a: 1<error descr=\"Missing comma between items on same line\"> </error>b: 2}"
        )
        myFixture.checkHighlighting()
    }

    fun testObjectSameLineMultipleItemsWithoutCommas() {
        myFixture.configureByText(
            "test.maml",
            "{a: 1<error descr=\"Missing comma between items on same line\"> </error>b: 2<error descr=\"Missing comma between items on same line\"> </error>c: 3}"
        )
        myFixture.checkHighlighting()
    }

    fun testObjectSameLineWithCommaNoError() {
        myFixture.configureByText("test.maml", "{a: 1, b: 2, c: 3}")
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors when commas present", commaErrors.isEmpty())
    }

    fun testObjectDifferentLinesWithoutCommaNoError() {
        myFixture.configureByText(
            "test.maml", """
            {
              a: 1
              b: 2
              c: 3
            }
        """.trimIndent()
        )
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors when items on different lines", commaErrors.isEmpty())
    }

    fun testObjectDifferentLinesWithCommaNoError() {
        myFixture.configureByText(
            "test.maml", """
            {
              a: 1,
              b: 2,
              c: 3
            }
        """.trimIndent()
        )
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val commaErrors = highlights.filter { it.description == message("annotator.missing.comma") }
        assertTrue("Should not have missing comma errors", commaErrors.isEmpty())
    }

    // Nested structures
    fun testNestedArraysWithMissingCommas() {
        myFixture.configureByText(
            "test.maml",
            "[[1<error descr=\"Missing comma between items on same line\"> </error>2]<error descr=\"Missing comma between items on same line\"> </error>[3<error descr=\"Missing comma between items on same line\"> </error>4]]"
        )
        myFixture.checkHighlighting()
    }

    fun testNestedObjectsWithMissingCommas() {
        myFixture.configureByText(
            "test.maml",
            "{outer: {a: 1<error descr=\"Missing comma between items on same line\"> </error>b: 2}}"
        )
        myFixture.checkHighlighting()
    }

    // Quick fix tests
    @KnownBroken("INT-5", note = "the fix holds PSI in a field and has no preview")
    fun testInsertCommaQuickFix() {
        myFixture.configureByText("test.maml", "[1<caret> 2]")
        launchWithoutPreview("INT-5", "annotator.missing.comma.quickfix.insert")
        myFixture.checkResult("[1, 2]")
    }

    @KnownBroken("INT-5", note = "the fix holds PSI in a field and has no preview")
    fun testBreakItemsOntoLinesQuickFix() {
        myFixture.configureByText("test.maml", "[1<caret> 2 3]")
        launchWithoutPreview("INT-5", "annotator.missing.comma.quickfix.break.lines")
        myFixture.checkResult(
            """
            [1
            2
            3
            ]
        """.trimIndent()
        )
    }

    @KnownBroken("INT-5", note = "the fix holds PSI in a field and has no preview")
    fun testBreakObjectItemsOntoLinesQuickFix() {
        myFixture.configureByText("test.maml", "{a: 1<caret> b: 2}")
        launchWithoutPreview("INT-5", "annotator.missing.comma.quickfix.break.lines")
        myFixture.checkResult(
            """
            {a: 1
            b: 2}
        """.trimIndent()
        )
    }
}