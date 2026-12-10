package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlArray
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

    fun testAddToTheRootObjectOfAFileThatStartsWithAComment() {
        configure("# header\n{a: 1}")
        write { MamlJsonSyntaxAdapter.addProperty(myFixture.file, MamlJsonSyntaxAdapter.createProperty("n", "0", project)) }
        assertText("# header\n{a: 1, n: 0}")
    }

    fun testArrayItemIsEscapedAndFallsBackToNull() {
        configure("{a: [1]}")
        val array = PsiTreeUtil.findChildOfType(myFixture.file, MamlArray::class.java)!!
        write {
            MamlJsonSyntaxAdapter.addArrayItem(array, "\"say \"hi\"\"")
            MamlJsonSyntaxAdapter.addArrayItem(array, "a: 1")
        }
        assertText("{a: [1, \"say \\\"hi\\\"\", null]}")
    }

    // A word with a stray character parses with no error element, as an invalid value, and still falls back to null.
    fun testInvalidWordFallsBackToNull() {
        configure("{a: [1]}")
        val array = PsiTreeUtil.findChildOfType(myFixture.file, MamlArray::class.java)!!
        write { MamlJsonSyntaxAdapter.addArrayItem(array, "+1") }
        assertEquals("n: null", MamlJsonSyntaxAdapter.createProperty("n", "a.b", project).text)
        assertText("{a: [1, null]}")
    }

    fun testRemoveBeforeACommaThatEndsTheLine() {
        configure("{\n  a: 1, extra: 2,\n  b: 3\n}")
        val extra = PsiTreeUtil.findChildrenOfType(myFixture.file, MamlKeyValue::class.java).first { it.key!!.name == "extra" }
        write { MamlJsonSyntaxAdapter.removeProperty(extra) }
        assertText("{\n  a: 1,\n  b: 3\n}")
    }

    // A stray bracket before the property is an entry of the object, not its bracket.
    fun testRemoveAfterAStrayBracket() {
        configure("{ a: 1 ] b: 2 }")
        val b = PsiTreeUtil.findChildrenOfType(myFixture.file, MamlKeyValue::class.java).first { it.key!!.name == "b" }
        write { MamlJsonSyntaxAdapter.removeProperty(b) }
        assertText("{ a: 1 ]}")
    }

    // The missing closer's empty error is not a neighbour of the only property.
    fun testRemoveOnlyPropertyOfAnUnclosedObject() {
        configure("{\n  a: 1\n")
        val a = PsiTreeUtil.findChildOfType(myFixture.file, MamlKeyValue::class.java)!!
        write { MamlJsonSyntaxAdapter.removeProperty(a) }
        assertText("{")
    }

    fun testAppendToAnUnclosedObjectWithACommentAtTheEnd() {
        configure("{\n  a: 1 # note")
        appendTo(rootObject(), "n", "0")
        assertTrue(myFixture.editor.document.text, myFixture.editor.document.text.contains("n: 0"))
    }

    fun testLeafAnchorAddsToItsOwnObject() {
        configure("{inner: {}}")
        val innerBrace = myFixture.file.findElementAt(myFixture.file.text.lastIndexOf("{"))!!
        write { MamlJsonSyntaxAdapter.addProperty(innerBrace, MamlJsonSyntaxAdapter.createProperty("n", "0", project)) }
        assertText("{inner: {n: 0}}")
    }

    fun testRemoveOnlyPropertyKeepsACommentOnItsOwnLine() {
        configure("{\n  # note\n  a: 1\n}")
        val a = PsiTreeUtil.findChildOfType(myFixture.file, MamlKeyValue::class.java)!!
        write { MamlJsonSyntaxAdapter.removeProperty(a) }
        assertTrue(myFixture.editor.document.text, myFixture.editor.document.text.startsWith("{\n"))
    }

    fun testCreatePropertyEscapesAQuotedStringValue() {
        configure("{}")
        val pair = MamlJsonSyntaxAdapter.createProperty("p", "\"a\"b\\c\"", project) as MamlKeyValue
        assertEquals("p: \"a\\\"b\\\\c\"", pair.text)
        assertNull(pair.parentOfType<MamlObject>()?.let { PsiTreeUtil.findChildOfType(it, PsiErrorElement::class.java) })
    }
}
