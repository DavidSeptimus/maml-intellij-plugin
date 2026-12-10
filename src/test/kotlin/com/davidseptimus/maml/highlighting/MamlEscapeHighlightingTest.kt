package com.davidseptimus.maml.highlighting

import com.davidseptimus.maml.testing.MamlLexerTestCase
import com.intellij.lexer.Lexer
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** The highlighting lexer splits quoted strings into text and escapes (HL-1). */
class MamlEscapeHighlightingTest : MamlLexerTestCase() {

    override fun createLexer(): Lexer = MamlHighlightingLexer()

    fun testSimpleEscapes() = doTest(
        "\"a\\n\\t\\r\\\"\\\\b\"",
        """
        STRING ('"a')
        VALID_STRING_ESCAPE_TOKEN ('\n')
        VALID_STRING_ESCAPE_TOKEN ('\t')
        VALID_STRING_ESCAPE_TOKEN ('\r')
        VALID_STRING_ESCAPE_TOKEN ('\"')
        VALID_STRING_ESCAPE_TOKEN ('\\')
        STRING ('b"')
        """.trimIndent(),
    )

    // The platform's string lexer accepts these; MAML does not.
    fun testEscapesMamlDoesNotHave() = doTest(
        "\"\\b\\f\\'\\a\\0\\x41\"",
        """
        STRING ('"')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\b')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\f')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\'')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\a')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\0')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\x')
        STRING ('41"')
        """.trimIndent(),
    )

    fun testUnicodeEscapes() = doTest(
        "\"\\u{41}\\u{1F600}\\u{10FFFF}\\u{0}\"",
        """
        STRING ('"')
        VALID_STRING_ESCAPE_TOKEN ('\u{41}')
        VALID_STRING_ESCAPE_TOKEN ('\u{1F600}')
        VALID_STRING_ESCAPE_TOKEN ('\u{10FFFF}')
        VALID_STRING_ESCAPE_TOKEN ('\u{0}')
        STRING ('"')
        """.trimIndent(),
    )

    fun testInvalidUnicodeEscapes() = doTest(
        "\"\\u41 \\u{} \\u{110000} \\u{D800} \\u{1234567} \\u{zz} \\u{263a} \\u{12 x\"",
        """
        STRING ('"')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u')
        STRING ('41 ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{110000}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{D800}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{1234567}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{zz}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{263a}')
        STRING (' ')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{12')
        STRING (' x"')
        """.trimIndent(),
    )

    fun testUnclosedUnicodeEscapeStopsAtTheQuote() = doTest(
        "\"\\u{41\"",
        """
        STRING ('"')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{41')
        STRING ('"')
        """.trimIndent(),
    )

    // An unclosed \u{ ends before the next escape, so an escaped quote stays an escape.
    fun testUnclosedUnicodeEscapeStopsAtTheNextEscape() = doTest(
        "\"\\u{41\\\"}\"",
        """
        STRING ('"')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{41')
        VALID_STRING_ESCAPE_TOKEN ('\"')
        STRING ('}"')
        """.trimIndent(),
    )

    // An apostrophe is an ordinary character in MAML, so an unclosed \u{ does not stop at one.
    fun testUnicodeEscapeDoesNotStopAtAnApostrophe() = doTest(
        "\"\\u{41'}\"",
        """
        STRING ('"')
        INVALID_UNICODE_ESCAPE_TOKEN ('\u{41'}')
        STRING ('"')
        """.trimIndent(),
    )

    // A character outside the BMP after a backslash is one escape, not half of one.
    fun testEscapedSurrogatePairIsOneToken() = doTest(
        "\"\\\uD83D\uDE00a\"",
        "STRING ('\"')\nINVALID_CHARACTER_ESCAPE_TOKEN ('\\\uD83D\uDE00')\nSTRING ('a\"')",
    )

    // A string with no closing quote is split too; its text keeps the unclosed string's type.
    fun testUnclosedString() = doTest(
        "\"a\\n\\q",
        """
        UNTERMINATED_STRING ('"a')
        VALID_STRING_ESCAPE_TOKEN ('\n')
        INVALID_CHARACTER_ESCAPE_TOKEN ('\q')
        """.trimIndent(),
    )

    // Keys are strings too; raw strings have no escapes.
    fun testKeysAndRawStrings() = doTest(
        "{\"a\\n\": \"\"\"b\\n\"\"\"}",
        """
        { ('{')
        STRING ('"a')
        VALID_STRING_ESCAPE_TOKEN ('\n')
        STRING ('"')
        : (':')
        WHITE_SPACE (' ')
        MULTILINE_STRING ('""${'"'}b\n""${'"'}')
        } ('}')
        """.trimIndent(),
    )
}

/** The highlighting lexer and the annotator agree on which escapes are invalid, and where. */
class MamlEscapeHighlightingAgreementTest : BasePlatformTestCase() {

    fun testInvalidEscapesHaveAnErrorOverTheSameRange() {
        val text = "{ \"k\\q\": [\"\\b\", \"\\u41\", \"\\u{}\", \"\\u{110000}\", \"\\u{D800}\", \"\\u{1234567}\", \"\\u{zz}\", \"\\u{263a}\", \"\\u{12 x\", \"\\u{41\\\"}\", \"\\\uD83D\uDE00\", \"ok\\n\\u{41}\"] }"
        myFixture.configureByText("test.maml", text)
        val highlights = myFixture.doHighlighting(com.intellij.lang.annotation.HighlightSeverity.ERROR)
        assertTrue(highlights.all { it.forcedTextAttributesKey == MamlTokenAttributes.INVALID_ESCAPE })
        val errors = highlights.map { it.startOffset to it.endOffset }
        val lexer = MamlHighlightingLexer()
        lexer.start(text)
        val invalid = buildList {
            while (lexer.tokenType != null) {
                if (MamlSyntaxHighlighter().getTokenHighlights(lexer.tokenType).contentEquals(arrayOf(MamlTokenAttributes.INVALID_ESCAPE))) {
                    add(lexer.tokenStart to lexer.tokenEnd)
                }
                lexer.advance()
            }
        }
        assertEquals(12, invalid.size)
        assertEquals(invalid, errors)
    }

    // The same holds in strings with no closing quote, whose own error is not an escape error.
    fun testInvalidEscapesInUnclosedStrings() {
        val text = "[\n  \"a\\q\n  \"\\u{zz} \\u{41'}\n  \"ok\\n\n]"
        myFixture.configureByText("test.maml", text)
        val errors = myFixture.doHighlighting(com.intellij.lang.annotation.HighlightSeverity.ERROR)
            .filter { it.forcedTextAttributesKey == MamlTokenAttributes.INVALID_ESCAPE }
            .map { it.startOffset to it.endOffset }
        val lexer = MamlHighlightingLexer()
        lexer.start(text)
        val invalid = buildList {
            while (lexer.tokenType != null) {
                if (MamlSyntaxHighlighter().getTokenHighlights(lexer.tokenType).contentEquals(arrayOf(MamlTokenAttributes.INVALID_ESCAPE))) {
                    add(lexer.tokenStart to lexer.tokenEnd)
                }
                lexer.advance()
            }
        }
        assertEquals(3, invalid.size)
        assertEquals(invalid, errors)
    }
}
