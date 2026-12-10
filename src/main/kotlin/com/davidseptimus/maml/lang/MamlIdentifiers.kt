package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.parser.MamlParserUtil
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlMembers
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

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

    /** The token [text] lexes as when written as an unquoted key, or null if it needs quotes. */
    fun unquotedKeyTokenType(text: CharSequence): IElementType? {
        if (!SPEC_IDENTIFIER.matches(text)) return null
        val lexer = MamlLexerAdapter()
        lexer.start(text)
        val type = lexer.tokenType
        return if (type in UNQUOTED_KEY_TOKENS && lexer.tokenEnd == text.length) type else null
    }

    /**
     * As [unquotedKeyTokenType], for [text] written unquoted in place of the token of [key] (a `MamlKey`),
     * or null if it must stay quoted there. Unquoted, it must stay its own token next to the text around
     * it (`1"200"` would lex as `1200`, `1."5x"` as `1.5` and `x`). A NUMBER, TRUE, FALSE or NULL key
     * also parses only where the grammar takes one: not in a key without a colon, and only where
     * [startsMember] holds. Pass [colonInserted] when the caller adds the colon (completion).
     */
    fun unquotedKeyTokenType(text: CharSequence, key: PsiElement, colonInserted: Boolean = false): IElementType? {
        val type = unquotedKeyTokenType(text) ?: return null
        if (!staysOwnToken(text, type, key)) return null
        if (type == MamlTypes.IDENTIFIER) return type
        if (!colonInserted && (key.parent as? MamlKeyValue)?.node?.findChildByType(MamlTypes.COLON) == null) return null
        return if (startsMember(key)) type else null
    }

    /**
     * Lexes the run of non-whitespace tokens around [key] with [text] in place of its token, and checks
     * that every token, the new one included, comes out unchanged. A merge can only reach through
     * tokens that touch, so the run is enough.
     */
    private fun staysOwnToken(text: CharSequence, type: IElementType, key: PsiElement): Boolean {
        fun run(first: PsiElement?, step: (PsiElement) -> PsiElement?) =
            generateSequence(first, step).takeWhile { it !is PsiWhiteSpace }.filter { it.textLength > 0 }
                .map { it.elementType to it.text }.toList()

        val before = run(PsiTreeUtil.prevLeaf(key), PsiTreeUtil::prevLeaf).asReversed()
        val after = run(PsiTreeUtil.nextLeaf(key), PsiTreeUtil::nextLeaf)
        val expected = before + (type to text.toString()) + after

        val lexer = MamlLexerAdapter()
        lexer.start(expected.joinToString("") { it.second })
        val actual = buildList {
            while (lexer.tokenType != null) {
                add(lexer.tokenType to lexer.tokenText)
                lexer.advance()
            }
        }
        return actual == expected
    }

    /**
     * Where the parser reads a number or keyword key: as the first member, right after its own object's
     * opening brace, or where member recovery stops for one, which is [MamlParserUtil.memberBoundary]:
     * a line break, any comma, or a complete value before it. A brace that recovery skipped
     * (`{ a: 1 {"200": 2} }`) is not the key's own and does not count.
     */
    private fun startsMember(key: PsiElement): Boolean {
        var leaf: PsiElement? = PsiTreeUtil.prevLeaf(key)
        while (leaf is PsiWhiteSpace || leaf is PsiComment || leaf != null && leaf.textLength == 0) {
            if (leaf is PsiWhiteSpace && (leaf.textContains('\n') || leaf.textContains('\r'))) return true
            leaf = PsiTreeUtil.prevLeaf(leaf)
        }
        val type = leaf?.elementType ?: return true
        return when (type) {
            MamlTypes.LBRACE -> leaf.parent == (key.parent?.parent as? MamlMembers)?.parent
            MamlTypes.COMMA -> true
            else -> type in MamlParserUtil.VALUE_ENDS
        }
    }
}
