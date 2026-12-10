package com.davidseptimus.maml.editor

import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Enter between braces uses the platform delegate (EDT-1): it opens an indented line between real
 * braces and brackets, and leaves braces inside strings and comments alone.
 */
class MamlEnterBetweenBracesTest : BasePlatformTestCase() {

    fun testEnterBetweenObjectBraces() {
        assertEquals("{\n  key: {\n    <caret>\n  }\n}", enter("{\n  key: {<caret>}\n}"))
    }

    fun testEnterBetweenArrayBrackets() {
        assertEquals("{\n  key: [\n    <caret>\n  ]\n}", enter("{\n  key: [<caret>]\n}"))
    }

    fun testEnterBetweenBracesInsideStringAddsOneLine() {
        val result = enter("{\n    key: \"a{<caret>}b\"\n}")
        assertEquals(result, 3, result.count { it == '\n' })
    }

    fun testEnterBetweenBracesInsideCommentAddsOneLine() {
        val result = enter("{\n    # see {<caret>}\n    key: 1\n}")
        assertEquals(result, 4, result.count { it == '\n' })
    }

    private fun enter(text: String): String {
        myFixture.configureByText("test.maml", text)
        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_ENTER)
        val document = myFixture.editor.document.text
        val caret = myFixture.editor.caretModel.offset
        return document.substring(0, caret) + "<caret>" + document.substring(caret)
    }
}
