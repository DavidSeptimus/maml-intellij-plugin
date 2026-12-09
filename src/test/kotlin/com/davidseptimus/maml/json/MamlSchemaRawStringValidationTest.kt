package com.davidseptimus.maml.json

import com.davidseptimus.maml.inspections.MamlJsonSchemaComplianceInspection
import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase

/**
 * String values are validated by their content: raw strings without the triple quotes (JSN-4), and
 * quoted strings with their escapes decoded.
 */
class MamlSchemaRawStringValidationTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlJsonSchemaComplianceInspection())
        bindSchema(
            """
            {
              "type": "object",
              "properties": {
                "color": { "enum": ["red", "two\nlines", "a\"b\\c"] },
                "code": { "type": "string", "pattern": "^[a-z]+${'$'}" },
                "short": { "type": "string", "maxLength": 3 }
              }
            }
            """.trimIndent()
        )
    }

    fun testRawStringsMatchingTheSchemaAreValid() {
        assertEmpty(schemaProblems("{\n  color: \"\"\"red\"\"\"\n  code: \"\"\"abc\"\"\"\n  short: \"\"\"abc\"\"\"\n}"))
    }

    fun testLeadingNewlineIsNotPartOfTheValue() {
        assertEmpty(schemaProblems("{\n  color: \"\"\"\ntwo\nlines\"\"\"\n}"))
    }

    fun testQuotesAndBackslashesInRawStringsAreContent() {
        assertEmpty(schemaProblems("{\n  color: \"\"\"a\"b\\c\"\"\"\n}"))
    }

    fun testEscapesInQuotedStringsAreDecoded() {
        assertEmpty(schemaProblems("{\n  color: \"a\\\"b\\\\c\"\n  short: \"\\u{41}bc\"\n}"))
    }

    fun testRawStringsViolatingTheSchemaAreReported() {
        assertSize(3, schemaProblems("{\n  color: \"\"\"blue\"\"\"\n  code: \"\"\"ABC\"\"\"\n  short: \"\"\"abcd\"\"\"\n}"))
    }

    private fun schemaProblems(text: String): List<String> {
        myFixture.configureByText("test.maml", text)
        return myFixture.doHighlighting()
            .filter { it.inspectionToolId == "MamlSchemaCompliance" }
            .map { it.description }
    }
}
