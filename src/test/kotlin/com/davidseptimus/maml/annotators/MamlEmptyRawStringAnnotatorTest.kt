package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData
import com.intellij.lang.annotation.HighlightSeverity

/**
 * Test suite for MamlEmptyRawStringAnnotator validating detection of empty raw strings
 * that don't contain at least one newline character.
 */
class MamlEmptyRawStringAnnotatorTest : MamlCodeInsightTestCase() {

    override fun getTestDataPath(): String = MamlTestData.path("annotators/emptyRawString")

    // ========== Valid Raw Strings (should not trigger warning) ==========

    fun testRawStringWithNewline() {
        myFixture.configureByFile("validWithNewline.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    fun testRawStringWithSingleNewline() {
        myFixture.configureByFile("validWithSingleNewline.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    fun testRawStringWithTextAndNewline() {
        myFixture.configureByFile("validWithTextAndNewline.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    fun testRawStringWithSpaces() {
        myFixture.configureByFile("validWithSpaces.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    fun testRawStringWithSingleWord() {
        myFixture.configureByFile("validWithSingleWord.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    fun testRawStringWithTextButNoNewline() {
        myFixture.configureByFile("validWithTextNoNewline.maml")
        myFixture.checkHighlighting()
        assertNoWarnings()
    }

    // ========== Invalid Raw Strings (should trigger warning) ==========

    fun testCompletelyEmptyRawString() {
        myFixture.configureByFile("completelyEmpty.maml")
        myFixture.checkHighlighting()
    }

    fun testMultipleEmptyRawStrings() {
        myFixture.configureByFile("multipleEmptyRawStrings.maml")
        myFixture.checkHighlighting()
    }

    // ========== Quick Fix Tests ==========

    @KnownBroken("INT-5", note = "the fix holds PSI in a field and has no preview")
    fun testQuickFixCompletelyEmpty() {
        myFixture.configureByFile("quickFixCompletelyEmpty.maml")
        launchWithoutPreview("INT-5", "annotator.empty.raw.string.quickfix")
        myFixture.checkResultByFile("quickFixCompletelyEmpty_after.maml")
    }

    // ========== Helper Methods ==========

    private fun assertNoWarnings() {
        val highlights = myFixture.doHighlighting(HighlightSeverity.ERROR)
        // Filter to only empty raw string errors
        val emptyRawStringErrors = highlights.filter {
            it.description.contains("Raw string must contain at least one character")
        }
        if (emptyRawStringErrors.isNotEmpty()) {
            val errorMessages = emptyRawStringErrors.joinToString("\n") {
                "Error at '${it.text}': ${it.description}"
            }
            fail("Expected no empty raw string errors, but found:\n$errorMessages")
        }
    }
}