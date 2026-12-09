package com.davidseptimus.maml.completion

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData

class MamlKeywordCompletionTest : MamlCodeInsightTestCase() {

    override fun getTestDataPath(): String = MamlTestData.path("completion/keywords")

    fun testKeywordCompletionInValuePosition() {
        myFixture.testCompletionVariants("keywordCompletionInValuePosition.maml", "true", "false", "null")
    }

    fun testKeywordCompletionForPartialKeyword() {
        myFixture.configureByFile("keywordCompletionForPartialKeyword.maml")
        myFixture.completeBasic()
        myFixture.checkResult("{\n  key: false\n}")
    }

    fun testKeywordCompletionInArray() {
        myFixture.testCompletionVariants("keywordCompletionInArray.maml", "true", "false", "null")
    }

    fun testNoKeywordCompletionInString() {
        myFixture.configureByFile("noKeywordCompletionInString.maml")
        assertDoesntContain(completionVariants(), "true", "false", "null")
    }

    fun testNoKeywordCompletionInKey() {
        myFixture.configureByFile("noKeywordCompletionInKey.maml")
        assertDoesntContain(completionVariants(), "true", "false", "null")
    }
}
