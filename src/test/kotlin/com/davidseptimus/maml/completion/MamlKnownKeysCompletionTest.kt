package com.davidseptimus.maml.completion

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData

class MamlKnownKeysCompletionTest : MamlCodeInsightTestCase() {

    override fun getTestDataPath(): String = MamlTestData.path("completion/knownKeys")

    fun testKnownKeysCompletion() {
        myFixture.testCompletionVariants("knownKeysCompletion.maml", "neat")
    }

    fun testKnownKeysFromDifferentObjects() {
        myFixture.testCompletionVariants("knownKeysFromDifferentObjects.maml", "email", "name", "settings", "user")
    }

    fun testNoDuplicateKeyCompletion() {
        myFixture.configureByFile("noDuplicateKeyCompletion.maml")
        // 'name' and 'age' already exist in the current object
        assertDoesntContain(completionVariants(), "name", "age")
    }

    fun testExcludeUniqueCurrentKey() {
        myFixture.testCompletionVariants("excludeUniqueCurrentKey.maml", "uniqueKeyWithSuffix", "uniqueKeyWithSuffix2")
    }

    fun testIncludeRepeatedCurrentKey() {
        myFixture.testCompletionVariants("includeRepeatedCurrentKey.maml", "repeated", "repeatedWithSuffix")
    }

    fun testNoKeyCompletionInValuePosition() {
        myFixture.testCompletionVariants("noKeyCompletionInValuePosition.maml", "true", "false", "null")
    }
}