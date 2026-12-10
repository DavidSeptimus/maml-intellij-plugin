package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.MamlInvalidKey
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlLiteral
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.testing.MamlParsingTestCase
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.SyntaxTraverser
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

/**
 * Golden PSI dumps for well-formed MAML. Each case must also parse without error elements.
 */
class MamlParserValidCorpusTest : MamlParsingTestCase("parser/valid") {

    private fun doCorpusTest() = doTest(true, true)

    fun testCommentsEverywhere() = doCorpusTest()

    fun testEmptyArray() = doCorpusTest()

    fun testEmptyFile() = doCorpusTest()

    fun testEmptyObject() = doCorpusTest()

    fun testEscapes() = doCorpusTest()

    fun testIdentifierKeys() = doCorpusTest()

    // All-digit and keyword identifiers lex as NUMBER, TRUE, FALSE and NULL; the grammar accepts them as keys (PAR-2).
    fun testKeywordKey() = doCorpusTest()

    fun testNullKey() = doCorpusTest()

    fun testNumericKey() = doCorpusTest()

    fun testNumericKeysNewlineSeparated() = doCorpusTest()

    fun testNestedStructures() = doCorpusTest()

    fun testNumbers() = doCorpusTest()

    fun testObjectCommaSeparated() = doCorpusTest()

    fun testObjectNewlineSeparated() = doCorpusTest()

    fun testOnlyComment() = doCorpusTest()

    fun testQuotedKeys() = doCorpusTest()

    fun testRawStrings() = doCorpusTest()

    fun testBackslashBeforeRawClose() = doCorpusTest()

    fun testRootKeywords() = doCorpusTest()

    fun testRootNumber() = doCorpusTest()

    fun testRootString() = doCorpusTest()

    fun testTrailingCommas() = doCorpusTest()
}

/**
 * Golden PSI dumps for malformed MAML. Each case also checks that recovery keeps every member: each
 * word or string followed by a colon is still a key, unless it is a value or touches the token before it
 * (`url: http://localhost:8080`) (PAR-1). Number keys are exempt, because recovery
 * skips a number after a bad character or an invalid value on purpose (the tail of `10.0.0.1:8080`).
 */
class MamlParserErrorCorpusTest : MamlParsingTestCase("parser/errors") {

    private fun doCorpusTest() {
        doTest()
        val lost = SyntaxTraverser.psiTraverser(myFile).filter(LeafPsiElement::class.java)
            .filter { it.elementType == MamlTypes.IDENTIFIER || it.elementType == MamlTypes.STRING }
            .filter { PsiTreeUtil.nextVisibleLeaf(it)?.elementType == MamlTypes.COLON }
            .filter { it.parent !is MamlKey && it.parent !is MamlInvalidKey && it.parent !is MamlLiteral && it.parent !is MamlInvalidValue }
            .filter { it.prevSibling is PsiWhiteSpace || it.prevSibling is PsiComment }
            .map { it.text }.toList()
        assertEmpty("words followed by a colon that are not keys", lost)
    }

    fun testArrayClosedByEnclosingBrace() = doCorpusTest()

    fun testBadCharacterAsSeparator() = doCorpusTest()

    // The key takes the array after its missing colon, so the array's ']' does not end the object.
    fun testBracketedValueAfterMissingColonInArray() = doCorpusTest()

    fun testColonInArray() = doCorpusTest()

    fun testDoubleCommaInArray() = doCorpusTest()

    fun testDoubleCommaInObject() = doCorpusTest()

    fun testDottedVersionNumber() = doCorpusTest()

    fun testEmptyValueBeforeKeyOnNextLine() = doCorpusTest()

    fun testExtraClosingBrace() = doCorpusTest()

    fun testIdentifierInArray() = doCorpusTest()

    fun testIncompleteKeyValue() = doCorpusTest()

    // A word with a character no token takes is one invalid value or invalid key, and every member still parses.
    fun testInvalidCharacters() = doCorpusTest()

    fun testIncompleteKeyValueWithOthers() = doCorpusTest()

    fun testKeyWithoutColonOnItsOwnLine() = doCorpusTest()

    fun testLeadingPlus() = doCorpusTest()

    fun testMissingColon() = doCorpusTest()

    // The missing comma after a member that has its own error is still reported.
    fun testMissingCommaAfterMemberWithError() = doCorpusTest()

    fun testMissingCommaInArray() = doCorpusTest()

    fun testMissingCommaSameLine() = doCorpusTest()

    fun testMissingValue() = doCorpusTest()

    fun testMissingValueBeforeNext() = doCorpusTest()

    // Recovery skips 0.1:8080 and 30:45 instead of making keys of them, and keeps next.
    fun testBrokenValueTailIsNotAKey() = doCorpusTest()

    // The ']' leaves the inner object unclosed and closes the list, and b stays in the outer object.
    fun testBracketClosesEnclosingArray() = doCorpusTest()

    fun testNumberAfterInvalidValueIsNotAKey() = doCorpusTest()

    fun testNumberKeyAfterBadCharacterIsSkipped() = doCorpusTest()

    // `value` is an invalid value; the numeric key and the member after it still parse (PAR-2).
    fun testNumericKeyBetweenMembers() = doCorpusTest()

    // A ']' closes the enclosing array, so the object ends there with an error.
    fun testObjectClosedByEnclosingBracket() = doCorpusTest()

    fun testPartialKeyword() = doCorpusTest()

    // With no enclosing object, a '}' in an array is skipped and the items after it are kept.
    fun testStrayBraceInArray() = doCorpusTest()

    fun testStrayBracketBeforeMember() = doCorpusTest()

    fun testStrayBracketInObject() = doCorpusTest()

    fun testStrayCharacter() = doCorpusTest()

    // Parsed whole inside an error; b is a key of the stray object, not of the outer one.
    fun testStrayObjectInObject() = doCorpusTest()

    fun testTwoRootValues() = doCorpusTest()

    fun testUnclosedArray() = doCorpusTest()

    fun testUnclosedNested() = doCorpusTest()

    fun testUnclosedObject() = doCorpusTest()

    fun testUnterminatedString() = doCorpusTest()

    fun testUnterminatedStringKey() = doCorpusTest()

    fun testUnterminatedRawString() = doCorpusTest()

    fun testUnterminatedRawStringKey() = doCorpusTest()

    fun testUnquotedUrl() = doCorpusTest()
}
