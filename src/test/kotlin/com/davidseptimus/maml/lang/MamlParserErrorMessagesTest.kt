package com.davidseptimus.maml.lang

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Parser error messages name tokens by their text, not by their debug names, and each syntax error is
 * reported once, by the parser (PAR-3).
 */
class MamlParserErrorMessagesTest : BasePlatformTestCase() {

    fun testMissingCloserNamesPunctuationByText() {
        assertEquals(listOf("'}' expected"), parserErrors("{ key: \"unterminated }"))
    }

    fun testMissingArrayCloserBeforeTheObjectCloser() {
        assertEquals(listOf("']' expected, got '}'"), parserErrors("{ a: [1, 2 }"))
    }

    fun testMissingColonNamesColonByText() {
        assertEquals(listOf("':' expected, got '1'"), parserErrors("{ a 1 }"))
    }

    fun testMissingColonBeforeArrayNamesColonByText() {
        assertEquals(listOf("':' expected, got '['"), parserErrors("{ a [1] }"))
    }

    // Was MamlIncompleteKeyValueAnnotator's "Expected ':' after key" (PAR-5).
    fun testKeyWithoutColon() {
        assertEquals(listOf("':' expected, got '}'"), parserErrors("{ myKey }"))
        assertEquals(listOf("':' expected, got 'another'"), parserErrors("{\n  myKey\n  another: 1\n}"))
    }

    fun testMissingKeyAndValueAreNamed() {
        assertEquals(listOf("<key> expected, got ':'"), parserErrors("{ : 1 }"))
        assertEquals(listOf("<value> expected, got '}'"), parserErrors("{ a: }"))
    }

    // The parser enforces the separator (PAR-6, built with PAR-1).
    fun testMissingSeparatorOnOneLine() {
        assertEquals(listOf("',' or '}' expected, got 'b'"), parserErrors("{ a: 1 b: 2 }"))
        assertEquals(listOf("',' or ']' expected, got '2'"), parserErrors("[1 2]"))
        assertEmpty(parserErrors("{\n  a: 1\n  b: 2\n}"))
    }

    // MamlSyntaxErrorAnnotator used to report a reworded copy of most parser errors, or the same text again.
    fun testEachSyntaxErrorIsHighlightedOnce() {
        for (input in listOf("{ a: }", "{ a 1 }", "{ a: [1, 2 }", "{ a: 1 ] }", "{ a: 1")) {
            val parser = parserErrors(input)
            val highlighted = myFixture.doHighlighting(HighlightSeverity.ERROR).map { it.description }
            assertEquals(input, parser, highlighted)
        }
    }

    // The separator after a stray object is checked like any other: a comma is fine, a missing one is reported.
    fun testStrayContainerTakesItsSeparator() {
        assertEquals(listOf("Value without a key"), parserErrors("{ a: 1, {x: 1}, b: 2 }"))
        assertEquals(listOf("Value without a key", "',' or '}' expected, got 'b'"), parserErrors("{ {x: 1} b: 2 }"))
    }

    fun testNoDebugNamesInAnyMessage() {
        val inputs = listOf(
            "{ a: 1", "{ a: 1 ] }", "{ a: }", "[1,,2]", "{ codes: { 200: \"OK\" }, after: 1 }", "{ a: 1; b: 2 }",
            "[1, 2 }, 3]", "{ \"\"\"abc", "{ \"abc: 1 }", "{ a: +1 }",
        )
        for (input in inputs) {
            for (message in parserErrors(input)) {
                assertFalse("debug name leaked for $input: $message", message.contains("MamlTokenType"))
            }
        }
    }

    private fun parserErrors(text: String): List<String> {
        val file = myFixture.configureByText("test.maml", text)
        return PsiTreeUtil.collectElementsOfType(file, PsiErrorElement::class.java).map { it.errorDescription }
    }
}
