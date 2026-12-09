package com.davidseptimus.maml.util

/**
 * Utility functions for converting between different string formats in MAML.
 */
object MamlStringUtil {

    /**
     * Decodes the escape sequences (`\"`, `\\`, `\n`, `\r`, `\t`, `\u{X}`) in the content of a quoted string,
     * given without its surrounding quotes. Malformed escapes are kept as written.
     */
    fun unescape(content: String): String {
        if ('\\' !in content) return content
        val result = StringBuilder(content.length)
        var i = 0
        while (i < content.length) {
            val c = content[i]
            if (c != '\\' || i + 1 >= content.length) {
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
                    result.append("\\u")
                }
                else -> result.append(c).append(content[i + 1])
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
                c < ' ' -> result.append("\\u{").append(Integer.toHexString(c.code).uppercase()).append('}')
                else -> result.append(c)
            }
        }
        return result.toString()
    }

    /** Returns the code point of a valid `\u{X}` escape starting at [start] and the index after it, or null. */
    private fun unicodeEscapeAt(content: String, start: Int): Pair<Int, Int>? {
        if (start + 2 >= content.length || content[start + 2] != '{') return null
        val close = content.indexOf('}', start + 3)
        if (close < 0) return null
        val hex = content.substring(start + 3, close)
        if (hex.isEmpty() || hex.length > 6 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        val codePoint = hex.toInt(16)
        if (codePoint > Character.MAX_CODE_POINT || codePoint in Character.MIN_SURROGATE.code..Character.MAX_SURROGATE.code) {
            return null
        }
        return codePoint to close + 1
    }

    /**
     * Converts a single-line quoted string to multiline string format.
     *
     * @param quotedString The string with quotes (e.g., "hello\nworld")
     * @return The multiline string content without triple quotes
     */
    fun quotedToMultilineContent(quotedString: String): String {
        // Remove opening and closing quotes
        val content = quotedString.substring(1, quotedString.length - 1)

        // Unescape escape sequences for multiline
        val result = StringBuilder()
        var i = 0
        while (i < content.length) {
            if (content[i] == '\\' && i + 1 < content.length) {
                when (content[i + 1]) {
                    'n' -> result.append('\n')
                    't' -> result.append('\t')
                    'r' -> result.append('\r')
                    '"' -> result.append('"')
                    '\\' -> result.append('\\')
                    else -> {
                        // Keep unknown escapes as-is
                        result.append(content[i])
                        result.append(content[i + 1])
                    }
                }
                i += 2
            } else {
                result.append(content[i])
                i++
            }
        }
        return result.toString()
    }

    /**
     * Converts a multiline string to single-line quoted string format.
     *
     * @param multilineString The multiline string with triple quotes (e.g., """hello
     * world""")
     * @return The quoted string content without quotes
     */
    fun multilineToQuotedContent(multilineString: String): String {
        // Remove opening and closing triple quotes
        var content = multilineString.substring(3, multilineString.length - 3)

        // strip leading newline if it immediately follows the opening delimiter
        if (content.startsWith('\n')) {
            content = content.substring(1)
        }

        // Escape special characters for single-line string
        val result = StringBuilder()
        for (char in content) {
            when (char) {
                '\\' -> result.append("\\\\")
                '"' -> result.append("\\\"")
                '\n' -> result.append("\\n")
                '\r' -> result.append("\\r")
                '\t' -> result.append("\\t")
                '\b' -> result.append("\\b")
                else -> result.append(char)
            }
        }
        return result.toString()
    }

    /**
     * Wraps content in multiline string triple quotes.
     *
     * @param content The unescaped content
     * @return The full multiline string with triple quotes
     */
    fun wrapInMultilineQuotes(content: String): String {
        return when {
            content.isEmpty() -> "\"\"\"\n\"\"\""  // Empty string requires one newline
            content.contains('\n') -> "\"\"\"\n$content\"\"\""
            else -> "\"\"\"$content\"\"\""
        }
    }

    /**
     * Wraps content in single-line string quotes.
     *
     * @param content The escaped content
     * @return The full quoted string
     */
    fun wrapInQuotes(content: String): String {
        return "\"$content\""
    }
}