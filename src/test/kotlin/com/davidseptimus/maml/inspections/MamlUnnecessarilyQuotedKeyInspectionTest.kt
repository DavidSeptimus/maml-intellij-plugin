package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager

/**
 * Quoted keys that need no quotes. The inspection and the formatter's "Remove quotes when safe" option share
 * one rule (MamlKeyQuoting), so they agree on every key.
 */
class MamlUnnecessarilyQuotedKeyInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlUnnecessarilyQuotedKeyInspection())
    }

    private fun reportedKeys(): List<String> =
        myFixture.doHighlighting().filter { it.inspectionToolId == "MamlUnnecessarilyQuotedKey" }.map { it.text }

    private val corpus = """
        {
          "name": 1
          "with-dash_and_underscore": 2
          "200": 3
          "-5": 4
          "true": 5
          "null": 6
          plain: 7
          "my key": 8
          "1.5": 9
          "1e+5": 10
          "café": 11
          "a\u{62}": 12
          "": 13
          "${'$'}schema": 14
          nested: { "inner": [ { "deep": 1 } ] }
        }
    """.trimIndent()

    fun testKeysThatNeedNoQuotesAreReported() {
        configure(corpus)
        assertEquals(
            listOf("\"name\"", "\"with-dash_and_underscore\"", "\"200\"", "\"-5\"", "\"true\"", "\"null\"", "\"inner\"", "\"deep\""),
            reportedKeys(),
        )
    }

    // The inspection reports exactly the keys the formatter's option unquotes.
    fun testAgreesWithTheFormatter() {
        configure(corpus)
        val reported = reportedKeys().map { it.removeSurrounding("\"") }.toSet()

        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(myFixture.file) }
        val text = myFixture.editor.document.text

        val unquoted = Regex("""(?m)^\s*([A-Za-z0-9_-]+):|[{,]\s*([A-Za-z0-9_-]+):""").findAll(text)
            .map { it.groupValues[1].ifEmpty { it.groupValues[2] } }.toSet() - setOf("plain", "nested")
        assertEquals(reported, unquoted)
    }

    // A key without its colon gets the parser's error, not this one.
    fun testKeyWithoutColonIsNotReported() {
        configure("{\n  \"name\"\n}")
        assertEmpty(reportedKeys())
    }

    fun testNothingIsReportedWhenTheCodeStyleQuotesEveryKey() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES.id
        configure(corpus)
        assertEmpty(reportedKeys())
    }

    fun testMessage() {
        configure("{ \"name\": 1 }")
        val problem = myFixture.doHighlighting().single { it.inspectionToolId == "MamlUnnecessarilyQuotedKey" }
        assertEquals(message("inspection.unnecessarily.quoted.key.message", "name"), problem.description)
    }

    fun testQuickFixRemovesTheQuotes() {
        configure("{ <caret>\"name\": 1, other: 2 }")
        launch("inspection.unnecessarily.quoted.key.quickfix")
        myFixture.checkResult("{ name: 1, other: 2 }")
    }

    fun testQuickFixOnANumberKey() {
        configure("{\n  <caret>\"200\": \"OK\"\n}")
        launch("inspection.unnecessarily.quoted.key.quickfix")
        myFixture.checkResult("{\n  200: \"OK\"\n}")
    }
}
