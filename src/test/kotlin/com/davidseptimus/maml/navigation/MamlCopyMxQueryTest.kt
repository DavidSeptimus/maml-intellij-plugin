package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlLanguage
import com.intellij.ide.scratch.ScratchRootType
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection

/**
 * Copy Reference and Copy mx Query format the same path ([MamlValuePath.steps]) on the same inputs, and the mx action
 * is offered in MAML files only, enabled where there is a path.
 */
class MamlCopyMxQueryTest : BasePlatformTestCase() {

    fun testNestedKeysAndArrays() = assertFormats("{ a: { list: [1, { c<caret>: 2 }] } }", "a.list[1].c", ".a.list[1].c")

    fun testRootArray() = assertFormats("[{ i<caret>d: 1 }]", "\$[0].id", ".[0].id")

    fun testNestedArrays() = assertFormats("{ m: [[0, [1, { k<caret>: 2 }]]] }", "m[0][1][1].k", ".m[0][1][1].k")

    fun testDottedKey() = assertFormats("{ \"a.b\": { c<caret>: 1 } }", "\$[\"a.b\"].c", ".[\"a.b\"].c")

    // A dash is fine in a MAML key, but not in an mx name.
    fun testDashedKey() = assertFormats("{ my-key: { c<caret>: 1 } }", "my-key.c", ".[\"my-key\"].c")

    fun testNumberAndKeywordKeys() =
        assertFormats("{ 200: { true: { x<caret>: 1 } } }", "200.true.x", ".[\"200\"][\"true\"].x")

    // Names are decoded, then quoted and escaped where the format needs it.
    fun testQuotedAndEscapedKeys() = assertFormats(
        "{ \"name\": { \"a\\u{62}\": { \"q\\\"x\": { \"x\\ny\": { l<caret>ast: 1 } } } } }",
        "name.ab[\"q\\\"x\"][\"x\\ny\"].last",
        ".name.ab[\"q\\\"x\"][\"x\\ny\"].last",
    )

    fun testArrayItemValue() = assertFormats("{ m: [1, <caret>2] }", "m[1]", ".m[1]")

    // No path, so neither format gives one.
    fun testKeyWhoseNameIsNotKnown() = assertFormats("{ \"a\\u{e9}\": { b<caret>: 1 } }", null, null)

    fun testUnderAnInvalidKey() = assertFormats("{ 😂: { b<caret>: 1 } }", null, null)

    fun testInAStrayObject() = assertFormats("{ x: 1, { y<caret>: 2 } }", null, null)

    fun testRoot() = assertFormats("<caret>{ a: 1 }", null, null)

    // A key typed without its colon is no property yet, so it, its value and the keys under it have no path.
    fun testKeyWithoutItsColon() {
        assertFormats("{ a: { <caret>b } }", null, null)
        assertFormats("{ a: { b <caret>1 } }", null, null)
        assertFormats("{ a { b<caret>: 1 } }", null, null)
    }

    // The action is registered where the JSON plugin puts Copy JSON Pointer.
    fun testRegisteredNextToCopyReference() {
        val manager = ActionManager.getInstance()
        assertInstanceOf(manager.getAction(ACTION_ID), MamlCopyMxQueryAction::class.java)
        for (group in listOf("CutCopyPasteGroup", "EditorTabPopupMenu", "EditorPopupMenu")) {
            val children = (manager.getAction(group) as DefaultActionGroup).childActionsOrStubs.map(manager::getId)
            assertTrue("$group has $ACTION_ID", ACTION_ID in children)
        }
    }

    fun testEnabledOnAKeyAndCopiesTheQuery() {
        myFixture.configureByText("test.maml", "{ a: { list: [1, { c<caret>: 2 }] } }")
        val presentation = myFixture.testAction(ActionManager.getInstance().getAction(ACTION_ID))
        assertTrue(presentation.isEnabledAndVisible)
        assertEquals(MamlBundle.message("action.MamlCopyMxQuery.text"), presentation.text)
        myFixture.performEditorAction(ACTION_ID)
        assertEquals(".a.list[1].c", clipboard())
    }

