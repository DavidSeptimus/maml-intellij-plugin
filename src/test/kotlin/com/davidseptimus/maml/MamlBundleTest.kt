package com.davidseptimus.maml

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.util.Properties

class MamlBundleTest : BasePlatformTestCase() {

    fun testArrayItemCountPlural() {
        assertEquals("1 item", MamlBundle.message("inlayHints.arrayItemCount.text", 1))
        assertEquals("2 items", MamlBundle.message("inlayHints.arrayItemCount.text", 2))
    }

    fun testLazyMessage() {
        assertEquals("known key", MamlBundle.messagePointer("completion.type.known.key").get())
    }

    // The platform runs MessageFormat only when the caller passes params and the message contains '{'.
    // MAML code passes params exactly to the messages with a {N} placeholder, so every other message
    // reaches the screen as written, and an escaped '' would show doubled.
    fun testEveryMessageRendersWithoutEscapedQuotes() {
        val failures = bundleMessages().mapNotNull { (key, pattern) ->
            val params = placeholderParams(pattern)
            val rendered = MamlBundle.message(key, *params)
            "$key -> $rendered".takeIf { "''" in rendered || rendered.startsWith("!invalid format") }
        }
        assertEmpty(failures)
    }

    // In a message that MessageFormat formats, a lone ' starts a quoted section and is not shown.
    fun testQuotedSectionsOnlyEscapeBraces() {
        val failures = bundleMessages()
            .filter { (_, pattern) -> placeholderParams(pattern).isNotEmpty() }
            .flatMap { (key, pattern) -> quotedSections(pattern).filterNot { it.matches(BRACES) }.map { "$key: '$it'" } }
        assertEmpty(failures)
    }

    private fun bundleMessages(): Map<String, String> {
        val properties = Properties()
        MamlBundle::class.java.getResourceAsStream("/messages/MamlBundle.properties")!!.use(properties::load)
        return properties.stringPropertyNames().associateWith(properties::getProperty)
    }

    private fun placeholderParams(pattern: String): Array<Any> {
        val count = PLACEHOLDER.findAll(pattern).maxOfOrNull { it.groupValues[1].toInt() + 1 } ?: 0
        return Array(count) { 2 }
    }

    private fun quotedSections(pattern: String): List<String> {
        val sections = mutableListOf<String>()
        var i = 0
        while (i < pattern.length) {
            when {
                pattern[i] != '\'' -> i++
                pattern.startsWith("''", i) -> i += 2
                else -> {
                    val end = pattern.indexOf('\'', i + 1).takeIf { it >= 0 } ?: pattern.length
                    sections += pattern.substring(i + 1, end)
                    i = end + 1
                }
            }
        }
        return sections
    }

    private companion object {
        val PLACEHOLDER = Regex("""\{(\d+)""")
        val BRACES = Regex("[{}]+")
    }
}
