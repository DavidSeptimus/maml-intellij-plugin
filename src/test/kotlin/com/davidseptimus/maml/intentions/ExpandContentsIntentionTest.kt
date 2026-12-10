package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle

class ExpandContentsIntentionTest : MamlCodeInsightTestCase() {

    fun testIntentionAvailableOnInlineArray() {
        myFixture.configureByText(
            "test.maml", """
            { items: [<caret>1, 2, 3] }
        """.trimIndent()
        )

        assertOffered(TEXT)
    }

    fun testIntentionAvailableOnInlineObject() {
        myFixture.configureByText(
            "test.maml", """
            { config: {<caret>a: 1, b: 2} }
        """.trimIndent()
        )

        assertOffered(TEXT)
    }

    // A number or keyword key is a key, not a primitive value (PAR-2).
    fun testIntentionAvailableOnNumberAndKeywordKeys() {
        for (key in listOf("ok", "200", "true", "null")) {
            configure("{ outer: {<caret>$key: 1, b: 2} }")
            assertOffered(TEXT)
        }
    }

    fun testExpandSimpleArrayWithCommas() {
        myFixture.configureByText("test.maml", "{ items: [<caret>1, 2, 3] }")

        // Ensure REMOVE_COMMAS is false (use commas)
        val settings = CodeStyle.getSettings(myFixture.file)
        val customSettings = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        customSettings.REMOVE_COMMAS = false

        launch(TEXT)
        myFixture.checkResult(
            """
            { items: [
              1,
              2,
              3
            ] }
        """.trimIndent()
        )
    }

    fun testExpandSimpleArrayWithoutCommas() {
        myFixture.configureByText("test.maml", "{ items: [<caret>1, 2, 3] }")

        // Set REMOVE_COMMAS to true (no commas)
        val settings = CodeStyle.getSettings(myFixture.file)
        val customSettings = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        customSettings.REMOVE_COMMAS = true

        launch(TEXT)
        myFixture.checkResult(
            """
            { items: [
              1
              2
              3
            ] }
        """.trimIndent()
        )
    }

    fun testExpandSimpleObjectWithCommas() {
        myFixture.configureByText("test.maml", "{ config: {<caret>a: 1, b: 2} }")

        // Ensure REMOVE_COMMAS is false (use commas)
        val settings = CodeStyle.getSettings(myFixture.file)
        val customSettings = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        customSettings.REMOVE_COMMAS = false

        launch(TEXT)
        myFixture.checkResult(
            """
            { config: {
              a: 1,
              b: 2
            } }
        """.trimIndent()
        )
    }

    fun testExpandNestedContainers() {
        myFixture.configureByText(
            "test.maml",
            """{ config: {<caret>server: {host: localhost, port: 8080}, debug: true} }"""
        )

        // Ensure REMOVE_COMMAS is false (use commas)
        val settings = CodeStyle.getSettings(myFixture.file)
        val customSettings = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        customSettings.REMOVE_COMMAS = false

        launch(TEXT)
        myFixture.checkResult(
            """
            { config: {server: {
              host: localhost,
              port: 8080
            }, debug: true} }
        """.trimIndent()
        )
    }

    fun testExpandArrayWithNestedArrays() {
        myFixture.configureByText("test.maml", "{ matrix: <caret>[[1, 2], [3, 4]] }")

        // Ensure REMOVE_COMMAS is false (use commas)
        val settings = CodeStyle.getSettings(myFixture.file)
        val customSettings = settings.getCustomSettings(MamlCodeStyleSettings::class.java)
        customSettings.REMOVE_COMMAS = false

        launch(TEXT)
        myFixture.checkResult(
            """
            { matrix: [
              [
                1,
                2
              ],
              [
                3,
                4
              ]
            ] }
        """.trimIndent()
        )
    }

    fun testNotAvailableOnEmptyArray() {
        myFixture.configureByText("test.maml", "{ items: [<caret>] }")

        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnPrimitiveValue() {
        myFixture.configureByText("test.maml", "{ value: 12<caret>3 }")

        assertNotOffered(TEXT)
    }

    fun testNotAvailableOnBareWordValue() {
        configure("{ a: fa<caret>st, b: 1 }")
        assertNotOffered(TEXT)
    }

    fun testExpandKeepsComments() {
        configure("{ <caret>a: 1, b: {\n # keep me\n c: 2, d: 3\n } }")
        launch(TEXT)
        myFixture.checkResult("{\n  a: 1,\n  b: {\n    # keep me\n    c: 2,\n    d: 3\n  }\n}")
    }

    fun testExpandKeepsIncompleteEntries() {
        configure("{ <caret>a: 1, broken, b: 2 }")
        launch(TEXT)
        myFixture.checkResult("{\n  a: 1,\n  broken,\n  b: 2\n}")
    }

    // With Remove commas on, a comma next to an incomplete entry stays: without it, "s" would become b's value.
    fun testRemovingCommasKeepsThoseNextToIncompleteEntries() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).REMOVE_COMMAS = true
        configure("{ <caret>a: 1, b:, \"s\" }")
        launch(TEXT)
        myFixture.checkResult("{\n  a: 1,\n  b:,\n  \"s\"\n}")
    }

    fun testRemovingCommasHonoursKeepTrailingCommas() {
        val settings = CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java)
        settings.REMOVE_COMMAS = true
        settings.KEEP_TRAILING_COMMA = true
        configure("{ a: [1, 2,], <caret>b: 2, }")
        launch(TEXT)
        myFixture.checkResult("{\n  a: [\n    1\n    2,\n  ]\n  b: 2,\n}")
    }


    companion object {
        private const val TEXT = "intention.expand.contents.text"
    }
}
