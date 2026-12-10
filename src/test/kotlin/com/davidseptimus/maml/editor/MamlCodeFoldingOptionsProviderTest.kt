package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.codeInsight.folding.CodeFoldingManager
import com.intellij.ide.ui.search.BooleanOptionDescription
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.util.JDOMUtil
import com.intellij.openapi.util.TextRange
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

    // FLD-2: the provider leaves the user's folds alone and lets the platform's refresh rebuild folding,
    // and a change to the grouping option still reaches the Unicode escape folds of open editors.
    fun testGroupingChangeKeepsTheUsersFolds() {
        MamlCodeFoldingSettings.getInstance().isGroupUnicodeEscapes = false
        myFixture.configureByText("test.maml", "{\n  name: \"x\"\n  a: \"\\u{1F600}\"\n  b: \"\\u{263A}\"\n}")
        val editor = myFixture.editor
        val folding = editor.foldingModel
        CodeFoldingManager.getInstance(project).updateFoldRegions(editor)
        assertEquals(listOf(null, null), escapeFolds().map { it.group })
        folding.runBatchFoldingOperation { folding.addFoldRegion(2, 13, "...")!!.isExpanded = false }

        withProvider { component ->
            checkBox(component, MamlBundle.message("folding.unicode.escapes.group")).doClick()
        }
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
        // What the platform's refresh after Apply does: clear the folding cache and run the folding pass.
        CodeFoldingManager.getInstance(project).scheduleAsyncFoldingUpdate(editor)
        CodeFoldingManager.getInstance(project).updateFoldRegions(editor)

        assertTrue(MamlCodeFoldingSettings.getInstance().isGroupUnicodeEscapes)
        val groups = escapeFolds().map { it.group }
        assertEquals(2, groups.size)
        assertNotNull(groups.first())
        assertEquals(1, groups.toSet().size)
        val manual = folding.allFoldRegions.single { TextRange.areSegmentsEqual(it, TextRange(2, 13)) }
        assertFalse(manual.isExpanded)
    }

    private fun escapeFolds() =
        myFixture.editor.foldingModel.allFoldRegions.filter { myFixture.editor.document.getText(it.textRange).startsWith("\\u{") }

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
