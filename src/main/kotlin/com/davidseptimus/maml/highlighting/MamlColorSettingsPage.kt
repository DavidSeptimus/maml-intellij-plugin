package com.davidseptimus.maml.highlighting

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.MamlIcons
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.ColorSettingsPage
import javax.swing.Icon

class MamlColorSettingsPage : ColorSettingsPage {
    override fun getAttributeDescriptors(): Array<AttributesDescriptor> = DESCRIPTORS

    override fun getColorDescriptors(): Array<ColorDescriptor> = ColorDescriptor.EMPTY_ARRAY

    override fun getDisplayName(): String = MamlBundle.message("color.settings.display.name")

    override fun getIcon(): Icon = MamlIcons.FILE

    override fun getHighlighter(): SyntaxHighlighter = MamlSyntaxHighlighter()

    override fun getDemoText(): String = DEMO_TEXT

    override fun getAdditionalHighlightingTagToDescriptorMap(): Map<String, TextAttributesKey> = ADDITIONAL_TAGS
}

// Annotators do not run on this page, so everything they colour is marked with a tag.
internal val ADDITIONAL_TAGS: Map<String, TextAttributesKey> = mapOf(
    "key" to MamlTokenAttributes.KEY,
    "quotedKey" to MamlTokenAttributes.QUOTED_KEY,
    "escape" to MamlTokenAttributes.VALID_ESCAPE,
    "invalidEscape" to MamlTokenAttributes.INVALID_ESCAPE,
    "url" to MamlTokenAttributes.URL,
    "filepath" to MamlTokenAttributes.FILE_PATH,
)

internal val DEMO_TEXT: String = """
    # MAML configuration file
    {
      # Unquoted and quoted keys
      <key>project</key>: "MAML Demo"
      <quotedKey>"display name"</quotedKey>: "Quoted key example"

      # Numbers, keywords and commas
      <key>version</key>: 1.0, <key>count</key>: 42, <key>negative</key>: -100
      <key>scientific</key>: 1.5e-10
      <key>enabled</key>: true, <key>disabled</key>: false, <key>placeholder</key>: null

      # Nested object
      <quotedKey>"config"</quotedKey>: {
        <key>debug-mode</key>: true
        <key>max_retries</key>: 3
      }

      # Arrays
      <key>tags</key>: ["development", "testing", "production"]
      <key>ports</key>: [8080, 8443, 9000]

      # Escape sequences
      <key>message</key>: "Hello<escape>\n</escape>World<escape>\t</escape>!"
      <key>path</key>: "C:<escape>\\</escape>Program Files<escape>\\</escape>App"
      <key>quote</key>: "He said <escape>\"</escape>Hello<escape>\"</escape>"
      <key>unicode</key>: "Star: <escape>\u{2605}</escape>"
      <key>invalid</key>: "Bad<invalidEscape>\x</invalidEscape>escape"

      # References
      <key>website</key>: <url>"https://example.com"</url>
      <key>settings</key>: <filepath>"../config/settings.json"</filepath>

      # Raw string
      <key>description</key>: ""${'"'}
    This is a raw string
    that can span multiple lines.
    ""${'"'}

      # Array of objects
      <key>data</key>: [
        { <key>id</key>: 1, <key>active</key>: true }
        { <key>id</key>: 2, <key>active</key>: false }
        null
      ]
    }
""".trimIndent()

private val DESCRIPTORS = arrayOf(
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.braces"), MamlTokenAttributes.BRACES),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.brackets"), MamlTokenAttributes.BRACKETS),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.comma"), MamlTokenAttributes.COMMA),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.colon"), MamlTokenAttributes.COLON),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.string"), MamlTokenAttributes.STRING),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.raw.string"), MamlTokenAttributes.MULTILINE_STRING),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.number"), MamlTokenAttributes.NUMBER),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.keyword"), MamlTokenAttributes.KEYWORD),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.identifier"), MamlTokenAttributes.IDENTIFIER),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.key"), MamlTokenAttributes.KEY),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.quoted.key"), MamlTokenAttributes.QUOTED_KEY),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.comment"), MamlTokenAttributes.COMMENT),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.valid.escape"), MamlTokenAttributes.VALID_ESCAPE),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.invalid.escape"), MamlTokenAttributes.INVALID_ESCAPE),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.url"), MamlTokenAttributes.URL),
    AttributesDescriptor(MamlBundle.messagePointer("color.settings.file.path"), MamlTokenAttributes.FILE_PATH),

    AttributesDescriptor(MamlBundle.messagePointer("color.settings.bad.character"), MamlTokenAttributes.BAD_CHARACTER),
)
