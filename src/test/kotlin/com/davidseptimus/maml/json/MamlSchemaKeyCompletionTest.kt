package com.davidseptimus.maml.json

import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase

/**
 * Schema completion quotes keys that are not valid unquoted MAML keys, and does not add quotes
 * or a colon inside a key the user is already typing in quotes (JSN-1 item 1).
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

    fun testEscapedKeyAlreadyPresentIsNotOfferedAgain() {
        myFixture.configureByText("test.maml", "{\n  \"say \\\"hi\\\"\": \"x\"\n  <caret>\n}")
        myFixture.completeBasic()
        assertDoesntContain(myFixture.lookupElementStrings.orEmpty(), "\"say \\\"hi\\\"\"")
    }

    fun testKeyInsideQuotedStringGetsNoExtraQuotesOrColon() {
        myFixture.configureByText("test.maml", "{\n  \"pla<caret>\"\n}")
        myFixture.completeBasic()
        assertEquals("{\n  \"plain\"\n}", myFixture.editor.document.text)
    }

    fun testKeyInsideQuotedStringIsEscaped() {
        myFixture.configureByText("test.maml", "{\n  \"say<caret>\"\n}")
        myFixture.completeBasic()
        assertEquals("{\n  \"say \\\"hi\\\"\"\n}", myFixture.editor.document.text)
    }
}
