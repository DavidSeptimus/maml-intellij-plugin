package com.davidseptimus.maml.highlighting

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class MamlColorSettingsPageTest : BasePlatformTestCase() {

    private data class Tag(val name: String, val range: TextRange)

    /** Strips the highlighting tags from the demo text and returns the plain text with each tag's range in it. */
    private fun parseDemo(): Pair<String, List<Tag>> {
        val text = StringBuilder()
        val tags = mutableListOf<Tag>()
        val open = ArrayDeque<Pair<String, Int>>()
        var last = 0
        for (match in Regex("<(/?)(\\w+)>").findAll(DEMO_TEXT)) {
            text.append(DEMO_TEXT, last, match.range.first)
            last = match.range.last + 1
            val name = match.groupValues[2]
            if (match.groupValues[1].isEmpty()) {
                open.addLast(name to text.length)
            } else {
                val (openName, start) = open.removeLast()
                assertEquals("Mismatched tag", openName, name)
                tags += Tag(name, TextRange(start, text.length))
            }
        }
        text.append(DEMO_TEXT, last, DEMO_TEXT.length)
        assertTrue("Unclosed tags: $open", open.isEmpty())
        return text.toString() to tags
    }

    fun testDemoTagsAreRegistered() {
        val (_, tags) = parseDemo()
        val unknown = tags.map { it.name }.toSet() - ADDITIONAL_TAGS.keys
        assertEmpty(unknown)
    }

    fun testDemoParsesAndOnlyReportsTheDeliberateInvalidEscape() {
        val (text, _) = parseDemo()
        val file = myFixture.configureByText("demo.maml", text)

        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR).map { it.text }
        assertEquals(listOf("\\x"), errors)
    }

    fun testEveryKeyIsTaggedWithItsKind() {
        val (text, tags) = parseDemo()
        val file = myFixture.configureByText("demo.maml", text)
        val keyTags = tags.filter { it.name == "key" || it.name == "quotedKey" }

        val keys = PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java)
        assertTrue(keys.any { it.node.findChildByType(MamlTypes.STRING) == null })
        assertTrue(keys.any { it.node.findChildByType(MamlTypes.STRING) != null })

        val expected = keys.map {
            Tag(if (it.node.findChildByType(MamlTypes.STRING) != null) "quotedKey" else "key", it.textRange)
        }
        assertEquals(expected, keyTags)
    }

    // The preview has no annotators, so its escape colours must come from the highlighter (HL-1).
    fun testHighlighterColoursTheDemoEscapes() {
        val (text, _) = parseDemo()
        val highlighter = MamlColorSettingsPage().highlighter
        val lexer = highlighter.highlightingLexer
        lexer.start(text)
        val escapes = buildList {
            while (lexer.tokenType != null) {
                val keys = highlighter.getTokenHighlights(lexer.tokenType)
                if (MamlTokenAttributes.VALID_ESCAPE in keys) add("valid " + lexer.tokenText)
                if (MamlTokenAttributes.INVALID_ESCAPE in keys) add("invalid " + lexer.tokenText)
                lexer.advance()
            }
        }
        assertEquals(
            listOf("valid \\n", "valid \\t", "valid \\\\", "valid \\\\", "valid \\\"", "valid \\\"", "valid \\u{2605}", "invalid \\x"),
            escapes,
        )
    }

    fun testKeyDescriptors() {
        val names = MamlColorSettingsPage().attributeDescriptors.associate { it.key to it.displayName }
        assertEquals("Identifiers//Key", names[MamlTokenAttributes.KEY])
        assertEquals("Identifiers//Key (quoted)", names[MamlTokenAttributes.QUOTED_KEY])
    }
}
