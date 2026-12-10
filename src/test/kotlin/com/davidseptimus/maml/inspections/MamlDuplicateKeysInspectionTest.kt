package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class MamlDuplicateKeysInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlDuplicateKeysInspection())
    }

    private fun duplicateKeyHighlights(): List<String> =
        myFixture.doHighlighting()
            .filter { it.inspectionToolId == "MamlDuplicateKeys" }
            .map { "${it.text}@${it.startOffset}: ${it.description}" }

    fun testNoDuplicateKeys() {
        configure("{\n  name: \"John\"\n  age: 30\n  city: \"NYC\"\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testOnlyLaterOccurrencesAreReported() {
        configure("{\n  name: \"John\"\n  age: 30\n  name: \"Jane\"\n  \"name\": \"Jo\"\n}")
        val message = message("inspection.duplicate.keys.message", "name")
        assertEquals(listOf("name@29: $message", "\"name\"@44: $message"), duplicateKeyHighlights())
    }

    // A key typed without its colon yet is not a property (PAR-5).
    fun testKeyWithoutColonIsNotADuplicate() {
        configure("{\n  name: \"John\"\n  name\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testRenameFixOffered() {
        configure("{\n  name: \"John\"\n  na<caret>me: \"Jane\"\n}")
        assertOffered("inspection.duplicate.keys.quickfix.rename")
    }

    fun testDuplicatesInDifferentObjects() {
        configure("{\n  outer: {\n    name: \"John\"\n  }\n  inner: {\n    name: \"Jane\"\n  }\n}")
        assertEmpty(duplicateKeyHighlights())
    }

    fun testEmptyObject() {
        configure("{}")
        assertEmpty(duplicateKeyHighlights())
    }
}
