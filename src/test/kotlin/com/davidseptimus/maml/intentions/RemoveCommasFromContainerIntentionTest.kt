package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class RemoveCommasFromContainerIntentionTest : MamlCodeInsightTestCase() {

    fun testArrayWithCommas() {
        configure("[1, <caret>2, 3]")
        launch(TEXT)
        myFixture.checkResult("[\n  1\n  2\n  3\n]")
    }

    fun testObjectWithCommas() {
        configure("{a: 1, <caret>b: 2}")
        launch(TEXT)
        myFixture.checkResult("{\n  a: 1\n  b: 2\n}")
    }

    fun testMultilineArrayWithTrailingComma() {
        configure("[\n  1,\n  <caret>2,\n]")
        launch(TEXT)
        myFixture.checkResult("[\n  1\n  2\n]")
    }

    fun testNestedContainersKeepTheirCommas() {
        configure("[{a: 1, b: 2}, <caret>3]")
        launch(TEXT)
        myFixture.checkResult("[\n  {a: 1, b: 2}\n  3\n]")
    }

    fun testOnlyTheInnermostContainerChanges() {
        configure("[{a: 1, <caret>b: 2}, 3]")
        launch(TEXT)
        myFixture.checkResult("[{\n  a: 1\n  b: 2\n}, 3]")
    }

    fun testCommentsStay() {
        configure("[\n  1, # one\n  <caret>2, 3\n]")
        launch(TEXT)
        myFixture.checkResult("[\n  1 # one\n  2\n  3\n]")
    }

    fun testNoTrailingSpaceWhereACommaWas() {
        configure("[1 <caret>, 2 ,\n  3]")
        launch(TEXT)
        myFixture.checkResult("[\n  1\n  2\n  3\n]")
    }

    fun testTrailingCommaOnItsOwnLine() {
        configure("[1, <caret>2\n,]")
        launch(TEXT)
        myFixture.checkResult("[\n  1\n  2\n]")
    }

    fun testNotOfferedWithoutCommas() {
        configure("[\n  1\n  <caret>2\n]")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenOnlyANestedContainerHasCommas() {
        configure("[\n  <caret>1\n  [2, 3]\n]")
        assertNotOffered(TEXT)
    }

    // A comma next to an incomplete entry stays: without it, "s" would become b's value.
    fun testCommasNextToIncompleteEntriesStay() {
        configure("{ <caret>a: 1, b: 2, c:, \"s\" }")
        launch(TEXT)
        myFixture.checkResult("{\n  a: 1\n  b: 2,\n  c:,\n  \"s\"\n}")
    }

    fun testNotOfferedWhenEveryCommaIsNextToAnIncompleteEntry() {
        configure("{ <caret>b:, \"s\" }")
        assertNotOffered(TEXT)
    }

    // A syntax error inside a closed object does not hold back the comma after it.
    fun testErrorInsideAClosedEntryDoesNotKeepItsComma() {
        configure("[{x: 1 y: 2}, <caret>3]")
        launch(TEXT)
        myFixture.checkResult("[\n  {x: 1 y: 2}\n  3\n]")
    }

    companion object {
        private const val TEXT = "intention.remove.commas.text"
    }
}
