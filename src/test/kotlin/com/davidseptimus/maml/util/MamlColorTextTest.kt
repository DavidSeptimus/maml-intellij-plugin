package com.davidseptimus.maml.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.awt.Color
import java.util.Locale

/**
 * Colour values parse and format in their own notation, in any default locale (ANN-1).
 */
class MamlColorTextTest {

    private lateinit var defaultLocale: Locale

    @Before
    fun useACommaDecimalLocale() {
        defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun parsesEveryNotation() {
        assertEquals(Color(0x11, 0x22, 0x33), color("#123"))
        assertEquals(Color(0x11, 0x22, 0x33), color("#112233"))
        assertEquals(Color(0x11, 0x22, 0x33, 0x80), color("#11223380"))
        assertEquals(Color(17, 34, 51), color("rgb(17, 34, 51)"))
        assertEquals(Color(17, 34, 51, 128), color("rgba(17,34,51,0.5)"))
        assertEquals(Color(17, 34, 51, 128), color("RGBA( 17 , 34 , 51 , .5 )"))
    }

    @Test
    fun rejectsNonColours() {
        for (text in listOf("#12", "#12345", "#GGGGGG", "rgb(256, 0, 0)", "rgba(1, 2, 3, 1.5)", "rgba(1, 2, 3, 0,5)", "red")) {
            assertNull(text, MamlColorText.parse(text))
        }
    }

    @Test
    fun everyNotationRoundTrips() {
        for (text in listOf("#abc", "#ABC", "#a1b2c3", "#A1B2C3", "#a1b2c380", "#A1B2C300", "rgb(1, 2, 3)", "rgba(1, 2, 3, 0.5)", "rgba(1, 2, 3, 0)", "rgba(1, 2, 3, 1)", "RGB(1,2,3)", "rgba(1,2,3,0.5)", "RGBA(1, 2, 3, 0.5)")) {
            val parsed = MamlColorText.parse(text) ?: error("not a colour: $text")
            assertEquals(text, parsed.format(parsed.color))
        }
    }

    @Test
    fun everyAlphaRoundTripsThroughRgba() {
        val parsed = MamlColorText.parse("rgba(0, 0, 0, 0.5)")!!
        for (alpha in 0..255) {
            val written = parsed.format(Color(10, 20, 30, alpha))
            assertEquals(written, Color(10, 20, 30, alpha), MamlColorText.parse(written)?.color)
        }
    }

    @Test
    fun alphaIsWrittenWithADecimalPoint() {
        assertEquals("rgba(17, 34, 51, 0.5)", format("rgba(0, 0, 0, 1)", Color(17, 34, 51, 128)))
        assertEquals("rgba(17, 34, 51, 0.004)", format("rgba(0, 0, 0, 1)", Color(17, 34, 51, 1)))
    }

    @Test
    fun transparencyMovesToTheAlphaForm() {
        assertEquals("#11223380", format("#112233", Color(0x11, 0x22, 0x33, 0x80)))
        assertEquals("#11223380", format("#123", Color(0x11, 0x22, 0x33, 0x80)))
        assertEquals("rgba(17, 34, 51, 0.5)", format("rgb(0, 0, 0)", Color(17, 34, 51, 128)))
    }

    @Test
    fun functionKeepsItsCaseAndSpacing() {
        assertEquals("RGB(4,5,6)", format("RGB( 1 ,2,3 )", Color(4, 5, 6)))
        assertEquals("RGBA(4, 5, 6, 0.5)", format("RGB(1, 2, 3)", Color(4, 5, 6, 128)))
    }

    @Test
    fun hexKeepsItsLengthAndCase() {
        assertEquals("#456", format("#123", Color(0x44, 0x55, 0x66)))
        assertEquals("#445566", format("#112233", Color(0x44, 0x55, 0x66)))
        assertEquals("#445566FF", format("#112233AA", Color(0x44, 0x55, 0x66)))
        assertEquals("#4455AB", format("#ABC", Color(0x44, 0x55, 0xAB)))
    }

    private fun color(text: String): Color? = MamlColorText.parse(text)?.color

    private fun format(original: String, color: Color): String = MamlColorText.parse(original)!!.format(color)
}
