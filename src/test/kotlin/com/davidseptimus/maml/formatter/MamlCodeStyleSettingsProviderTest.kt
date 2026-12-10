package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlElementFactory
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.psi.codeStyle.CodeStyleSettingsCustomizable
import com.intellij.psi.codeStyle.CustomCodeStyleSettings
import com.intellij.psi.codeStyle.CodeStyleSettingsProvider
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider.SettingsType
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** The MAML code style page: one provider (FMT-7), and previews and `.editorconfig` names that work (FMT-8). */
class MamlCodeStyleSettingsProviderTest : BasePlatformTestCase() {

    private val provider: LanguageCodeStyleSettingsProvider
        get() = LanguageCodeStyleSettingsProvider.forLanguage(MamlLanguage)!!

    private val settings: CodeStyleSettings
        get() = CodeStyle.getSettings(project)

    fun testOneProviderMakesThePage() {
        assertInstanceOf(provider, MamlLanguageCodeStyleSettingsProvider::class.java)
        assertTrue(CodeStyleSettingsProvider.EXTENSION_POINT_NAME.extensionList.none { it.language == MamlLanguage })
        val configurable = provider.createConfigurable(settings, settings)
        assertEquals("MAML", configurable.displayName)
        assertNull(configurable.helpTopic)
        assertNotNull(settings.getCustomSettings(MamlCodeStyleSettings::class.java))
    }

    // Blank lines between entries are kept by default, with or without commas.
    fun testBlankLinesAreKeptByDefault() {
        assertEquals(2, settings.getCommonSettings(MamlLanguage).KEEP_BLANK_LINES_IN_CODE)
        val file = myFixture.configureByText("test.maml", "{\n  a: 1\n\n  # b\n  b: 2,\n\n  c: 3\n}")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        myFixture.checkResult("{\n  a: 1\n\n  # b\n  b: 2,\n\n  c: 3\n}")
    }

    fun testSamplesParse() {
        for (type in PREVIEW_TABS) {
            val file = MamlElementFactory.createFile(project, provider.getCodeSample(type)!!)
            assertNull("$type sample has a syntax error", PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))
        }
    }

    // Each tab's preview changes when one of its options does.
    fun testBlankLinesPreviewShowsTheOption() {
        val common = settings.getCommonSettings(MamlLanguage)
        common.KEEP_BLANK_LINES_IN_CODE = 0
        val none = formatSample(SettingsType.BLANK_LINES_SETTINGS)
        common.KEEP_BLANK_LINES_IN_CODE = 2
        val two = formatSample(SettingsType.BLANK_LINES_SETTINGS)
        assertFalse(none.contains("\n\n"))
        assertTrue(two.contains("\n\n\n"))
    }

    fun testWrappingPreviewShowsTheCommentOption() {
        val maml = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        maml.SPACE_AFTER_COMMENT_HASH = CommentHashSpaceOptions.ANY.id
        val any = formatSample(SettingsType.WRAPPING_AND_BRACES_SETTINGS)
        maml.SPACE_AFTER_COMMENT_HASH = CommentHashSpaceOptions.AT_LEAST_ONE.id
        val atLeastOne = formatSample(SettingsType.WRAPPING_AND_BRACES_SETTINGS)
        assertFalse(any == atLeastOne)
    }

    // The Spaces tab shows every custom option as a checkbox bound to a boolean field.
    fun testSpacesTabShowsOnlyBooleanOptions() {
        val fields = mutableListOf<String>()
        val consumer = object : CodeStyleSettingsCustomizable {
            override fun showAllStandardOptions() {}
            override fun showStandardOptions(vararg optionNames: String) {}
            override fun showCustomOption(
                settingsClass: Class<out CustomCodeStyleSettings>, fieldName: String, title: String, groupName: String?,
                vararg options: Any,
            ) {
                fields += fieldName
            }
        }
        provider.customizeSettings(consumer, SettingsType.SPACING_SETTINGS)
        assertNotEmpty(fields)
        for (field in fields) {
            assertEquals(field, java.lang.Boolean.TYPE, MamlCodeStyleSettings::class.java.getField(field).type)
        }
    }

    fun testWrappingPreviewShowsTheKeyAndCommaOptions() {
        val maml = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        val plain = formatSample(SettingsType.WRAPPING_AND_BRACES_SETTINGS)
        maml.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        val unquoted = formatSample(SettingsType.WRAPPING_AND_BRACES_SETTINGS)
        maml.REMOVE_COMMAS = true
        val noCommas = formatSample(SettingsType.WRAPPING_AND_BRACES_SETTINGS)
        assertFalse(plain == unquoted)
        assertFalse(unquoted == noCommas)
    }

    // Options stored as numbers are written to .editorconfig by name.
    fun testEditorConfigValues() {
        val mapper = provider.getPropertyMapper(settings)
        assertEquals("at_least_one", mapper.getAccessor("space_after_comment_hash")!!.asString)
        assertEquals("do_not_modify", mapper.getAccessor("key_quoting_style")!!.asString)
        assertEquals("do_not_align", mapper.getAccessor("property_alignment")!!.asString)
    }

    // Earlier versions wrote the comment option as a number; such a file still sets it.
    fun testEditorConfigNumberForTheCommentOption() {
        val accessor = provider.getPropertyMapper(settings).getAccessor("space_after_comment_hash")!!
        assertTrue(accessor.setFromString("0"))
        assertEquals(CommentHashSpaceOptions.ANY.id, settings.getCustomSettings(MamlCodeStyleSettings::class.java).SPACE_AFTER_COMMENT_HASH)
        assertTrue(accessor.setFromString("exactly_one"))
        assertEquals("exactly_one", accessor.asString)
    }

    private fun formatSample(type: SettingsType): String {
        val file = myFixture.configureByText("sample.maml", provider.getCodeSample(type)!!)
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        return myFixture.editor.document.text
    }

    companion object {
        private val PREVIEW_TABS = listOf(
            SettingsType.INDENT_SETTINGS,
            SettingsType.SPACING_SETTINGS,
            SettingsType.BLANK_LINES_SETTINGS,
            SettingsType.WRAPPING_AND_BRACES_SETTINGS,
        )
    }
}
