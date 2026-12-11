package com.davidseptimus.maml.structure

import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.ide.util.treeView.smartTree.SortableTreeElement
import com.intellij.ide.util.treeView.smartTree.Sorter
import com.intellij.ide.util.treeView.smartTree.TreeElement
import com.intellij.openapi.util.Disposer
import com.intellij.psi.PsiElement
import com.intellij.testFramework.PlatformTestUtil

class MamlStructureViewTest : MamlCodeInsightTestCase() {

    fun testNestedObjectsAndArrays() {
        configure(
            """
            {
              name: "maml"
              "quoted key": 1
              server: { host: "localhost", ports: [80, 443] }
              items: [{ id: 1 }, "plain"]
            }
            """.trimIndent()
        )
        myFixture.testStructureView { view ->
            PlatformTestUtil.expandAll(view.tree)
            PlatformTestUtil.assertTreeEqual(
                view.tree,
                """
                -test.maml
                 name
                 quoted key
                 -server
                  host
                  ports
                 -items
                  -object
                   id
                """.trimIndent()
            )
        }
    }

    // An invalid key has no name, so its member is not listed, as a key without its colon is not.
    fun testInvalidKeyIsNotListed() {
        configure("{ 😂: 1, a😂: { b: 2 }, c: 3 }")
        myFixture.testStructureView { view ->
            PlatformTestUtil.expandAll(view.tree)
            PlatformTestUtil.assertTreeEqual(view.tree, "-test.maml\n c")
        }
    }

    fun testArrayWithOnlyInvalidKeysIsNotListed() {
        configure("{ list: [[{ 😂: 1 }]] }")
        myFixture.testStructureView { view ->
            PlatformTestUtil.expandAll(view.tree)
            PlatformTestUtil.assertTreeEqual(view.tree, "-test.maml\n list")
        }
    }

    private fun render(element: TreeElement, depth: Int = 0, out: StringBuilder = StringBuilder()): String {
        val presentation = element.presentation
        val location = presentation.locationString?.let { " ($it)" } ?: ""
        if (depth > 0) out.append("  ".repeat(depth - 1)).append(presentation.presentableText).append(location).append('\n')
        element.children.forEach { render(it, depth + 1, out) }
        return out.toString()
    }

    private fun root(text: String): MamlStructureViewElement =
        MamlStructureViewElement(myFixture.configureByText("test.maml", text) as MamlFile)

    fun testNestedArraysAreShownAndLabelled() {
        val tree = render(root("{items: [{a: 1}, [{b: 2}], [1, 2], 3, {}], name: \"x\"}"))
        assertEquals(
            """
            items
              object
                a (1)
              array
                object
                  b (2)
            name ("x")

            """.trimIndent(),
            tree
        )
    }

    // Keys without their colon yet and keys inside a stray object are not members (PAR-1, PAR-5).
    fun testOnlyPropertiesAreShown() {
        assertEquals("a (1)\nc (2)\n", render(root("{\n  a: 1\n  b\n  {x: 1}\n  c: 2\n}")))
    }

    // An array is an item only when it holds a property; a key without its colon is not one.
    fun testArrayWithOnlyAKeyWithoutColonIsNotShown() {
        assertEquals("list\n", render(root("{ list: [[ { a } ]] }")))
    }

    fun testTopLevelArray() {
        assertEquals("object\n  a (1)\narray\n  object\n    b (2)\n", render(root("[{a: 1}, [{b: 2}], true]")))
    }

    fun testMultilineValuesStayOnOneRow() {
        val tree = render(root("{text: \"\"\"\nfirst line\nsecond line\n\"\"\"}"))
        assertEquals("text (\"\"\" first line second line \"\"\")\n", tree)
    }

    fun testArrayItemsSortInArrayOrder() {
        val items = (0..11).joinToString(", ") { "{k$it: $it}" }
        val array = root("{list: [$items]}").children.single()
        val keys = array.children.map { (it as SortableTreeElement).alphaSortKey }

        @Suppress("UNCHECKED_CAST")
        val comparator = Sorter.ALPHA_SORTER.comparator as Comparator<Any>
        val sorted = array.children.sortedWith(comparator).map { (it as SortableTreeElement).alphaSortKey }
        assertEquals(keys, sorted)
    }

    fun testKeyNamesWithEscapesStayOnOneRow() {
        assertEquals("line\\nbreak (1)\nq\\\"uote (2)\n", render(root("{\"line\\nbreak\": 1, \"q\\\"uote\": 2}")))
    }

    private fun editorElementText(text: String): String? {
        val file = myFixture.configureByText("test.maml", text) as MamlFile
        val model = MamlStructureViewModel(file, myFixture.editor)
        try {
            return (model.currentEditorElement as? PsiElement)?.text
        } finally {
            Disposer.dispose(model)
        }
    }

    fun testCaretInPrimitiveArraySelectsItsKeyValue() {
        assertEquals("tags: [\"dev\", \"test\"]", editorElementText("{tags: [\"dev\", \"t<caret>est\"]}"))
    }

    fun testCaretInObjectValueSelectsItsKeyValue() {
        assertEquals("a: {b: 1,  }", editorElementText("{a: {b: 1, <caret> }}"))
    }

    // A key typed without its colon has no node, so the property around it is selected.
    fun testCaretInKeyWithoutColonSelectsTheEnclosingProperty() {
        assertEquals("a: { b\n c: 1 }", editorElementText("{ a: { b<caret>\n c: 1 } }"))
    }

    // Nor does a property in a stray object or under an invalid key.
    fun testCaretInAStrayObjectSelectsTheEnclosingProperty() {
        assertEquals("a: { x: 1, { y: 2 } }", editorElementText("{ a: { x: 1, { y<caret>: 2 } } }"))
        // Nothing below the file has a node here; the model reports the file as no element.
        assertNull(editorElementText("{ a: 1, 😂: { y<caret>: 2 } }"))
    }

}
