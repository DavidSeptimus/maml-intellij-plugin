package com.davidseptimus.maml.json

import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.lang.documentation.ide.IdeDocumentationTargetProvider
import com.intellij.platform.backend.documentation.impl.computeDocumentationBlocking

/** Quick documentation from the bound schema, looked up the way the IDE does (JSN-5). */
class MamlSchemaDocumentationTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        bindSchema(
            """
            {
              "type": "object",
              "properties": {
                "color": { "description": "The fill colour.", "enum": ["red", "green"] },
                "size": { "description": "Edge length in pixels.", "type": "integer" },
                "outer": { "description": "The outer box.", "type": "object" }
              }
            }
            """.trimIndent()
        )
    }

    private fun docAtCaret(text: String): String? {
        configure(text)
        val targets = IdeDocumentationTargetProvider.getInstance(project)
            .documentationTargets(myFixture.editor, myFixture.file, myFixture.caretOffset)
        return targets.firstNotNullOfOrNull { computeDocumentationBlocking(it.createPointer())?.html }
    }

    fun testDocOnKey() {
        assertTrue(docAtCaret("{ co<caret>lor: \"red\" }").orEmpty().contains("The fill colour."))
    }

    fun testDocOnValue() {
        assertTrue(docAtCaret("{ size: 1<caret>2 }").orEmpty().contains("Edge length in pixels."))
    }

    fun testDocOnQuotedValue() {
        assertTrue(docAtCaret("{ color: \"r<caret>ed\" }").orEmpty().contains("The fill colour."))
    }

    fun testNoSchemaDocOnAComment() {
        assertFalse(docAtCaret("{\n  size: 1 # a co<caret>mment\n}").orEmpty().contains("Edge length in pixels."))
    }

    fun testNoSchemaDocOnPunctuationOrWhitespace() {
        assertFalse(docAtCaret("{ outer: <caret>{ a: 1 } }").orEmpty().contains("The outer box."))
        assertFalse(docAtCaret("{ outer: { a: 1,<caret>  b: 2 } }").orEmpty().contains("The outer box."))
    }

    fun testNoSchemaDocWithoutSchema() {
        bindSchema("""{ "type": "object" }""")
        assertFalse(docAtCaret("{ co<caret>lor: \"red\" }").orEmpty().contains("The fill colour."))
    }
}
