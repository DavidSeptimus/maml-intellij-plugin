package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.psi.PsiElement
import com.intellij.psi.util.parentOfType
import com.intellij.util.ThreeState

/** The schema position the walker computes for keys, values and pairs (JSN-1). */
class MamlJsonPsiWalkerTest : MamlCodeInsightTestCase() {

    private inline fun <reified T : PsiElement> atCaret(text: String): T {
        configure(text)
        return myFixture.file.findElementAt(myFixture.caretOffset)!!.parentOfType<T>(withSelf = true)!!
    }

    private fun pointer(element: PsiElement, force: Boolean): String =
        MamlJsonPsiWalker.findPosition(element, force)!!.toJsonPointer()

    fun testKeyStepIsAddedOnceForAKeyInAPair() {
        val key = atCaret<MamlKey>("{ a: { <caret>b: 1 } }")
        assertEquals("/a/b", pointer(key, force = true))
        assertEquals("/a", pointer(key, force = false))
    }

    fun testPairPosition() {
        val pair = atCaret<MamlKeyValue>("{ a: { <caret>b: 1 } }")
        assertEquals("/a/b", pointer(pair, force = true))
        assertEquals("/a", pointer(pair, force = false))
    }

    fun testValuePosition() {
        val value = atCaret<MamlValue>("{ a: [1, { b: <caret>2 }] }")
        assertEquals("/a/1/b", pointer(value, force = true))
    }

    fun testKeyOfACompletePairIsTheElementToCheck() {
        val key = atCaret<MamlKey>("{ <caret>name: 1 }")
        val checkable = MamlJsonPsiWalker.findElementToCheck(key.firstChild)
        assertSame(key, checkable)
        assertEquals(ThreeState.YES, MamlJsonPsiWalker.isName(checkable))
    }

    fun testValueIsTheElementToCheck() {
        val value = atCaret<MamlValue>("{ name: <caret>1 }")
        val checkable = MamlJsonPsiWalker.findElementToCheck(value.firstChild)
        assertSame(value, checkable)
        assertEquals(ThreeState.NO, MamlJsonPsiWalker.isName(checkable))
    }

    fun testNumberAndKeywordKeysAreNames() {
        for ((text, pointer) in listOf("{ a: { 2<caret>00: 1 } }" to "/a/200", "{ a: { tr<caret>ue: 1 } }" to "/a/true", "{ nu<caret>ll: 1 }" to "/null")) {
            val key = atCaret<MamlKey>(text)
            val checkable = MamlJsonPsiWalker.findElementToCheck(key.firstChild)
            assertSame(text, key, checkable)
            assertEquals(text, ThreeState.YES, MamlJsonPsiWalker.isName(checkable))
            assertEquals(text, pointer, pointer(key, force = true))
            assertEquals(text, "\"" + key.name + "\"", MamlJsonPsiWalker.getNodeTextForValidation(key))
            assertEquals(text, "\"" + key.name + "\"", MamlJsonPsiWalker.getNodeTextForValidation(key.firstChild))
        }
    }
}
