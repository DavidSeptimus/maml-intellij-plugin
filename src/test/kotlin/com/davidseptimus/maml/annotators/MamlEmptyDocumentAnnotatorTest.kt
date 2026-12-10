package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity

/** A file without a value is an error, reported after the last comment or at the start of the file. */
class MamlEmptyDocumentAnnotatorTest : MamlCodeInsightTestCase() {

    fun testEmptyFile() = assertValueExpectedAt("", 0)

    fun testBlankFile() = assertValueExpectedAt("  \n\t\n  ", 0)

    fun testCommentsOnly() = assertValueExpectedAt("# first\n  # second\n\n", 18)

    fun testNoErrorWithAValue() {
        configure("# comment\n1\n# trailing\n")
        assertEmpty(errors())
    }

    // The parser reports the stray token; a second error would only repeat it.
    fun testNoErrorWhenTheParserReportsOne() {
        configure("}")
        assertDoesntContain(errors().map { it.description }, message("annotator.empty.document"))
    }

    private fun assertValueExpectedAt(text: String, offset: Int) {
        configure(text)
        val error = errors().single()
        assertEquals(message("annotator.empty.document"), error.description)
        assertEquals(offset, error.startOffset)
        assertEquals(offset, error.endOffset)
    }

    private fun errors() = myFixture.doHighlighting(HighlightSeverity.ERROR)
}
