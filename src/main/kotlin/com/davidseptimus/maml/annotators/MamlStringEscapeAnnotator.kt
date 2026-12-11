package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.util.MamlStringUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import java.util.Locale


/**
 * Reports invalid escape sequences in MAML strings, with a message that says what is wrong. The highlighting lexer
 * ([com.davidseptimus.maml.highlighting.MamlHighlightingLexer]) colours escapes; an error keeps the invalid escape
 * colour instead of the default error underline.
 * spec: https://maml.dev/spec/v0.1#string
 */
class MamlStringEscapeAnnotator : Annotator, DumbAware {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        when (element.node.elementType) {
            MamlTypes.STRING, MamlTypes.UNTERMINATED_STRING -> annotateRegularString(element, holder)
        }
    }

    /**
     * Annotates escape sequences in a quoted string, closed or not: an unclosed one runs to the end of its line.
     */
    private fun annotateRegularString(element: PsiElement, holder: AnnotationHolder) {
        val text = element.text
        if (!text.startsWith("\"") || text.length < 2) return

        val closed = element.node.elementType == MamlTypes.STRING
        val content = if (closed) text.substring(1, text.length - 1) else text.substring(1)
        var i = 0

        while (i < content.length) {
            if (MamlStringUtil.isControlCharacter(content[i])) {
                annotateControlCharacter(element, i + 1, holder)
                i++
            } else if (content[i] == '\\' && i + 1 < content.length) {
                // Check if it's a valid escape
                when (val nextChar = content[i + 1]) {
                    !in MamlStringUtil.ESCAPE_CHARS -> {
                        // Invalid escape sequence: the backslash and the character after it, a whole one
                        val length = 1 + Character.charCount(Character.codePointAt(content, i + 1))
                        val startOffset = element.textRange.startOffset + 1 + i // +1 for opening quote

                        // A control character is named by its code, since it shows as nothing
                        val message = if (MamlStringUtil.isControlCharacter(nextChar)) {
                            MamlBundle.message("annotator.invalid.escape.control", codeOf(nextChar))
                        } else {
                            MamlBundle.message("annotator.invalid.escape", content.substring(i, i + length))
                        }
                        val annotation = holder.newAnnotation(HighlightSeverity.ERROR, message)
                            .range(TextRange(startOffset, startOffset + length))
                            .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                        // The fix writes the backslash and the control character as that character's escape
                        if (MamlStringUtil.isControlCharacter(nextChar)) {
                            annotation.withFix(MamlEscapeControlCharacterQuickFix(element, i + 1, withBackslash = true))
                        }
                        annotation.create()

                        i += length
                    }

                    'u' -> i = validateUnicodeScalar(element, content, i, element.textRange.startOffset + 1, holder)

                    else -> i += 2
                }
            } else {
                i++
            }
        }
    }

    /** Reports the control character at [offsetInToken], which the lexer keeps inside the string. */
    private fun annotateControlCharacter(element: PsiElement, offsetInToken: Int, holder: AnnotationHolder) {
        val start = element.textRange.startOffset + offsetInToken
        holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.control.character", codeOf(element.text[offsetInToken])))
            .range(TextRange(start, start + 1))
            .withFix(MamlEscapeControlCharacterQuickFix(element, offsetInToken))
            .create()
    }

    private fun codeOf(c: Char): String = String.format(Locale.ROOT, "U+%04X", c.code)

    /**
     * Validates a unicode scalar escape sequence in the form \u{XXXXXX}
     * where XXXXXX is 1-6 hexadecimal digits representing a valid Unicode code point.
     *
     * @param content The string content being analyzed
     * @param index The current index pointing to the backslash
     * @param contentStartOffset The absolute offset of the string content start (after opening quote)
     * @param holder The annotation holder for reporting errors
     * @return the index after the escape
     */
    private fun validateUnicodeScalar(
        element: PsiElement,
        content: String,
        index: Int,
        contentStartOffset: Int,
        holder: AnnotationHolder
    ): Int {
        val startOffset = contentStartOffset + index

        // Check for opening brace
        if (index + 2 >= content.length || content[index + 2] != '{') {
            val endOffset = startOffset + 2
            val invalidContent = content.substring(index, minOf(index + 2, content.length))
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.missing.open.brace", invalidContent)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return index + 2
        }

        // Find closing brace, but stop at whitespace, a quote, the next escape or a control character (these indicate the
        // escape is malformed; a control character gets its own error). MamlHighlightingLexer stops at the same characters.
        var closingBraceIndex = index + 3
        while (closingBraceIndex < content.length) {
            val ch = content[closingBraceIndex]
            if (ch == '}') {
                break
            }
            if (ch.isWhitespace() || ch == '"' || ch == '\\' || MamlStringUtil.isControlCharacter(ch)) {
                break
            }
            closingBraceIndex++
        }

        // Check if we found a closing brace
        val foundClosingBrace = closingBraceIndex < content.length && content[closingBraceIndex] == '}'

        if (!foundClosingBrace) {
            // No closing brace found - highlight up to where we stopped (not including whitespace/quotes)
            val errorEndOffset = startOffset + (closingBraceIndex - index)
            val invalidContent = content.substring(index, closingBraceIndex)
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.missing.close.brace", invalidContent)
            )
                .range(TextRange(startOffset, errorEndOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex
        }

        // Extract hex digits
        val hexRange = TextRange(index + 3, closingBraceIndex)
        val hexDigits = hexRange.substring(content)
        val escapeLength = closingBraceIndex - index + 1 // \u{...} total length
        val endOffset = startOffset + escapeLength

        // Validate hex digits
        if (hexDigits.isEmpty()) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.empty")
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex + 1
        }

        if (hexDigits.length > 6) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.too.many.digits", hexDigits)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex + 1
        }

        if (!hexDigits.all { it in 'a'..'f' || MamlStringUtil.isEscapeHexDigit(it) }) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.invalid.hex", hexDigits)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex + 1
        }

        // Parse code point value
        val codePoint = hexDigits.toInt(16)

        // Validate Unicode code point range (0x0 to 0x10FFFF)
        if (codePoint > 0x10FFFF) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.code.point.too.large", hexDigits)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex + 1
        }

        // Check for surrogate pair range (0xD800 to 0xDFFF) - invalid in Unicode scalars
        if (codePoint in 0xD800..0xDFFF) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.surrogate", hexDigits)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .create()
            return closingBraceIndex + 1
        }

        // Checked last, so the fix leaves a valid escape
        if (!hexDigits.all(MamlStringUtil::isEscapeHexDigit)) {
            holder.newAnnotation(
                HighlightSeverity.ERROR,
                MamlBundle.message("annotator.invalid.escape.unicode.lowercase.hex", hexDigits)
            )
                .range(TextRange(startOffset, endOffset))
                .textAttributes(MamlTokenAttributes.INVALID_ESCAPE)
                .withFix(MamlUppercaseHexQuickFix(element, hexRange.shiftRight(contentStartOffset - element.textRange.startOffset)))
                .create()
        }

        return closingBraceIndex + 1
    }
}