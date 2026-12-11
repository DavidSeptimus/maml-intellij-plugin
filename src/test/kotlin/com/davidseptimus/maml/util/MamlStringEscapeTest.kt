package com.davidseptimus.maml.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MamlStringEscapeTest {

    @Test
    fun unescapeDecodesEverySpecEscape() {
        assertEquals("\" \\ \n \r \t ★ 😀", MamlStringUtil.unescape("\\\" \\\\ \\n \\r \\t \\u{2605} \\u{1F600}"))
    }

    @Test
    fun unescapeKeepsMalformedEscapes() {
        val malformed = "\\x \\u \\u{} \\u{1234567} \\u{GG} \\u{263a} \\u{D800} \\u{110000} \\u{12"
        assertEquals(malformed, MamlStringUtil.unescape(malformed))
    }

    @Test
    fun unescapeKeepsTrailingBackslash() {
        assertEquals("end\\", MamlStringUtil.unescape("end\\"))
    }

    @Test
    fun escapeRoundTrips() {
        val text = "quote \" backslash \\ newline \n tab \t cr \r control \u0001 del \u007F star ★"
        val escaped = MamlStringUtil.escape(text)
        assertEquals("quote \\\" backslash \\\\ newline \\n tab \\t cr \\r control \\u{1} del \\u{7F} star ★", escaped)
        assertEquals(text, MamlStringUtil.unescape(escaped))
    }
}
