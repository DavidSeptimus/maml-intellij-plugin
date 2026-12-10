package com.davidseptimus.maml.formatter

import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The space-after-hash rule leaves a bare `#` and banner runs of `#` alone, and counts a tab as
 * whitespace (FMT-4).
 */
class MamlCommentHashSpacingTest : BasePlatformTestCase() {

    private val input = "{\n  #\n  #### Section\n  #\ttabbed\n  #tight\n  #   wide\n  key: 1\n}"

    fun testAtLeastOneSpace() {
        assertEquals(
            listOf("#", "#### Section", "#\ttabbed", "# tight", "#   wide"),
            reformattedComments(CommentHashSpaceOptions.AT_LEAST_ONE)
        )
    }

    fun testExactlyOneSpace() {
        assertEquals(
            listOf("#", "#### Section", "# tabbed", "# tight", "# wide"),
            reformattedComments(CommentHashSpaceOptions.EXACTLY_ONE)
        )
    }

    private fun reformattedComments(option: CommentHashSpaceOptions): List<String> {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).SPACE_AFTER_COMMENT_HASH =
            option.id
        val file = myFixture.configureByText("test.maml", input)
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        return myFixture.editor.document.text.lines().map { it.trimStart(' ') }.filter { it.startsWith("#") }
    }
}
