package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class ConvertToMultilineStringIntentionTest : MamlCodeInsightTestCase() {

    fun testConvertSingleLineString() {
        configure("""{ text: "Hello<caret> World" }""")
        launch(TEXT)
        myFixture.checkResult("{ text: \"\"\"Hello World\"\"\" }")
    }

    fun testConvertWithCaretAfterClosingQuote() {
        configure("""{ text: "Hello"<caret> }""")
        launch(TEXT)
        myFixture.checkResult("{ text: \"\"\"Hello\"\"\" }")
    }

    fun testEscapesBecomeTheCharactersTheyStandFor() {
        configure("""{ s: "<caret>say \"hi\" \\ \u{2605}\tend" }""")
        launch(TEXT)
        myFixture.checkResult("{ s: \"\"\"say \"hi\" \\ ★\tend\"\"\" }")
    }

    fun testNewlineValueStartsOnTheNextLine() {
        configure("""{ s: "<caret>line1\nline2" }""")
        launch(TEXT)
        myFixture.checkResult("{ s: \"\"\"\nline1\nline2\"\"\" }")
    }

    fun testEmptyStringKeepsItsValue() {
        configure("""{ s: "<caret>" }""")
        launch(TEXT)
        myFixture.checkResult("{ s: \"\"\"\n\"\"\" }")
    }

    fun testLeadingQuoteMovesToTheNextLine() {
        configure("""{ s: "<caret>\"q\" first" }""")
        launch(TEXT)
        myFixture.checkResult("{ s: \"\"\"\n\"q\" first\"\"\" }")
    }

    fun testNotOfferedWhenTheValueEndsWithAQuote() {
        configure("""{ s: "say \"hi<caret>\"" }""")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheValueHasThreeQuotesInARow() {
        configure("""{ s: "a<caret>\"\"\"b" }""")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheValueHasACarriageReturn() {
        configure("""{ s: "a<caret>\rb" }""")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheValueHasAControlCharacter() {
        configure("""{ s: "a<caret>\u{8}b" }""")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedOnAReservedEscape() {
        configure("""{ s: "a<caret>\bb" }""")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedOnLowercaseHexEscape() {
        configure("""{ s: "a<caret>\u{263a}" }""")
        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnNumber() {
        configure("{ value: 12<caret>3 }")
        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnIdentifierKey() {
        configure("""{ te<caret>xt: "value" }""")
        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnRawString() {
        configure("{ text: \"\"\"al<caret>ready raw\"\"\" }")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedOnQuotedKey() {
        configure("""{"my <caret>key": 1}""")
        assertNotOffered(TEXT)
    }

    companion object {
        private const val TEXT = "intention.convert.to.multiline.string.text"
    }
}
