package com.davidseptimus.maml.highlighting

import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.CodeInsightColors.HYPERLINK_ATTRIBUTES
import com.intellij.openapi.editor.colors.TextAttributesKey

object MamlTokenAttributes {
    val BRACES = TextAttributesKey.createTextAttributesKey("MAML_BRACES", DefaultLanguageHighlighterColors.BRACES)
    val BRACKETS = TextAttributesKey.createTextAttributesKey("MAML_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS)
    val COMMA = TextAttributesKey.createTextAttributesKey("MAML_COMMA", DefaultLanguageHighlighterColors.COMMA)
    val COLON = TextAttributesKey.createTextAttributesKey("MAML_COLON", DefaultLanguageHighlighterColors.SEMICOLON)

    val STRING = TextAttributesKey.createTextAttributesKey("MAML_STRING", DefaultLanguageHighlighterColors.STRING)
    val MULTILINE_STRING =
        TextAttributesKey.createTextAttributesKey("MAML_MULTILINE_STRING", STRING)
    val NUMBER = TextAttributesKey.createTextAttributesKey("MAML_NUMBER", DefaultLanguageHighlighterColors.NUMBER)
    val KEYWORD = TextAttributesKey.createTextAttributesKey("MAML_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD)

    val IDENTIFIER =
        TextAttributesKey.createTextAttributesKey("MAML_IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER)

    /** Unquoted keys. Falls back to INSTANCE_FIELD, as `JSON.PROPERTY_KEY` does. */
    val KEY = TextAttributesKey.createTextAttributesKey("MAML_UNQUOTED_KEY", DefaultLanguageHighlighterColors.INSTANCE_FIELD)

    /**
     * Quoted keys. Keeps the `MAML_KEY` external name that quoted keys have always used, so colour schemes that
     * customised it keep their colour; otherwise it inherits from [KEY].
     */
    val QUOTED_KEY = TextAttributesKey.createTextAttributesKey("MAML_KEY", KEY)

    val COMMENT =
        TextAttributesKey.createTextAttributesKey("MAML_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT)

    val BAD_CHARACTER = TextAttributesKey.createTextAttributesKey("MAML_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER)

    val VALID_ESCAPE = TextAttributesKey.createTextAttributesKey(
        "MAML_VALID_ESCAPE",
        DefaultLanguageHighlighterColors.VALID_STRING_ESCAPE
    )

    val INVALID_ESCAPE = TextAttributesKey.createTextAttributesKey(
        "MAML_INVALID_ESCAPE",
        DefaultLanguageHighlighterColors.INVALID_STRING_ESCAPE
    )

    val URL = TextAttributesKey.createTextAttributesKey(
        "MAML_URL",
        HYPERLINK_ATTRIBUTES
    )

    val FILE_PATH = TextAttributesKey.createTextAttributesKey(
        "MAML_FILE_PATH",
        DefaultLanguageHighlighterColors.INSTANCE_FIELD
    )
}
