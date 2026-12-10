package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class ConvertToSingleLineStringIntentionTest : MamlCodeInsightTestCase() {

    fun testConvertRawString() {
        configure("{ text: \"\"\"Hello<caret> World\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "Hello World" }""")
    }

    fun testConvertRawStringWithNewlineAndQuotes() {
        configure("{ text: \"\"\"line<caret> 1\nsay \"hi\" ok\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "line 1\nsay \"hi\" ok" }""")
    }

    fun testNewlineAfterTheOpeningDelimiterIsNotPartOfTheValue() {
        configure("{ text: \"\"\"<caret>\n\nsecond line\n\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "\nsecond line\n" }""")
    }

    fun testBackslashesAndTabsAreEscaped() {
        configure("{ path: \"\"\"<caret>C:\\temp\\\tx\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ path: "C:\\temp\\\tx" }""")
    }

    fun testEmptyRawStringValue() {
        configure("{ text: \"\"\"<caret>\n\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "" }""")
    }

    fun testNotOfferedOnEmptyRawString() {
        configure("{ text: \"\"\"<caret>\"\"\" }")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedOnUnterminatedRawString() {
        configure("{ text: \"\"\"<caret>never closed")
        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnSingleLineString() {
        configure("""{ text: "already<caret> single-line" }""")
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

    companion object {
        private const val TEXT = "intention.convert.to.single.line.string.text"
    }
}
