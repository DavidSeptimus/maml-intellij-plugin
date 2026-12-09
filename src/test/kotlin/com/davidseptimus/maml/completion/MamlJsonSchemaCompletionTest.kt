package com.davidseptimus.maml.completion

import com.davidseptimus.maml.inspections.MamlJsonSchemaComplianceInspectionTest
import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.codeInsight.lookup.Lookup

class MamlJsonSchemaCompletionTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        bindSchema(MamlJsonSchemaComplianceInspectionTest.SCHEMA)
    }

    private fun pick(lookupString: String) {
        val item = myFixture.lookupElements.orEmpty().single { it.lookupString == lookupString }
        myFixture.lookup.currentItem = item
        myFixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
    }

    fun testPropertyNamesInEmptyObject() {
        configure("{\n  <caret>\n}")
        assertSameElements(completionVariants(), "color", "count", "my key", "name")
    }

    fun testEnumValues() {
        configure("{ color: <caret> }")
        assertSameElements(completionVariants(), "\"green\"", "\"red\"")
    }

    fun testInsertPropertyName() {
        configure("{\n  <caret>\n}")
        myFixture.completeBasic()
        pick("color")
        myFixture.checkResult("{\n  color: <caret>\n}")
    }

    @KnownBroken("JSN-1", note = "a key that needs quotes is inserted unquoted, which does not parse")
    fun testInsertKeyThatNeedsQuotes() {
        configure("{\n  <caret>\n}")
        myFixture.completeBasic()
        pick("my key")
        myFixture.checkResult("{\n  my key: <caret>\n}")
    }
}
