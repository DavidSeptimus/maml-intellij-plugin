package com.davidseptimus.maml.util

/**
 * Decoding and encoding of MAML quoted and raw string values.
 */
object MamlStringUtil {

    /** The characters that may follow a backslash in a quoted string: `\"`, `\\`, `\n`, `\r`, `\t` and `\u{X}`. */
    const val ESCAPE_CHARS = "\"\\nrtu"

    /**
     * Decodes the escape sequences (`\"`, `\\`, `\n`, `\r`, `\t`, `\u{X}`) in the content of a quoted string,
     * given without its surrounding quotes. Malformed escapes are kept as written.
     */
    fun unescape(content: String): String = decode(content, strict = false)!!

    /**
     * The value of a quoted string token, quotes included, or null when it uses an escape the spec reserves
     * (such as `\b`), a `\u{X}` that is not a Unicode scalar value, or a control character ([isControlCharacter]).
     */
    fun quotedStringValue(token: String): String? {
        if (token.length < 2 || !token.startsWith('"') || !token.endsWith('"')) return null
        return decode(token.substring(1, token.length - 1), strict = true)
    }

    private fun decode(content: String, strict: Boolean): String? {
        if ('\\' !in content && !(strict && content.any(::isControlCharacter))) return content
        val result = StringBuilder(content.length)
        var i = 0
        while (i < content.length) {
            val c = content[i]
            if (c != '\\') {
                if (strict && isControlCharacter(c)) return null
                result.append(c)
                i++
                continue
            }
            if (i + 1 >= content.length) {
                if (strict) return null
                result.append(c)
                i++
                continue
            }
            when (content[i + 1]) {
                '"' -> result.append('"')
                '\\' -> result.append('\\')
                'n' -> result.append('\n')
                'r' -> result.append('\r')
                't' -> result.append('\t')
                'u' -> {
                    val codePoint = unicodeEscapeAt(content, i)
                    if (codePoint != null) {
                        result.appendCodePoint(codePoint.first)
                        i = codePoint.second
                        continue
                    }
                    if (strict) return null
                    result.append("\\u")
                }
                else -> {
                    if (strict) return null
                    result.append(c).append(content[i + 1])
                }
            }
            i += 2
        }
        return result.toString()
    }

    /**
     * Escapes text for use inside a quoted string, the inverse of [unescape].
     */
    fun escape(text: String): String {
        val result = StringBuilder(text.length)
        for (c in text) {
            when {
                c == '"' -> result.append("\\\"")
                c == '\\' -> result.append("\\\\")
                c == '\n' -> result.append("\\n")
                c == '\r' -> result.append("\\r")
                c == '\t' -> result.append("\\t")
                isControlCharacter(c) -> result.append("\\u{").append(Integer.toHexString(c.code).uppercase()).append('}')
                else -> result.append(c)
            }
        }
        return result.toString()
    }

    /** A quoted string token whose value is [value]. */
    fun toQuotedString(value: String): String = "\"" + escape(value) + "\""

    /**
     * The value of a raw string token, delimiters included, or null when the token is not a valid raw string:
     * unterminated, empty, starting with a quote, or holding a character the spec does not allow
     * (a control character other than tab and line feed, a lone carriage return, or a lone surrogate).
     * A line feed right after the opening delimiter is not part of the value.
     */
    fun rawStringValue(token: String): String? {
        if (token.length < 7 || !token.startsWith(RAW_DELIMITER) || !token.endsWith(RAW_DELIMITER)) return null
        val body = token.substring(3, token.length - 3)
        if (body.startsWith('"') || body.endsWith('"') || RAW_DELIMITER in body || !isRawContent(body)) return null
        return body.removePrefix("\n")
    }

    /**
     * A raw string token whose value is exactly [value], or null when no raw string has that value:
     * it contains three quotes in a row, ends with a quote, or holds a character a raw string cannot.
     */
    fun toRawString(value: String): String? {
        if (RAW_DELIMITER in value || value.endsWith('"') || !isRawContent(value)) return null
        val leadingNewline = value.isEmpty() || '\n' in value || value.startsWith('"')
        return RAW_DELIMITER + (if (leadingNewline) "\n" else "") + value + RAW_DELIMITER
    }

    /** True when every character is a raw string `literal-char` or a quote. */
    private fun isRawContent(text: String): Boolean {
        var i = 0
        while (i < text.length) {
            val codePoint = text.codePointAt(i)
            val allowed = codePoint == '\t'.code || codePoint == '\n'.code || codePoint in 0x20..0x7E ||
                codePoint >= 0x80 && codePoint !in Character.MIN_SURROGATE.code..Character.MAX_SURROGATE.code
            if (!allowed) return false
            i += Character.charCount(codePoint)
        }
        return true
    }

    /**
     * Whether [c] may not appear as itself in a quoted string: a control character (U+0000 to U+001F) or DEL
     * (U+007F). It must be written as an escape, as every MAML parser requires.
     */
    fun isControlCharacter(c: Char): Boolean = c < ' ' || c == '\u007F'

    fun isEscapeHexDigit(c: Char): Boolean = c in '0'..'9' || c in 'A'..'F'

    /** Returns the code point of a valid `\u{X}` escape starting at [start] and the index after it, or null. */
    fun unicodeEscapeAt(content: CharSequence, start: Int): Pair<Int, Int>? {
        if (start + 2 >= content.length || content[start + 2] != '{') return null
        val close = content.indexOf('}', start + 3)
        if (close < 0) return null
        val hex = content.substring(start + 3, close)
        if (hex.isEmpty() || hex.length > 6 || !hex.all(::isEscapeHexDigit)) return null
        val codePoint = hex.toInt(16)
        if (codePoint > Character.MAX_CODE_POINT || codePoint in Character.MIN_SURROGATE.code..Character.MAX_SURROGATE.code) {
            return null
        }
        return codePoint to close + 1
    }

    private const val RAW_DELIMITER = "\"\"\""
}
