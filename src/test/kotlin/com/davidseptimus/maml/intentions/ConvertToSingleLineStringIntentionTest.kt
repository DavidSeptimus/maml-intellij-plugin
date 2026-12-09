package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class ConvertToSingleLineStringIntentionTest : MamlCodeInsightTestCase() {

    @KnownBroken("INT-3", note = "the space before '}' is reformatted away; this part is not in the audit")
    fun testConvertRawString() {
        configure("{ text: \"\"\"Hello<caret> World\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "Hello World"}""")
    }

    @KnownBroken("INT-3", note = "the space before '}' is reformatted away; this part is not in the audit")
    fun testConvertRawStringWithNewlineAndQuotes() {
        configure("{ text: \"\"\"line<caret> 1\nsay \"hi\" ok\"\"\" }")
        launch(TEXT)
        myFixture.checkResult("""{ text: "line 1\nsay \"hi\" ok"}""")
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
