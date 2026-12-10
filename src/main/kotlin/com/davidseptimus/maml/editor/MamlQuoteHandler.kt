package com.davidseptimus.maml.editor

import com.davidseptimus.maml.lang.STRING_LITERALS
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.codeInsight.editorActions.MultiCharQuoteHandler
import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler
import com.intellij.openapi.editor.highlighter.HighlighterIterator
import com.intellij.psi.tree.TokenSet

class MamlQuoteHandler :
    SimpleTokenSetQuoteHandler(STRING_LITERALS),
    MultiCharQuoteHandler {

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
