package com.davidseptimus.maml.editor

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Typing `"""` closes the raw string (EDT-2), and single quotes keep pairing as before.
 */
class MamlTripleQuoteTypingTest : BasePlatformTestCase() {

    fun testTypingTripleQuoteClosesRawString() {
        myFixture.configureByText("test.maml", "{ key: <caret> }")
        myFixture.type("\"\"\"")
        myFixture.checkResult("{ key: \"\"\"<caret>\"\"\" }")
    }

    fun testTypingQuoteClosesString() {
        myFixture.configureByText("test.maml", "{ key: <caret> }")
        myFixture.type("\"")
        myFixture.checkResult("{ key: \"<caret>\" }")
    }

    fun testTypingClosingQuoteStepsOverIt() {
        myFixture.configureByText("test.maml", "{ key: \"abc<caret>\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ key: \"abc\"<caret> }")
    }
}
