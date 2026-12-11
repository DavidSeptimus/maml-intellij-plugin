package com.davidseptimus.maml.editor

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData

/**
 * Runs both registered folding builders through the platform folding pass and compares the
 * regions and their collapse state with the `<fold>` markup in `testData/folding`.
 */
class MamlFoldingTest : MamlCodeInsightTestCase() {

    private fun doTest() = myFixture.testFoldingWithCollapseStatus(MamlTestData.path("folding/${getTestName(true)}.maml"))

    fun testObjectsAndArrays() = doTest()

    fun testRawStrings() = doTest()

    fun testCommentBlocks() = doTest()

    fun testUnicodeEscapes() = doTest()

    fun testCommentFoldStopsAtCode() = doTest()

    // The raw string runs to the end of the file, so its fold does too, and shows no closing quotes.
    fun testUnclosedRawString() = doTest()

    // The one or two quotes an unclosed raw string ends with are part of its text, so its preview shows them.
    fun testUnclosedRawStringEndingInQuotes() = doTest()
}
