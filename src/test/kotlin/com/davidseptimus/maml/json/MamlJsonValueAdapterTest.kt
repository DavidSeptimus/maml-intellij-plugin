package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlArray
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/** Each value, and its token, has the JSON Schema type of its PSI type (PAR-4). A bare word has none. */
class MamlJsonValueAdapterTest : BasePlatformTestCase() {

    fun testScalarValuesHaveTheTypeOfTheirLiteral() {
        val file = myFixture.configureByText("test.maml", "[\"a\", \"\"\"b\"\"\", 1, true, null, word]")
        val items = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!.valueList
        val expected = listOf("string", "string", "number", "boolean", "null", "none")
        for ((item, type) in items.zip(expected)) {
            for (element in listOf(item, item.firstChild)) {
                assertEquals(element.text, type, typeOf(MamlJsonGenericValueAdapter(element)))
            }
        }
    }

    private fun typeOf(adapter: MamlJsonGenericValueAdapter): String {
        val types = listOfNotNull(
            "string".takeIf { adapter.isStringLiteral },
            "number".takeIf { adapter.isNumberLiteral },
            "boolean".takeIf { adapter.isBooleanLiteral },
            "null".takeIf { adapter.isNull },
        )
        return types.singleOrNull() ?: types.ifEmpty { listOf("none") }.joinToString()
    }
}
