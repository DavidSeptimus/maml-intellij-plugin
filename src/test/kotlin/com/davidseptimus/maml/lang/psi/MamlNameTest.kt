package com.davidseptimus.maml.lang.psi

import com.intellij.navigation.NavigationItem
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class MamlNameTest : BasePlatformTestCase() {

    private fun keys(text: String): List<MamlKey> {
        val file = myFixture.configureByText("test.maml", text)
        return PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java).toList()
    }

    fun testUnquotedKeyName() {
        assertEquals(listOf("plain-key_1"), keys("{plain-key_1: 1}").map { it.name })
    }

    fun testQuotedKeyNameIsUnescaped() {
        val names = keys("{\"a b\": 1, \"q\\\"uote\": 2, \"back\\\\slash\": 3, \"tab\\tnl\\n\": 4, \"star \\u{2605}\": 5}")
            .map { it.name }
        assertEquals(listOf("a b", "q\"uote", "back\\slash", "tab\tnl\n", "star \u2605"), names)
    }

    fun testMalformedEscapesAreKeptAsWritten() {
        assertEquals(listOf("bad\\x \\u{D800}"), keys("{\"bad\\x \\u{D800}\": 1}").map { it.name })
    }

    fun testSetNameEscapesQuotedKeys() {
        val key = keys("{\"old\": 1}").single()
        WriteCommandAction.runWriteCommandAction(project) { key.setName("new \"name\"\\") }
        assertEquals("{\"new \\\"name\\\"\\\\\": 1}", myFixture.file.text)
        assertEquals("new \"name\"\\", PsiTreeUtil.findChildOfType(myFixture.file, MamlKey::class.java)?.name)
    }

    fun testOnlyStringValuesHaveNames() {
        val file = myFixture.configureByText("test.maml", "{a: {b: 1}, c: [1], d: \"text\", e: 2}")
        val names = PsiTreeUtil.findChildrenOfType(file, MamlKeyValue::class.java).associate { it.key!!.name to (it.value as? NavigationItem)?.name }
        assertEquals(mapOf("a" to null, "b" to null, "c" to null, "d" to "text", "e" to null), names)
    }
}
