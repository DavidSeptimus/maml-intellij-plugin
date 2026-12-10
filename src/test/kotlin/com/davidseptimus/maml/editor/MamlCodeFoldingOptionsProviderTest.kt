package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.codeInsight.folding.CodeFoldingManager
import com.intellij.ide.ui.search.BooleanOptionDescription
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.util.JDOMUtil
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.application.impl.NonBlockingReadActionImpl
import com.intellij.testFramework.EditorTestUtil
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.ui.UIUtil
import com.intellij.util.xmlb.XmlSerializer
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JSpinner

/**
 * The MAML rows of Editor > General > Code Folding: the Unicode escape options and the folding preview
 * lengths, which used to have a page of their own under Languages & Frameworks (SET-3).
 */
class MamlCodeFoldingOptionsProviderTest : BasePlatformTestCase() {

    private lateinit var savedSettings: MamlSettings.State
    private lateinit var savedFolding: MamlCodeFoldingSettings.State

    override fun setUp() {
        super.setUp()
        savedSettings = copy(MamlSettings.getInstance().state)
        savedFolding = copy(MamlCodeFoldingSettings.getInstance().state)
    }

    override fun tearDown() {
        try {
            MamlSettings.getInstance().loadState(savedSettings)
            MamlCodeFoldingSettings.getInstance().loadState(savedFolding)
        } finally {
            super.tearDown()
        }
    }

    // FLD-2: a change to the grouping option regroups the Unicode escape folds of open editors, folds the group
    // when one of them was folded, and leaves every other fold alone, including one the user made over an escape.
    fun testGroupingChangeRegroupsEscapeFoldsOnly() {
        MamlCodeFoldingSettings.getInstance().isGroupUnicodeEscapes = false
        myFixture.configureByText(
            "test.maml",
            "{\n  name: \"x\"\n  a: \"\\u{1F600}\"\n  b: \"\\u{263A}\\u{zz}\"\n  c: \"\\u{2605}\"\n}",
        )
        val text = myFixture.editor.document.text
        val nameRange = TextRange.from(text.indexOf("name"), "name: \"x\"".length)
        val starRange = TextRange.from(text.indexOf("\\u{2605}"), "\\u{2605}".length)
        val folding = myFixture.editor.foldingModel
        CodeFoldingManager.getInstance(project).updateFoldRegions(myFixture.editor)
        folding.runBatchFoldingOperation {
            folding.removeFoldRegion(region(starRange))
            folding.addFoldRegion(starRange.startOffset, starRange.endOffset, "...")!!.isExpanded = false
            folding.addFoldRegion(nameRange.startOffset, nameRange.endOffset, "...")!!.isExpanded = false
            escapeFolds().forEachIndexed { i, fold -> fold.isExpanded = i == 1 }
        }
        assertEquals(listOf("😀", "☺"), escapeFolds().map { it.placeholderText })
        assertEquals(listOf(null, null), escapeFolds().map { it.group })

        withProvider { component ->
            checkBox(component, MamlBundle.message("folding.unicode.escapes.group")).doClick()
        }
        NonBlockingReadActionImpl.waitForAsyncTaskCompletion()
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
        // What the platform's refresh after Apply does: clear the folding cache and run the folding pass.
        CodeFoldingManager.getInstance(project).scheduleAsyncFoldingUpdate(myFixture.editor)
        CodeFoldingManager.getInstance(project).updateFoldRegions(myFixture.editor)

        val escapes = escapeFolds()
        assertEquals(listOf("😀", "☺"), escapes.map { it.placeholderText })
        assertNotNull(escapes[0].group)
        assertEquals(escapes[0].group, escapes[1].group)
        assertEquals(listOf(false, false), escapes.map { it.isExpanded })
        for (range in listOf(nameRange, starRange)) {
            assertEquals("...", region(range).placeholderText)
            assertFalse(region(range).isExpanded)
        }
    }

    private fun region(range: TextRange) = myFixture.editor.foldingModel.getFoldRegion(range.startOffset, range.endOffset)!!

