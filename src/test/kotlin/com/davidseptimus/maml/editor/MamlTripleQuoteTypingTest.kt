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

    fun testTypingTripleQuoteBeforeMoreMembersClosesRawString() {
        myFixture.configureByText("test.maml", "{\n  key: <caret>\n  next: 1\n}")
        myFixture.type("\"\"\"")
        myFixture.checkResult("{\n  key: \"\"\"<caret>\"\"\"\n  next: 1\n}")
    }

    fun testTypingTripleQuoteBeforeRawStringOnSameLineClosesRawString() {
        myFixture.configureByText("test.maml", "{ a: <caret>, b: \"\"\"x\"\"\" }")
        myFixture.type("\"\"\"")
        myFixture.checkResult("{ a: \"\"\"<caret>\"\"\", b: \"\"\"x\"\"\" }")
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
