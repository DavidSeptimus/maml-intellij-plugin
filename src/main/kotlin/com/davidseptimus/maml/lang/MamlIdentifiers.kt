package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.parser.MamlParserUtil
import com.davidseptimus.maml.lang.psi.MamlIncompleteKeyValue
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
     * As [unquotedKeyTokenType], for [text] written unquoted in place of the token of [key] (a `MamlKey`), or null if it
     * must stay quoted there. Unquoted, it must not run into a word written right before it (`1"200"`
     * would lex as `1200`). A NUMBER, TRUE, FALSE or NULL key also parses only where the grammar takes
     * one: not in a key without a colon, and only where [MamlParserUtil.afterValueOrLineBreak] holds or
     * after a comma or an opening brace.
     */
    fun unquotedKeyTokenType(text: CharSequence, key: PsiElement): IElementType? {
        val type = unquotedKeyTokenType(text) ?: return null
        if (PsiTreeUtil.prevLeaf(key).elementType in UNQUOTED_KEY_TOKENS) return null
        if (type == MamlTypes.IDENTIFIER) return type
        if (key.parent is MamlIncompleteKeyValue) return null
        return if (startsMember(key)) type else null
    }

    /**
     * Where the parser reads a number or keyword key: as the first member, right after its own object's
     * opening brace; after a comma that separates this object's members; or where recovery stops,
     * which is the same test as [MamlParserUtil.afterValueOrLineBreak]. A brace or comma that recovery
     * skipped (`{ a: 1 {"200": 2} }`) belongs to no member list and does not count.
     */
    private fun startsMember(key: PsiElement): Boolean {
        var leaf: PsiElement? = PsiTreeUtil.prevLeaf(key)
        while (leaf is PsiWhiteSpace || leaf is PsiComment) {
            if (leaf is PsiWhiteSpace && (leaf.textContains('\n') || leaf.textContains('\r'))) return true
            leaf = PsiTreeUtil.prevLeaf(leaf)
        }
        val type = leaf?.elementType ?: return true
        val members = key.parent?.parent as? MamlMembers ?: return false
        return when (type) {
            MamlTypes.LBRACE -> leaf.parent == members.parent
            MamlTypes.COMMA -> leaf.parent == members
            else -> type in MamlParserUtil.VALUE_ENDS
        }
    }
}