    private fun escapeFolds() = myFixture.editor.foldingModel.allFoldRegions.filter {
        myFixture.editor.document.getText(it.textRange).startsWith("\\u{") && it.placeholderText != "..."
    }

    // Values saved by the old Languages & Frameworks page load unchanged and show on the Code Folding page.
    fun testStoredPreviewLengthsSurvive() {
        val stored = """
            <component name="com.davidseptimus.maml.settings.MamlSettings">
              <option name="commentPreviewWords" value="7" />
              <option name="multilineStringPreviewWords" value="12" />
            </component>
        """.trimIndent()
        MamlSettings.getInstance().loadState(XmlSerializer.deserialize(JDOMUtil.load(stored), MamlSettings.State::class.java))

        withProvider { component ->
            val (comments, strings) = spinners(component)
            assertEquals(7, comments.value)
            assertEquals(12, strings.value)
            comments.value = 3
            strings.value = 4
        }

        assertEquals(3, MamlSettings.getInstance().commentPreviewWords)
        assertEquals(4, MamlSettings.getInstance().multilineStringPreviewWords)
    }

    // SET-1: out-of-range values are replaced by the nearest allowed one when the page applies.
    fun testOutOfRangePreviewLengthsAreClampedOnApply() {
        MamlSettings.getInstance().commentPreviewWords = -3
        MamlSettings.getInstance().multilineStringPreviewWords = 500

        withProvider { }

        assertEquals(1, MamlSettings.getInstance().commentPreviewWords)
        assertEquals(50, MamlSettings.getInstance().multilineStringPreviewWords)
    }

    // Search Everywhere lists both checkboxes under the MAML name and can toggle them.
    fun testOptionDescriptors() {
        MamlCodeFoldingSettings.getInstance().isGroupUnicodeEscapes = false
        val options = MamlCodeFoldingOptionsProvider().getOptionDescriptors("id") { it }
            .map { it as BooleanOptionDescription }
        assertEquals(
            listOf("unicode.escapes", "unicode.escapes.group").map { "MAML: " + MamlBundle.message("folding.$it") },
            options.map { it.option },
        )
        options[1].setOptionState(true)
        assertTrue(MamlCodeFoldingSettings.getInstance().isGroupUnicodeEscapes)
        assertTrue(options[1].isOptionEnabled)
    }

    // Turning the collapse option on from Search Everywhere folds the escapes of open editors.
    fun testCollapseOptionFoldsOpenEditors() {
        MamlCodeFoldingSettings.getInstance().isCollapseUnicodeEscapes = false
        myFixture.configureByText("test.maml", "{ a: \"\\u{1F600}\" }")
        val editor = myFixture.editor
        EditorTestUtil.buildInitialFoldingsInBackground(editor)
        assertEquals(listOf(true), escapeFolds().map { it.isExpanded })

        val collapse = MamlCodeFoldingOptionsProvider().getOptionDescriptors("id") { it }.first() as BooleanOptionDescription
        collapse.setOptionState(true)
        CodeFoldingManager.getInstance(project).updateFoldRegions(editor)

        assertEquals(listOf(false), escapeFolds().map { it.isExpanded })
    }

    fun testNoLanguagesAndFrameworksPage() {
        val ids = Configurable.APPLICATION_CONFIGURABLE.extensionList.mapNotNull { it.id }
        assertFalse(ids.any { it.startsWith("com.davidseptimus.maml") })
    }

    private fun withProvider(edit: (JComponent) -> Unit) {
        val provider = MamlCodeFoldingOptionsProvider()
        try {
            val component = provider.createComponent()!!
            provider.reset()
            edit(component)
            provider.apply()
        } finally {
            provider.disposeUIResources()
        }
    }

    private fun checkBox(component: JComponent, text: String): JCheckBox =
        UIUtil.findComponentsOfType(component, JCheckBox::class.java).single { it.text == text }

    private fun spinners(component: JComponent): List<JSpinner> =
        UIUtil.findComponentsOfType(component, JSpinner::class.java).also { assertEquals(2, it.size) }

    private inline fun <reified T : Any> copy(state: T): T =
        XmlSerializer.deserialize(XmlSerializer.serialize(state), T::class.java)
}
