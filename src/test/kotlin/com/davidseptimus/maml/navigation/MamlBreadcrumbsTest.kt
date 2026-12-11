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

    // Number and keyword keys (PAR-2) and escaped names show their decoded name.
    fun testNumberKeywordAndEscapedKeys() {
        assertEquals(listOf("200", "true", "ab"), crumbs("{ 200: { true: { \"a\\u{62}\": <caret>1 } } }"))
    }

    // A key typed without its colon yet is a key value too (PAR-5).
    fun testKeyWithoutColon() {
        assertEquals(listOf("a", "b"), crumbs("{ a: { b<caret> } }"))
    }

    // Escaped, as in the structure view, so that a crumb stays on one line.
    fun testNameWithALineBreakIsEscaped() {
        assertEquals(listOf("x\\ny", "b"), crumbs("{ \"x\\ny\": { b<caret>: 1 } }"))
    }

    // A key whose name is not known shows its text as written, not with its backslash doubled.
    fun testKeyWhoseNameIsNotKnownShowsItsText() {
        assertEquals(listOf("a\\u{e9}", "b"), crumbs("{ \"a\\u{e9}\": { b<caret>: 1 } }"))
    }

    // Nor does a control character that makes the name unknown show as itself.
    fun testControlCharacterInAKeyIsEscaped() {
        assertEquals(listOf("a\\u{C}b", "c"), crumbs("{ \"a\u000Cb\": { c<caret>: 1 } }"))
    }

    private fun crumbs(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        return myFixture.breadcrumbsAtCaret.map { it.text }
    }
}
