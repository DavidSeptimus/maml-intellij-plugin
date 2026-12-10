package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class MamlKeyAnnotatorTest : BasePlatformTestCase() {

    fun testUnquotedAndQuotedKeysGetTheirOwnAttributes() {
        myFixture.configureByText("test.maml", "{name: 1, \"full name\": 2, nested: {\"a\": [1]}}")

        val keyAttributes = setOf(MamlTokenAttributes.KEY, MamlTokenAttributes.QUOTED_KEY)
        val highlighted = myFixture.doHighlighting()
            .filter { it.forcedTextAttributesKey in keyAttributes }
            .sortedBy { it.startOffset }
            .map { it.text to it.forcedTextAttributesKey }

        assertEquals(
            listOf(
                "name" to MamlTokenAttributes.KEY,
                "\"full name\"" to MamlTokenAttributes.QUOTED_KEY,
                "nested" to MamlTokenAttributes.KEY,
                "\"a\"" to MamlTokenAttributes.QUOTED_KEY,
            ),
            highlighted
        )
    }

    // NUMBER, TRUE, FALSE and NULL keys get the key colour, not the number or keyword colour (PAR-2).
    fun testNumericAndKeywordKeysGetTheKeyAttribute() {
        myFixture.configureByText("test.maml", "{200: true, true: 1, null: false, 1.5: null}")

        val highlighted = myFixture.doHighlighting()
            .filter { it.forcedTextAttributesKey == MamlTokenAttributes.KEY }
            .sortedBy { it.startOffset }
            .map { it.text }

        assertEquals(listOf("200", "true", "null", "1.5"), highlighted)
    }

    // A key with no closing quote yet is a key (PAR-5) and keeps the quoted key colour.
    fun testUnterminatedKeyGetsTheQuotedKeyAttribute() {
        myFixture.configureByText("test.maml", "{ \"abc")
        val highlighted = myFixture.doHighlighting()
            .filter { it.forcedTextAttributesKey in setOf(MamlTokenAttributes.KEY, MamlTokenAttributes.QUOTED_KEY) }
            .map { it.text to it.forcedTextAttributesKey }
        assertEquals(listOf("\"abc" to MamlTokenAttributes.QUOTED_KEY), highlighted)
    }
}
