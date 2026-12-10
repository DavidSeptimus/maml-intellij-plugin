package com.davidseptimus.maml.json

import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase

/**
 * Schema completion quotes keys that are not valid unquoted MAML keys, and neither adds quotes
 * nor skips escaping inside a key the user is already typing in quotes (JSN-1 item 1).
 */
class MamlSchemaKeyCompletionTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        bindSchema(
            """
            {
              "type": "object",
              "properties": {
                "${'$'}schema": { "type": "string" },
                "my key": { "type": "string" },
                "plain": { "type": "string" },
                "200": { "type": "string" },
                "true": { "type": "string" },
                "say \"hi\"": { "type": "string" },
                "tab\there\u0001\b\f": { "type": "string" },
                "color": { "enum": ["red", "green"] }
              }
            }
            """.trimIndent()
        )
    }

    fun testKeysThatAreNotIdentifiersAreOfferedQuoted() {
        myFixture.configureByText("test.maml", "{\n  <caret>\n}")
        myFixture.completeBasic()
        val lookups = myFixture.lookupElementStrings.orEmpty()
        assertContainsElements(lookups, "\"\$schema\"", "\"my key\"", "\"say \\\"hi\\\"\"", "\"tab\\there\\u{1}\\u{8}\\u{C}\"", "plain")
        assertDoesntContain(lookups, "\$schema", "my key")
    }

    // All-digit and keyword names are identifiers (PAR-2).
    fun testNumberAndKeywordNamesAreOfferedUnquoted() {
        myFixture.configureByText("test.maml", "{\n  <caret>\n}")
        myFixture.completeBasic()
        assertContainsElements(myFixture.lookupElementStrings.orEmpty(), "200", "true")
    }

    // After a bad character recovery skips a word or number without a colon (the tail of a broken value such
    // as 10.0.0.1:8080), so nothing there is a key being typed, and 200 and true are not offered unquoted where
    // the parser would drop them (PAR-1).
    fun testNumberAndKeywordNamesAreNotOfferedAfterBadCharacter() {
        myFixture.configureByText("test.maml", "{ a: 1; <caret> }")
        myFixture.completeBasic()
        assertDoesntContain(myFixture.lookupElementStrings.orEmpty(), "200", "true")
    }

    fun testEscapedKeyAlreadyPresentIsNotOfferedAgain() {
        myFixture.configureByText("test.maml", "{\n  \"say \\\"hi\\\"\": \"x\"\n  <caret>\n}")
        myFixture.completeBasic()
        assertDoesntContain(myFixture.lookupElementStrings.orEmpty(), "\"say \\\"hi\\\"\"")
    }

    fun testKeyInsideQuotedStringGetsNoExtraQuotes() {
        myFixture.configureByText("test.maml", "{\n  \"pla<caret>\"\n}")
        myFixture.completeBasic()
        assertEquals("{\n  \"plain\": \"\"\n}", myFixture.editor.document.text)
    }

    fun testKeyInsideQuotedStringIsEscaped() {
        myFixture.configureByText("test.maml", "{\n  \"say<caret>\"\n}")
        myFixture.completeBasic()
        assertEquals("{\n  \"say \\\"hi\\\"\": \"\"\n}", myFixture.editor.document.text)
    }
}
