package com.davidseptimus.maml.json

import com.davidseptimus.maml.inspections.MamlJsonSchemaComplianceInspection
import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase

/** Keys are validated against `propertyNames` as strings, however they are written. */
class MamlSchemaPropertyNamesTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlJsonSchemaComplianceInspection())
    }

    private fun schemaProblems(text: String): List<String> {
        configure(text)
        return myFixture.doHighlighting()
            .filter { it.inspectionToolId == "MamlSchemaCompliance" }
            .map { "${it.text}: ${it.description}" }
    }

    fun testUnquotedAndQuotedKeysMatchAnEnum() {
        bindSchema("""{ "propertyNames": { "enum": ["a", "b c"] } }""")
        assertEmpty(schemaProblems("{ a: 1, \"b c\": 2 }"))
    }

    fun testKeyOutsideTheEnumIsReported() {
        bindSchema("""{ "propertyNames": { "enum": ["a"] } }""")
        assertSize(1, schemaProblems("{ a: 1, zz: 2 }"))
    }

    fun testUnquotedKeyMatchesAPattern() {
        bindSchema("""{ "propertyNames": { "pattern": "^[a-z]+${'$'}", "maxLength": 3 } }""")
        assertEmpty(schemaProblems("{ abc: 1, \"xyz\": 2 }"))
    }

    fun testNumberAndKeywordKeysMatchAnEnum() {
        bindSchema("""{ "propertyNames": { "enum": ["200", "true", "null"] } }""")
        assertEmpty(schemaProblems("{ 200: 1, true: 2, null: 3 }"))
    }
}
