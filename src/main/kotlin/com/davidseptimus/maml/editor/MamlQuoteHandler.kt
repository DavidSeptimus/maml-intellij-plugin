package com.davidseptimus.maml.editor

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.codeInsight.editorActions.MultiCharQuoteHandler
import com.intellij.codeInsight.editorActions.SimpleTokenSetQuoteHandler
import com.intellij.openapi.editor.highlighter.HighlighterIterator

class MamlQuoteHandler :
    SimpleTokenSetQuoteHandler(MamlTypes.STRING, MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_STRING),
    MultiCharQuoteHandler {

    /** Closes a raw string when the caret is right after the `"""` that opens it. */
    override fun getClosingQuote(iterator: HighlighterIterator, offset: Int): CharSequence? {
        if (iterator.tokenType != MamlTypes.MULTILINE_STRING || iterator.start != offset - RAW_QUOTE.length) return null
        val document = iterator.document ?: return null
        return if (document.charsSequence.subSequence(iterator.start, offset).contentEquals(RAW_QUOTE)) RAW_QUOTE else null
    }
}

private const val RAW_QUOTE = "\"\"\""
