package com.davidseptimus.maml.editor

import com.davidseptimus.maml.settings.MamlSettings
import com.davidseptimus.maml.settings.MamlSettingsConfigurable
import com.intellij.testFramework.EditorTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Out-of-range folding preview lengths are clamped instead of throwing on every folding pass, and the
 * settings page cannot store them (SET-1).
 */
class MamlFoldingPreviewLengthTest : BasePlatformTestCase() {

    private var savedCommentWords = 0
    private var savedStringWords = 0

    override fun setUp() {
        super.setUp()
        val settings = MamlSettings.getInstance()
        savedCommentWords = settings.commentPreviewWords
        savedStringWords = settings.multilineStringPreviewWords
    }

    override fun tearDown() {
        try {
            val settings = MamlSettings.getInstance()
            settings.commentPreviewWords = savedCommentWords
            settings.multilineStringPreviewWords = savedStringWords
        } finally {
            super.tearDown()
        }
    }

    fun testNegativePreviewLengthShowsOneWord() {
        MamlSettings.getInstance().commentPreviewWords = -3
        MamlSettings.getInstance().multilineStringPreviewWords = -3
        assertEquals(
            listOf("# one...", "\"\"\"alpha...\"\"\""),
            placeholders("{\n  # one two\n  # three\n  text: \"\"\"alpha beta\ngamma\"\"\"\n}")
        )
    }

    fun testSettingsPageReplacesOutOfRangeValuesOnApply() {
        MamlSettings.getInstance().commentPreviewWords = -3
        MamlSettings.getInstance().multilineStringPreviewWords = 500
        val configurable = MamlSettingsConfigurable()
        try {
            configurable.createComponent()
            configurable.reset()
            configurable.apply()
        } finally {
            configurable.disposeUIResources()
        }
        assertEquals(1, MamlSettings.getInstance().commentPreviewWords)
        assertEquals(50, MamlSettings.getInstance().multilineStringPreviewWords)
    }

    private fun placeholders(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        EditorTestUtil.buildInitialFoldingsInBackground(myFixture.editor)
        return myFixture.editor.foldingModel.allFoldRegions
            .map { it.placeholderText }
            .filter { it.startsWith("#") || it.startsWith("\"\"\"") }
    }
}
