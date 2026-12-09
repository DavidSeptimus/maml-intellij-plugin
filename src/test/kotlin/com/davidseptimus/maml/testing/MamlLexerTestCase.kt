package com.davidseptimus.maml.testing

import com.davidseptimus.maml.lang.MamlLexerAdapter
import com.intellij.lexer.Lexer
import com.intellij.testFramework.LexerTestCase

/**
 * Base class for MAML lexer tests.
 *
 * `doTest(text)` prints every token, whitespace and errors included, compares the dump with
 * `src/test/testData/lexer/<testName>.txt`, and runs `checkCorrectRestart` on the same text.
 */
abstract class MamlLexerTestCase : LexerTestCase() {

    override fun createLexer(): Lexer = MamlLexerAdapter()

    override fun getDirPath(): String = "lexer"

    override fun getPathToTestDataFile(extension: String): String =
        MamlTestData.path("${getDirPath()}/${getTestName(true)}$extension")

    override fun doTest(text: String, expected: String?, lexer: Lexer) {
        val result = printTokens(lexer, text, 0)
        if (expected != null) {
            assertSameLines(expected, result)
        } else {
            MamlTestData.assertSameLinesWithFile(getPathToTestDataFile(expectedFileExtension), result)
        }
        // The 253 LexerTestCase.doTest does not run the restart check; later platform versions do.
        checkCorrectRestart(text)
    }
}
