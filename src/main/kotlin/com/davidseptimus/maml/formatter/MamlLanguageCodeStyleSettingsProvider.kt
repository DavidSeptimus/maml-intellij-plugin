package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlLanguage
import com.intellij.application.options.CodeStyleAbstractConfigurable
import com.intellij.application.options.CodeStyleAbstractPanel
import com.intellij.application.options.IndentOptionsEditor
import com.intellij.application.options.SmartIndentOptionsEditor
import com.intellij.application.options.TabbedLanguageCodeStylePanel
import com.intellij.application.options.codeStyle.properties.CodeStyleFieldAccessor
import com.intellij.application.options.codeStyle.properties.MagicIntegerConstAccessor
import com.intellij.lang.Language
import com.intellij.psi.codeStyle.*
import java.lang.reflect.Field

/** The MAML code style: its settings page, its options and their previews, and its `.editorconfig` names. */
class MamlLanguageCodeStyleSettingsProvider : LanguageCodeStyleSettingsProvider() {

    override fun getLanguage(): Language = MamlLanguage

    override fun createCustomSettings(settings: CodeStyleSettings): CustomCodeStyleSettings =
        MamlCodeStyleSettings(settings)

    override fun createConfigurable(
        baseSettings: CodeStyleSettings,
        modelSettings: CodeStyleSettings,
    ): CodeStyleConfigurable =
        object : CodeStyleAbstractConfigurable(baseSettings, modelSettings, configurableDisplayName) {
            override fun createPanel(settings: CodeStyleSettings): CodeStyleAbstractPanel =
                object : TabbedLanguageCodeStylePanel(MamlLanguage, currentSettings, settings) {
                    override fun initTabs(settings: CodeStyleSettings) {
                        addIndentOptionsTab(settings)
                        addSpacesTab(settings)
                        addBlankLinesTab(settings)
                        addWrappingAndBracesTab(settings)
                    }
                }
        }

    override fun customizeSettings(consumer: CodeStyleSettingsCustomizable, settingsType: SettingsType) {
        val groups = CodeStyleSettingsCustomizableOptions.getInstance()

        when (settingsType) {
            SettingsType.SPACING_SETTINGS -> {
                consumer.showStandardOptions(
                    "SPACE_WITHIN_BRACKETS",
                    "SPACE_WITHIN_BRACES",
                    "SPACE_AFTER_COMMA",
                    "SPACE_BEFORE_COMMA"
                )
                consumer.renameStandardOption("SPACE_WITHIN_BRACES", MamlBundle.message("formatter.space_within_braces.label"))
                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "SPACE_BEFORE_COLON",
                    MamlBundle.message("formatter.space_before_colon.label"),
                    groups.SPACES_OTHER
                )
                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "SPACE_AFTER_COLON",
                    MamlBundle.message("formatter.space_after_colon.label"),
                    groups.SPACES_OTHER
                )
            }

            SettingsType.BLANK_LINES_SETTINGS -> {
                consumer.showStandardOptions("KEEP_BLANK_LINES_IN_CODE")
            }

            SettingsType.WRAPPING_AND_BRACES_SETTINGS -> {
                consumer.showStandardOptions(
                    "RIGHT_MARGIN",
                    "WRAP_ON_TYPING",
                    "KEEP_LINE_BREAKS",
                    "WRAP_LONG_LINES"
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "KEEP_TRAILING_COMMA",
                    MamlBundle.message("formatter.trailing_comma.label"),
                    groups.WRAPPING_KEEP
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "ARRAY_WRAPPING",
                    MamlBundle.message("formatter.wrapping_arrays.label"),
                    null,
                    groups.WRAP_OPTIONS,
                    CodeStyleSettingsCustomizable.WRAP_VALUES
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "OBJECT_WRAPPING",
                    MamlBundle.message("formatter.objects.label"),
                    null,
                    groups.WRAP_OPTIONS,
                    CodeStyleSettingsCustomizable.WRAP_VALUES
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "PROPERTY_ALIGNMENT",
                    MamlBundle.message("formatter.align.properties.caption"),
                    MamlBundle.message("formatter.objects.label"),
                    ALIGN_OPTIONS,
                    ALIGN_VALUES
                )

                // The Spaces tab shows only yes-or-no options, so this three-way one stays here.
                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "SPACE_AFTER_COMMENT_HASH",
                    MamlBundle.message("formatter.space_after_comment_hash.label"),
                    groups.WRAPPING_COMMENTS,
                    COMMENT_HASH_OPTIONS,
                    COMMENT_HASH_VALUES
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "REMOVE_COMMAS",
                    MamlBundle.message("formatter.wrapping_remove_commas.label"),
                    MamlBundle.message("formatter.wrapping.other_group.label")
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "KEY_QUOTING_STYLE",
                    MamlBundle.message("formatter.key_quoting.label"),
                    MamlBundle.message("formatter.wrapping.other_group.label"),
                    KEY_QUOTING_OPTIONS,
                    KEY_QUOTING_VALUES
                )

