package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.colors.TextAttributesKey

/**
 * Information-level annotations that only colour text: keys, URLs and file paths.
 */
class MamlInfoAnnotatorsTest : MamlCodeInsightTestCase() {

    private fun coloured(key: TextAttributesKey): List<String> =
        myFixture.doHighlighting(HighlightSeverity.INFORMATION)
            .filter { it.severity == HighlightSeverity.INFORMATION && it.forcedTextAttributesKey == key }
            .map { it.text }

    fun testKeysGetKeyColourByKind() {
        configure("{ \"quoted\": 1, unquoted: 2 }")
        assertEquals(listOf("unquoted"), coloured(MamlTokenAttributes.KEY))
        assertEquals(listOf("\"quoted\""), coloured(MamlTokenAttributes.QUOTED_KEY))
    }

    // The highlighter colours escapes (HL-1), so the key and URL colours leave them uncovered.
    fun testKeyAndUrlColoursLeaveEscapesUncovered() {
        configure("{ \"a\\nb\\q\": \"https://example.org/\\u{41}x\" }")
        assertEquals(listOf("\"a", "b", "\""), coloured(MamlTokenAttributes.QUOTED_KEY))
        assertEquals(listOf("https://example.org/", "x"), coloured(MamlTokenAttributes.URL))
    }

    fun testUrlsInValuesAndComments() {
        configure("# docs: https://example.com/maml\n{ site: \"https://example.org/x\", plain: \"text\" }")
        assertEquals(listOf("https://example.com/maml", "https://example.org/x"), coloured(MamlTokenAttributes.URL))
    }

    // Colours follow the references: a mailto: link is a URL, a file: URL is a path only when it resolves.
    fun testColoursFollowTheReferences() {
        val target = myFixture.addFileToProject("a.json", "{}")
        configure("{ m: \"mailto:a@b.c\", f: \"file://${target.virtualFile.path}\", g: \"file:///no/such.json\" }")
        assertEquals(listOf("mailto:a@b.c"), coloured(MamlTokenAttributes.URL))
        assertEquals(listOf("file://${target.virtualFile.path}"), coloured(MamlTokenAttributes.FILE_PATH))
    }

    fun testResolvedFilePath() {
        myFixture.addFileToProject("config/settings.json", "{}")
        configure("{ path: \"config/settings.json\", missing: \"config/none.json\" }")
        assertEquals(listOf("config/settings.json"), coloured(MamlTokenAttributes.FILE_PATH))
    }
}
