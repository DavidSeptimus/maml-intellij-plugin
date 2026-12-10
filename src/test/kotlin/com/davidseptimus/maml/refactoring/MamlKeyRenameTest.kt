package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.testing.checkFileStructureIgnoringErrorText
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.util.IncorrectOperationException
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Rename accepts any non-empty name and quotes it when it is not a valid unquoted key (REF-4).
 * All-digit names and keywords are valid unquoted keys (PAR-2).
 */
class MamlKeyRenameTest : BasePlatformTestCase() {

    fun testKeywordNameStaysUnquoted() = doTest("{ <caret>enabled: 1 }", "true", "{ true: 1 }")

    fun testNameWithSpaceIsQuoted() = doTest("{ <caret>a: 1 }", "my key", "{ \"my key\": 1 }")

    fun testAllDigitNameStaysUnquoted() = doTest("{ <caret>a: 1 }", "200", "{ 200: 1 }")

    fun testDecimalNameIsQuoted() = doTest("{ <caret>a: 1 }", "1.5", "{ \"1.5\": 1 }")

    fun testNumericKeyCanBeRenamed() = doTest("{ <caret>200: 1 }", "ok", "{ ok: 1 }")

    fun testKeywordKeyCanBeRenamed() = doTest("{ <caret>null: 1 }", "my key", "{ \"my key\": 1 }")

    fun testIdentifierNameStaysUnquoted() = doTest("{ <caret>a: 1 }", "b-2", "{ b-2: 1 }")

    fun testQuotedKeyStaysQuoted() = doTest("{ \"<caret>x\": 1 }", "y", "{ \"y\": 1 }")

    fun testQuotedKeyCanBecomeAKeyword() = doTest("{ \"<caret>x\": 1 }", "null", "{ \"null\": 1 }")

    // A key without a colon parses only as a string or identifier.
    fun testIncompleteKeyRenamedToNumberIsQuoted() = doTest("{ <caret>foo }", "200", "{ \"200\" }")

    fun testKeyAfterMissingCommaRenamedToNumber() {
        myFixture.configureByText("test.maml", "{ a: 1 <caret>b: 2 }")
        myFixture.renameElementAtCaret("200")
        assertEquals("{ a: 1 200: 2 }", myFixture.editor.document.text)
        checkFileStructureIgnoringErrorText(myFixture.file)
    }

    // After a bad character a number key would be skipped by recovery, so it keeps quotes there.
    fun testKeyAfterBadCharacterRenamedToNumberIsQuoted() {
        myFixture.configureByText("test.maml", "{ a: 1; <caret>b: 2 }")
        myFixture.renameElementAtCaret("200")
        assertEquals("{ a: 1; \"200\": 2 }", myFixture.editor.document.text)
        checkFileStructureIgnoringErrorText(myFixture.file)
    }

    // A stray object is parsed whole (PAR-1), so its first key may be a number.
    fun testKeyInStrayObjectRenamedToNumberStaysUnquoted() {
        myFixture.configureByText("test.maml", "{ a: 1 {<caret>b: 2} }")
        myFixture.renameElementAtCaret("200")
        assertEquals("{ a: 1 {200: 2} }", myFixture.editor.document.text)
        checkFileStructureIgnoringErrorText(myFixture.file)
    }

    // The key's token runs to the end of the line; replacing it would delete ": 1 }".
    fun testUnterminatedKeyIsNotRenamed() {
        myFixture.configureByText("test.maml", "{ \"ab<caret>c: 1 }")
        val key = PsiTreeUtil.getParentOfType(myFixture.file.findElementAt(myFixture.caretOffset), MamlKey::class.java)!!
        assertThrows(IncorrectOperationException::class.java) {
            WriteCommandAction.runWriteCommandAction(project) { key.setName("x") }
        }
        assertEquals("{ \"abc: 1 }", myFixture.editor.document.text)
    }

    // The key has no decoded name, so a new name would turn the invalid escape into a literal backslash.
    fun testKeyWithAnInvalidEscapeIsNotRenamed() {
        myFixture.configureByText("test.maml", "{ \"a<caret>\\u{263a}\": 1 }")
        val key = PsiTreeUtil.getParentOfType(myFixture.file.findElementAt(myFixture.caretOffset), MamlKey::class.java)!!
        assertThrows(IncorrectOperationException::class.java) {
            WriteCommandAction.runWriteCommandAction(project) { key.setName("b\\u{263a}") }
        }
        assertEquals("{ \"a\\u{263a}\": 1 }", myFixture.editor.document.text)
    }

    // An unterminated key with the same name is not a usage, so it does not block the rename.
    fun testRenameSkipsUnterminatedKeyWithTheSameName() {
        myFixture.configureByText("test.maml", "{\n  ab<caret>c: 1\n  \"abc\n}")
        myFixture.renameElementAtCaret("x")
        assertEquals("{\n  x: 1\n  \"abc\n}", myFixture.editor.document.text)
    }

    fun testValidatorAcceptsAnyNonEmptyName() {
        val validator = MamlNamesValidator()
        for (name in listOf("true", "my key", "200", "a\"b", "b-2")) {
            assertTrue("'$name' should be accepted", validator.isIdentifier(name, project))
            assertFalse("'$name' should not be reserved", validator.isKeyword(name, project))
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
        val expectedType = if (quoted) MamlTypes.STRING else MamlIdentifiers.unquotedKeyTokenType(newName)
        assertEquals(expectedType, key.firstChild.node.elementType)
    }
}
