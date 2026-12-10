package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet

object MamlIdentifiers {
    /** Tokens the grammar accepts as an unquoted key. */
    val UNQUOTED_KEY_TOKENS: TokenSet =
        TokenSet.create(MamlTypes.IDENTIFIER, MamlTypes.NUMBER, MamlTypes.TRUE, MamlTypes.FALSE, MamlTypes.NULL)

    /** The spec's `identifier = 1*( ALPHA / DIGIT / "-" / "_" )`. */
    private val SPEC_IDENTIFIER = Regex("[A-Za-z0-9_-]+")

    /**
     * The single definition of a key that may be written without quotes: a spec identifier that the
     * lexer reads as exactly one key token. All-digit names (`123`, `-5`) and keywords (`true`) are
     * identifiers and lex as NUMBER, TRUE, FALSE or NULL. Numbers with `.` or `+` (`1.5`, `1e+5`) lex as
     * one NUMBER but are not identifiers, so they need quotes.
     */
    fun isValidUnquotedKey(text: CharSequence): Boolean = unquotedKeyTokenType(text) != null

    /**
     * The token [text] lexes as when written as an unquoted key, or null if it needs quotes. A key
     * without a colon ([incomplete]) parses only as STRING or IDENTIFIER, so a number or keyword
     * name there needs quotes too.
     */
    fun unquotedKeyTokenType(text: CharSequence, incomplete: Boolean = false): IElementType? {
        if (!SPEC_IDENTIFIER.matches(text)) return null
        val lexer = MamlLexerAdapter()
        lexer.start(text)
        val type = lexer.tokenType
        if (type !in UNQUOTED_KEY_TOKENS || lexer.tokenEnd != text.length) return null
        return if (incomplete && type != MamlTypes.IDENTIFIER) null else type
    }
}
