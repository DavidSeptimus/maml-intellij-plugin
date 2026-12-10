package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlKey
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * A key, and a key's own token, is a string name for JSON Schema, even when it lexes as NUMBER, TRUE,
 * FALSE or NULL (PAR-2).
 */
class MamlJsonKeyAdapterTest : BasePlatformTestCase() {

    fun testNumberAndKeywordKeysAreStrings() {
        val file = myFixture.configureByText("test.maml", "{ 200: 1, true: 2, null: 3, name: 4 }")
        val keys = PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java)
        assertEquals(4, keys.size)
        for (key in keys) {
            for (element in listOf(key, key.firstChild)) {
                val adapter = MamlJsonGenericValueAdapter(element)
                assertTrue("${element.text} should be a string", adapter.isStringLiteral)
                assertFalse(adapter.isNumberLiteral)
                assertFalse(adapter.isBooleanLiteral)
                assertFalse(adapter.isNull)
            }
        }
    }
}
