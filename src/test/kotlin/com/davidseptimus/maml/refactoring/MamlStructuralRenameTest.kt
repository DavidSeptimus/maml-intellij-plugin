package com.davidseptimus.maml.refactoring

import com.intellij.codeInsight.template.impl.TemplateManagerImpl
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.refactoring.BaseRefactoringProcessor
import com.intellij.refactoring.rename.RenameHandlerRegistry
import com.intellij.refactoring.rename.inplace.VariableInplaceRenameHandler
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.testFramework.fixtures.CodeInsightTestUtil
import com.intellij.util.IncorrectOperationException

/**
 * Renaming a key renames the keys at the same structural path in the same file, with array indices
 * wildcarded (REF-2). Names are compared decoded, so every spelling of a name is renamed (REF-3).
 */
class MamlStructuralRenameTest : BasePlatformTestCase() {

    fun testKeysAtOtherPathsKeepTheirName() = doTest(
        "{ user: { na<caret>me: 1 }, project: { name: 2 }, name: 3 }",
        "title",
        "{ user: { title: 1 }, project: { name: 2 }, name: 3 }",
    )

    fun testArrayIndicesAreWildcarded() = doTest(
        "[{ i<caret>d: 1 }, { id: 2 }, { other: { id: 3 } }]",
        "key",
        "[{ key: 1 }, { key: 2 }, { other: { id: 3 } }]",
    )

    fun testNestedArrays() = doTest(
        "{ a: [[{ x<caret>: 1 }], [{ x: 2 }, { y: { x: 3 } }]], b: [{ x: 4 }], x: 5 }",
        "z",
        "{ a: [[{ z: 1 }], [{ z: 2 }, { y: { x: 3 } }]], b: [{ x: 4 }], x: 5 }",
    )

    fun testOtherFilesAreNotRenamed() {
        myFixture.addFileToProject("other.maml", "{ name: 1 }")
        doTest("{ na<caret>me: 1 }", "title", "{ title: 1 }")
        assertEquals("{ name: 1 }", myFixture.findFileInTempDir("other.maml").let { myFixture.psiManager.findFile(it)!!.text })
    }

    fun testEscapedSpellingIsRenamed() = doTest(
        """[{ i<caret>d: 1 }, { "i\u{64}": 2 }]""",
        "key",
        """[{ key: 1 }, { "key": 2 }]""",
    )

    fun testEscapedNameIsNotEscapedTwice() = doTest(
        """[{ "a\"<caret>b": 1 }, { "a\"b": 2 }, { "a\u{22}b": 3 }]""",
        "x\"y",
        """[{ "x\"y": 1 }, { "x\"y": 2 }, { "x\"y": 3 }]""",
    )

    fun testCollisionInAnyRenamedObjectIsReported() {
        myFixture.configureByText("test.maml", "[{ a<caret>: 1 }, { a: 2, b: 3 }]")
        try {
            myFixture.renameElementAtCaret("b")
            fail("expected a conflict")
        } catch (e: BaseRefactoringProcessor.ConflictsInTestsException) {
            assertSameElements(e.messages, "Key 'b' already exists in this object")
        }
    }

    // "\u{263a}" (lowercase hex) has no known name, so it does not collide with a key named \u{263a}.
    fun testKeyWhoseNameIsNotKnownIsNoConflict() = doTest(
        """{ a<caret>: 1, "\u{263a}": 2 }""",
        """\u{263a}""",
        """{ "\\u{263a}": 1, "\u{263a}": 2 }""",
    )

    fun testInplaceRenameDecodesWhatIsTypedInsideQuotes() {
        myFixture.configureByText("test.maml", """[{ "i<caret>d": 1 }, { id: 2 }]""")
        CodeInsightTestUtil.doInlineRename(inplaceHandler(), """a\"b""", myFixture)
        assertResult("""[{ "a\"b": 1 }, { "a\"b": 2 }]""")
    }

    fun testInplaceRenameQuotesANameThatNeedsQuotes() {
        myFixture.configureByText("test.maml", """[{ i<caret>d: 1 }, { "id": 2 }, { "i\u{64}": 3 }, { x: { id: 4 } }]""")
        CodeInsightTestUtil.doInlineRename(inplaceHandler(), "my key", myFixture)
        assertResult("""[{ "my key": 1 }, { "my key": 2 }, { "my key": 3 }, { x: { id: 4 } }]""")
    }

    // The template edits the text inside the quotes, so they stay while typing and after Esc.
    fun testInplaceTemplateKeepsTheQuotes() {
        myFixture.configureByText("test.maml", """[{ "i<caret>d": 1 }, { id: 2 }]""")
        TemplateManagerImpl.setTemplateTesting(testRootDisposable)
        inplaceHandler().doRename(myFixture.elementAtCaret, myFixture.editor, dataContext())
        val state = TemplateManagerImpl.getTemplateState(myFixture.editor)!!
        assertEquals("""[{ "id": 1 }, { id: 2 }]""", myFixture.editor.document.text)
        assertSameElements((0 until state.segmentsCount).map { state.getSegmentRange(it).startOffset }, 4, 16)
        state.gotoEnd(true)
        assertResult("""[{ "id": 1 }, { id: 2 }]""")
    }

