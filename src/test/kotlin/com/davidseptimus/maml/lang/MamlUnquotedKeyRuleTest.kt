package com.davidseptimus.maml.lang

import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.json.MamlJsonPsiWalker
import com.davidseptimus.maml.testing.checkFileStructureIgnoringErrorText
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The formatter and the JSON Schema walker agree with the lexer on which keys can be written
 * without quotes (X-1: FMT-2, JSN-1 item 1). Rename's use of the rule is in MamlKeyRenameTest.
 */
class MamlUnquotedKeyRuleTest : BasePlatformTestCase() {

    // Spec identifiers, including the all-digit and keyword ones the lexer reads as NUMBER, TRUE, FALSE, NULL (PAR-2).
    private val lexerIdentifiers = listOf(
        "name", "ok-key", "snake_case", "1st", "_", "-x", "a1e5", "123", "-5", "1e3", "0123", "true", "false", "null"
    )
    private val notIdentifiers = listOf("", "café", "1.5", "1e+5", "-2.5", "my key", "\$schema", "a:b", "a#b")

    fun testRemoveQuotesUnquotesOnlyIdentifiers() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val file = myFixture.configureByText(
            "test.maml",
            "{\n  \"café\": 1\n  \"123\": 2\n  \"-5\": 3\n  \"1.5\": 4\n  \"true\": 5\n  \"ok-key\": 6\n  \"1st\": 7\n}"
        )
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        myFixture.checkResult(
            "{\n  \"café\": 1\n  123: 2\n  -5: 3\n  \"1.5\": 4\n  true: 5\n  ok-key: 6\n  1st: 7\n}"
        )
        // The unquoted keys carry the token types a reparse gives them (NUMBER, TRUE...), not IDENTIFIER.
        checkFileStructureIgnoringErrorText(file)
    }

    // A key without a colon is a syntax error to fix first: 200 would not even parse as a key there, and
    // "ok" keeps its quotes too.
    fun testRemoveQuotesLeavesKeysWithoutColonAlone() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val file = myFixture.configureByText("test.maml", "{\n  \"200\"\n  \"ok\"\n}")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        myFixture.checkResult("{\n  \"200\"\n  \"ok\"\n}")
        checkFileStructureIgnoringErrorText(file)
    }

    fun testRemoveQuotesAfterMissingCommaKeepsTheMember() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val file = myFixture.configureByText("test.maml", "{ a: 1 \"200\": 2 }")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        assertTrue(myFixture.editor.document.text, myFixture.editor.document.text.contains("200: 2"))
        checkFileStructureIgnoringErrorText(file)
    }

    // After a bad character or a stray brace a number key would be skipped by recovery; next to a word it
    // would merge with it.
    fun testRemoveQuotesKeepsQuotesWhereTheKeyWouldNotParse() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val inputs = mapOf(
            "{ a: 1; \"200\": 2 }" to "\"200\"",
            "{ a: 1\"200\": 2 }" to "\"200\"",
            "{ a: 1\"b\": 2 }" to "\"b\"",
            "{ a: 1.\"5x\": 2 }" to "\"5x\"",
            "{ \"a\"b: 1 }" to "\"a\"",
        )
        for ((text, kept) in inputs) {
            val file = myFixture.configureByText("test.maml", text)
            WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
            val result = myFixture.editor.document.text
            assertTrue("$text -> $result", result.contains(kept))
            checkFileStructureIgnoringErrorText(file)
        }
    }

    // A stray object is parsed whole (PAR-1), so 200 is the first key of that object and stays a key.
    fun testRemoveQuotesInAStrayObject() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val file = myFixture.configureByText("test.maml", "{ a: 1 {\"200\": 2} }")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        assertTrue(myFixture.editor.document.text, myFixture.editor.document.text.contains("{200: 2}"))
        checkFileStructureIgnoringErrorText(file)
    }

    fun testSchemaWalkerMatchesLexer() {
        for (name in lexerIdentifiers) {
            assertTrue("'$name' should be valid", MamlJsonPsiWalker.isValidIdentifier(name, project))
        }
        for (name in notIdentifiers) {
            assertFalse("'$name' should need quotes", MamlJsonPsiWalker.isValidIdentifier(name, project))
        }
    }
}
