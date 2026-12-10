package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.inspections.MamlDuplicateKeysInspection
import com.davidseptimus.maml.intentions.targetContainer
import com.davidseptimus.maml.json.MamlJsonPsiWalker
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlInvalidKey
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlNumberLiteral
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.codeInsight.TargetElementUtil
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil

/**
 * A word with a character that no MAML token takes (`😂`, `§`, `a😂b`) is an invalid value or an invalid key, with
 * one error over the whole word. A parser error left empty in front of it would be drawn over one UTF-16 unit,
 * which for a character outside the BMP is half of it and shows nothing inline.
 */
class MamlInvalidCharactersTest : MamlCodeInsightTestCase() {

    fun testEmojiValue() = checkErrors("{ key: 😂 }", "😂@7..9: Invalid value '😂'")

    fun testEmojiValueWithoutSpaces() = checkErrors("{key:😂}", "😂@5..7: Invalid value '😂'")

    fun testEmojiArrayItem() = checkErrors("[😂]", "😂@1..3: Invalid value '😂'")

    fun testEmojiAfterItemIsTheNextItem() =
        checkErrors("[1 😂]", " @2..3: ',' or ']' expected, got '😂'", "😂@3..5: Invalid value '😂'")

    fun testEmojiDocument() = checkErrors("😂", "😂@0..2: Invalid value '😂'")

    fun testBmpCharacterValue() = checkErrors("{ key: § }", "§@7..8: Invalid value '§'")

    fun testEmojiInsideAWordMarksTheWholeWord() = checkErrors("{ key: a😂b }", "a😂b@7..11: Invalid value 'a😂b'")

    fun testLeadingPlusIsOneInvalidValue() = checkErrors("{ n: +1 }", "+1@5..7: Invalid value '+1'")

    // A stray character after a complete value is still a missing separator, and the next member parses.
    fun testSemicolonSeparatorIsAMissingSeparator() =
        checkErrors("{ a: 1; b: 2 }", ";@6..7: ',' or '}' expected, got ';'")

    fun testEmojiKey() = checkErrors("{ 😂: 1 }", "😂@2..4: ${invalidKey("😂")}")

    fun testEmojiKeyOnItsOwnLine() = checkErrors("{\n  😂: 1\n  b: 2\n}", "😂@4..6: ${invalidKey("😂")}")

    fun testEmojiAtTheEndOfAKey() = checkErrors("{ a😂: 1 }", "a😂@2..5: ${invalidKey("a😂")}")

    fun testEmojiKeyAfterAMissingComma() = checkErrors(
        "{ a: 1 😂: 2 }",
        " @6..7: ',' or '}' expected, got '😂'",
        "😂@7..9: ${invalidKey("😂")}",
    )

    // A document is one value, so a key value without braces is a value followed by an unexpected colon, as for `a: 1`.
    // Glued to the item before it, a stray character is the missing separator, as in an object, not an item.
    fun testSemicolonInArrayIsAMissingSeparator() {
        checkErrors("[1; 2]", ";@2..3: ',' or ']' expected, got ';'")
        val array = PsiTreeUtil.findChildOfType(myFixture.file, MamlArray::class.java)!!
        assertEquals(listOf("1", "2"), array.valueList.map { it.text })
    }

    // An invalid key on the line after a colon is the next member, not the missing value (a:⏎ b: 1).
    fun testInvalidKeyOnTheLineAfterAColon() {
        val file = configure("{\n  a:\n  server.port: 8080\n  b c.d: 1\n}")
        val keyValues = PsiTreeUtil.findChildrenOfType(file, MamlKeyValue::class.java)
        assertEquals(listOf("a", "server.port", "b", "c.d"), keyValues.map { (it.key ?: it.invalidKey)!!.text })
        assertEquals(listOf(null, "8080", null, "1"), keyValues.map { it.value?.text })
    }

    fun testContainerIntentionsTargetTheValueOfAnInvalidKey() {
        val file = configure("{ a<caret>😂: { x: 1, y: 2 }, b: 3 }")
        val leaf = file.findElementAt(myFixture.caretOffset)!!
        assertEquals("{ x: 1, y: 2 }", targetContainer(leaf)?.text)
    }

