package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Rename accepts any non-empty name and quotes it when it is not a valid unquoted key (REF-4).
 */
class MamlKeyRenameTest : BasePlatformTestCase() {

    fun testKeywordNameIsQuoted() = doTest("{ <caret>enabled: 1 }", "true", "{ \"true\": 1 }")

    fun testNameWithSpaceIsQuoted() = doTest("{ <caret>a: 1 }", "my key", "{ \"my key\": 1 }")

    fun testNumberNameIsQuoted() = doTest("{ <caret>a: 1 }", "200", "{ \"200\": 1 }")

    fun testIdentifierNameStaysUnquoted() = doTest("{ <caret>a: 1 }", "b-2", "{ b-2: 1 }")

    fun testQuotedKeyStaysQuoted() = doTest("{ \"<caret>x\": 1 }", "y", "{ \"y\": 1 }")

    fun testQuotedKeyCanBecomeAKeyword() = doTest("{ \"<caret>x\": 1 }", "null", "{ \"null\": 1 }")

    fun testValidatorAcceptsAnyNonEmptyName() {
        val validator = MamlNamesValidator()
        for (name in listOf("true", "my key", "200", "a\"b", "b-2")) {
            assertTrue("'$name' should be accepted", validator.isIdentifier(name, project))
        }
        assertFalse(validator.isIdentifier("", project))
    }

    private fun doTest(before: String, newName: String, after: String) {
        myFixture.configureByText("test.maml", before)
        myFixture.renameElementAtCaret(newName)
        assertEquals(after, myFixture.editor.document.text)
        val key = PsiTreeUtil.findChildOfType(myFixture.file, MamlKey::class.java)!!
        assertEquals(newName, key.name)
        val quoted = after.contains("\"$newName\"")
        assertEquals(if (quoted) MamlTypes.STRING else MamlTypes.IDENTIFIER, key.firstChild.node.elementType)
    }
}
