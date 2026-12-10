package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
class InlineContentsIntentionTest : MamlCodeInsightTestCase() {

    fun testIntentionAvailableOnMultilineArray() {
        myFixture.configureByText(
            "test.maml", """
            { items: [
              <caret>1
              2
              3
            ] }
        """.trimIndent()
        )

        assertOffered(TEXT)
    }

    fun testIntentionAvailableOnMultilineObject() {
        myFixture.configureByText(
            "test.maml", """
            { config: {
              <caret>a: 1
              b: 2
            } }
        """.trimIndent()
        )

        assertOffered(TEXT)
    }

    fun testInlineSimpleArray() {
        myFixture.configureByText(
            "test.maml", """
            { items: [
              <caret>1
              2
              3
            ] }
        """.trimIndent()
        )

        launch(TEXT)
        myFixture.checkResult("{ items: [1, 2, 3] }")
    }

    fun testInlineSimpleObject() {
        myFixture.configureByText(
            "test.maml", """
            { config: {
              <caret>a: 1
              b: 2
            } }
        """.trimIndent()
        )

        launch(TEXT)
        myFixture.checkResult("{ config: {a: 1, b: 2} }")
    }

    fun testInlineNestedContainers() {
        myFixture.configureByText(
            "test.maml", """
            { config: {
              <caret>server: {
                host: "localhost"
                port: 8080
              }
              debug: true
            } }
        """.trimIndent()
        )

        launch(TEXT)
        myFixture.checkResult(
            """
            { config: {
              server: {host: "localhost", port: 8080}
              debug: true
            } }
        """.trimIndent()
        )
    }

    fun testInlineArrayWithNestedArrays() {
        myFixture.configureByText(
            "test.maml", """
            { matrix: <caret>[
              [1
              2]
              [3
              4]
            ] }
        """.trimIndent()
        )

        launch(TEXT)
        myFixture.checkResult("{ matrix: [[1, 2], [3, 4]] }")
    }

    fun testNotAvailableOnEmptyArray() {
        myFixture.configureByText(
            "test.maml", """
            { items: [<caret>] }
        """.trimIndent()
        )

        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnPrimitiveValue() {
        myFixture.configureByText(
            "test.maml", """
            { value: 12<caret>3 }
        """.trimIndent()
        )

        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheContainerHasComments() {
        configure("{\n  <caret>a: 1, # note a\n  # standalone\n  b: 2\n}")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenANestedContainerHasComments() {
        configure("{\n  <caret>a: [\n    1 # one\n  ]\n}")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheContainerHasErrors() {
        configure("{\n  <caret>a: 1\n  broken\n  b: 2\n}")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWhenTheContainerHasAnInvalidValue() {
        configure("[\n  <caret>1\n  fa\n]")
        assertNotOffered(TEXT)
    }

    companion object {
        private const val TEXT = "intention.inline.contents.text"
    }
}
