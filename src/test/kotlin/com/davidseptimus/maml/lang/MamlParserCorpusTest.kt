package com.davidseptimus.maml.lang

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlParsingTestCase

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
 * Golden PSI dumps for malformed MAML, recording today's error elements and recovery.
 */
class MamlParserErrorCorpusTest : MamlParsingTestCase("parser/errors") {

    fun testDottedVersionNumber() = doTest()

    fun testExtraClosingBrace() = doTest()

    fun testIdentifierInArray() = doTest()

    fun testIncompleteKeyValue() = doTest()

    fun testIncompleteKeyValueWithOthers() = doTest()

    fun testLeadingPlus() = doTest()

    fun testMissingColon() = doTest()

    fun testMissingCommaSameLine() = doTest()

    fun testMissingValue() = doTest()

    fun testMissingValueBeforeNext() = doTest()

    // Recovery skips 0.1:8080 and 30:45 instead of making keys of them, and keeps next.
    fun testBrokenValueTailIsNotAKey() = doTest()

    // `value` is an invalid value; the numeric key and the member after it still parse (PAR-2).
    fun testNumericKeyBetweenMembers() = doTest()

    fun testPartialKeyword() = doTest()

    fun testTwoRootValues() = doTest()

    fun testUnclosedArray() = doTest()

    fun testUnclosedNested() = doTest()

    fun testUnclosedObject() = doTest()

    fun testUnterminatedString() = doTest()

    fun testUnterminatedStringKey() = doTest()

    fun testUnterminatedRawString() = doTest()
}

/**
 * Golden PSI dumps of inputs the audit found parsed wrongly. The dumps record the wrong tree on
 * purpose; the fix for each finding regenerates its dump. The file name starts with the finding ID.
 */
class MamlParserKnownBrokenCorpusTest : MamlParsingTestCase("parser/knownBroken") {

    @KnownBroken("PAR-1")
    fun testPar1ArrayClosedByBrace() = doTest()

    @KnownBroken("PAR-1")
    fun testPar1ColonInArray() = doTest()

    @KnownBroken("PAR-1")
    fun testPar1DoubleCommaInArray() = doTest()

    @KnownBroken("PAR-1")
    fun testPar1DoubleCommaInObject() = doTest()

    @KnownBroken("PAR-1")
    fun testPar1ObjectClosedByBracket() = doTest()

    @KnownBroken("PAR-1")
    fun testPar1StrayCharacter() = doTest()
}
