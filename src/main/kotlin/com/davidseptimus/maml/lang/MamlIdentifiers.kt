package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.MamlTypes

object MamlIdentifiers {
    /**
     * The single definition of a key that may be written without quotes: text the lexer reads as
     * exactly one IDENTIFIER token. Numbers (`123`, `1e3`, `-5`) and keywords (`true`) lex as other
     * tokens and the grammar does not accept them as keys, so they must stay quoted.
     */
    fun isValidUnquotedKey(text: CharSequence): Boolean {
        if (text.isEmpty()) return false
        val lexer = MamlLexerAdapter()
        lexer.start(text)
        return lexer.tokenType == MamlTypes.IDENTIFIER && lexer.tokenEnd == text.length
    }
}
