package com.davidseptimus.maml.editor

import com.davidseptimus.maml.lang.STRING_LITERALS
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.codeInsight.editorActions.MultiCharQuoteHandler
import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler
import com.intellij.openapi.editor.highlighter.HighlighterIterator
import com.intellij.psi.StringEscapesTokenTypes
import com.intellij.psi.tree.TokenSet

/**
 * The highlighter splits a quoted string at its escapes (`"a`, `\n`, `"`), so a string piece next to an escape is
 * the middle or the end of a string, never a quote of its own.
 */
class MamlQuoteHandler :
    SimpleTokenSetQuoteHandler(STRING_LITERALS),
    MultiCharQuoteHandler {

    override fun isOpeningQuote(iterator: HighlighterIterator, offset: Int): Boolean =
        super.isOpeningQuote(iterator, offset) && !neighbourIsEscape(iterator, forward = false)

    override fun isClosingQuote(iterator: HighlighterIterator, offset: Int): Boolean =
        super.isClosingQuote(iterator, offset) && !neighbourIsEscape(iterator, forward = true)

    /** A piece followed by an escape is not the end of its string; the piece that ends it has the closing quote. */
    override fun isNonClosedLiteral(iterator: HighlighterIterator, chars: CharSequence): Boolean = when {
        neighbourIsEscape(iterator, forward = true) -> false
        neighbourIsEscape(iterator, forward = false) -> chars[iterator.end - 1] != '"'
        else -> super.isNonClosedLiteral(iterator, chars)
    }

    override fun isInsideLiteral(iterator: HighlighterIterator): Boolean =
        super.isInsideLiteral(iterator) || iterator.tokenType in ESCAPES

    /** Whether the token after (or before) the current one is an escape. Leaves [iterator] where it was. */
    private fun neighbourIsEscape(iterator: HighlighterIterator, forward: Boolean): Boolean {
        if (forward) iterator.advance() else iterator.retreat()
        val escape = !iterator.atEnd() && iterator.tokenType in ESCAPES
        if (forward) iterator.retreat() else iterator.advance()
        return escape
    }

    /**
     * Closes a raw string when the caret is right after the `"""` that opens it. The new quotes lex as
     * an unterminated raw string, or as a closed one when they pair with a later raw string's opening
     * quotes; the platform's non-closed-literal check decides whether to insert.
     */
    override fun getClosingQuote(iterator: HighlighterIterator, offset: Int): CharSequence? {
        if (iterator.tokenType !in RAW_STRINGS || iterator.start != offset - RAW_QUOTE.length) return null
        val document = iterator.document ?: return null
        return if (document.charsSequence.subSequence(iterator.start, offset).contentEquals(RAW_QUOTE)) RAW_QUOTE else null
    }
}

private const val RAW_QUOTE = "\"\"\""
private val RAW_STRINGS = TokenSet.create(MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_MULTILINE_STRING)
private val ESCAPES = TokenSet.create(
    StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN,
    StringEscapesTokenTypes.INVALID_CHARACTER_ESCAPE_TOKEN,
    StringEscapesTokenTypes.INVALID_UNICODE_ESCAPE_TOKEN,
)
