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
}
