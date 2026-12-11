package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Test suite for MamlStringEscapeAnnotator validating escape sequences
 * including traditional escapes and unicode scalar values.
 */
class MamlStringEscapeAnnotatorTest : BasePlatformTestCase() {

    override fun getTestDataPath(): String = "src/test/testData"

    // ========== Valid Regular Escape Sequences ==========

    fun testValidBackslashEscape() {
        myFixture.configureByText("test.maml", """{ key: "backslash: \\\\"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidQuoteEscape() {
        myFixture.configureByText("test.maml", """{ key: "quote: \""}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidNewlineEscape() {
        myFixture.configureByText("test.maml", """{ key: "newline: \n"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidCarriageReturnEscape() {
        myFixture.configureByText("test.maml", """{ key: "cr: \r"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidTabEscape() {
        myFixture.configureByText("test.maml", """{ key: "tab: \t"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultipleValidEscapes() {
        myFixture.configureByText("test.maml", """{ key: "line1\nline2\ttabbed\"quoted\\\\"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    // ========== Invalid Regular Escape Sequences ==========

    fun testInvalidEscapeA() {
        myFixture.configureByText("test.maml", """{ key: "<error descr="Invalid escape sequence: '\a'">\a</error>" }""")
        myFixture.checkHighlighting()
    }

    fun testInvalidEscapeX() {
        myFixture.configureByText(
            "test.maml",
            """{ key: "test<error descr="Invalid escape sequence: '\x'">\x</error>test" }"""
        )
        myFixture.checkHighlighting()
    }

    fun testInvalidEscapeB() {
        myFixture.configureByText("test.maml", """{ key: "<error descr="Invalid escape sequence: '\b'">\b</error>" }""")
        myFixture.checkHighlighting()
    }

    fun testInvalidEscapeF() {
        myFixture.configureByText("test.maml", """{ key: "<error descr="Invalid escape sequence: '\f'">\f</error>" }""")
        myFixture.checkHighlighting()
    }

    fun testInvalidEscapeV() {
        myFixture.configureByText("test.maml", """{ key: "<error descr="Invalid escape sequence: '\v'">\v</error>" }""")
        myFixture.checkHighlighting()
    }

    // ========== Valid Unicode Scalar Escapes ==========

    fun testValidUnicodeSingleDigit() {
        myFixture.configureByText("test.maml", """{ key: "\u{0}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidUnicodeTwoDigits() {
        myFixture.configureByText("test.maml", """{ key: "\u{41}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidUnicodeFourDigits() {
        myFixture.configureByText("test.maml", """{ key: "\u{1F600}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidUnicodeSixDigits() {
        myFixture.configureByText("test.maml", """{ key: "\u{10FFFF}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testInvalidUnicodeLowercase() {
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{1f4a9}' (hex digits must be uppercase)">\u{1f4a9}</error>"}"""
        myFixture.configureByText("test.maml", text)
        myFixture.checkHighlighting()
    }

    fun testValidUnicodeUppercase() {
        myFixture.configureByText("test.maml", """{ key: "\u{1F4A9}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testInvalidUnicodeMixedCase() {
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{1F4a9}' (hex digits must be uppercase)">\u{1F4a9}</error>"}"""
        myFixture.configureByText("test.maml", text)
        myFixture.checkHighlighting()
    }

    fun testUppercaseHexQuickFix() {
        myFixture.configureByText("test.maml", """{ "\u{1f4a9}": "a\u{26<caret>3a}\u{1f600}" }""")
        myFixture.launchAction(myFixture.findSingleIntention(FIX))
        myFixture.checkResult("""{ "\u{1f4a9}": "a\u{263A}\u{1f600}" }""")
    }

    // In a string with no closing quote too; the string stays unclosed.
    fun testUppercaseHexQuickFixInUnclosedString() {
        myFixture.configureByText("test.maml", "{ a: \"x\\u{e<caret>9}\n}")
        myFixture.launchAction(myFixture.findSingleIntention(FIX))
        myFixture.checkResult("{ a: \"x\\u{E9}\n}")
        assertEquals(com.davidseptimus.maml.lang.psi.MamlTypes.UNTERMINATED_STRING, myFixture.file.findElementAt(5)!!.node.elementType)
    }

    fun testUppercaseHexQuickFixInKey() {
        myFixture.configureByText("test.maml", """{ "\u{1f<caret>4a9}": 1 }""")
        myFixture.launchAction(myFixture.findSingleIntention(FIX))
        myFixture.checkResult("""{ "\u{1F4A9}": 1 }""")
    }

    // Uppercase, it is still a surrogate, so that is the error to fix first.
    fun testLowercaseSurrogateIsReportedAsASurrogate() {
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{d800}' (surrogate code point)">\u{d<caret>800}</error>" }"""
        myFixture.configureByText("test.maml", text)
        myFixture.checkHighlighting()
        assertEmpty(myFixture.filterAvailableIntentions(FIX))
    }

    fun testNoUppercaseHexQuickFixForOtherInvalidHex() {
        myFixture.configureByText("test.maml", """{ key: "\u{1<caret>g}" }""")
        assertEmpty(myFixture.filterAvailableIntentions(FIX))
    }

    fun testValidUnicodeNull() {
        myFixture.configureByText("test.maml", """{ key: "\u{0000}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultipleValidUnicodeEscapes() {
        myFixture.configureByText("test.maml", """{ key: "\u{48}\u{65}\u{6C}\u{6C}\u{6F}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMixedValidEscapes() {
        myFixture.configureByText("test.maml", """{ key: "Hello\nWorld\u{2764}\tTab"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    // ========== Invalid Unicode Scalar Escapes - Format Errors ==========

    fun testInvalidUnicodeEmpty() {
        myFixture.configureByText(
            "test.maml",
            """{ key: "<error descr="Invalid escape sequence: '\u{}' (empty)">\u{}</error>" }"""
        )
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeMissingOpenBrace() {
        myFixture.configureByText(
            "test.maml",
            """{ key: "<error descr="Invalid escape sequence: '\u' (missing '{')">\u</error>123}"}"""
        )
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeAtEndOfString() {
        // \u at the end of string with no following characters
        myFixture.configureByText(
            "test.maml",
            """{ key: "test<error descr="Invalid escape sequence: '\u' (missing '{')">\u</error>" }"""
        )
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeWithOnlyOneCharAfter() {
        // \u followed by only one character (no room for {)
        myFixture.configureByText(
            "test.maml",
            """{ key: "test<error descr="Invalid escape sequence: '\u' (missing '{')">\u</error>a" }"""
        )
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeMissingCloseBraceUnterminatedString() {
        // The string has no closing quote; its escapes are still checked
        val text =
            """{ key: <error descr="Unterminated string literal">"'<error descr="Invalid escape sequence: '\u{123'' (missing '}')">\u{123'</error></error><EOLError descr="'}' expected"></EOLError>"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeMissingCloseBraceInValidString() {
        // String is properly closed, but unicode escape is missing the closing brace
        // The annotator stops at the closing quote (doesn't include it in the error)
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{123' (missing '}')">\u{123</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeTooManyDigits() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{1234567}' (too many digits)">\u{1234567}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeNonHexCharacters() {
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{GHIJ}' (invalid hex)">\u{GHIJ}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    // An apostrophe is an ordinary character, so the escape runs to its closing brace and has an invalid digit.
    fun testInvalidUnicodeWithAnApostrophe() {
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{41'}' (invalid hex)">\u{41'}</error>" }"""
        myFixture.configureByText("test.maml", text)
        myFixture.checkHighlighting()
    }

    // ========== Control characters ==========

    // A DEL inside a string is one error over the character; the string keeps its closing quote.
    fun testDelInAString() {
        myFixture.configureByText(
            "test.maml",
            "{ key: \"x<error descr=\"$CONTROL_U007F\">\u007F</error>y\", other: 1 }",
        )
        myFixture.checkHighlighting()
    }

    // A backslash before a form feed or vertical tab is one invalid escape, and the string keeps its closing quote.
    fun testBackslashBeforeAFormFeedIsAnInvalidEscape() {
        for ((c, code) in listOf('\u000C' to "U+000C", '\u000B' to "U+000B")) {
            val message = MamlBundle.message("annotator.invalid.escape.control", code)
            myFixture.configureByText("test.maml", "{ a: \"x<error descr=\"$message\">\\$c</error>y\", b: 1 }")
            myFixture.checkHighlighting()
        }
    }

    // A control character after a backslash is named by its code; inside \u{...} it ends the escape and gets its own error.
    fun testControlCharacterInAnEscape() {
        val invalid = MamlBundle.message("annotator.invalid.escape.control", "U+007F")
        val missing = MamlBundle.message("annotator.invalid.escape.unicode.missing.close.brace", "\\u{1")
        myFixture.configureByText(
            "test.maml",
            "{ a: \"x<error descr=\"$invalid\">\\\u007F</error>y\", " +
                "b: \"<error descr=\"$missing\">\\u{1</error><error descr=\"${control("U+0001")}\">\u0001</error>F}\" }",
        )
        myFixture.checkHighlighting()
    }

    // A backslash before a control character becomes that character's escape: `\<TAB>` is `\t`.
    fun testControlCharacterAfterABackslashQuickFix() {
        myFixture.configureByText("test.maml", "{ a: \"x<caret>\\\ty\\\u007Fz\" }")
        myFixture.launchAction(myFixture.findSingleIntention(CONTROL_FIX_WITH_BACKSLASH))
        myFixture.checkResult("{ a: \"x\\ty\\\u007Fz\" }")
        myFixture.editor.caretModel.moveToOffset(myFixture.editor.document.text.indexOf('\u007F') - 1)
        myFixture.launchAction(myFixture.findSingleIntention(CONTROL_FIX_WITH_BACKSLASH))
        myFixture.checkResult("{ a: \"x\\ty\\u{7F}z\" }")
    }

    fun testControlCharactersInAKey() {
        myFixture.configureByText(
            "test.maml",
            "{ \"a<error descr=\"${control("U+0009")}\">\t</error>b<error descr=\"${control("U+0001")}\">\u0001</error>\": 1 }",
        )
        myFixture.checkHighlighting()
    }

    fun testControlCharacterQuickFix() {
        myFixture.configureByText("test.maml", "{ key: \"a<caret>\u007Fb\tc\" }")
        myFixture.launchAction(myFixture.findSingleIntention(CONTROL_FIX))
        myFixture.checkResult("{ key: \"a\\u{7F}b\tc\" }")
        myFixture.editor.caretModel.moveToOffset(myFixture.editor.document.text.indexOf('\t'))
        myFixture.launchAction(myFixture.findSingleIntention(CONTROL_FIX))
        myFixture.checkResult("{ key: \"a\\u{7F}b\\tc\" }")
    }

    fun testInvalidUnicodeSpaces() {
        // With our improved logic, we stop at the first space (whitespace detection)
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{1' (missing '}')">\u{1</error> 2 3}" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeMissingCloseBraceStopsAtWhitespace() {
        // Unicode escape without closing brace followed by space - should stop at the space
        val text = """{ key: "<error descr="Invalid escape sequence: '\u{123' (missing '}')">\u{123</error> abc" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    // ========== Invalid Unicode Scalar Escapes - Value Errors ==========

    fun testInvalidUnicodeCodePointTooLarge() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{110000}' (code point too large)">\u{110000}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeSurrogateLow() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{D800}' (surrogate code point)">\u{D800}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeSurrogateMid() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{DB00}' (surrogate code point)">\u{DB00}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeSurrogateHigh() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{DFFF}' (surrogate code point)">\u{DFFF}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeSurrogateLowBoundary() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{D800}' (surrogate code point)">\u{D800}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testInvalidUnicodeSurrogateHighBoundary() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{DFFF}' (surrogate code point)">\u{DFFF}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    // ========== Edge Cases ==========

    fun testValidUnicodeJustBelowSurrogateRange() {
        myFixture.configureByText("test.maml", """{ key: "\u{D7FF}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidUnicodeJustAboveSurrogateRange() {
        myFixture.configureByText("test.maml", """{ key: "\u{E000}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testValidUnicodeMaxCodePoint() {
        myFixture.configureByText("test.maml", """{ key: "\u{10FFFF}"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testInvalidUnicodeJustAboveMaxCodePoint() {
        val text =
            """{ key: "<error descr="Invalid escape sequence: '\u{110000}' (code point too large)">\u{110000}</error>" }"""
        myFixture.configureByText("test.maml", text.replace("\\u", "\\u"))
        myFixture.checkHighlighting()
    }

    fun testEmptyString() {
        myFixture.configureByText("test.maml", """{ key: "" }""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testStringWithOnlyEscapes() {
        myFixture.configureByText("test.maml", """{ key: "\n\t\r"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testConsecutiveBackslashes() {
        myFixture.configureByText("test.maml", """{ key: "\\\\\\\\"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testEscapedBackslashBeforeValidEscape() {
        myFixture.configureByText("test.maml", """{ key: "\\\\\\\\n"}""")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    // ========== Complex Mixed Scenarios ==========

    fun testComplexMixedString() {
        myFixture.configureByText(
            "test.maml", """
            {
              test: "Line 1\nLine 2\u{1F600}\tEmoji: \u{2764}\nBackslash: \\ Quote: \""
            }
        """.trimIndent()
        )
        myFixture.checkHighlighting()
        assertNoErrors()
    }


    // ========== Multiline String Escape Tests ==========

    fun testMultilineStringNoEscapes() {
        myFixture.configureByText("test.maml", "{ key: \"\"\"This is a simple multiline\"\"\" }")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultilineStringRegularBackslashNotHighlighted() {
        // Regular backslashes in multiline strings are literal, not escape sequences
        myFixture.configureByText("test.maml", "{ key: \"\"\"Path: C:\\Users\\Test\"\"\" }")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultilineStringBackslashNNotHighlighted() {
        // \n in multiline strings is literal, not an escape
        myFixture.configureByText("test.maml", "{ key: \"\"\"Line 1\\nLine 2\"\"\" }")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultilineStringPartialEscapeNotHighlighted() {
        // \", \"\" are not complete escape sequences in multiline strings
        myFixture.configureByText("test.maml", "{ key: \"\"\"Quote \\\" or \\\"\\\" two quotes\"\"\" }")
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    fun testMultilineStringNewlines() {
        myFixture.configureByText(
            "test.maml",
            "{\n  key: \"\"\"\nLine 1\nLine 2\nLine 3\n\"\"\"\n}"
        )
        myFixture.checkHighlighting()
        assertNoErrors()
    }

    // ========== Helper Methods ==========

    private fun assertNoErrors() {
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        if (highlights.isNotEmpty()) {
            val errorMessages = highlights.joinToString("\n") {
                "Error at '${it.text}': ${it.description}"
            }
            fail("Expected no errors, but found:\n$errorMessages")
        }
    }

    private companion object {
        val FIX = MamlBundle.message("annotator.invalid.escape.unicode.lowercase.hex.quickfix")
        val CONTROL_FIX = MamlBundle.message("annotator.control.character.quickfix")
        val CONTROL_FIX_WITH_BACKSLASH = MamlBundle.message("annotator.control.character.quickfix.with.backslash")

        fun control(code: String) = MamlBundle.message("annotator.control.character", code)

        val CONTROL_U007F = control("U+007F")
    }
}