    // On a value with no reference of its own (a number, a keyword) the action still has the element at the caret.
    fun testCopiesTheQueryOfAPlainValue() {
        myFixture.configureByText("test.maml", "{ m: [1, 200], a: tr<caret>ue }")
        myFixture.performEditorAction(ACTION_ID)
        assertEquals(".a", clipboard())
        myFixture.configureByText("test.maml", "{ m: [1, 2<caret>00] }")
        myFixture.performEditorAction(ACTION_ID)
        assertEquals(".m[1]", clipboard())
    }

    // With the caret right after a value, on the space, comma or bracket after it, that value's path is copied.
    fun testCaretRightAfterAValue() {
        for ((text, query) in listOf(
            "{ a: { b: 1<caret> } }" to ".a.b",
            "{ m: [1, 2<caret>] }" to ".m[1]",
            "{ a: 1<caret>, b: 2 }" to ".a",
            "{ a: [1]<caret> }" to ".a",
            "[[1]<caret>]" to ".[0]",
        )) {
            myFixture.configureByText("test.maml", text)
            myFixture.performEditorAction(ACTION_ID)
            assertEquals(text, query, clipboard())
        }
    }

    // The tree is brought up to date with what was just typed before the path is read.
    fun testCopiesRightAfterTyping() {
        myFixture.configureByText("test.maml", "{ a: { b: 1<caret> } }")
        myFixture.type(", zz: 22")
        myFixture.performEditorAction(ACTION_ID)
        assertEquals(".a.zz", clipboard())
    }

    // A MAML scratch file is not of the MAML file type, but its PSI is MAML.
    fun testShownInAMamlScratchFile() {
        val scratch = ScratchRootType.getInstance().createScratchFile(project, "s.txt", MamlLanguage, "{ a: { b: 1 } }")!!
        myFixture.openFileInEditor(scratch)
        assertInstanceOf(myFixture.file, com.davidseptimus.maml.lang.psi.MamlFile::class.java)
        assertFalse(scratch.fileType == com.davidseptimus.maml.lang.MamlFileType)
        myFixture.editor.caretModel.moveToOffset(myFixture.editor.document.text.indexOf('b'))
        val presentation = myFixture.testAction(ActionManager.getInstance().getAction(ACTION_ID))
        assertTrue(presentation.isEnabledAndVisible)
    }

    // Where there is no query, the action copies the file name and line, as Copy JSON Pointer does.
    fun testCopiesTheFileAndLineWhereThereIsNoQuery() {
        myFixture.configureByText("test.maml", "{\n  \"a\\u{e9}\": { b<caret>: 1 }\n}")
        val presentation = myFixture.testAction(ActionManager.getInstance().getAction(ACTION_ID))
        assertTrue(presentation.isEnabledAndVisible)
        myFixture.performEditorAction(ACTION_ID)
        assertEquals("test.maml:2", clipboard())
    }

    // Right after typing, a path that is gone is not copied: the file name and line are.
    fun testCopiesTheFileAndLineRightAfterTypingWhereThereIsNoQuery() {
        myFixture.configureByText("test.maml", "{ a: 1<caret> }")
        myFixture.type(", b")
        CopyPasteManager.getInstance().setContents(StringSelection("unchanged"))
        myFixture.performEditorAction(ACTION_ID)
        assertEquals("test.maml:1", clipboard())
    }

    fun testHiddenOutsideMamlFiles() {
        myFixture.configureByText("test.txt", "a: { b<caret>: 1 }")
        val presentation = myFixture.testAction(ActionManager.getInstance().getAction(ACTION_ID))
        assertFalse(presentation.isVisible)
        assertFalse(presentation.isEnabled)
    }

    /** Both formats of the path to the element at the caret: Copy Reference's, then mx's. */
    private fun assertFormats(text: String, reference: String?, mxQuery: String?) {
        myFixture.configureByText("test.maml", text)
        val element = myFixture.file.findElementAt(myFixture.caretOffset)!!
        val steps = MamlValuePath.steps(element)
        assertEquals("Copy Reference", reference, MamlQualifiedNameProvider().getQualifiedName(element))
        assertEquals("Copy mx Query", mxQuery, steps?.let(MamlValuePath::mxQuery))
        assertEquals("both formats come from one path", reference == null, steps == null)
    }

    private fun clipboard(): String? = CopyPasteManager.getInstance().getContents<String>(DataFlavor.stringFlavor)

    private companion object {
        const val ACTION_ID = "MamlCopyMxQuery"
    }
}
