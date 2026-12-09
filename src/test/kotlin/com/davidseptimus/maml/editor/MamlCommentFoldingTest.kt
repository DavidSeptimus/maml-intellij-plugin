package com.davidseptimus.maml.editor

import com.intellij.testFramework.EditorTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * A comment fold covers only consecutive comment lines, never code between them (FLD-1).
 */
class MamlCommentFoldingTest : BasePlatformTestCase() {

    fun testCommentFoldDoesNotSpanCodeLine() {
        val text = "{\n  # header\n  name: \"x\"  # note\n  # a\n  # b\n}"
        assertEquals(listOf("# note\n  # a\n  # b"), commentFolds(text))
    }

    fun testCommentsSeparatedByBlankLineAreSeparateBlocks() {
        val text = "{\n  # a\n  # b\n\n  # c\n  # d\n  key: 1\n}"
        assertEquals(listOf("# a\n  # b", "# c\n  # d"), commentFolds(text))
    }

    fun testSingleCommentIsNotFolded() {
        assertEmpty(commentFolds("{\n  # alone\n  key: 1\n}"))
    }

    private fun commentFolds(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        EditorTestUtil.buildInitialFoldingsInBackground(myFixture.editor)
        return myFixture.editor.foldingModel.allFoldRegions
            .map { myFixture.editor.document.getText(it.textRange) }
            .filter { it.startsWith("#") }
    }
}
