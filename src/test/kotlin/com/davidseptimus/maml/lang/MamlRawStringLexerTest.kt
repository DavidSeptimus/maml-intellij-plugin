package com.davidseptimus.maml.lang

import com.intellij.lexer.Lexer
import com.intellij.testFramework.LexerTestCase

/**
 * Raw strings have no escapes, so a backslash before the closing quotes is content (LEX-1).
 */
class MamlRawStringLexerTest : LexerTestCase() {

    override fun createLexer(): Lexer = MamlLexerAdapter()

    override fun getDirPath(): String = ""

    fun testBackslashBeforeClosingQuotesEndsTheString() {
        doTest(
            "{ path: \"\"\"C:\\temp\\\"\"\", next: 1 }",
            """
            { ('{')
            WHITE_SPACE (' ')
            IDENTIFIER ('path')
            : (':')
            WHITE_SPACE (' ')
            MULTILINE_STRING ('""${'"'}C:\temp\""${'"'}')
            , (',')
            WHITE_SPACE (' ')
            IDENTIFIER ('next')
            : (':')
            WHITE_SPACE (' ')
            NUMBER ('1')
            WHITE_SPACE (' ')
            } ('}')
            """.trimIndent()
        )
        checkCorrectRestart("{ path: \"\"\"C:\\temp\\\"\"\", next: 1 }")
    }
}
