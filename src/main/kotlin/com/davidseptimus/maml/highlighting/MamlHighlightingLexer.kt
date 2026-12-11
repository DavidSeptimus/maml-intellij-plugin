package com.davidseptimus.maml.highlighting

import com.davidseptimus.maml.lang.MamlLexerAdapter
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.lexer.LayeredLexer
import com.intellij.lexer.StringLiteralLexer
import com.intellij.psi.StringEscapesTokenTypes
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.tree.IElementType

/**
 * The MAML lexer with quoted strings split into text and escape sequences, so that escapes are coloured
 * wherever the syntax highlighter runs: the editor, the colour settings preview, diffs and VCS history.
 * A quoted string with no closing quote is split the same way. Raw strings have no escapes.
 * [com.davidseptimus.maml.annotators.MamlStringEscapeAnnotator] gives the error messages for the invalid ones.
 */
class MamlHighlightingLexer : LayeredLexer(MamlLexerAdapter()) {
    init {
        for (string in listOf(MamlTypes.STRING, MamlTypes.UNTERMINATED_STRING)) {
            registerSelfStoppingLayer(MamlStringLiteralLexer(string), arrayOf(string), IElementType.EMPTY_ARRAY)
        }
    }

    companion object {
        /**
         * The parts of [range], a range in the text of [element] (a key or a string value), that are not escape
         * sequences, in file offsets. Annotations that colour a whole string (a key, a URL) cover only these, so
         * the escapes keep the highlighter's colour.
         */
        fun outsideEscapes(element: PsiElement, range: TextRange = TextRange(0, element.textLength)): List<TextRange> =
            outsideEscapes(element.text, range).map { it.shiftRight(element.textRange.startOffset) }

        private fun outsideEscapes(text: CharSequence, range: TextRange): List<TextRange> {
            if ('\\' !in text) return listOf(range)
            val lexer = MamlHighlightingLexer()
            lexer.start(text)
            val pieces = mutableListOf<TextRange>()
            var start = range.startOffset
            while (lexer.tokenType != null && lexer.tokenStart < range.endOffset) {
                if (lexer.tokenType in StringEscapesTokenTypes.STRING_LITERAL_ESCAPES && lexer.tokenEnd > start) {
                    if (lexer.tokenStart > start) pieces += TextRange(start, lexer.tokenStart)
                    start = lexer.tokenEnd
                }
                lexer.advance()
            }
            if (range.endOffset > start) pieces += TextRange(start, range.endOffset)
            return pieces
        }
    }
}

/** Splits a token of type [string], a closed or an unclosed quoted string; the text between escapes keeps that type. */
private class MamlStringLiteralLexer(string: IElementType) : StringLiteralLexer('"', string, false, null, false, false) {

    override fun getTokenType(): IElementType? {
        val type = super.getTokenType()
        // The platform also accepts \b, \f and \'; MAML does not. A \u escape is checked on its own.
        if (type == StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN && myBuffer[myStart + 1] !in MamlStringUtil.ESCAPE_CHARS) {
            return StringEscapesTokenTypes.INVALID_CHARACTER_ESCAPE_TOKEN
        }
        return type
    }

    override fun getUnicodeEscapeSequenceType(): IElementType {
        val escape = MamlStringUtil.unicodeEscapeAt(myBuffer.subSequence(myStart, myEnd), 0)
        return if (escape?.second == myEnd - myStart) {
            StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN
        } else {
            StringEscapesTokenTypes.INVALID_UNICODE_ESCAPE_TOKEN
        }
    }

    /** A character outside the BMP after a backslash is one escape (an invalid one), not half of one. */
    override fun locateAdditionalEscapeSequence(start: Int, indexOfCharAfterSlash: Int): Int =
        if (Character.isHighSurrogate(myBuffer[indexOfCharAfterSlash]) && indexOfCharAfterSlash + 1 < myBufferEnd &&
            Character.isLowSurrogate(myBuffer[indexOfCharAfterSlash + 1])
        ) indexOfCharAfterSlash + 2 else -1

    /** [i] is the index of the `u`. */
    override fun locateUnicodeEscapeSequence(start: Int, i: Int): Int {
        if (i + 1 >= myBufferEnd || myBuffer[i + 1] != '{') return i + 1
        var end = i + 2
        while (end < myBufferEnd) {
            val c = myBuffer[end]
            if (c == '}') return end + 1
            if (c.isWhitespace() || c == '"' || c == '\\' || MamlStringUtil.isControlCharacter(c)) return end
            end++
        }
        return end
    }
}
