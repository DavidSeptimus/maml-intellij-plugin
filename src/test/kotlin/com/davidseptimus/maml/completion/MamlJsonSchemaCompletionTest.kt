package com.davidseptimus.maml.completion

import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.codeInsight.lookup.Lookup

class MamlJsonSchemaCompletionTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        bindSchema(TEST_SCHEMA)
    }

    private fun pick(lookupString: String) {
        val item = myFixture.lookupElements.orEmpty().single { it.lookupString == lookupString }
        myFixture.lookup.currentItem = item
        myFixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
    }

    fun testPropertyNamesInEmptyObject() {
        configure("{\n  <caret>\n}")
        assertSameElements(completionVariants(), "color", "count", "\"my key\"", "name")
    }

    fun testEnumValuesMixWithKeywords() {
        configure("{ color: <caret> }")
        assertSameElements(completionVariants(), "\"green\"", "\"red\"", "true", "false", "null")
    }

    fun testEnumValuesInsideQuotes() {
        configure("{ color: \"<caret>\" }")
        assertSameElements(completionVariants(), "green", "red")
    }

    fun testEnumValueCompletesInsideQuotes() {
        configure("{ color: \"r<caret>\" }")
        myFixture.completeBasic()
        assertEquals("r", myFixture.lookup.itemPattern(myFixture.lookupElements!!.first()))
        pick("red")
        assertEquals("{ color: \"red\" }", myFixture.editor.document.text)
    }

    // The whole text before the caret is the prefix, not the last path segment or word, so it is replaced whole.
    fun testValueWithSlashOrSpaceCompletesInsideQuotes() {
        bindSchema("""{ "properties": { "type": { "enum": ["text/plain", "text/html", "my value"] } } }""")
        configure("{ type: \"text/pl<caret>\" }")
        myFixture.completeBasic()
        assertEquals("{ type: \"text/plain\" }", myFixture.editor.document.text)
        configure("{ type: \"my v<caret>\" }")
        myFixture.completeBasic()
        assertEquals("{ type: \"my value\" }", myFixture.editor.document.text)
    }

    // A raw string too: its whole text before the caret, after the opening quotes and their line break, is the prefix.
    fun testValueWithSlashCompletesInsideRawString() {
        bindSchema("""{ "properties": { "path": { "enum": ["/usr/local", "my value"] } } }""")
        configure("{ path: \"\"\"/usr/lo<caret>\"\"\" }")
        myFixture.completeBasic()
        assertEquals("{ path: \"\"\"/usr/local\"\"\" }", myFixture.editor.document.text)
        configure("{ path: \"\"\"\nmy v<caret>\"\"\" }")
        myFixture.completeBasic()
        assertEquals("{ path: \"\"\"\nmy value\"\"\" }", myFixture.editor.document.text)
    }

    // A raw string has no escapes, so a value that would close it early is not offered there.
    fun testValueARawStringCannotHoldIsNotOfferedInOne() {
        bindSchema("""{ "properties": { "v": { "enum": ["say \"hi\"", "say \"\"\"hi\"\"\" ok", "say hello"] } } }""")
        configure("{ v: \"\"\"say<caret>\"\"\" }")
        // The only value left completes on its own.
        myFixture.completeBasic()
        assertEquals("{ v: \"\"\"say hello\"\"\" }", myFixture.editor.document.text)
    }

    // On the line of the opening quotes a raw string cannot start with a quote or be empty; after its line break it can.
    fun testValueStartingWithAQuoteNeedsTheRawStringsLineBreak() {
        bindSchema("""{ "properties": { "v": { "enum": ["\"quoted\" word", "", "\nindented", "plain"] } } }""")
        configure("{ v: \"\"\"<caret>\"\"\" }")
        assertEquals(listOf("plain"), completionVariants())
        configure("{ v: \"\"\"\n<caret>\"\"\" }")
        assertContainsElements(completionVariants(), "\"quoted\" word", "plain")
    }

    fun testBooleanValuesAreOfferedOnce() {
        bindSchema("""{ "properties": { "flag": { "type": "boolean" } } }""")
        configure("{ flag: <caret> }")
        val variants = completionVariants()
        assertEquals(variants.toString(), 1, variants.count { it == "true" })
        assertEquals(variants.toString(), 1, variants.count { it == "false" })
        assertContainsElements(variants, "null")
    }

    fun testPropertyNamesMixWithKnownKeys() {
        bindSchema("""{ "properties": { "color": {}, "count": {}, "name": {} } }""")
        configure("{\n  inner: { other: 1 }\n  <caret>\n}")
        assertContainsElements(completionVariants(), "color", "count", "name", "other")
    }

    fun testCaretOnKeyOfCompletePair() {
        configure("{ co<caret>: 1 }")
        assertContainsElements(completionVariants(), "color", "count")
    }

    fun testCaretOnKeyOfCompletePairKeepsTheValue() {
        configure("{ cou<caret>: 1 }")
        myFixture.completeBasic()
        myFixture.checkResult("{ count: <caret>1 }")
    }

    fun testNestedPropertyNames() {
        bindSchema(
            """
            {
              "type": "object",
              "properties": {
                "outer": { "type": "object", "properties": { "alpha": { "type": "string" }, "beta": { "type": "string" } } }
              }
            }
            """.trimIndent()
        )
        configure("{\n  outer: {\n    <caret>\n  }\n}")
        val variants = completionVariants()
        assertContainsElements(variants, "alpha", "beta")
        assertDoesntContain(variants, "color")
    }

    fun testStringDefaultIsEscapedOnInsert() {
        bindSchema("""{ "properties": { "path": { "type": "string", "default": "C:\\temp \"x\"" } } }""")
        configure("{\n  pa<caret>\n}")
        myFixture.completeBasic()
        assertEquals("{\n  path: \"C:\\\\temp \\\"x\\\"\"\n}", myFixture.editor.document.text)
    }

    fun testStringEnumValueIsEscaped() {
        bindSchema("""{ "properties": { "greeting": { "enum": ["say \"hi\"", "C:\\dir"] } } }""")
        configure("{ greeting: <caret> }")
        assertContainsElements(completionVariants(), "\"say \\\"hi\\\"\"", "\"C:\\\\dir\"")
    }

    fun testClosedSchemaOffersNoOtherKnownKeys() {
        configure("{\n  inner: { color: 1, other: 2 }\n  <caret>\n}")
        val variants = completionVariants()
        assertDoesntContain(variants, "other")
        assertEquals(1, variants.count { it == "color" })
    }

    fun testOpenSchemaOffersKnownKeysOnce() {
        bindSchema("""{ "properties": { "color": { "type": "string" } } }""")
        configure("{\n  inner: { color: 1, other: 2 }\n  <caret>\n}")
        val variants = completionVariants()
        assertContainsElements(variants, "other")
        assertEquals(1, variants.count { it == "color" })
    }

    fun testKnownKeyAllowedByOneAlternativeIsKept() {
        bindSchema(
            """
            {
              "properties": {
                "o1": {
                  "anyOf": [
                    { "properties": { "a": {} }, "additionalProperties": false },
                    { "patternProperties": { "^z": {} }, "additionalProperties": false }
                  ]
                },
                "o2": { "type": "object" }
              }
            }
            """.trimIndent()
        )
        configure("{\n  o2: { zed: 1 }\n  o1: {\n    <caret>\n  }\n}")
        assertContainsElements(completionVariants(), "zed")
    }

    fun testIncompletePairIsNotTakenForTheEnclosingPair() {
        bindSchema(
            """
            {
              "type": "object",
              "properties": {
                "outer": { "type": "object", "properties": { "outer": { "type": "string" }, "other": { "type": "string" } } }
              }
            }
            """.trimIndent()
        )
        configure("{\n  outer: {\n    outer: \"x\"\n    ou<caret>\n  }\n}")
        assertDoesntContain(completionVariants(), "outer")
    }

    fun testCaretOnANumberOrKeywordKey() {
        bindSchema("""{ "properties": { "200": {}, "201": {}, "true": {}, "tree": {} } }""")
        configure("{ 20<caret>0: 1 }")
        assertContainsElements(completionVariants(), "200", "201")
        configure("{ tr<caret>ue: 1 }")
        assertContainsElements(completionVariants(), "true", "tree")
    }

    fun testInsertNumberNameUnquoted() {
        bindSchema("""{ "properties": { "200": { "type": "integer" }, "201": { "type": "integer" } } }""")
        configure("{\n  <caret>\n}")
        myFixture.completeBasic()
        pick("200")
        myFixture.checkResult("{\n  200: <caret>\n}")
    }

    fun testInsertPropertyName() {
        configure("{\n  <caret>\n}")
        myFixture.completeBasic()
        pick("color")
        myFixture.checkResult("{\n  color: \"<caret>\"\n}")
    }

    fun testInsertKeyThatNeedsQuotes() {
        configure("{\n  <caret>\n}")
        myFixture.completeBasic()
        pick("\"my key\"")
        myFixture.checkResult("{\n  \"my key\": \"<caret>\"\n}")
    }
}
