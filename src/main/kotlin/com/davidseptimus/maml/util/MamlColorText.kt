package com.davidseptimus.maml.util

import java.awt.Color
import java.util.Locale
import kotlin.math.roundToInt

/**
 * A CSS-like colour written in a string value: `#RGB`, `#RRGGBB`, `#RRGGBBAA`, `rgb(r, g, b)` or `rgba(r, g, b, a)`.
 *
 * [format] writes a colour back in the same notation, with the same letter case and the same spacing after commas,
 * so editing a colour keeps how it was written. A colour with transparency moves to the notation's alpha form
 * rather than losing its alpha. Numbers use [Locale.ROOT].
 */
class MamlColorText private constructor(
    val color: Color,
    private val notation: Notation,
    private val upperCase: Boolean,
    private val separator: String = ", ",
) {

    private enum class Notation { HEX3, HEX6, HEX8, RGB, RGBA }

    fun format(newColor: Color): String {
        val opaque = newColor.alpha == 255
        return when (notation) {
            Notation.RGB, Notation.RGBA -> {
                val channels = listOf(newColor.red, newColor.green, newColor.blue).map(Int::toString)
                val (name, arguments) = if (notation == Notation.RGB && opaque) {
                    "rgb" to channels
                } else {
                    "rgba" to channels + alpha(newColor.alpha)
                }
                (if (upperCase) name.uppercase(Locale.ROOT) else name) + arguments.joinToString(separator, "(", ")")
            }

            Notation.HEX3, Notation.HEX6, Notation.HEX8 -> {
                val channels = listOf(newColor.red, newColor.green, newColor.blue)
                val hex = when {
                    notation == Notation.HEX3 && opaque && channels.all { it % 17 == 0 } ->
                        channels.joinToString("") { (it / 17).toString(16) }
                    notation != Notation.HEX8 && opaque -> channels.joinToString("") { hexByte(it) }
                    else -> (channels + newColor.alpha).joinToString("") { hexByte(it) }
                }
                "#" + if (upperCase) hex.uppercase(Locale.ROOT) else hex
            }
        }
    }

    companion object {
        private val HEX = Regex("#([0-9A-Fa-f]{3}|[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})")
        private val RGB = Regex("""rgb\s*\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)""", RegexOption.IGNORE_CASE)
        private val RGBA = Regex(
            """rgba\s*\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(0|1|0?\.\d+|1\.0+)\s*\)""",
            RegexOption.IGNORE_CASE,
        )
        private val SPACE_AFTER_COMMA = Regex(""",\s""")

        /** Parses a string value's text, without quotes, or returns null when it is not a colour. */
        fun parse(text: String): MamlColorText? {
            HEX.matchEntire(text)?.let { match ->
                val hex = match.groupValues[1]
                val upperCase = hex.any { it in 'A'..'F' }
                return when (hex.length) {
                    3 -> {
                        val (r, g, b) = hex.map { "$it$it".toInt(16) }
                        MamlColorText(Color(r, g, b), Notation.HEX3, upperCase)
                    }
                    6 -> MamlColorText(Color(hex.toInt(16)), Notation.HEX6, upperCase)
                    else -> {
                        val argb = hex.substring(0, 6).toInt(16) or (hex.substring(6).toInt(16) shl 24)
                        MamlColorText(Color(argb, true), Notation.HEX8, upperCase)
                    }
                }
            }
            val upperCase = text.startsWith("RGB")
            val separator = if (SPACE_AFTER_COMMA.containsMatchIn(text)) ", " else ","
            RGB.matchEntire(text)?.let { match ->
                val (r, g, b) = channels(match) ?: return null
                return MamlColorText(Color(r, g, b), Notation.RGB, upperCase, separator)
            }
            RGBA.matchEntire(text)?.let { match ->
                val (r, g, b) = channels(match) ?: return null
                val alpha = (match.groupValues[4].toDouble() * 255).roundToInt()
                return MamlColorText(Color(r, g, b, alpha), Notation.RGBA, upperCase, separator)
            }
            return null
        }

        private fun channels(match: MatchResult): List<Int>? =
            match.groupValues.subList(1, 4).map { it.toInt() }.takeIf { channels -> channels.all { it in 0..255 } }

        private fun hexByte(value: Int): String = value.toString(16).padStart(2, '0')

        /** The shortest decimal alpha, up to three places, that reads back as the same 0-255 value. */
        private fun alpha(value: Int): String {
            if (value == 0) return "0"
            if (value == 255) return "1"
            val exact = value / 255.0
            for (places in 1..3) {
                val text = String.format(Locale.ROOT, "%.${places}f", exact)
                if ((text.toDouble() * 255).roundToInt() == value) return text.trimEnd('0')
            }
            error("three decimal places always identify one of 256 alpha values")
        }
    }
}
