package com.davidseptimus.maml.completion

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.codeInsight.lookup.Lookup
import com.davidseptimus.maml.testing.MamlTestData

class MamlKnownKeysCompletionTest : MamlCodeInsightTestCase() {

    override fun getTestDataPath(): String = MamlTestData.path("completion/knownKeys")

    fun testKnownKeysCompletion() {
        myFixture.testCompletionVariants("knownKeysCompletion.maml", "neat")
    }

    fun testKnownKeysFromDifferentObjects() {
        myFixture.testCompletionVariants("knownKeysFromDifferentObjects.maml", "email", "name", "settings", "user")
    }

    fun testNoDuplicateKeyCompletion() {
        myFixture.configureByFile("noDuplicateKeyCompletion.maml")
        // 'name' and 'age' already exist in the current object
        assertDoesntContain(completionVariants(), "name", "age")
    }

    // A key with no closing quote runs to the end of the line, so its text is not offered as a key.
    fun testUnterminatedKeyIsNotOffered() {
        myFixture.configureByText("test.maml", "[\n  { \"abc: 1 }\n  { name: 1 }\n  { <caret> }\n]")
        val variants = completionVariants()
        assertContainsElements(variants, "name")
        assertDoesntContain(variants, "abc: 1 }")
    }

    fun testKeyWithAnInvalidEscapeIsNotOffered() {
        myFixture.configureByText("test.maml", "[\n  { \"a\\u{263a}\": 1 }\n  { name: 1 }\n  { <caret> }\n]")
        val variants = completionVariants()
        assertContainsElements(variants, "name")
        assertEmpty(variants.filter { it.startsWith("a") || it.startsWith("\"a") })
    }

    // A key whose name is not known does not stand for a name, so it hides no known key written the same way:
    // "a\\u{e9}" (a backslash, then u{e9}) is offered next to "a\u{e9}", whose escape is invalid.
    fun testKeyWhoseNameIsNotKnownHidesNoKnownKey() {
        myFixture.configureByText("test.maml", "[\n  { \"a\\\\u{e9}\": 1 }\n  { \"a\\u{e9}\": 1, <caret> }\n]")
        assertContainsElements(completionVariants(), "a\\\\u{e9}")
        // Nor does it count as the key being typed, which is left out when the file has it once.
        myFixture.configureByText("test.maml", "[\n  { \"a\\\\u{e9}\": 1 }\n  { \"a\\u{e9}<caret>\": 1 }\n]")
        myFixture.completeBasic()
        assertEquals("[\n  { \"a\\\\u{e9}\": 1 }\n  { \"a\\\\u{e9}\": 1 }\n]", myFixture.editor.document.text)
    }

    fun testExcludeUniqueCurrentKey() {
        myFixture.testCompletionVariants("excludeUniqueCurrentKey.maml", "uniqueKeyWithSuffix", "uniqueKeyWithSuffix2")
    }

    fun testIncludeRepeatedCurrentKey() {
        myFixture.testCompletionVariants("includeRepeatedCurrentKey.maml", "repeated", "repeatedWithSuffix")
    }

    fun testNoKeyCompletionInValuePosition() {
        myFixture.testCompletionVariants("noKeyCompletionInValuePosition.maml", "true", "false", "null")
    }

    fun testKnownKeyThatNeedsQuotesIsQuotedWhenTypedUnquoted() {
        myFixture.configureByText("test.maml", "{\n  \"my key\": 1\n  inner: {\n    my<caret>\n  }\n}")
        myFixture.completeBasic()
        myFixture.checkResult("{\n  \"my key\": 1\n  inner: {\n    \"my key\": <caret>\n  }\n}")
    }

    fun testKnownKeyReplacesTheRestOfTheIdentifier() {
        myFixture.configureByText("test.maml", "{\n  other: { myKey: 1 }\n  my<caret>old: 1\n}")
        myFixture.completeBasic()
        myFixture.lookup.currentItem = myFixture.lookupElements!!.single { it.lookupString == "myKey" }
        myFixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
        assertEquals("{\n  other: { myKey: 1 }\n  myKey: 1\n}", myFixture.editor.document.text)
    }

    fun testQuotedKnownKeyReplacesTheRestOfTheIdentifier() {
        myFixture.configureByText("test.maml", "{\n  \"my key\": 1\n  inner: {\n    my<caret>old: 2\n  }\n}")
        myFixture.completeBasic()
        myFixture.lookup.currentItem = myFixture.lookupElements!!.single { it.lookupString == "my key" }
        myFixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
        assertEquals("{\n  \"my key\": 1\n  inner: {\n    \"my key\": 2\n  }\n}", myFixture.editor.document.text)
    }

    fun testKeywordKnownKeyIsCompletedUnquotedWithItsColon() {
        myFixture.configureByText("test.maml", "{\n  \"true\": 1\n  inner: {\n    tr<caret>\n  }\n}")
        myFixture.completeBasic()
        myFixture.checkResult("{\n  \"true\": 1\n  inner: {\n    true: <caret>\n  }\n}")
    }

    fun testNumberKnownKeyThatIsNotAnIdentifierIsQuoted() {
        myFixture.configureByText("test.maml", "{\n  \"1.5\": 1\n  inner: {\n    <caret>\n  }\n}")
        myFixture.completeBasic()
        myFixture.lookup.currentItem = myFixture.lookupElements!!.single { it.lookupString == "1.5" }
        myFixture.finishLookup(Lookup.NORMAL_SELECT_CHAR)
        myFixture.checkResult("{\n  \"1.5\": 1\n  inner: {\n    \"1.5\": <caret>\n  }\n}")
    }

    fun testNumberKnownKeyIsOffered() {
        myFixture.configureByText("test.maml", "{\n  inner: { 200: 1 }\n  2<caret>\n}")
        myFixture.completeBasic()
        myFixture.checkResult("{\n  inner: { 200: 1 }\n  200: <caret>\n}")
    }

    // The unclosed key runs to the end of the line; completing it closes the quote and keeps the rest of the line.
    fun testUnclosedQuotedKeyKeepsTheRestOfTheLine() {
        myFixture.configureByText("test.maml", "{ name: 1, other: { \"na<caret>: 1 } }")
        myFixture.completeBasic()
        assertEquals("{ name: 1, other: { \"name\": 1 } }", myFixture.editor.document.text)
    }

    // After a bare word on the same line the parser does not read a keyword key, so completion quotes it.
    fun testKeywordKnownKeyIsQuotedWhereItWouldNotParse() {
        myFixture.configureByText("test.maml", "{ true: 0, x: { a: foo t<caret>: 1 } }")
        myFixture.completeBasic()
        assertEquals("{ true: 0, x: { a: foo \"true\": 1 } }", myFixture.editor.document.text)
    }
}
