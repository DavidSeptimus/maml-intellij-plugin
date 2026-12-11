package com.davidseptimus.maml.navigation

import com.intellij.ide.actions.QualifiedNameProviderUtil
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.datatransfer.DataFlavor

/**
 * Copy Reference gives a key's structural path, in the JSON plugin's format (NAV-1).
 */
class MamlCopyReferenceTest : BasePlatformTestCase() {

    fun testKeyPathWithArrayIndices() {
        assertEquals("a.list[1].c", copyReference("{ a: { list: [1, { c<caret>: 2 }] } }"))
    }

    fun testPathStartingWithAnArrayIndex() {
        assertEquals("\$[0].id", copyReference("[{ i<caret>d: 1 }]"))
    }

    fun testDecodedNumberAndKeywordKeys() {
        assertEquals("ab.200.true", copyReference("{ \"a\\u{62}\": { 200: { tr<caret>ue: 1 } } }"))
    }

    fun testElementInsideAValue() {
        configure("{ m: [1, <caret>2] }")
        assertEquals("m[1]", QualifiedNameProviderUtil.getQualifiedName(myFixture.file.findElementAt(myFixture.caretOffset)!!))
    }

    fun testKeyInAStrayObjectHasNoPath() {
        configure("{ x: 1, { y<caret>: 2 } }")
        assertNull(QualifiedNameProviderUtil.getQualifiedName(myFixture.elementAtCaret))
    }

    // A name with a '.' is quoted, so the path differs from the one through nested keys.
    fun testNameWithADotIsQuoted() {
        assertEquals("\$[\"a.b\"].c", copyReference("{ \"a.b\": { c<caret>: 1 } }"))
        assertEquals("a.b.c", copyReference("{ a: { b: { c<caret>: 1 } } }"))
    }

    // Any name that MAML would quote is quoted, with MAML's escapes.
    fun testOtherNamesThatNeedQuotes() {
        configure("{ x: { \"a[0]\": { \"my \\\"key\\\"\": [1, <caret>2] } } }")
        assertEquals(
            "x[\"a[0]\"][\"my \\\"key\\\"\"][1]",
            QualifiedNameProviderUtil.getQualifiedName(myFixture.file.findElementAt(myFixture.caretOffset)!!),
        )
        assertEquals("\$[\"1.5\"].true.200", copyReference("{ \"1.5\": { true: { 2<caret>00: 1 } } }"))
    }

    // A key whose name is not known (lowercase hex) has no path, so the keys under it have none either.
    fun testKeyUnderAKeyWhoseNameIsNotKnownHasNoPath() {
        configure("{ \"a\\u{e9}\": { b<caret>: 1 } }")
        assertNull(QualifiedNameProviderUtil.getQualifiedName(myFixture.elementAtCaret))
    }

    private fun configure(text: String) = myFixture.configureByText("test.maml", text)

    private fun copyReference(text: String): String {
        configure(text)
        myFixture.performEditorAction(IdeActions.ACTION_COPY_REFERENCE)
        return CopyPasteManager.getInstance().getContents<String>(DataFlavor.stringFlavor)!!
    }
}
