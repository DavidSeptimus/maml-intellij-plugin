package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity

class MamlInvalidValueAnnotatorTest : MamlCodeInsightTestCase() {

    fun testPartialKeywordAnnotation() {
        myFixture.configureByText("test.maml", "{ key: <error descr=\"Invalid value 'fa'. Did you mean 'false'?\">fa</error> }")
        myFixture.checkHighlighting()
    }

    fun testEachKeywordPrefixNamesItsKeyword() {
        myFixture.configureByText(
            "test.maml",
            "[<error descr=\"Invalid value 't'. Did you mean 'true'?\">t</error>, " +
                "<error descr=\"Invalid value 'nul'. Did you mean 'null'?\">nul</error>, " +
                "<error descr=\"Invalid value 'False'. Did you mean 'false'?\">False</error>]",
        )
        myFixture.checkHighlighting()
    }

    fun testWordThatIsNotAKeywordPrefixGetsNoSuggestion() {
        myFixture.configureByText("test.maml", "{ mode: <error descr=\"Invalid identifier in value position: 'fast'\">fast</error> }")
        myFixture.checkHighlighting()
    }

    fun testWrapInQuotesQuickFix() {
        configure("{ mode: fa<caret>st }")
        launch("annotator.invalid.value.quickfix.wrap.in.quotes")
        myFixture.checkResult("{ mode: \"fast\" }")
    }

    fun testWrapInQuotesQuickFixInArray() {
        configure("[1, some-<caret>word]")
        launch("annotator.invalid.value.quickfix.wrap.in.quotes")
        myFixture.checkResult("[1, \"some-word\"]")
    }

    fun testUnterminatedStringAnnotation() {
        myFixture.configureByText("test.maml", "{ key: <error descr=\"Unterminated string literal\">\"unterminated }</error><EOLError descr=\"'}' expected\"></EOLError>")
        myFixture.checkHighlighting()
    }

    // A quoted key still being typed is a key now (PAR-5), and gets the same error as a value.
    fun testUnterminatedStringKeyAnnotation() {
        myFixture.configureByText("test.maml", "{ <error descr=\"Unterminated string literal\">\"abc: 1 }</error><EOLError descr=\"':' expected\"></EOLError>")
        myFixture.checkHighlighting()
    }

    // The message contains \"\"\", which the <error descr> markup cannot hold, so check the highlights directly.
    // The token runs to EOF; the error covers only the opening quotes.
    fun testUnterminatedRawStringAnnotation() {
        myFixture.configureByText("test.maml", "{ key: \"\"\"abc\nnext: 1 }")

        val errors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val unterminated = errors.single { it.description == "Unterminated raw string: no closing \"\"\"" }
        assertEquals(7, unterminated.startOffset)
        assertEquals("\"\"\"", unterminated.text)
    }

    fun testClosedRawStringNoError() {
        myFixture.configureByText("test.maml", "{ key: \"\"\"abc\"\"\", next: 1 }")
        myFixture.checkHighlighting()
    }

    fun testInvalidIdentifierInValuePosition() {
        myFixture.configureByText("test.maml", "[<error descr=\"Invalid identifier in value position: 'someIdentifier'\">someIdentifier</error>]")
        myFixture.checkHighlighting()
    }

    fun testValidKeywordNoError() {
        myFixture.configureByText("test.maml", "{ key: true }")
        myFixture.checkHighlighting()

        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val invalidValueErrors = highlights.filter { it.text == "true" }
        assertTrue("Should not have errors on valid keyword 'true'", invalidValueErrors.isEmpty())
    }

    fun testValidStringNoError() {
        myFixture.configureByText("test.maml", "{ key: \"valid string\" }")
        myFixture.checkHighlighting()

        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        val stringErrors = highlights.filter { it.description.contains("Unterminated") }
        assertTrue("Should not have errors on valid string", stringErrors.isEmpty())
    }
}