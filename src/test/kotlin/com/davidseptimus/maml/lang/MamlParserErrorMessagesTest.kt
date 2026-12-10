package com.davidseptimus.maml.lang

import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Parser error messages name tokens by their text, not by their debug names (PAR-3).
 */
class MamlParserErrorMessagesTest : BasePlatformTestCase() {

    fun testMissingCloserNamesPunctuationByText() {
        assertEquals(
            listOf("',', <incomplete key value>, <key> or '}' expected"),
            parserErrors("{ key: \"unterminated }")
        )
    }

    fun testStrayCloserNamedByText() {
        assertEquals(
            listOf("'}' unexpected"),
            parserErrors("{ a: [1, 2 }")
        )
    }

    // A value that cannot start a key. `{ a 1 }` parses as two incomplete keys, because 1 can be a key (PAR-2).
    fun testMissingColonNamesColonByText() {
        val errors = parserErrors("{ a [1] }")
        assertTrue(errors.toString(), errors.any { it.startsWith("':'") })
    }

    fun testNoDebugNamesInAnyMessage() {
        val inputs = listOf("{ a: 1", "{ a: 1 ] }", "{ a: }", "[1,,2]", "{ codes: { 200: \"OK\" }, after: 1 }")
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