    // After an error, recovery stops at an invalid key or item right after a comma, as at a plain one.
    fun testInvalidKeyAndItemAfterACommaFollowingAnError() {
        checkErrors("{ a: 1 2,😂: 3 }", " @6..7: ',' or '}' expected, got '2'", "😂@9..11: ${invalidKey("😂")}")
        checkErrors("[1 :,😂]", " @2..3: ',' or ']' expected, got ':'", "😂@5..7: Invalid value '😂'")
    }

    // A word that starts with a number is a broken value, not an invalid key, outside the key position.
    fun testBrokenNumberValueIsNotAnInvalidKey() {
        for (text in listOf("{ msg: ping 10.0.0.1:8080 }", "{\n  addr:\n    10.0.0.1:8080\n}")) {
            val file = configure(text)
            assertEmpty(text, PsiTreeUtil.findChildrenOfType(file, MamlInvalidKey::class.java))
        }
        val addr = PsiTreeUtil.findChildOfType(myFixture.file, MamlKeyValue::class.java)!!
        assertEquals("10.0", addr.value?.text)
    }

    fun testEmojiKeyWithoutBraces() = checkErrors("😂: 1", "😂@0..2: Invalid value '😂'", ":@2..3: ':' unexpected")

    fun testQuotedEmojiKeyAndValueAreValid() = checkErrors("{ \"😂\": \"😂\" }")

    fun testInvalidKeyValueStillParses() {
        val file = configure("{ 😂: 1 }")
        assertNull(PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java))
        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)!!
        assertNull(keyValue.key)
        assertEquals("😂", keyValue.invalidKey!!.text)
        assertInstanceOf(keyValue.value, MamlNumberLiteral::class.java)
    }

    fun testInvalidKeyIsNotAKey() {
        val file = configure("{ a😂: 1, a: 2 }")
        assertEquals(listOf("a"), PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java).map { it.name })
        assertEquals(listOf("a😂"), PsiTreeUtil.findChildrenOfType(file, MamlInvalidKey::class.java).map { it.text })
    }

    fun testInvalidValueHoldsTheWholeWord() {
        val file = configure("{ key: a😂b }")
        val value = PsiTreeUtil.findChildrenOfType(file, MamlInvalidValue::class.java).single()
        assertEquals("a😂b", value.text)
        assertFalse(MamlJsonPsiWalker.isQuotedString(value))
    }

    fun testInvalidKeyHasNoSchemaPositionOrPropertyName() {
        val file = configure("{ 😂: { x: 1 }, a: 2 }")
        val x = PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java).first { it.name == "x" }
        assertNull(MamlJsonPsiWalker.findPosition(x, true))
        assertNull(MamlPsiUtil.structuralPath(x))
        assertEquals(setOf("x"), MamlJsonPsiWalker.getPropertyNamesOfParentObject(x, null))
        val a = PsiTreeUtil.findChildrenOfType(file, MamlKey::class.java).first { it.name == "a" }
        assertEquals(setOf("a"), MamlJsonPsiWalker.getPropertyNamesOfParentObject(a, null))
    }

    fun testInvalidKeyIsNoRenameOrUsagesTarget() {
        configure("{ a<caret>😂: 1, a: 2 }")
        assertNull(TargetElementUtil.findTargetElement(myFixture.editor, TargetElementUtil.getInstance().allAccepted))
    }

    fun testInvalidKeysAreNotDuplicates() {
        myFixture.enableInspections(MamlDuplicateKeysInspection())
        configure("{ 😂: 1, 😂: 2 }")
        assertEmpty(myFixture.doHighlighting().filter { it.inspectionToolId == "MamlDuplicateKeys" })
    }

    fun testWrapInvalidValueInQuotes() {
        configure("{ key: a<caret>😂b }")
        launch("annotator.invalid.value.quickfix.wrap.in.quotes")
        myFixture.checkResult("{ key: \"a😂b\" }")
    }

    fun testQuoteInvalidKey() {
        configure("{ a<caret>😂: 1 }")
        launch("inspection.invalid.key.quickfix")
        myFixture.checkResult("{ \"a😂\": 1 }")
    }

    private fun invalidKey(text: String) = message("annotator.invalid.key.characters", text)

    /** Each error as `text@start..end: description`, in document order. */
    private fun checkErrors(text: String, vararg expected: String) {
        configure(text)
        val actual = myFixture.doHighlighting(HighlightSeverity.ERROR)
            .sortedBy { it.startOffset }
            .map { "${it.text}@${it.startOffset}..${it.endOffset}: ${it.description}" }
        assertEquals(expected.toList(), actual)
    }
}
