package com.davidseptimus.maml.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Values of quoted and raw string tokens, and the tokens that spell a value exactly (INT-3).
 */
class MamlStringUtilTest {

    @Test
    fun quotedStringValueDecodesEverySpecEscape() {
        assertEquals("say \"hi\" \\ \n \r \t ★", MamlStringUtil.quotedStringValue("\"say \\\"hi\\\" \\\\ \\n \\r \\t \\u{2605}\""))
        assertEquals("", MamlStringUtil.quotedStringValue("\"\""))
    }

    @Test
    fun quotedStringValueRejectsReservedAndMalformedEscapes() {
        for (escape in listOf("\\b", "\\f", "\\x", "\\u", "\\u{}", "\\u{263a}", "\\u{D800}", "\\u{110000}", "\\u{1234567}", "\\u{12")) {
            assertNull(escape, MamlStringUtil.quotedStringValue("\"a${escape}b\""))
        }
    }

    // Every MAML parser rejects a control character or DEL written as itself in a quoted string.
    @Test
    fun quotedStringValueRejectsControlCharactersAndDel() {
        for (c in listOf('\u0000', '\u0001', '\t', '\u001F', '\u007F')) {
            assertNull("U+%04X".format(c.code), MamlStringUtil.quotedStringValue("\"a${c}b\""))
        }
    }

    @Test
    fun rawStringValueDropsOnlyTheNewlineAfterTheOpeningDelimiter() {
        assertEquals("hello", MamlStringUtil.rawStringValue("\"\"\"hello\"\"\""))
        assertEquals("hello", MamlStringUtil.rawStringValue("\"\"\"\nhello\"\"\""))
        assertEquals("", MamlStringUtil.rawStringValue("\"\"\"\n\"\"\""))
        assertEquals("\n", MamlStringUtil.rawStringValue("\"\"\"\n\n\"\"\""))
        assertEquals("a\n", MamlStringUtil.rawStringValue("\"\"\"\na\n\"\"\""))
    }

    @Test
    fun rawStringValueKeepsBackslashesAndInnerQuotes() {
        assertEquals("C:\\temp\\ \\n \\u{2605}", MamlStringUtil.rawStringValue("\"\"\"C:\\temp\\ \\n \\u{2605}\"\"\""))
        assertEquals("say \"\"hi\"\" ok", MamlStringUtil.rawStringValue("\"\"\"say \"\"hi\"\" ok\"\"\""))
    }

    @Test
    fun rawStringValueRejectsInvalidRawStrings() {
        assertNull("empty", MamlStringUtil.rawStringValue("\"\"\"\"\"\""))
        assertNull("unterminated", MamlStringUtil.rawStringValue("\"\"\"abc"))
        assertNull("starts with a quote", MamlStringUtil.rawStringValue("\"\"\"\"a\"\"\""))
        assertNull("control character", MamlStringUtil.rawStringValue("\"\"\"a\u0001b\"\"\""))
        assertNull("carriage return", MamlStringUtil.rawStringValue("\"\"\"a\rb\"\"\""))
        assertNull("delete", MamlStringUtil.rawStringValue("\"\"\"a\u007Fb\"\"\""))
    }

    @Test
    fun toRawStringSpellsTheValueExactly() {
        assertEquals("\"\"\"hello\"\"\"", MamlStringUtil.toRawString("hello"))
        assertEquals("\"\"\"\n\"\"\"", MamlStringUtil.toRawString(""))
        assertEquals("\"\"\"\nline1\nline2\"\"\"", MamlStringUtil.toRawString("line1\nline2"))
        assertEquals("\"\"\"\n\nlead\"\"\"", MamlStringUtil.toRawString("\nlead"))
        assertEquals("\"\"\"\n\"quoted\" start\"\"\"", MamlStringUtil.toRawString("\"quoted\" start"))
        assertEquals("\"\"\"tab\there ★ 😀\"\"\"", MamlStringUtil.toRawString("tab\there ★ 😀"))
    }

    @Test
    fun toRawStringRejectsValuesNoRawStringCanHold() {
        assertNull("ends with a quote", MamlStringUtil.toRawString("say \"hi\""))
        assertNull("three quotes", MamlStringUtil.toRawString("a\"\"\"b"))
        assertNull("carriage return", MamlStringUtil.toRawString("a\rb"))
        assertNull("control character", MamlStringUtil.toRawString("a\u0008b"))
        assertNull("delete", MamlStringUtil.toRawString("a\u007Fb"))
        assertNull("lone surrogate", MamlStringUtil.toRawString("a\uD800b"))
    }

    @Test
    fun toQuotedStringEscapesWithoutReservedEscapes() {
        assertEquals("\"a\\u{8}b\\u{C}c\"", MamlStringUtil.toQuotedString("a\bb\u000Cc"))
        assertEquals("\"say \\\"hi\\\"\\n\\\\\"", MamlStringUtil.toQuotedString("say \"hi\"\n\\"))
    }

    @Test
    fun everyConversionRoundTrips() {
        val values = listOf("", "hello", "\n", "\nlead", "line1\nline2\n", "tab\tx", "C:\\temp\\", "\"q\" mid", "★ 😀", "a\"\"b")
        for (value in values) {
            val raw = MamlStringUtil.toRawString(value) ?: error("no raw string for '$value'")
            assertEquals(value, MamlStringUtil.rawStringValue(raw))
            assertEquals(value, MamlStringUtil.quotedStringValue(MamlStringUtil.toQuotedString(value)))
        }
    }
}
