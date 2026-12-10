package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * `isArrayItem` is a type check instead of a search of the item list (PSI-1). These cases guard the
 * rewrite; the old code passed them too.
 */
class MamlArrayItemTest : BasePlatformTestCase() {

    fun testOnlyValuesInsideAnArrayAreItems() {
        val file = myFixture.configureByText("test.maml", "{ a: [1, { b: 2 }, [3]] }")
        val outer = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!
        for (child in outer.items!!.node.getChildren(null).map { it.psi }) {
            assertEquals(child.text, child.node.elementType == MamlTypes.VALUE, MamlPsiUtil.isArrayItem(child))
        }
        assertFalse(MamlPsiUtil.isArrayItem(outer.parent))
    }

    fun testClosingBracesOfContainerItemsAlignWithItems() {
        val file = myFixture.configureByText("test.maml", "[\n{\na: 1\n}\n[\n2\n]\n]")
        WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
        val indents = myFixture.editor.document.text.lines().map { it.length - it.trimStart().length }
        val step = indents[1]
        assertTrue(step > 0)
        assertEquals(listOf(0, step, 2 * step, step, step, 2 * step, step, 0), indents)
    }
}
