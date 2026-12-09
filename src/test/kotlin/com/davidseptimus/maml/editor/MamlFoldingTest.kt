package com.davidseptimus.maml.editor

import com.davidseptimus.maml.testing.KnownBroken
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

    @KnownBroken("FLD-1", note = "the comment fold spans the key-value between the two comments")
    fun testFld1CommentFoldHidesCode() = doTest()
}
