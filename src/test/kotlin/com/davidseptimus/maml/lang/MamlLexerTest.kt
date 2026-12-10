package com.davidseptimus.maml.lang

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlLexerTestCase

class MamlLexerTest : MamlLexerTestCase() {

    // Basic Tokens Tests

    fun testLeftBrace() = doTest("{")

    fun testRightBrace() = doTest("}")

    fun testLeftBracket() = doTest("[")

    fun testRightBracket() = doTest("]")

    fun testColon() = doTest(":")

    fun testComma() = doTest(",")

    fun testComment() = doTest("# this is a comment")

    fun testCommentWithSpecialCharacters() = doTest("# comment with symbols: {}[],:\"")

    // String Literal Tests

    fun testSimpleQuotedString() = doTest("\"hello\"")

    fun testEmptyString() = doTest("\"\"")

    fun testStringWithSpaces() = doTest("\"hello world\"")

    fun testStringWithEscapeSequences() = doTest("\"hello\\nworld\"")

    fun testStringWithTabEscape() = doTest("\"tab\\there\"")

    fun testStringWithBackslashEscape() = doTest("\"back\\\\slash\"")

    fun testStringWithQuoteEscape() = doTest("\"say \\\"hello\\\"\"")

    fun testMultilineString() = doTest("\"\"\"multiline\"\"\"")

    fun testMultilineStringWithNewlines() = doTest("\"\"\"line1\nline2\"\"\"")

    fun testMultilineStringEmpty() = doTest("\"\"\"\"\"\"")

    // Identifier Tests

    fun testSimpleIdentifier() = doTest("key")

    fun testIdentifierWithUnderscore() = doTest("my_key")

    fun testIdentifierWithDash() = doTest("my-key")

    fun testIdentifierWithNumbers() = doTest("key123")

    fun testCamelCaseIdentifier() = doTest("myKey")

    fun testIdentifierStartingWithUnderscore() = doTest("_private")

    // Number Tests

    fun testZero() = doTest("0")

    fun testPositiveInteger() = doTest("123")

    fun testNegativeInteger() = doTest("-456")

    fun testDecimalNumber() = doTest("1.23")

    fun testNegativeDecimal() = doTest("-4.56")

    fun testDecimalStartingWithZero() = doTest("0.789")

    fun testScientificNotationLowercaseE() = doTest("1e10")

    fun testScientificNotationUppercaseE() = doTest("2E5")

    fun testScientificNotationWithNegativeExponent() = doTest("1.5e-3")

    fun testScientificNotationWithPositiveExponent() = doTest("2E+5")

    fun testLargeNumber() = doTest("999999999")

    // Boolean and Null Tests

    fun testTrue() = doTest("true")

    fun testFalse() = doTest("false")

    fun testNull() = doTest("null")

    // Complex Token Sequences

    fun testEmptyObject() = doTest("{}")

    fun testEmptyArray() = doTest("[]")

    fun testSimpleKeyValuePair() = doTest("key: \"value\"")

    fun testKeyValueWithSpaces() = doTest("key : \"value\"")

    fun testArrayWithNumbers() = doTest("[1, 2, 3]")

    fun testObjectWithSingleProperty() = doTest("{ name: \"John\" }")

    fun testMixedValueTypes() = doTest("[1, \"string\", true, false, null]")

    fun testCommentBeforeValue() = doTest("# comment\n123")

    fun testMultiplePropertiesWithComma() = doTest("a: 1, b: 2")

    fun testTrailingComma() = doTest("[1, 2,]")

    fun testNestedStructures() = doTest("{a: [1, 2]}")

    fun testQuotedKeyVsIdentifier() = doTest("\"key\": value")

    // Whitespace Tests

    fun testMultipleSpaces() = doTest("1    2")

    fun testTabs() = doTest("1\t2")

    fun testNewlines() = doTest("1\n2")

    // A run of blanks and line breaks is one WHITE_SPACE token (LEX-3).
    fun testMixedWhitespace() = doTest("1 \t\n 2")

    fun testBlankLinesBetweenMembers() = doTest("{\n  a: 1\n\n  \r\n\tb: 2\n}")

    // Edge Cases

    fun testEmptyInput() = doTest("")

    fun testOnlyWhitespace() = doTest("   \t\n  ")

    fun testOnlyComment() = doTest("# just a comment")

    fun testMultipleComments() = doTest("# comment 1\n# comment 2")

    fun testCommentAtEndOfLine() = doTest("123 # comment")

    fun testSpecialIdentifierCharacters() = doTest("my-special_key123")

    fun testConsecutivePunctuation() = doTest("{}[]:,")

    // Error Tokens

    fun testBadCharacter() = doTest("{ a: \$ }")

    fun testUnterminatedString() = doTest("{ a: \"abc\nb: 1 }")

    fun testUnterminatedStringAtEof() = doTest("\"abc")

    // An unterminated raw string runs to EOF and gets its own token (LEX-2).
    fun testUnterminatedRawString() = doTest("{ a: \"\"\"abc")

    fun testUnterminatedRawStringWithNewlines() = doTest("{ a: \"\"\"line1\nline2 }\n")

    // Half-typed closing quotes at EOF belong to the raw string, not to a new quoted string.
    fun testUnterminatedRawStringEndingInOneQuote() = doTest("{ a: \"\"\"abc\"")

    fun testUnterminatedRawStringEndingInTwoQuotes() = doTest("{ a: \"\"\"abc\"\"")

    fun testRawStringFollowedByQuotes() = doTest("\"\"\"abc\"\"\"\"")

    fun testDottedVersionNumber() = doTest("2.1.0")

    fun testLeadingPlus() = doTest("+1")

    fun testCarriageReturnNewlines() = doTest("{\r\n  a: 1\r\n}")

    fun testUnicodeEscapeInString() = doTest("\"\\u{1F600}\"")

    fun testMultilineStringWithQuotesInside() = doTest("\"\"\"say \"hi\" and \"\"twice\"\" end\"\"\"")

    // Raw strings have no escapes: the backslash is content and the string closes (LEX-1).
    fun testBackslashBeforeRawStringClose() = doTest("{ path: \"\"\"C:\\temp\\\"\"\", next: 1 }")

    // Known-broken lexing (the golden file records today's tokens)

    @KnownBroken("PAR-2", note = "keys are lexed as NUMBER and TRUE, which the parser does not accept as keys")
    fun testPar2NumericAndKeywordKeys() = doTest("{ 200: \"OK\", true: 1 }")

    // Restart

    fun testRestartAcrossDocument() = doTest(
        "# config\n" +
            "{\n" +
            "  name: \"maml\"\n" +
            "  raw: \"\"\"\nmulti\nline\n\"\"\"\n" +
            "  list: [1, -2.5e3, true, false, null, ident]\n" +
            "  \"quoted key\": { nested: [] }\n" +
            "}\n"
    )
}
