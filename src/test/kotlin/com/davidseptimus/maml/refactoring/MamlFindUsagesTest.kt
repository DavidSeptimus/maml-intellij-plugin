package com.davidseptimus.maml.refactoring

import com.intellij.codeInsight.highlighting.HighlightUsagesHandler
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Find Usages of a key finds the other keys at its structural path in its file, with array indices
 * wildcarded, however their names are spelled (REF-3).
 */
class MamlFindUsagesTest : BasePlatformTestCase() {

    fun testUsagesFollowTheStructuralPath() {
        myFixture.addFileToProject("other.maml", "[{ id: 1 }]")
        myFixture.configureByText(
            "test.maml",
            """[{ i<caret>d: 1 }, { id: 2 }, { "i\u{64}": 3 }, { x: { id: 4 } }, [{ id: 5 }]]""",
        )
        val usages = myFixture.findUsages(myFixture.elementAtCaret)
        assertSameElements(usages.map { it.element!!.text }, "id", """"i\u{64}"""")
        assertTrue(usages.all { it.file == myFixture.file })
    }

    fun testUsageRangeIsInsideTheQuotes() {
        myFixture.configureByText("test.maml", """[{ i<caret>d: 1 }, { "i\u{64}": 2 }]""")
        val usage = myFixture.findUsages(myFixture.elementAtCaret).single()
        assertEquals("""i\u{64}""", usage.rangeInElement!!.substring(usage.element!!.text))
    }

    fun testUsagesAreHighlightedInTheFile() {
        myFixture.configureByText("test.maml", "[{ k<caret>: 1 }, { k: 2 }, { x: { k: 3 } }]")
        HighlightUsagesHandler.invoke(project, myFixture.editor, myFixture.file)
        val highlighted = myFixture.editor.markupModel.allHighlighters.map { it.startOffset }
        assertSameElements(highlighted, 3, 13)
    }

    // The name in the Find Usages tool window stays on one line.
    fun testDescriptiveNameIsEscaped() {
        myFixture.configureByText("test.maml", "{ \"x\\n<caret>y\": 1 }")
        assertEquals("x\\ny", MamlFindUsagesProvider().getDescriptiveName(myFixture.elementAtCaret))
    }
}
