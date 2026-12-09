package com.davidseptimus.maml.navigation

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Breadcrumbs (and the sticky lines built from them) show the key path and array indices (NAV-1).
 */
class MamlBreadcrumbsTest : BasePlatformTestCase() {

    fun testKeysAndArrayIndices() {
        assertEquals(listOf("a", "list", "1", "c"), crumbs("{ a: { list: [1, { c: <caret>2 }] } }"))
    }

    fun testQuotedKeyShowsItsName() {
        assertEquals(listOf("my key"), crumbs("{ \"my key\": <caret>1 }"))
    }

    fun testNestedArrays() {
        assertEquals(listOf("m", "0", "1"), crumbs("{ m: [[1, <caret>2]] }"))
    }

    private fun crumbs(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        return myFixture.breadcrumbsAtCaret.map { it.text }
    }
}
