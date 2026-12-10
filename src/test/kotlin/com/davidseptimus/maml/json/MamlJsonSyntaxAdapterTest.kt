package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.parentOfType

/** How the syntax adapter lays out what it inserts. */
class MamlJsonSyntaxAdapterTest : MamlCodeInsightTestCase() {

    private fun rootObject(): MamlObject = PsiTreeUtil.findChildOfType(myFixture.file, MamlObject::class.java)!!

    private fun assertText(expected: String) = assertEquals(expected, myFixture.editor.document.text)

    private fun write(action: () -> Unit) = WriteCommandAction.runWriteCommandAction(project, action)

    private fun appendTo(obj: MamlObject, name: String, value: String) = write {
        MamlJsonSyntaxAdapter.addProperty(obj, MamlJsonSyntaxAdapter.createProperty(name, value, project))
    }

    fun testAppendKeepsSingleLineStyleNextToAMultilineValue() {
        configure("{a: 1, b: {\n  c: 2\n}}")
        appendTo(rootObject(), "n", "0")
        // The formatter then moves the closing brace of the now multiline object to its own line.
        assertText("{a: 1, b: {\n  c: 2\n}, n: 0\n}")
    }

    fun testAppendOnANewLineInANewlineSeparatedObject() {
        configure("{\n  a: 1\n  b: 2\n}")
        appendTo(rootObject(), "n", "0")
        assertText("{\n  a: 1\n  b: 2\n  n: 0\n}")
    }

    fun testAppendAfterAnIncompletePair() {
        configure("{\n  a\n}")
        appendTo(rootObject(), "n", "0")
        assertText("{\n  a\n  n: 0\n}")
    }

    fun testEnsureCommaKeepsNewlineSeparatedStyle() {
        configure("{\n  a: 1\n  b: 2\n}")
        val pairs = PsiTreeUtil.findChildrenOfType(myFixture.file, MamlKeyValue::class.java).toList()
        write { MamlJsonSyntaxAdapter.ensureComma(pairs[0], pairs[1]) }
        assertText("{\n  a: 1\n  b: 2\n}")
    }

    fun testEnsureCommaOnOneLine() {
        configure("{a: 1 b: 2}")
        val pairs = PsiTreeUtil.findChildrenOfType(myFixture.file, MamlKeyValue::class.java).toList()
        write { MamlJsonSyntaxAdapter.ensureComma(pairs[0], pairs[1]) }
        assertText("{a: 1, b: 2}")
    }

    fun testCreatePropertyEscapesAQuotedStringValue() {
        configure("{}")
        val pair = MamlJsonSyntaxAdapter.createProperty("p", "\"a\"b\\c\"", project) as MamlKeyValue
        assertEquals("p: \"a\\\"b\\\\c\"", pair.text)
        assertNull(pair.parentOfType<MamlObject>()?.let { PsiTreeUtil.findChildOfType(it, PsiErrorElement::class.java) })
    }
}