                consumer.showCustomOption(
                    MamlCodeStyleSettings::class.java,
                    "WRAP_MULTILINE_STRINGS",
                    MamlBundle.message("formatter.wrap_multiline_strings.label"),
                    MamlBundle.message("formatter.wrapping.other_group.label"),
                )
            }

            else -> {}
        }
    }

    override fun getIndentOptionsEditor(): IndentOptionsEditor = SmartIndentOptionsEditor()

    /** Each tab shows a sample where its options make a visible difference. */
    override fun getCodeSample(settingsType: SettingsType): String = when (settingsType) {
        SettingsType.INDENT_SETTINGS -> INDENT_SAMPLE
        SettingsType.SPACING_SETTINGS -> SPACING_SAMPLE
        SettingsType.BLANK_LINES_SETTINGS -> BLANK_LINES_SAMPLE
        else -> WRAPPING_SAMPLE
    }

    override fun customizeDefaults(
        commonSettings: CommonCodeStyleSettings,
        indentOptions: CommonCodeStyleSettings.IndentOptions
    ) {
        // Blank lines keep the platform default (2): entries without commas follow that option too, and stripping
        // every blank line would undo the grouping of hand-written config files.
        indentOptions.INDENT_SIZE = 2
    }

    /** Options stored as numbers are written to `.editorconfig` by name. */
    override fun getAccessor(codeStyleObject: Any, field: Field): CodeStyleFieldAccessor<*, *>? {
        if (codeStyleObject !is MamlCodeStyleSettings) return null
        return when (field.name) {
            "PROPERTY_ALIGNMENT" -> MagicIntegerConstAccessor(
                codeStyleObject,
                field,
                ALIGN_VALUES,
                arrayOf("do_not_align", "align_on_value", "align_on_colon")
            )

            "KEY_QUOTING_STYLE" -> MagicIntegerConstAccessor(
                codeStyleObject,
                field,
                KEY_QUOTING_VALUES,
                arrayOf("do_not_modify", "remove_quotes", "add_quotes")
            )

            // Earlier versions wrote this one as a number, so a number is still read.
            "SPACE_AFTER_COMMENT_HASH" -> object : MagicIntegerConstAccessor(
                codeStyleObject,
                field,
                COMMENT_HASH_VALUES,
                COMMENT_HASH_NAMES
            ) {
                override fun parseString(string: String): String? =
                    string.toIntOrNull()?.let { COMMENT_HASH_NAMES.getOrNull(COMMENT_HASH_VALUES.indexOf(it)) } ?: string
            }

            else -> null
        }
    }
}

private val ALIGN_OPTIONS = MamlCodeStyleSettings.PropertyAlignment.entries.map { it.description }.toTypedArray()
private val ALIGN_VALUES = MamlCodeStyleSettings.PropertyAlignment.entries.map { it.id }.toIntArray()

private val KEY_QUOTING_OPTIONS = MamlCodeStyleSettings.KeyQuotingStyle.entries.map { it.description }.toTypedArray()
private val KEY_QUOTING_VALUES = MamlCodeStyleSettings.KeyQuotingStyle.entries.map { it.id }.toIntArray()

private val COMMENT_HASH_OPTIONS = CommentHashSpaceOptions.entries.map { MamlBundle.message(it.key) }.toTypedArray()
private val COMMENT_HASH_VALUES = CommentHashSpaceOptions.entries.map { it.id }.toIntArray()
private val COMMENT_HASH_NAMES = arrayOf("any", "at_least_one", "exactly_one")

private val INDENT_SAMPLE = """
    {
      server: {
        host: "localhost"
        ports: [
          8080
          8443
        ]
      }
      text: ""${'"'}
        Raw string lines
        keep their indentation
      ""${'"'}
    }
""".trimIndent()

private val SPACING_SAMPLE = """
    {
      name: "maml", version: 2
      ports: [80, 443]
      limits: {cpu: 2, memory: "1G"}
      empty: {}
    }
""".trimIndent()

private val BLANK_LINES_SAMPLE = """
    {
      name: "maml"


      version: 2,



      tags: [
        "config"

        "format"
      ]

      # A comment after a blank line
      enabled: true
    }
""".trimIndent()

private val WRAPPING_SAMPLE = """
    #A comment
    {
      "quoted": "a key that needs no quotes",
      "needs quotes": "a key with a space",
      numbers: [1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 377, 610, 987, 1597, 2584, 4181,],
      object: {first: "one", second: "two", third: "three", fourth: "four", fifth: "five",},
      text: ""${'"'}
        A raw string
      ""${'"'}
    }
""".trimIndent()
