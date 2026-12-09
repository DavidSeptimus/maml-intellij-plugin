package com.davidseptimus.maml.completion

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class MamlKnownKeysEscapedNameTest : BasePlatformTestCase() {

    fun testQuotedKeyWithEscapesIsInsertedEscaped() {
        myFixture.configureByText("test.maml", "{a: {\"say \\\"hi\\\"\": 1}, b: {\"say<caret>\"}}")
        myFixture.completeBasic()
        myFixture.checkResult("{a: {\"say \\\"hi\\\"\": 1}, b: {\"say \\\"hi\\\"\": <caret>}}")
    }
}
