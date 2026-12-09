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

    fun testNestedStructures() = doCorpusTest()

    fun testNumbers() = doCorpusTest()

    fun testObjectCommaSeparated() = doCorpusTest()

    fun testObjectNewlineSeparated() = doCorpusTest()

    fun testOnlyComment() = doCorpusTest()

    fun testQuotedKeys() = doCorpusTest()

    fun testRawStrings() = doCorpusTest()

    fun testRootKeywords() = doCorpusTest()

    fun testRootNumber() = doCorpusTest()

    fun testRootString() = doCorpusTest()

    fun testTrailingCommas() = doCorpusTest()
}

/**
 * Golden PSI dumps for malformed MAML, recording today's error elements and recovery.
 *
 * Every error message in these dumps shows token debug names such as `MamlTokenType.RBRACE` (PAR-3).
 */
@KnownBroken("PAR-3", note = "error messages show token debug names")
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

    fun testPartialKeyword() = doTest()

    fun testTwoRootValues() = doTest()

    fun testUnclosedArray() = doTest()

    fun testUnclosedNested() = doTest()

    fun testUnclosedObject() = doTest()

    fun testUnterminatedString() = doTest()

    fun testUnterminatedStringKey() = doTest()
}

/**
 * Golden PSI dumps of inputs the audit found parsed wrongly. The dumps record the wrong tree on
 * purpose; the fix for each finding regenerates its dump. The file name starts with the finding ID.
 */
class MamlParserKnownBrokenCorpusTest : MamlParsingTestCase("parser/knownBroken") {

    @KnownBroken("LEX-1")
    fun testLex1BackslashBeforeRawClose() = doTest()

    @KnownBroken("LEX-2")
    fun testLex2UnterminatedRawString() = doTest()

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

    @KnownBroken("PAR-2")
    fun testPar2KeywordKey() = doTest()

    @KnownBroken("PAR-2")
    fun testPar2NullKey() = doTest()

    @KnownBroken("PAR-2")
    fun testPar2NumericKey() = doTest()

    @KnownBroken("PAR-2")
    fun testPar2NumericKeyBetweenMembers() = doTest()
}
