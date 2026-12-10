package com.davidseptimus.maml.editor

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.openapi.actionSystem.IdeActions

/**
 * Commenter, brace matcher, quote handler and Enter handler, exercised through editor actions.
 */
class MamlTypingTest : MamlCodeInsightTestCase() {

    fun testLineCommentAddsPrefix() {
        configure("{\n  a: 1<caret>\n}")
        myFixture.performEditorAction(IdeActions.ACTION_COMMENT_LINE)
        myFixture.checkResult("{\n#   a: 1\n}")
    }

    fun testLineCommentRemovesPrefix() {
        configure("{\n#   a: 1<caret>\n}")
        myFixture.performEditorAction(IdeActions.ACTION_COMMENT_LINE)
        myFixture.checkResult("{\n  a: 1\n}")
    }

    fun testTypingOpeningBraceInsertsPair() {
        configure("{ a: <caret> }")
        myFixture.type("{")
        myFixture.checkResult("{ a: {<caret>} }")
    }

    fun testTypingOpeningBracketInsertsPair() {
        configure("{ a: <caret> }")
        myFixture.type("[")
        myFixture.checkResult("{ a: [<caret>] }")
    }

    fun testTypingQuoteInsertsPair() {
        configure("{ a: <caret> }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"<caret>\" }")
    }

    fun testTypingClosingQuoteSkipsOver() {
        configure("{ a: \"x<caret>\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"x\"<caret> }")
    }

    // The highlighter splits a string at its escapes (HL-1); the closing quote is still the string's.
    fun testTypingClosingQuoteAfterAnEscapeSkipsOver() {
        configure("{ a: \"x\\n<caret>\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"x\\n\"<caret> }")
    }

    fun testTypingQuoteInsideAStringWithEscapesInsertsOne() {
        configure("{ a: \"\\u{41}<caret>\\n\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"\\u{41}\"<caret>\\n\" }")
    }

    // The string's opening quote is not a closing quote to skip over, though an escape follows it.
    fun testTypingQuoteBeforeAStringThatStartsWithAnEscapeDoesNotSkipItsQuote() {
        configure("{ a: <caret>\"\\nb\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"<caret>\"\"\\nb\" }")
    }

    // A string with an escape later on the line is closed, so typing a quote does not add a second one.
    fun testTypingQuoteBeforeALineWithAnEscapedStringInsertsOne() {
        configure("{ a: <caret>/tmp\", b: \"x\\ny\" }")
        myFixture.type("\"")
        myFixture.checkResult("{ a: \"<caret>/tmp\", b: \"x\\ny\" }")
    }

    fun testEnterBetweenBraces() {
        configure("{<caret>}")
        myFixture.type("\n")
        myFixture.checkResult("{\n  <caret>\n}")
    }

    fun testEnterBetweenBrackets() {
        configure("{\n  a: [<caret>]\n}")
        myFixture.type("\n")
        myFixture.checkResult("{\n  a: [\n    <caret>\n  ]\n}")
    }

    fun testMatchBraceJumpsToPartner() {
        configure("{ a: <caret>[1, 2] }")
        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_MATCH_BRACE)
        myFixture.checkResult("{ a: [1, 2]<caret> }")
    }
}
