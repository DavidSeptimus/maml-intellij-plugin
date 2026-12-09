package com.davidseptimus.maml.lang

import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.json.MamlJsonPsiWalker
import com.davidseptimus.maml.refactoring.MamlNamesValidator
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The formatter, the rename validator and the JSON Schema walker agree with the lexer on which
 * keys can be written without quotes (X-1: FMT-2, REF-4, JSN-1 item 1).
 */
class MamlUnquotedKeyRuleTest : BasePlatformTestCase() {

    private val lexerIdentifiers = listOf("name", "ok-key", "snake_case", "1st", "_", "-x", "a1e5")
    private val notIdentifiers = listOf(
        "", "café", "123", "-5", "1e3", "1.5", "true", "false", "null", "my key", "\$schema", "a:b", "a#b"
    )

    fun testRemoveQuotesUnquotesOnlyKeysTheLexerReadsAsIdentifiers() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val file = myFixture.configureByText(
            "test.maml",
            "{\n  \"café\": 1\n  \"123\": 2\n  \"-5\": 3\n  \"1e3\": 4\n  \"true\": 5\n  \"ok-key\": 6\n  \"1st\": 7\n}"
        )
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        myFixture.checkResult(
            "{\n  \"café\": 1\n  \"123\": 2\n  \"-5\": 3\n  \"1e3\": 4\n  \"true\": 5\n  ok-key: 6\n  1st: 7\n}"
        )
    }

    fun testNamesValidatorMatchesLexer() {
        val validator = MamlNamesValidator()
        for (name in lexerIdentifiers) assertTrue("'$name' should be accepted", validator.isIdentifier(name, project))
        for (name in notIdentifiers) assertFalse("'$name' should be rejected", validator.isIdentifier(name, project))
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
