package com.davidseptimus.maml.formatter

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Hard wrap (wrap on typing) must not break a line inside a string token, closed or not.
 */
class MamlLineWrapPositionStrategyTest : BasePlatformTestCase() {

    /** Hard wrap asked to break at "text", over the line that holds it, as the editor calls it. */
    private fun wrapPosition(text: String): Int {
        myFixture.configureByText("test.maml", text)
        val document = myFixture.editor.document
        val maxPreferredOffset = text.indexOf("text")
        val line = document.getLineNumber(maxPreferredOffset)
        return MamlLineWrapPositionStrategy().calculateWrapPosition(
            document, project, document.getLineStartOffset(line), document.getLineEndOffset(line),
            maxPreferredOffset, false, false,
        )
    }

    /** The wrap position must be -1 or outside the string token that starts at the first quote. */
    private fun assertNoWrapInside(text: String, tokenEnd: Int) {
        val tokenStart = text.indexOf('"')
        val position = wrapPosition(text)
        assertTrue(
            "wrap at $position is inside the string token $tokenStart..$tokenEnd",
            position == -1 || position <= tokenStart || position >= tokenEnd,
        )
    }

    fun testNoWrapInsideRawString() {
        val text = "{ key: \"\"\"some long text here\"\"\" }"
        assertNoWrapInside(text, text.lastIndexOf('"') + 1)
    }

    fun testNoWrapInsideMultiLineRawString() {
        val text = "{\n  key: \"\"\"\nsome long text here\nmore\n\"\"\"\n}"
        assertNoWrapInside(text, text.lastIndexOf('"') + 1)
    }

    fun testNoWrapInsideUnterminatedRawString() {
        val text = "{ key: \"\"\"some long text here"
        assertNoWrapInside(text, text.length)
    }

    fun testNoWrapInsideMultiLineUnterminatedRawString() {
        val text = "{\n  key: \"\"\"\nsome long text here\nmore: 1\n}"
        assertNoWrapInside(text, text.length)
    }

    fun testNoWrapInsideUnterminatedString() {
        val text = "{ key: \"some long text here"
        assertNoWrapInside(text, text.length)
    }
}
