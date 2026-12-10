package com.davidseptimus.maml.formatter

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Hard wrap (wrap on typing) must not break a line inside a string token, closed or not.
 */
class MamlLineWrapPositionStrategyTest : BasePlatformTestCase() {

    private fun wrapPosition(text: String, maxPreferredOffset: Int): Int {
        myFixture.configureByText("test.maml", text)
        val document = myFixture.editor.document
        return MamlLineWrapPositionStrategy().calculateWrapPosition(
            document, project, 0, document.textLength, maxPreferredOffset, false, false,
        )
    }

    /** Asserts that hard wrap, asked to break at "text", breaks nowhere or only after the string token. */
    private fun assertNoWrapInside(text: String, tokenStart: Int, tokenEnd: Int) {
        val position = wrapPosition(text, text.indexOf("text"))
        assertTrue("wrap at $position is inside the string token $tokenStart..$tokenEnd", position == -1 || position >= tokenEnd)
    }

    fun testNoWrapInsideRawString() {
        val text = "{ key: \"\"\"some long text here\"\"\" }"
        assertNoWrapInside(text, text.indexOf('"'), text.lastIndexOf('"') + 1)
    }

    fun testNoWrapInsideUnterminatedRawString() {
        val text = "{ key: \"\"\"some long text here"
        assertNoWrapInside(text, text.indexOf('"'), text.length)
    }

    fun testNoWrapInsideUnterminatedString() {
        val text = "{ key: \"some long text here"
        assertNoWrapInside(text, text.indexOf('"'), text.length)
    }
}
