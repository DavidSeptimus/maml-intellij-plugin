package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.codeInspection.ex.QuickFixWrapper
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModChooseAction

class MamlDuplicateKeysInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlDuplicateKeysInspection())
    }

    private fun duplicateKeyHighlights(): List<String> =
        myFixture.doHighlighting()
            .filter { it.inspectionToolId == "MamlDuplicateKeys" }
            .map { "${it.text}@${it.startOffset}: ${it.description}" }

    fun testNoDuplicateKeys() {
        configure("{\n  name: \"John\"\n  age: 30\n  city: \"NYC\"\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testOnlyLaterOccurrencesAreReported() {
        configure("{\n  name: \"John\"\n  age: 30\n  name: \"Jane\"\n  \"name\": \"Jo\"\n}")
        val message = message("inspection.duplicate.keys.message", "name")
        assertEquals(listOf("name@29: $message", "\"name\"@44: $message"), duplicateKeyHighlights())
    }

    // "\u{263a}" has no name: it reads as \u{263a}, the name of the valid "\\u{263a}".
    fun testKeyWithAnInvalidEscapeIsNotADuplicate() {
        configure("{\n  \"\\u{263a}\": 1\n  \"\\\\u{263a}\": 2\n  \"\\u{263a}\": 3\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    // A key typed without its colon yet is not a property (PAR-5).
    fun testKeyWithoutColonIsNotADuplicate() {
        configure("{\n  name: \"John\"\n  name\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testRenameFixOffered() {
        configure("{\n  name: \"John\"\n  na<caret>me: \"Jane\"\n}")
        assertOffered("inspection.duplicate.keys.quickfix.rename")
    }

    // The fix renames only this occurrence, not the keys at the same path in other array items (REF-2).
    fun testRenameFixRenamesOnlyThisOccurrence() {
        configure("[\n  { name: 1, na<caret>me: 2 }\n  { name: 3, name: 4 }\n]")
        launch("inspection.duplicate.keys.quickfix.rename")
        myFixture.checkResult("[\n  { name: 1, name2: 2 }\n  { name: 3, name: 4 }\n]")
        assertEquals(1, duplicateKeyHighlights().size)
    }

    fun testRenameFixClearsTheDuplicate() {
        configure("{\n  a: 1\n  a2: 2\n  <caret>a: 3\n}")
        launch("inspection.duplicate.keys.quickfix.rename")
        myFixture.checkResult("{\n  a: 1\n  a2: 2\n  a3: 3\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testRenameFixOnAnEscapedSpelling() {
        configure("{ \"my key\": 1, \"my\\u{20}k<caret>ey\": 2 }")
        launch("inspection.duplicate.keys.quickfix.rename")
        myFixture.checkResult("{ \"my key\": 1, \"my key2\": 2 }")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testNavigateToTheOtherOccurrence() {
        configure("{\n  name: 1\n  na<caret>me: 2\n}")
        myFixture.launchAction(findAction("inspection.duplicate.keys.quickfix.navigate"))
        assertEquals(4, myFixture.caretOffset)
        assertEquals("name", myFixture.editor.selectionModel.selectedText)
    }

    // Navigation changes nothing, so "Fix all" and Code Cleanup do not run it.
    fun testNavigateIsNotABatchFix() {
        configure("{\n  name: 1\n  na<caret>me: 2\n}")
        assertFalse(QuickFixWrapper.unwrap(findAction("inspection.duplicate.keys.quickfix.navigate"))!!.availableInBatchMode())
        assertTrue(QuickFixWrapper.unwrap(findAction("inspection.duplicate.keys.quickfix.rename"))!!.availableInBatchMode())
    }

    fun testNavigateOffersEveryOtherOccurrence() {
        configure("{\n  name: 1\n  name: 2\n  na<caret>me: 3\n}")
        val action = findAction("inspection.duplicate.keys.quickfix.navigate").asModCommandAction()!!
        val chooser = action.perform(ActionContext.from(myFixture.editor, myFixture.file)) as ModChooseAction
        assertEquals(message("inspection.duplicate.keys.navigate.title", "name"), chooser.title())
        assertEquals(
            listOf(message("inspection.duplicate.keys.navigate.item", "name", 2), message("inspection.duplicate.keys.navigate.item", "name", 3)),
            chooser.actions().map { it.familyName },
        )
    }

    // The third key's lowercase hex makes its name unknown; its text decodes to the same string but it is no duplicate.
    fun testNavigateSkipsAKeyWhoseNameIsNotKnown() {
        configure("{\n  \"\\\\u{263a}\": 1\n  \"\\\\u{2<caret>63a}\": 2\n  \"\\u{263a}\": 3\n}")
        val action = findAction("inspection.duplicate.keys.quickfix.navigate").asModCommandAction()!!
        val command = action.perform(ActionContext.from(myFixture.editor, myFixture.file))
        assertFalse("only the first key is another occurrence", command is ModChooseAction)
    }

    fun testDuplicatesInDifferentObjects() {
        configure("{\n  outer: {\n    name: \"John\"\n  }\n  inner: {\n    name: \"Jane\"\n  }\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testEmptyObject() {
        configure("{}")
        assertEmpty(duplicateKeyHighlights())
    }
}
