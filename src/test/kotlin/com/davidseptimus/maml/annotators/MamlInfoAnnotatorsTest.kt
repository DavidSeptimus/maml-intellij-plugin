package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.colors.TextAttributesKey

/**
 * Information-level annotations that only colour text: quoted keys, URLs and file paths.
 */
class MamlInfoAnnotatorsTest : MamlCodeInsightTestCase() {

    private fun coloured(key: TextAttributesKey): List<String> =
        myFixture.doHighlighting(HighlightSeverity.INFORMATION)
            .filter { it.severity == HighlightSeverity.INFORMATION && it.forcedTextAttributesKey == key }
            .map { it.text }

    fun testQuotedKeysGetKeyColour() {
        configure("{ \"quoted\": 1, unquoted: 2 }")
        // Unquoted keys keep the identifier colour today; the key-colour decision changes this.
        assertEquals(listOf("\"quoted\""), coloured(MamlTokenAttributes.KEY))
    }

    fun testUrlsInValuesAndComments() {
        configure("# docs: https://example.com/maml\n{ site: \"https://example.org/x\", plain: \"text\" }")
        assertEquals(listOf("https://example.com/maml", "https://example.org/x"), coloured(MamlTokenAttributes.URL))
    }

    fun testResolvedFilePath() {
        myFixture.addFileToProject("config/settings.json", "{}")
        configure("{ path: \"config/settings.json\", missing: \"config/none.json\" }")
        assertEquals(listOf("config/settings.json"), coloured(MamlTokenAttributes.FILE_PATH))
    }
}
