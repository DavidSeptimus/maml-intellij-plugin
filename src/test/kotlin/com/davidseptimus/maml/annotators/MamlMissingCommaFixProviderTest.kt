package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity

/**
 * The parser requires a comma or a line break between entries (`<<newlineOrComma>>`), and
 * [MamlMissingCommaFixProvider] attaches the two fixes to that error.
 */
class MamlMissingCommaFixProviderTest : MamlCodeInsightTestCase() {

    private fun errors(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        return myFixture.doHighlighting(HighlightSeverity.ERROR).map { it.description }
    }

    fun testArraySameLineWithoutComma() {
        assertEquals(listOf("',' or ']' expected, got '2'"), errors("[1 2]"))
    }

    fun testArraySameLineMultipleItemsWithoutCommas() {
        assertEquals(listOf("',' or ']' expected, got '2'", "',' or ']' expected, got '3'"), errors("[1 2 3]"))
    }

    fun testObjectSameLineWithoutComma() {
        assertEquals(listOf("',' or '}' expected, got 'b'"), errors("{a: 1 b: 2}"))
    }

    fun testObjectSameLineNumberKeyWithoutComma() {
        assertEquals(listOf("',' or '}' expected, got '200'"), errors("{ a: 1 200: 2 }"))
    }

    fun testObjectSameLineMultipleItemsWithoutCommas() {
        assertEquals(listOf("',' or '}' expected, got 'b'", "',' or '}' expected, got 'c'"), errors("{a: 1 b: 2 c: 3}"))
    }

    fun testNestedContainersWithMissingCommas() {
        assertEquals(
            listOf(
                "',' or ']' expected, got '2'",
                "',' or ']' expected, got '['",
                "',' or ']' expected, got '4'",
            ),
            errors("[[1 2] [3 4]]")
        )
        assertEquals(listOf("',' or '}' expected, got 'b'"), errors("{outer: {a: 1 b: 2}}"))
    }

    fun testCommasOrLineBreaksNeedNoFix() {
        assertEmpty(errors("[1, 2, 3]"))
        assertEmpty(errors("{a: 1, b: 2, c: 3}"))
        assertEmpty(errors("[\n  1\n  2\n  3\n]"))
        assertEmpty(errors("{\n  a: 1\n  b: 2 # comment\n  c: 3\n}"))
        assertEmpty(errors("{\n  a: 1,\n  b: 2,\n  c: 3\n}"))
    }

    fun testNoFixForAStrayCharacter() {
        myFixture.configureByText("test.maml", "{a: 1<caret>; b: 2}")
        assertFalse(isOffered("annotator.missing.comma.quickfix.insert"))
    }

    fun testInsertCommaQuickFix() {
        myFixture.configureByText("test.maml", "[1<caret> 2]")
        launch("annotator.missing.comma.quickfix.insert")
        myFixture.checkResult("[1, 2]")
    }

    fun testInsertCommaQuickFixInObject() {
        myFixture.configureByText("test.maml", "{a: 1<caret> b: 2}")
        launch("annotator.missing.comma.quickfix.insert")
        myFixture.checkResult("{a: 1, b: 2}")
    }

    fun testInsertCommaQuickFixAnywhereInTheGap() {
        myFixture.configureByText("test.maml", "{a: 1  <caret> b: 2}")
        launch("annotator.missing.comma.quickfix.insert")
        myFixture.checkResult("{a: 1,   b: 2}")
    }

    fun testBreakItemsOntoLinesQuickFix() {
        myFixture.configureByText("test.maml", "[1<caret> 2 3]")
        launch("annotator.missing.comma.quickfix.break.lines")
        myFixture.checkResult("[\n  1\n  2\n  3\n]")
    }

    fun testBreakObjectItemsOntoLinesQuickFix() {
        myFixture.configureByText("test.maml", "{a: 1<caret> b: 2}")
        launch("annotator.missing.comma.quickfix.break.lines")
        myFixture.checkResult("{\n  a: 1\n  b: 2\n}")
    }

    fun testBreakItemsKeepsCommasAndNestedContainers() {
        myFixture.configureByText("test.maml", "[[1, 2], 3<caret> 4]")
        launch("annotator.missing.comma.quickfix.break.lines")
        myFixture.checkResult("[\n  [1, 2],\n  3\n  4\n]")
    }
}
