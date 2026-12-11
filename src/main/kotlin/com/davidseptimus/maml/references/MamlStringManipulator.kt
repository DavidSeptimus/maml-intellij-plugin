package com.davidseptimus.maml.references

import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlRawStringLiteral
import com.davidseptimus.maml.lang.psi.MamlStringLiteral
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.openapi.util.TextRange
import com.intellij.psi.AbstractElementManipulator
import com.intellij.util.IncorrectOperationException

/**
 * The content of a string value: inside the quotes of a quoted string, and inside the delimiters of a raw
 * string, after the line break that may follow the opening one. File references edit it when their file is
 * renamed or moved.
 */
class MamlStringManipulator : AbstractElementManipulator<MamlValue>() {

    override fun getRangeInElement(element: MamlValue): TextRange {
        val text = element.text
        return when (element) {
            is MamlStringLiteral -> TextRange(1, text.length - 1)
            is MamlRawStringLiteral -> {
                if (text.length < 6 || !text.endsWith(RAW_DELIMITER)) return TextRange(0, text.length)
                val start = if (text[3] == '\n') 4 else 3
                TextRange(start, maxOf(start, text.length - 3))
            }
            else -> TextRange(0, text.length)
        }
    }

    /**
     * Replaces [range] with [newContent], a decoded value. In a quoted string it is escaped, and the text
     * around it keeps its spelling. A raw string keeps the line break after its opening quotes if it had one, and
     * gets one when the new value needs it, such as a value that starts with a line break. A raw string that cannot
     * hold the result becomes a quoted string.
     */
    override fun handleContentChange(element: MamlValue, range: TextRange, newContent: String): MamlValue {
        val token = element.firstChild
        val text = element.text
        val (type, newText) = when (element) {
            is MamlStringLiteral -> MamlTypes.STRING to range.replace(text, MamlStringUtil.escape(newContent))
            is MamlRawStringLiteral -> {
                val valueRange = getRangeInElement(element)
                val value = text.substring(valueRange.startOffset, maxOf(valueRange.startOffset, range.startOffset)) +
                    newContent + text.substring(minOf(valueRange.endOffset, range.endOffset), valueRange.endOffset)
                // As written: with the line break after the opening quotes if it had one, else without it unless the value
                // needs it (one that starts with a line break or a quote, or is empty).
                val hadLineBreak = valueRange.startOffset > RAW_DELIMITER.length
                val spellings = if (hadLineBreak) listOf("\n") else listOf("", "\n")
                val raw = spellings.map { RAW_DELIMITER + it + value + RAW_DELIMITER }
                    .firstOrNull { MamlStringUtil.rawStringValue(it) == value }
                if (raw != null) MamlTypes.MULTILINE_STRING to raw else MamlTypes.STRING to MamlStringUtil.toQuotedString(value)
            }
            else -> throw IncorrectOperationException("Not a string value: $text")
        }
        return MamlPsiUtil.replaceWithToken(token, type, newText) as MamlValue
    }

    private companion object {
        const val RAW_DELIMITER = "\"\"\""
    }
}
