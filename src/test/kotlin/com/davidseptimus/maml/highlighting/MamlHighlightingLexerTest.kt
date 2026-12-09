package com.davidseptimus.maml.highlighting

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData
import com.intellij.testFramework.EditorTestUtil

/**
 * Runs the registered syntax highlighter over a file containing every token the lexer produces and
 * compares the colours with a golden file. Fails if any non-whitespace token has no colour.
 */
class MamlHighlightingLexerTest : MamlCodeInsightTestCase() {

    @KnownBroken("HL-4", note = "punctuation falls back to OPERATION_SIGN and bad characters to INVALID_STRING_ESCAPE")
    fun testAllTokens() {
        val file = myFixture.configureByFile("highlighting/allTokens.maml")
        val golden = MamlTestData.path("highlighting/allTokens.txt")
        MamlTestData.checkGoldenFile(golden) { EditorTestUtil.testFileSyntaxHighlighting(file, golden, false) }
    }
}