    // Esc puts back every usage as it was written, escapes included.
    fun testEscLeavesEscapedUsagesAlone() {
        myFixture.configureByText("test.maml", """[{ i<caret>d: 1 }, { "i\u{64}": 2 }]""")
        TemplateManagerImpl.setTemplateTesting(testRootDisposable)
        inplaceHandler().doRename(myFixture.elementAtCaret, myFixture.editor, dataContext())
        TemplateManagerImpl.getTemplateState(myFixture.editor)!!.gotoEnd(true)
        assertResult("""[{ id: 1 }, { "i\u{64}": 2 }]""")
    }

    // A stray object is broken code, not another level of the path, so its keys are left alone.
    fun testKeysInAStrayObjectAreNotRenamed() = doTest(
        "{ x<caret>: 1, { x: 2 } }",
        "y",
        "{ y: 1, { x: 2 } }",
    )

    // The template would write the decoded name over the escaped text, so the dialog is used instead.
    fun testEscapedKeyIsRenamedInTheDialog() {
        myFixture.configureByText("test.maml", """{ "a\"<caret>b": 1 }""")
        assertFalse(RenameHandlerRegistry.getInstance().getRenameHandler(dataContext()) is VariableInplaceRenameHandler)
    }

    // "\\u{263a}" and "\u{263a}" both read as the name \u{263a}, but only the first is a valid key.
    fun testKeyWithAnInvalidEscapeIsNotAUsage() = doTest(
        """[{ "\\u{2<caret>63a}": 1 }, { "\u{263a}": 2 }]""",
        "x",
        """[{ "x": 1 }, { "\u{263a}": 2 }]""",
    )

    fun testRenamingAKeyWithAnInvalidEscapeChangesNothing() {
        val before = """[{ "\u{2<caret>63a}": 1 }, { "\\u{263a}": 2 }]"""
        myFixture.configureByText("test.maml", before)
        val error = runCatching { myFixture.renameElementAtCaret("x") }.exceptionOrNull()
        assertInstanceOf(error?.cause, IncorrectOperationException::class.java)
        assertResult(before.replace("<caret>", ""))
    }

    // A control character written as itself makes the name unknown too, and the refusal says so.
    fun testRenamingAKeyWithAControlCharacterSaysWhy() {
        val before = "{ \"a<caret>\tb\": 1 }"
        myFixture.configureByText("test.maml", before)
        val error = runCatching { myFixture.renameElementAtCaret("x") }.exceptionOrNull()
        assertInstanceOf(error?.cause, IncorrectOperationException::class.java)
        assertTrue(error!!.cause!!.message!!, "control character" in error.cause!!.message!!)
        assertResult(before.replace("<caret>", ""))
    }

    // The parents read as the same name, but only the second is a valid key, so the paths differ.
    fun testKeyUnderAParentWithAnInvalidEscapeIsNotAUsage() = doTest(
        """[{ "\\u{263a}": { <caret>x: 1 } }, { "\u{263a}": { x: 2 } }]""",
        "y",
        """[{ "\\u{263a}": { y: 1 } }, { "\u{263a}": { x: 2 } }]""",
    )

    fun testKeyUnderAParentWithoutItsColonIsNotAUsage() = doTest(
        "{ a { b: 1 }, a: { <caret>b: 2 } }",
        "c",
        "{ a { b: 1 }, a: { c: 2 } }",
    )

    // Inside quotes the typed text is MAML; an invalid escape in it is not a name.
    fun testInplaceRenameRefusesAnInvalidEscape() {
        myFixture.configureByText("test.maml", """{ "i<caret>d": 1 }""")
        CodeInsightTestUtil.doInlineRename(inplaceHandler(), """a\u{263a}""", myFixture)
        assertResult("""{ "id": 1 }""")
    }

    fun testKeyWithAnInvalidEscapeIsNotRenamedInPlace() {
        myFixture.configureByText("test.maml", """{ "a<caret>\u{263a}": 1 }""")
        assertFalse(RenameHandlerRegistry.getInstance().getRenameHandler(dataContext()) is VariableInplaceRenameHandler)
    }

    private fun inplaceHandler(): VariableInplaceRenameHandler {
        val handler = RenameHandlerRegistry.getInstance().getRenameHandler(dataContext())
        assertInstanceOf(handler, VariableInplaceRenameHandler::class.java)
        return handler as VariableInplaceRenameHandler
    }

    private fun dataContext(): DataContext = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, project)
        .add(CommonDataKeys.EDITOR, myFixture.editor)
        .add(CommonDataKeys.PSI_FILE, myFixture.file)
        .add(CommonDataKeys.PSI_ELEMENT, myFixture.elementAtCaret)
        .build()

    private fun assertResult(expected: String) = assertEquals(expected, myFixture.editor.document.text)

    private fun doTest(before: String, newName: String, after: String) {
        myFixture.configureByText("test.maml", before)
        myFixture.renameElementAtCaret(newName)
        assertResult(after)
    }
}
