package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class ConvertToMultilineStringIntentionTest : MamlCodeInsightTestCase() {

    @KnownBroken("INT-3", note = "the space before '}' is reformatted away; this part is not in the audit")
    fun testConvertSingleLineString() {
        configure("""{ text: "Hello<caret> World" }""")
        launch(TEXT)
        myFixture.checkResult("{ text: \"\"\"Hello World\"\"\"}")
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

    @KnownBroken("INT-3", note = "the value loses its closing quote: say \"hi\" becomes say \"hi")
    fun testEscapedQuotesChangeTheValue() {
        configure("""{ s: "say \"hi<caret>\"" }""")
        launch(TEXT)
        myFixture.checkResult("{ s: \"\"\"say \"hi\"\"\"}")
    }

    @KnownBroken("INT-3", note = "offered on a quoted key, where a raw string is not a valid key")
    fun testOfferedOnQuotedKey() {
        configure("""{"my <caret>key": 1}""")
        assertOffered(TEXT)
    }

    companion object {
        private const val TEXT = "intention.convert.to.multiline.string.text"
    }
}
