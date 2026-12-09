package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.lang.MamlLanguage
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Inline-comment detection reads the whitespace siblings before the comment instead of copying the
 * whole file text per comment (FMT-5). These cases guard the rewrite; the old code passed them too.
 */
class MamlInlineCommentDetectionTest : BasePlatformTestCase() {

    fun testLineCommentStaysOnItsLineAfterEarlierCommentGetsASpace() {
        val file = myFixture.configureByText("test.maml", "{\n#a\nkey: 1\n#b\n}")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        val lines = myFixture.editor.document.text.lines().map { it.trim() }
        assertEquals(listOf("{", "# a", "key: 1", "# b", "}"), lines)
    }

    fun testLineCommentStaysOnItsLineInNonPhysicalFile() {
        val file = PsiFileFactory.getInstance(project).createFileFromText("copy.maml", MamlLanguage, "{\n#a\nkey: 1\n#b\n}")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        assertEquals(listOf("{", "# a", "key: 1", "# b", "}"), file.text.lines().map { it.trim() })
    }

    fun testInlineCommentStaysInline() {
        val file = myFixture.configureByText("test.maml", "{\n#a\nkey: 1 #b\nother: 2\n}")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        val lines = myFixture.editor.document.text.lines().map { it.trim() }
        assertEquals(listOf("{", "# a", "key: 1 # b", "other: 2", "}"), lines)
    }
}
